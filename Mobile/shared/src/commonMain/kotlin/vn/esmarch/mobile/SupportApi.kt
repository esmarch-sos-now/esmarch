package vn.esmarch.mobile

import io.ktor.client.plugins.timeout
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.client.request.header
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.content.TextContent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import vn.esmarch.shared.Endpoint
import vn.esmarch.shared.double
import vn.esmarch.shared.httpClient
import vn.esmarch.shared.long
import vn.esmarch.shared.string
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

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
    private const val TIMEOUT_MS = 10_000L

    private suspend fun send(base: String, path: String, method: HttpMethod, token: String? = null,
                             block: HttpRequestBuilder.() -> Unit = {}): HttpResponse {
        require(Endpoint.valid(base)) { "Invalid endpoint" }
        return httpClient.request(SupportLogic.endpointUrl(base, path)) {
            this.method = method
            timeout { connectTimeoutMillis = TIMEOUT_MS; socketTimeoutMillis = TIMEOUT_MS }
            header(HttpHeaders.Accept, "application/json")
            if (token != null) header(HttpHeaders.Authorization, "Bearer $token")
            block()
        }
    }

    private suspend fun HttpResponse.body(): String = bodyAsText().take(65_536)

    private fun parseObject(text: String): JsonObject = Json.parseToJsonElement(text) as JsonObject

    /** Like runCatching, but cancellation still cancels the caller. */
    private inline fun <T> attempt(fallback: T, block: () -> T): T = try { block() }
        catch (cancel: CancellationException) { throw cancel } catch (_: Exception) { fallback }

    suspend fun create(base: String, json: String): CreateResult = withContext(Dispatchers.IO) {
        attempt<CreateResult>(CreateResult.Network) {
            val response = send(base, "/api/support-requests", HttpMethod.Post) {
                setBody(TextContent(json, ContentType.Application.Json.withParameter("charset", "UTF-8")))
            }
            val code = response.status.value
            if (code !in 200..299) return@attempt CreateResult.Failed(code)
            val body = parseObject(response.body())
            val id = body.string("id").orEmpty()
            val token = body.string("requesterToken").orEmpty()
            if (id.isBlank() || token.isBlank()) CreateResult.Network
            else CreateResult.Created(CreatedSupportRequest(id, token, body.long("invitedCount")?.toInt() ?: 0, body.string("expiresAt").orEmpty()))
        }
    }

    /** POST /photos as multipart `file` (JPEG); false when the server refused it or the network failed. */
    @OptIn(ExperimentalUuidApi::class)
    suspend fun uploadPhoto(base: String, request: CreatedSupportRequest, jpeg: ByteArray): Boolean = withContext(Dispatchers.IO) {
        attempt(false) {
            val form = MultiPartFormDataContent(
                formData {
                    append("file", jpeg, Headers.build {
                        append(HttpHeaders.ContentType, "image/jpeg")
                        append(HttpHeaders.ContentDisposition, "filename=\"photo.jpg\"")
                    })
                },
                boundary = "esmarch-" + Uuid.random().toString(),
            )
            send(base, "/api/support-requests/${request.id}/photos", HttpMethod.Post, request.token) { setBody(form) }
                .status.value in 200..299
        }
    }

    suspend fun state(base: String, request: CreatedSupportRequest): StateResult = withContext(Dispatchers.IO) {
        attempt<StateResult>(StateResult.Error) {
            val response = send(base, "/api/support-requests/${request.id}", HttpMethod.Get, request.token)
            when (response.status.value) {
                in 200..299 -> {
                    val json = parseObject(response.body())
                    val responder = (json["responder"] as? JsonObject)?.let {
                        SupportResponder(it.string("displayName").orEmpty(), it.string("contactPhone").orEmpty(), it.double("distanceMeters"))
                    }
                    StateResult.Found(RequesterState(json.string("status").orEmpty(), json.long("invitedCount")?.toInt() ?: 0, responder))
                }
                // The web treats any refused read as "expired"; a server error is retried on the next poll instead
                401, 403, 404, 410 -> StateResult.Gone
                else -> StateResult.Error
            }
        }
    }

    suspend fun cancel(base: String, request: CreatedSupportRequest) {
        withContext(Dispatchers.IO) {
            attempt(Unit) { send(base, "/api/support-requests/${request.id}", HttpMethod.Delete, request.token); Unit }
        }
    }
}
