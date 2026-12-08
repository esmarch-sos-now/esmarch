package vn.esmarch.mobile

import vn.esmarch.shared.formatDecimal
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.sqrt

/** Copy of the requester screen (supportCopy.requester in FrontEnd/src/content/app.ts). */
object RequesterCopy {
    const val TITLE = "Tìm người hỗ trợ gần bạn"
    const val LOCATING = "Đang xác định vị trí của bạn…"
    const val LOCATED = "Đã có vị trí của bạn."
    /** The web says "trong trình duyệt" (in the browser); on Android the permission lives in the app settings. */
    const val LOCATION_DENIED = "Chưa được phép lấy vị trí. Hãy cho phép vị trí trong cài đặt để gửi tín hiệu."
    const val PHONE = "Số điện thoại để người hỗ trợ gọi lại"
    const val PHONE_HINT = "Chỉ người nhận trợ giúp mới thấy số này."
    const val PHOTOS = "Ảnh hiện trường (không bắt buộc)"
    const val PHOTO = "Ảnh"
    const val ADD_PHOTO = "Thêm ảnh"
    const val REMOVE_PHOTO = "Xoá ảnh"
    const val CONSENT = "Tôi đồng ý chia sẻ vị trí và số điện thoại với người nhận trợ giúp, và ảnh, video với những người hỗ trợ được báo. Thông tin sẽ được xoá khi yêu cầu kết thúc."
    const val DEMO_START = "Bắt đầu demo SOS"
    const val DEMO_DONE = "Kết thúc demo"
    const val NEED_DESCRIPTION = "Hãy nhập mô tả tình huống (ghi âm sẽ tự điền vào ô mô tả)."
    const val SEND = "Gửi tín hiệu tìm người hỗ trợ"
    const val NEED_LOCATION = "Chưa có vị trí của bạn. Hãy cho phép vị trí rồi thử lại."
    const val BAD_PHONE = "Số điện thoại chưa đúng."
    const val NEED_CONSENT = "Hãy đồng ý chia sẻ thông tin để gửi tín hiệu."
    const val BAD_INPUT = "Thông tin chưa hợp lệ, hãy kiểm tra lại."
    const val NETWORK = "Chưa gửi được tín hiệu. Hãy thử lại hoặc gọi 115."
    const val SENDING_SIGNAL = "Đang gửi tín hiệu…"
    const val SEARCHING = "Đang tìm người hỗ trợ…"
    const val POLLING = "Kết nối dự phòng (cập nhật mỗi 3 giây)"
    const val NO_ONE_YET = "Chưa có ai nhận sau 2 phút. Hãy gọi 115 hoặc tới cơ sở y tế gần nhất, yêu cầu của bạn vẫn đang được giữ."
    const val FACILITIES = "Cơ sở y tế gần nhất"
    const val CANCEL = "Huỷ yêu cầu"
    const val ACCEPTED = "Đã có người nhận trợ giúp"
    const val ON_THE_WAY = "Đang trên đường tới chỗ bạn"
    const val CALL_RESPONDER = "Gọi"
    const val ENDED_COMPLETED = "Người hỗ trợ đã đánh dấu hoàn thành. Chúc bạn và người bị nạn bình an."
    const val ENDED_CANCELLED = "Đã huỷ yêu cầu."
    const val ENDED_EXPIRED = "Yêu cầu đã hết hạn."
    const val AGAIN = "Gửi yêu cầu mới"
    const val NONE = "Hiện chưa có người hỗ trợ nào đang sẵn sàng"
    const val NONE_HINT = "Hãy gọi 115 hoặc tới cơ sở y tế gần nhất. Bạn có thể thử gửi lại sau ít phút."
    const val RETRY = "Thử lại"
    const val HELPER_PROMPT = "Bạn biết sơ cứu và muốn giúp người khác?"
    const val HELPER_LINK = "Bật \"Sẵn sàng hỗ trợ\""
    // incident-report-fields.tsx
    const val DESCRIPTION_LEGEND = "Mô tả tình huống"
    const val DESCRIPTION_REQUIRED = "Bắt buộc."
    const val DESCRIPTION_PLACEHOLDER = "Ví dụ: Người lớn tuổi ngã, không trả lời, đang thở yếu…"

    fun invited(count: Int) = if (count > 0) "Đã báo cho $count người hỗ trợ đang sẵn sàng" else "Đang chờ người hỗ trợ"
    fun mediaFailed(n: Int) = "Chưa gửi được $n tệp ảnh/video. Yêu cầu vẫn được gửi; hãy mô tả bằng chữ hoặc gọi 115 nếu khẩn cấp."
    fun distance(d: String) = "Cách bạn $d"
    /** The web hint is "Tối đa 3 ảnh và 1 video (25 MB)."; the app sends photos only. */
    fun photoLimit(max: Int) = "Tối đa $max ảnh."
}

/** Pure rules of the "find a supporter" flow, ported from the web (requester-screen.tsx, lib/support, lib/auth/phone.ts). */
object SupportLogic {
    const val MAX_PHOTOS = 3
    /** Sent as `area`: the backend then invites every ready supporter (lib/support/protocol.ts CITY_AREA). */
    const val CITY_AREA = "TP. Hồ Chí Minh"
    const val NO_ONE_HINT_MS = 120_000L
    const val POLL_MS = 3_000L
    const val CONNECT_DELAY_MS = 3_000L
    /** A position older than this is not sent (same limit as the alert flow of the app). */
    const val MAX_LOCATION_AGE_MS = 120_000L
    const val DEMO_RESPONDER_COUNT = 20

    private val phoneSeparators = Regex("[\\s.-]")
    private val contactPhone = Regex("^\\+?[0-9]{8,15}$")

    /** The typed number without spaces, dots and dashes (what the backend stores). */
    fun cleanPhone(raw: String): String = raw.replace(phoneSeparators, "")

    /** Same check as the web form and the backend (`\+?[0-9]{8,15}` once separators are removed). */
    fun validContactPhone(raw: String): Boolean = contactPhone.matches(cleanPhone(raw))

    /** First validation error of the requester form in the web order, or null when it can be sent. */
    fun validate(hasLocation: Boolean, phone: String, description: String, consent: Boolean): String? = when {
        !hasLocation -> RequesterCopy.NEED_LOCATION
        !validContactPhone(phone) -> RequesterCopy.BAD_PHONE
        description.isBlank() -> RequesterCopy.NEED_DESCRIPTION
        !consent -> RequesterCopy.NEED_CONSENT
        else -> null
    }

    /** POST /api/support-requests body (CreateSupportRequest, camelCase), as the web sends it. */
    fun createRequestBody(latitude: Double, longitude: Double, phone: String, description: String): String {
        val fields = mutableListOf(
            "\"latitude\":${jsonNumber(latitude)}",
            "\"longitude\":${jsonNumber(longitude)}",
            "\"contactPhone\":${jsonString(cleanPhone(phone))}",
            "\"area\":${jsonString(CITY_AREA)}",
        )
        val text = description.trim()
        if (text.isNotEmpty()) fields += "\"description\":${jsonString(text.take(500))}"
        fields += "\"shareLocationWithAcceptedResponder\":true"
        return fields.joinToString(",", "{", "}")
    }

    fun jsonNumber(value: Double): String {
        require(value.isFinite()) { "Not a JSON number" }
        return value.toString()
    }

    fun jsonString(value: String): String = buildString {
        append('"')
        value.forEach { c ->
            when (c) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (c < ' ') append("\\u" + c.code.toString(16).padStart(4, '0')) else append(c)
            }
        }
        append('"')
    }

    /** `{base}{path}` without a doubled slash. */
    fun endpointUrl(base: String, path: String): String = base.trim().trimEnd('/') + path

    /** lib/auth/phone.ts normalizePhone: a Vietnamese mobile number to E.164 (+84912345678), or null. */
    fun normalizeVnPhone(value: String): String? {
        var digits = value.replace(Regex("[\\s.()-]"), "")
        if (digits.startsWith("+84")) digits = digits.substring(3)
        else if (digits.startsWith("84") && digits.length > 10) digits = digits.substring(2)
        if (digits.startsWith("0")) digits = digits.substring(1)
        return if (Regex("^[35789]\\d{8}$").matches(digits)) "+84$digits" else null
    }

    /** content/facilities.ts formatPhone: 0903 023 194, 028 3841 2692. */
    fun formatPhone(raw: String): String {
        var number = raw
        if (Regex("^\\+84\\d{9,10}$").matches(number)) number = "0" + number.substring(3)
        if (Regex("^028\\d{8}$").matches(number)) return "${number.substring(0, 3)} ${number.substring(3, 7)} ${number.substring(7)}"
        if (Regex("^0\\d{9}$").matches(number)) return "${number.substring(0, 4)} ${number.substring(4, 7)} ${number.substring(7)}"
        return number
    }

    /** content/facilities.ts formatDistance: "850 m", "1.2 km". */
    fun formatDistance(meters: Double?): String {
        if (meters == null || !meters.isFinite() || meters < 0) return ""
        return if (meters < 1000) "${meters.roundToLong()} m" else formatDecimal(meters / 1000, 1) + " km"
    }

    class DemoResponder(val id: Int, val latitude: Double, val longitude: Double, val distanceMeters: Double) {
        val name get() = "Người hỗ trợ $id"
    }

    private const val EARTH_RADIUS_METERS = 6_371_000.0

    fun distanceBetween(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val toRadians = { degrees: Double -> degrees * PI / 180 }
        val dLat = toRadians(lat2 - lat1)
        val dLng = toRadians(lng2 - lng1)
        val a = sin(dLat / 2).let { it * it } + cos(toRadians(lat1)) * cos(toRadians(lat2)) * sin(dLng / 2).let { it * it }
        return 2 * EARTH_RADIUS_METERS * asin(sqrt(min(1.0, a)))
    }

    /** lib/support/demo-responders.ts: made-up supporters on a golden-angle spiral around the user. */
    fun demoResponders(latitude: Double, longitude: Double): List<DemoResponder> {
        val latitudeScale = 1 / 111_320.0
        val longitudeScale = 1 / (111_320.0 * max(cos(latitude * PI / 180), 0.1))
        return (0 until DEMO_RESPONDER_COUNT).map { index ->
            val angle = index * 137.5 * PI / 180
            val radius = 180.0 + ((index * 7) % DEMO_RESPONDER_COUNT) * 85
            val lat = latitude + cos(angle) * radius * latitudeScale
            val lng = longitude + sin(angle) * radius * longitudeScale
            DemoResponder(index + 1, lat, lng, distanceBetween(latitude, longitude, lat, lng))
        }
    }

    fun nearestDemoResponders(latitude: Double, longitude: Double, limit: Int = 3): List<DemoResponder> =
        demoResponders(latitude, longitude).sortedBy { it.distanceMeters }.take(limit)
}
