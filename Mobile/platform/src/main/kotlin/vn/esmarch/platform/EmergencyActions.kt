package vn.esmarch.platform

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import android.os.CancellationSignal
import androidx.core.location.LocationManagerCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

object EmergencyActions {
    fun openDialer(context: Context): Boolean = launch(context, Intent(Intent.ACTION_DIAL, Uri.parse("tel:115")))
    fun hospitals(context: Context): Boolean = launch(context, Intent(Intent.ACTION_VIEW,
        Uri.parse("geo:0,0?q=" + Uri.encode("bệnh viện cấp cứu gần đây"))))
    fun launch(context: Context, intent: Intent): Boolean = runCatching {
        if (context !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent); true
    }.getOrDefault(false)
    fun share(context: Context, location: Location?): Boolean {
        val text = if (location != null) "Tôi cần hỗ trợ. Vị trí: https://maps.google.com/?q=${location.latitude},${location.longitude}\nHãy liên hệ với tôi; nếu khẩn cấp hãy gọi 115."
            else "Tôi cần hỗ trợ. Hãy liên hệ với tôi để xác nhận vị trí; nếu khẩn cấp hãy gọi 115."
        return launch(context, Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), "Chia sẻ yêu cầu hỗ trợ"))
    }

    @SuppressLint("MissingPermission")
    fun recentLocation(context: Context): Location? {
        if (context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
            context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) return null
        val manager = context.getSystemService(LocationManager::class.java)
        return runCatching {
            manager.getProviders(true).mapNotNull { manager.getLastKnownLocation(it) }
                .filter { android.os.SystemClock.elapsedRealtimeNanos() - it.elapsedRealtimeNanos in 0..120_000_000_000L }
                .minByOrNull { it.accuracy }
        }.getOrNull()
    }

    @SuppressLint("MissingPermission")
    suspend fun currentLocation(context: Context): Location? {
        recentLocation(context)?.let { return it }
        if (context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
            context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) return null
        val manager = context.getSystemService(LocationManager::class.java)
        val fine = context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        // Fast providers first; GPS still gets a chance when they return no fix (e.g. outdoors without Wi-Fi or cell location)
        val providers = buildList {
            if (android.os.Build.VERSION.SDK_INT >= 31) add(LocationManager.FUSED_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
            if (fine) add(LocationManager.GPS_PROVIDER)
        }.filter { runCatching { manager.isProviderEnabled(it) }.getOrDefault(false) }
        if (providers.isEmpty()) return null
        // One overall budget; a fast provider only gets part of it so GPS keeps time for a cold fix
        return withTimeoutOrNull(25_000) {
            for (provider in providers) {
                val budget = if (provider == LocationManager.GPS_PROVIDER) 25_000L else 8_000L
                withTimeoutOrNull(budget) { currentFrom(context, manager, provider) }?.let { return@withTimeoutOrNull it }
            }
            null
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun currentFrom(context: Context, manager: LocationManager, provider: String): Location? =
        suspendCancellableCoroutine { continuation ->
            val cancellation = CancellationSignal()
            continuation.invokeOnCancellation { cancellation.cancel() }
            runCatching {
                LocationManagerCompat.getCurrentLocation(manager, provider, cancellation, ContextCompat.getMainExecutor(context)) { result ->
                    if (continuation.isActive) continuation.resume(result)
                }
            }.onFailure { if (continuation.isActive) continuation.resume(null) }
        }

    fun validEndpoint(raw: String): Boolean = runCatching {
        val uri = URI(raw.trim())
        uri.scheme == "https" && !uri.host.isNullOrBlank() && uri.userInfo == null && uri.query == null && uri.fragment == null
    }.getOrDefault(false)

    /** No retries: an uncertain response must not silently create duplicate alerts. */
    suspend fun sendAlert(baseUrl: String, scenarioId: String, location: Location): String = withContext(Dispatchers.IO) {
        require(validEndpoint(baseUrl)) { "Nhập URL HTTPS của backend Esmarch." }
        require(vn.esmarch.core.FirstAid.find(scenarioId) != null) { "Chọn tình huống trước khi gửi." }
        val connection = URL(baseUrl.trim().trimEnd('/') + "/api/alerts").openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "POST"
            connection.instanceFollowRedirects = false
            connection.connectTimeout = 10_000; connection.readTimeout = 10_000
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            val json = JSONObject().put("scenarioId", scenarioId).put("latitude", location.latitude)
                .put("longitude", location.longitude).put("note", "Yêu cầu từ Esmarch Android; cần xác minh và liên hệ người gửi.")
            connection.outputStream.use { it.write(json.toString().toByteArray(Charsets.UTF_8)) }
            check(connection.responseCode == 201) { "Máy chủ chưa xác nhận (HTTP ${connection.responseCode}). Không tự gửi lại." }
            val response = connection.inputStream.bufferedReader().use { it.readText().take(16_384) }
            val id = JSONObject(response).optString("id")
            check(id.isNotBlank()) { "Máy chủ không trả mã yêu cầu. Chưa xác minh được kết quả." }
            id
        } finally { connection.disconnect() }
    }
}
