package vn.esmarch.shared

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import vn.esmarch.core.Session
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.pow

/** A date of the ISO calendar (the subset of java.time.LocalDate the app uses). */
data class CalendarDate(val year: Int, val month: Int, val day: Int) : Comparable<CalendarDate> {
    /** Days since 1970-01-01. */
    val epochDay: Long get() {
        // Days-from-civil (H. Hinnant), valid for the proleptic Gregorian calendar
        val y = (if (month <= 2) year - 1 else year).toLong()
        val era = (if (y >= 0) y else y - 399) / 400
        val yoe = y - era * 400
        val mp = (month + 9) % 12
        val doy = (153 * mp + 2) / 5 + day - 1
        val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
        return era * 146_097 + doe - 719_468
    }

    /** 1 = Monday … 7 = Sunday (java.time.DayOfWeek.value). */
    val dayOfWeek: Int get() = (((epochDay + 3) % 7 + 7) % 7 + 1).toInt()

    fun minusDays(days: Long): CalendarDate = ofEpochDay(epochDay - days)

    override fun compareTo(other: CalendarDate): Int = epochDay.compareTo(other.epochDay)

    /** yyyy-MM-dd, like LocalDate.toString() for years 0–9999. */
    override fun toString(): String = "${year.toString().padStart(4, '0')}-${month.pad2()}-${day.pad2()}"

    companion object {
        fun ofEpochDay(epochDay: Long): CalendarDate {
            val z = epochDay + 719_468
            val era = (if (z >= 0) z else z - 146_096) / 146_097
            val doe = z - era * 146_097
            val yoe = (doe - doe / 1460 + doe / 36_524 - doe / 146_096) / 365
            val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
            val mp = (5 * doy + 2) / 153
            val day = (doy - (153 * mp + 2) / 5 + 1).toInt()
            val month = (if (mp < 10) mp + 3 else mp - 9).toInt()
            val year = (yoe + era * 400 + if (month <= 2) 1 else 0).toInt()
            return CalendarDate(year, month, day)
        }
    }
}

private fun Int.pad2() = toString().padStart(2, '0')

/**
 * [value] with exactly [decimals] digits after the point, rounding half up like `String.format(Locale.US, "%.Nf")`.
 */
fun formatDecimal(value: Double, decimals: Int): String {
    if (value.isNaN()) return "NaN"
    if (value.isInfinite()) return if (value > 0) "Infinity" else "-Infinity"
    val factor = 10.0.pow(decimals)
    val scaled = floor(abs(value) * factor + 0.5).toLong()
    val digits = scaled.toString().padStart(decimals + 1, '0')
    val whole = digits.dropLast(decimals)
    val sign = if (value < 0) "-" else "" // "-0.0" like Java
    return if (decimals == 0) sign + whole else "$sign$whole.${digits.takeLast(decimals)}"
}

/** Java `Math.round(value)`: nearest integer, halves rounded up. */
fun roundHalfUp(value: Double): Long = floor(value + 0.5).toLong()

/** Degrees to radians exactly like `java.lang.Math.toRadians`. */
fun toRadians(degrees: Double): Double = degrees * DEGREES_TO_RADIANS
private const val DEGREES_TO_RADIANS = 0.017453292519943295

/** Backend base URLs the app accepts (the former EmergencyActions.validEndpoint, which used java.net.URI). */
object Endpoint {
    private val hostLabel = Regex("^[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?$")
    private val ipv4 = Regex("^\\d{1,3}(?:\\.\\d{1,3}){3}$")
    private val ipv6 = Regex("^\\[[0-9A-Fa-f:.]+]$")
    private const val PATH_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-._~!$&'()*+,;=:@/"

    /**
     * An absolute `https` URL with a server host and optional port and path, and no user info, query or fragment
     * ("https://api.example.com", "https://10.0.0.2:8443/esmarch/").
     */
    fun valid(raw: String): Boolean {
        val text = raw.trim()
        if (!text.startsWith("https://")) return false
        val rest = text.removePrefix("https://")
        if ('?' in rest || '#' in rest) return false
        val slash = rest.indexOf('/')
        val authority = if (slash < 0) rest else rest.substring(0, slash)
        val path = if (slash < 0) "" else rest.substring(slash)
        if ('@' in authority || !validPath(path)) return false
        val host: String
        if (authority.startsWith("[")) {
            val close = authority.indexOf(']')
            if (close < 0) return false
            host = authority.substring(0, close + 1)
            if (!validPort(authority.substring(close + 1))) return false
            return ipv6.matches(host) && host.count { it == ':' } >= 2
        }
        val colon = authority.indexOf(':')
        host = if (colon < 0) authority else authority.substring(0, colon)
        if (colon >= 0 && !validPort(authority.substring(colon))) return false
        return validHost(host)
    }

    private fun validPort(text: String) = text.isEmpty() || (text.startsWith(":") && text.drop(1).all { it in '0'..'9' })

    private fun validPath(path: String): Boolean {
        var i = 0
        while (i < path.length) {
            val c = path[i]
            if (c == '%') {
                if (i + 2 >= path.length || !path[i + 1].isHex() || !path[i + 2].isHex()) return false
                i += 3; continue
            }
            // java.net.URI also accepts non-ASCII "other" characters that are not spaces or controls
            if (c !in PATH_CHARS && (c.code < 0x80 || c.isWhitespace() || c.isISOControl())) return false
            i++
        }
        return true
    }

    private fun Char.isHex() = this in '0'..'9' || this in 'a'..'f' || this in 'A'..'F'

    private fun validHost(host: String): Boolean {
        if (host.isEmpty()) return false
        if (ipv4.matches(host)) return host.split('.').all { it.toInt() <= 255 }
        val labels = host.removeSuffix(".").split('.')
        if (labels.any { !hostLabel.matches(it) }) return false
        // The top label starts with a letter, otherwise java.net.URI finds no host
        return labels.last().first().isLetter()
    }
}

/**
 * The step-by-step session in the app preferences (key "session"), in the JSON format of the platform SessionStore
 * that the watch listener also reads: {"scenarioId":"cardiac","step":0,"updatedAt":0,"active":true}.
 */
class SessionRepository(private val prefs: KeyValueStore) {
    fun latest(): Session? = decode(prefs.getString(KEY, null))
    /** The active session if it is still valid (at most 2 h old). */
    fun session(): Session? = latest()?.takeIf { it.active && it.isValid(currentTimeMillis()) }
    fun save(session: Session) = prefs.putString(KEY, encode(session))
    /** Marks the last session inactive, so the watch ends it too. */
    fun clear() {
        val previous = latest()
        if (previous != null) save(previous.copy(active = false, updatedAt = currentTimeMillis())) else prefs.remove(KEY)
    }

    companion object {
        const val KEY = "session"

        fun encode(session: Session): String = buildJsonObject {
            put("scenarioId", session.scenarioId)
            put("step", session.step)
            put("updatedAt", session.updatedAt)
            put("active", session.active)
        }.toString()

        fun decode(raw: String?): Session? = runCatching {
            if (raw == null || raw.length > 4096) return null
            val json = Json.parseToJsonElement(raw) as JsonObject
            Session(json.string("scenarioId")!!, json.long("step")!!.toInt(), json.long("updatedAt")!!, json.boolean("active")!!)
        }.getOrNull()
    }
}

// ---- org.json-like readers for kotlinx.serialization trees ----

private fun JsonObject.primitive(key: String): JsonPrimitive? = (this[key] as? JsonPrimitive)?.takeUnless { it is JsonNull }

/** The value as a string (numbers and booleans as text), null when missing or JSON null. */
fun JsonObject.string(key: String): String? = primitive(key)?.content

fun JsonObject.long(key: String): Long? = primitive(key)?.content?.let { it.toLongOrNull() ?: it.toDoubleOrNull()?.toLong() }

fun JsonObject.double(key: String): Double? = primitive(key)?.content?.toDoubleOrNull()

fun JsonObject.boolean(key: String): Boolean? = primitive(key)?.let { it.booleanOrNull ?: it.content.lowercase().toBooleanStrictOrNull() }

/** The element as an object, or null. */
fun JsonElement?.asObject(): JsonObject? = this as? JsonObject
