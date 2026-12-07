package vn.esmarch.mobile

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.ensureActive
import org.json.JSONArray
import org.json.JSONObject
import vn.esmarch.platform.EmergencyActions
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.max
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.sqrt

// Data layer of the nearby facilities screen: GET /api/facilities/nearby (BackEnd/app/modules/facilities),
// with the bundled seed list (assets/facilities.json) as the offline fallback.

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
    return if (meters < 1000) "${meters.roundToLong()} m" else String.format(Locale.US, "%.1f km", meters / 1000)
}

/** Great-circle distance in metres, same formula and radius as the backend (app/common/checks.py). */
fun haversineMeters(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
    val a = sin(Math.toRadians(lat2 - lat1) / 2).let { it * it } +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(Math.toRadians(lng2 - lng1) / 2).let { it * it }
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

private fun parseFacility(json: JSONObject): Facility {
    val phones = json.optJSONArray("phones") ?: JSONArray()
    return Facility(
        id = json.getString("id"),
        name = json.getString("name"),
        type = json.optString("type"),
        address = json.optString("address"),
        district = json.optString("district"),
        latitude = json.getDouble("latitude"),
        longitude = json.getDouble("longitude"),
        hasEmergency = json.optBoolean("hasEmergency"),
        phones = (0 until phones.length()).map { index ->
            val phone = phones.getJSONObject(index)
            FacilityPhone(phone.optString("label"), phone.getString("number"), phone.optBoolean("is24h"))
        },
        distanceMeters = if (json.has("distanceMeters")) json.getDouble("distanceMeters").roundToLong() else null,
        distanceMethod = json.optString("distanceMethod").ifBlank { null },
    )
}

private fun parseFacilities(text: String): List<Facility> {
    val array = JSONArray(text)
    return (0 until array.length()).map { parseFacility(array.getJSONObject(it)) }
}

object FacilitiesRepository {
    @Volatile private var bundled: List<Facility>? = null

    /** The seed list shipped in assets/facilities.json (BackEnd/data/seeds/facilities.json), parsed once. */
    private fun bundled(context: Context): List<Facility> = bundled ?: context.assets.open("facilities.json")
        .bufferedReader(Charsets.UTF_8).use { parseFacilities(it.readText()) }.also { bundled = it }

    private fun fetch(endpoint: String, point: GeoPoint): List<Facility> {
        // ~11 m precision like the web hook: no exact position leaves the device
        val query = String.format(Locale.US, "lat=%.4f&lng=%.4f&limit=%d", point.lat, point.lng, FACILITY_LIMIT)
        val connection = URL(endpoint.trim().trimEnd('/') + "/api/facilities/nearby?" + query).openConnection() as HttpURLConnection
        try {
            connection.instanceFollowRedirects = false
            connection.connectTimeout = 8_000; connection.readTimeout = 8_000
            connection.useCaches = false
            connection.setRequestProperty("Accept", "application/json")
            val status = connection.responseCode
            if (status !in 200..299) throw ApiStatusException(status)
            return parseFacilities(connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() })
        } finally { connection.disconnect() }
    }

    /**
     * Nearest facilities to [point]: from the backend when [endpoint] is a valid HTTPS base URL, otherwise (or when the
     * request fails) from the bundled list, flagged as offline and carrying the web error message on failure.
     */
    suspend fun nearby(context: Context, endpoint: String, point: GeoPoint): FacilitiesResult = withContext(Dispatchers.IO) {
        val offline = { error: String? -> FacilitiesResult(runCatching { nearestFacilities(bundled(context), point) }.getOrDefault(emptyList()), true, error) }
        if (endpoint.isBlank() || !EmergencyActions.validEndpoint(endpoint)) return@withContext offline(null)
        try {
            FacilitiesResult(fetch(endpoint, point), false)
        } catch (error: Exception) {
            ensureActive()
            offline(apiErrorMessage((error as? ApiStatusException)?.status ?: 0))
        }
    }
}
