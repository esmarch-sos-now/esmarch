package vn.esmarch.mobile

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.core.graphics.scale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import vn.esmarch.platform.EmergencyActions
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

/** A request created from this device; [token] (requesterToken) authorises reading, cancelling and adding photos. */
data class CreatedSupportRequest(val id: String, val token: String, val invitedCount: Int, val expiresAt: String)

sealed interface CreateResult {
    data class Created(val request: CreatedSupportRequest) : CreateResult
    /** HTTP error: 409 = nobody ready, 400/422 = bad input. */
    data class Failed(val status: Int) : CreateResult
    data object Network : CreateResult
}

class SupportResponder(val displayName: String, val contactPhone: String, val distanceMeters: Double?)

/** GET /api/support-requests/{id} as the requester sees it (status OPEN | ACCEPTED | CANCELLED | COMPLETED). */
class RequesterState(val status: String, val invitedCount: Int, val responder: SupportResponder?)

sealed interface StateResult {
    data class Found(val state: RequesterState) : StateResult
    /** 404: the request is gone (expired and purged). */
    data object Gone : StateResult
    data object Error : StateResult
}

/**
 * Anonymous requester calls of BackEnd/app/modules/support/router.py, like FrontEnd/src/lib/support/protocol.ts.
 * No retries on create: an uncertain response must not create a second request.
 */
object SupportApi {
    private const val TIMEOUT_MS = 10_000

    private fun open(base: String, path: String, method: String, token: String? = null): HttpURLConnection {
        require(EmergencyActions.validEndpoint(base)) { "Invalid endpoint" }
        return (URL(SupportLogic.endpointUrl(base, path)).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            instanceFollowRedirects = false
            connectTimeout = TIMEOUT_MS; readTimeout = TIMEOUT_MS
            useCaches = false
            setRequestProperty("Accept", "application/json")
            if (token != null) setRequestProperty("Authorization", "Bearer $token")
        }
    }

    private fun HttpURLConnection.body(): String = inputStream.bufferedReader().use { it.readText().take(65_536) }

    suspend fun create(base: String, json: String): CreateResult = withContext(Dispatchers.IO) {
        runCatching {
            val connection = open(base, "/api/support-requests", "POST")
            try {
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                connection.outputStream.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                val code = connection.responseCode
                if (code !in 200..299) return@runCatching CreateResult.Failed(code)
                val response = JSONObject(connection.body())
                val id = response.optString("id")
                val token = response.optString("requesterToken")
                if (id.isBlank() || token.isBlank()) CreateResult.Network
                else CreateResult.Created(CreatedSupportRequest(id, token, response.optInt("invitedCount"), response.optString("expiresAt")))
            } finally { connection.disconnect() }
        }.getOrDefault(CreateResult.Network)
    }

    /** POST /photos as multipart `file` (JPEG); false when the server refused it or the network failed. */
    suspend fun uploadPhoto(base: String, request: CreatedSupportRequest, jpeg: ByteArray): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val connection = open(base, "/api/support-requests/${request.id}/photos", "POST", request.token)
            try {
                val boundary = "esmarch-" + UUID.randomUUID().toString()
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
                val head = "--$boundary\r\nContent-Disposition: form-data; name=\"file\"; filename=\"photo.jpg\"\r\nContent-Type: image/jpeg\r\n\r\n"
                val tail = "\r\n--$boundary--\r\n"
                connection.setFixedLengthStreamingMode(head.length + jpeg.size + tail.length)
                connection.outputStream.use { out ->
                    out.write(head.toByteArray(Charsets.US_ASCII)); out.write(jpeg); out.write(tail.toByteArray(Charsets.US_ASCII))
                }
                connection.responseCode in 200..299
            } finally { connection.disconnect() }
        }.getOrDefault(false)
    }

    suspend fun state(base: String, request: CreatedSupportRequest): StateResult = withContext(Dispatchers.IO) {
        runCatching {
            val connection = open(base, "/api/support-requests/${request.id}", "GET", request.token)
            try {
                when (connection.responseCode) {
                    in 200..299 -> {
                        val json = JSONObject(connection.body())
                        val responder = json.optJSONObject("responder")?.let {
                            SupportResponder(it.optString("displayName"), it.optString("contactPhone"),
                                if (it.has("distanceMeters") && !it.isNull("distanceMeters")) it.optDouble("distanceMeters") else null)
                        }
                        StateResult.Found(RequesterState(json.optString("status"), json.optInt("invitedCount"), responder))
                    }
                    // The web treats any refused read as "expired"; a server error is retried on the next poll instead
                    401, 403, 404, 410 -> StateResult.Gone
                    else -> StateResult.Error
                }
            } finally { connection.disconnect() }
        }.getOrDefault(StateResult.Error)
    }

    suspend fun cancel(base: String, request: CreatedSupportRequest) {
        withContext(Dispatchers.IO) {
            runCatching {
                val connection = open(base, "/api/support-requests/${request.id}", "DELETE", request.token)
                try { connection.responseCode } finally { connection.disconnect() }
            }
        }
    }

    /** Shrinks a picked photo like the web compressPhoto (longest side 1280 px, JPEG 80), or null when unreadable. */
    suspend fun compressPhoto(context: Context, uri: Uri, maxSide: Int = 1280): ByteArray? = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = decodeSampled(context, uri, maxSide) ?: return@runCatching null
            val scale = minOf(1f, maxSide.toFloat() / max(bitmap.width, bitmap.height))
            val scaled = if (scale < 1f) bitmap.scale((bitmap.width * scale).roundToInt().coerceAtLeast(1),
                (bitmap.height * scale).roundToInt().coerceAtLeast(1)) else bitmap
            ByteArrayOutputStream().use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 80, out)
                if (scaled !== bitmap) scaled.recycle()
                bitmap.recycle()
                out.toByteArray()
            }
        }.getOrNull()
    }

    /** Decodes [uri] with a power-of-two sample size so the result is at least [target] px on its longest side. */
    fun decodeSampled(context: Context, uri: Uri, target: Int): Bitmap? {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) } ?: return null
        val longest = max(bounds.outWidth, bounds.outHeight)
        if (longest <= 0) return null
        var sample = 1
        while (longest / (sample * 2) >= target) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        return resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
    }
}
