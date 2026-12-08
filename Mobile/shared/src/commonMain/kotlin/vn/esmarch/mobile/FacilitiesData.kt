package vn.esmarch.mobile

import io.ktor.client.plugins.timeout
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import kotlinx.coroutines.ensureActive
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import org.jetbrains.compose.resources.ExperimentalResourceApi
import vn.esmarch.shared.Endpoint
import vn.esmarch.shared.boolean
import vn.esmarch.shared.double
import vn.esmarch.shared.formatDecimal
import vn.esmarch.shared.httpClient
import vn.esmarch.shared.resources.Res
import vn.esmarch.shared.string
import vn.esmarch.shared.toRadians
import kotlin.concurrent.Volatile
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.max
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.sqrt

// Data layer of the nearby facilities screen: GET /api/facilities/nearby (BackEnd/app/modules/facilities),
// with the bundled seed list (compose resources files/facilities.json) as the offline fallback.

data class GeoPoint(val lat: Double, val lng: Double)

/** Ho Chi Minh City centre (Ben Thanh market), used when the user's position is unknown (content/facilities.ts). */
val CityCenter = GeoPoint(10.7769, 106.7009)

data class FacilityPhone(val label: String, val number: String, val is24h: Boolean)

data class Facility(
    val id: String,
    val name: String,
    val type: String,
    val address: String,
    val district: String,
    val latitude: Double,
    val longitude: Double,
    val hasEmergency: Boolean,
    val phones: List<FacilityPhone>,
    val distanceMeters: Long? = null,
    /** "ROAD" or "STRAIGHT_LINE". */
    val distanceMethod: String? = null,
) {
    /** Backend tie-break order: emergency with a 24h line, emergency, others (schemas.py emergency_priority). */
    val emergencyPriority: Int get() = if (!hasEmergency) 2 else if (phones.any { it.is24h }) 0 else 1
}

/** Facilities to show, whether they come from the bundled list, and the web error message when the backend failed. */
data class FacilitiesResult(val facilities: List<Facility>, val offline: Boolean, val error: String? = null)

/** Number of facilities requested and shown (the list replaces the web map, so it shows more than the web's 5). */
const val FACILITY_LIMIT = 20

/** Readable phone numbers: 028 3841 2692, 0903 023 194 (formatPhone in content/facilities.ts). */
fun formatPhone(raw: String): String {
    val number = if (Regex("^\\+84\\d{9,10}$").matches(raw)) "0" + raw.substring(3) else raw
    if (Regex("^028\\d{8}$").matches(number)) return "${number.substring(0, 3)} ${number.substring(3, 7)} ${number.substring(7)}"
    if (Regex("^0\\d{9}$").matches(number)) return "${number.substring(0, 4)} ${number.substring(4, 7)} ${number.substring(7)}"
    return number
}

/** "850 m" or "1.2 km" (formatDistance in content/facilities.ts); blank for missing or invalid values. */
fun formatDistance(meters: Double?): String {
    if (meters == null || !meters.isFinite() || meters < 0) return ""
    return if (meters < 1000) "${meters.roundToLong()} m" else formatDecimal(meters / 1000, 1) + " km"
}

/** Great-circle distance in metres, same formula and radius as the backend (app/common/checks.py). */
fun haversineMeters(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
    val a = sin(toRadians(lat2 - lat1) / 2).let { it * it } +
        cos(toRadians(lat1)) * cos(toRadians(lat2)) * sin(toRadians(lng2 - lng1) / 2).let { it * it }
    return 6_371_008.8 * 2 * asin(sqrt(min(1.0, max(0.0, a))))
}

/** Offline equivalent of the backend search: straight-line distance, nearest first, then emergency priority and id. */
fun nearestFacilities(all: List<Facility>, from: GeoPoint, limit: Int = FACILITY_LIMIT): List<Facility> =
    all.map { it.copy(distanceMeters = haversineMeters(from.lat, from.lng, it.latitude, it.longitude).roundToLong(), distanceMethod = "STRAIGHT_LINE") }
        .sortedWith(compareBy<Facility>({ it.distanceMeters }, { it.emergencyPriority }, { it.id }))
        .take(limit)

/** Error copy of the web ApiError (FrontEnd/src/lib/api/client.ts). */
internal fun apiErrorMessage(status: Int): String = when (status) {
    429 -> "Bạn đã tra cứu nhiều lần. Vui lòng chờ rồi thử lại."
    400 -> "Thông tin tìm kiếm chưa hợp lệ. Hãy chọn lại vị trí hoặc quận/huyện."
    else -> "Chưa kết nối được dịch vụ. Hãy thử lại sau."
}

private class ApiStatusException(val status: Int) : Exception()

private class MissingField(name: String) : Exception("Missing $name")

private fun JsonObject.required(key: String): String = string(key) ?: throw MissingField(key)

private fun parseFacility(json: JsonObject): Facility {
    val phones = json["phones"] as? JsonArray ?: JsonArray(emptyList())
    return Facility(
        id = json.required("id"),
        name = json.required("name"),
        type = json.string("type").orEmpty(),
        address = json.string("address").orEmpty(),
        district = json.string("district").orEmpty(),
        latitude = json.double("latitude") ?: throw MissingField("latitude"),
        longitude = json.double("longitude") ?: throw MissingField("longitude"),
        hasEmergency = json.boolean("hasEmergency") ?: false,
        phones = phones.map { element ->
            val phone = element as JsonObject
            FacilityPhone(phone.string("label").orEmpty(), phone.required("number"), phone.boolean("is24h") ?: false)
        },
        distanceMeters = json.double("distanceMeters")?.roundToLong(),
        distanceMethod = json.string("distanceMethod")?.ifBlank { null },
    )
}

/** Parses a JSON array of facilities (the backend response or the bundled seed list). */
internal fun parseFacilities(text: String): List<Facility> =
    (Json.parseToJsonElement(text) as JsonArray).map { parseFacility(it as JsonObject) }

object FacilitiesRepository {
    @Volatile private var bundled: List<Facility>? = null

    /** The seed list shipped in compose resources files/facilities.json (BackEnd/data/seeds/facilities.json), parsed once. */
    @OptIn(ExperimentalResourceApi::class)
    private suspend fun bundled(): List<Facility> = bundled
        ?: parseFacilities(Res.readBytes("files/facilities.json").decodeToString()).also { bundled = it }

    private suspend fun fetch(endpoint: String, point: GeoPoint): List<Facility> {
        // ~11 m precision like the web hook: no exact position leaves the device
        val query = "lat=${formatDecimal(point.lat, 4)}&lng=${formatDecimal(point.lng, 4)}&limit=$FACILITY_LIMIT"
        val response = httpClient.get(endpoint.trim().trimEnd('/') + "/api/facilities/nearby?" + query) {
            timeout { connectTimeoutMillis = 8_000; socketTimeoutMillis = 8_000 }
            header("Accept", "application/json")
        }
        val status = response.status.value
        if (status !in 200..299) throw ApiStatusException(status)
        return parseFacilities(response.bodyAsText())
    }

    /**
     * Nearest facilities to [point]: from the backend when [endpoint] is a valid HTTPS base URL, otherwise (or when the
     * request fails) from the bundled list, flagged as offline and carrying the web error message on failure.
     */
    suspend fun nearby(endpoint: String, point: GeoPoint): FacilitiesResult = withContext(Dispatchers.IO) {
        suspend fun offline(error: String?): FacilitiesResult {
            val list = try { nearestFacilities(bundled(), point) } catch (cancel: CancellationException) { throw cancel } catch (_: Exception) { emptyList() }
            return FacilitiesResult(list, true, error)
        }
        if (endpoint.isBlank() || !Endpoint.valid(endpoint)) return@withContext offline(null)
        try {
            FacilitiesResult(fetch(endpoint, point), false)
        } catch (error: Exception) {
            ensureActive()
            offline(apiErrorMessage((error as? ApiStatusException)?.status ?: 0))
        }
    }
}
