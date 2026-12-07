package vn.esmarch.mobile

import vn.esmarch.core.FirstAid
import vn.esmarch.core.Scenario
import java.text.Normalizer
import java.util.Locale

/** What the on-device assistant answers to one thing the user said or typed. */
data class AssistantReply(val kind: Kind, val text: String, val scenarios: List<Scenario>) {
    enum class Kind { MATCH, URGENT, NOT_FOUND }
}

/**
 * The assistant conversation run on the phone, without any AI backend: keyword matching over [FirstAid] scenarios,
 * with the urgent and not-found answers of the web situation screen (content/app.ts situationScreen).
 */
object LocalAssistant {
    const val GREETING = "Mình đang nghe. Hãy kể chuyện gì đang xảy ra."

    /** situationScreen.urgent */
    const val URGENT = "Người bất tỉnh hoặc ngừng thở: gọi 115 ngay, nhân viên 115 sẽ hướng dẫn bạn qua điện thoại."
    const val NOT_FOUND = "Mình chưa nhận ra tình huống. Hãy nói rõ hơn điều bạn thấy (ví dụ: bất tỉnh, hóc nghẹn, " +
        "méo miệng, chảy máu), mở danh sách hướng dẫn, hoặc gọi 115."

    /** URGENT_WORDS of situation-screen.tsx (the unaccented forms are covered by the diacritic-free fallback). */
    private val urgentWords = listOf("bất tỉnh", "ngất", "ngừng thở", "không thở")

    private fun lower(text: String) = Normalizer.normalize(text.lowercase(Locale.ROOT), Normalizer.Form.NFC)

    /** True when [word] occurs in [text] as whole words; accented text is compared with its accents so "học" is not "hóc". */
    internal fun contains(text: String, word: String): Boolean {
        val raw = lower(text)
        val plain = FirstAid.normalize(text)
        val haystack = if (raw == plain) plain else raw
        val needle = if (raw == plain) FirstAid.normalize(word) else lower(word)
        return Regex("(?<![\\p{L}\\p{N}])" + Regex.escape(needle) + "(?![\\p{L}\\p{N}])").containsMatchIn(haystack)
    }

    fun isUrgent(text: String): Boolean = urgentWords.any { contains(text, it) }

    /** Scenarios with the most keyword hits; empty when nothing matches (never a default guess). */
    fun match(text: String): List<Scenario> {
        if (text.isBlank()) return emptyList()
        val scores = FirstAid.scenarios.map { scenario -> scenario to scenario.keywords.count { contains(text, it) } }
        val best = scores.maxOf { it.second }
        return if (best == 0) emptyList() else scores.filter { it.second == best }.map { it.first }
    }

    fun reply(text: String): AssistantReply {
        val found = match(text)
        return when {
            isUrgent(text) -> AssistantReply(AssistantReply.Kind.URGENT, URGENT, found)
            found.size == 1 -> AssistantReply(AssistantReply.Kind.MATCH,
                "Có thể đây là tình huống: ${found[0].title}. ${found[0].warning}", found)
            found.isNotEmpty() -> AssistantReply(AssistantReply.Kind.MATCH,
                "Mình thấy vài tình huống có thể khớp: ${found.joinToString(", ") { it.title }}. " +
                    "Hãy chọn hướng dẫn phù hợp bên dưới, hoặc gọi 115.", found)
            else -> AssistantReply(AssistantReply.Kind.NOT_FOUND, NOT_FOUND, emptyList())
        }
    }

    /** Rough time the TTS engine needs for [text], used only to animate the orb while it talks. */
    fun speakingMillis(text: String): Long = (text.length * 65L).coerceIn(1_500L, 15_000L)
}
