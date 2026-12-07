package vn.esmarch.core

import java.text.Normalizer
import java.util.Locale

data class AidStep(val title: String, val instruction: String)
data class Scenario(
    val id: String, val title: String, val subtitle: String, val symbol: String,
    val warning: String, val steps: List<AidStep>, val keywords: List<String>, val source: String
)

/** Adult first aid reference content. Clinical/local protocol review is required before release. */
object FirstAid {
    val scenarios = listOf(
        Scenario("cardiac", "Bất tỉnh / Ngừng thở", "Hồi sức tim phổi · CPR", "♡",
            "Không phản ứng và không thở bình thường: gọi 115, bật loa ngoài và làm theo tổng đài. Thở ngáp cũng là thở bất thường.",
            listOf(
                AidStep("Kiểm tra phản ứng", "Đảm bảo hiện trường an toàn. Gọi lớn và vỗ nhẹ vai. Nếu không phản ứng, gọi người giúp và đánh giá nhịp thở trong tối đa 10 giây."),
                AidStep("Gọi 115, tìm AED", "Nếu không thở bình thường, gọi 115 ngay và bật loa ngoài. Nhờ người khác tìm máy khử rung tự động AED; làm theo hướng dẫn của máy khi có."),
                AidStep("Ép ngực mạnh và nhanh", "Đặt người lớn nằm ngửa trên nền cứng. Đặt gót bàn tay giữa ngực, tay còn lại lên trên. Ép sâu 5–6 cm, 100–120 lần/phút; để ngực nở lại sau mỗi lần ép."),
                AidStep("Tiếp tục hồi sức", "Nếu đã được huấn luyện và có thể thổi ngạt, thực hiện 30 lần ép và 2 lần thổi. Nếu không, tiếp tục ép ngực liên tục. Giảm tối đa thời gian ngừng ép."),
                AidStep("Theo hướng dẫn cấp cứu", "Tiếp tục cho đến khi nhân viên y tế tiếp nhận, người đó có dấu hiệu sống và thở bình thường, bạn kiệt sức hoặc hiện trường mất an toàn. Làm theo AED và tổng đài 115.")
            ), listOf("bất tỉnh", "không thở", "ngừng tim", "ngừng thở", "ngã quỵ"),
            "https://www.sja.org.uk/first-aid-advice/cpr/"),
        Scenario("choking", "Hóc / Nghẹn", "Nhận biết tắc đường thở", "≋",
            "Chỉ áp dụng cho người lớn. Không ép bụng khi mang thai hoặc không ôm vòng bụng được; gọi 115 để được hướng dẫn phù hợp.",
            listOf(
                AidStep("Khuyến khích ho", "Hỏi xem họ có bị nghẹn không. Nếu vẫn ho hiệu quả, khuyến khích tiếp tục ho và theo dõi. Không móc họng khi không nhìn thấy dị vật."),
                AidStep("Vỗ lưng tối đa 5 lần", "Nếu không thể nói, ho hoặc thở, nhờ gọi 115. Đỡ ngực, cho họ cúi về trước và vỗ mạnh giữa hai bả vai bằng gót bàn tay. Kiểm tra sau mỗi lần; dừng nếu dị vật ra."),
                AidStep("Ép bụng tối đa 5 lần", "Với người lớn không mang thai: đứng phía sau, nắm tay giữa rốn và đáy xương ức. Tay kia ôm nắm tay, kéo mạnh vào trong và lên trên. Kiểm tra sau mỗi lần."),
                AidStep("Luân phiên và theo dõi", "Luân phiên tối đa 5 vỗ lưng và 5 ép bụng nếu chưa thông. Nếu bất tỉnh, đỡ xuống nền và bắt đầu CPR theo hướng dẫn 115. Sau ép bụng cần được nhân viên y tế kiểm tra.")
            ), listOf("hóc", "nghẹn", "dị vật", "không nói được", "không ho được"),
            "https://www.sja.org.uk/first-aid-advice/choking/"),
        Scenario("stroke", "Dấu hiệu đột quỵ", "Nhận biết nhanh · FAST", "✧",
            "Chỉ một dấu hiệu FAST cũng cần gọi 115 ngay, kể cả khi triệu chứng tự hết. Không đợi kiểm tra đủ các bước.",
            listOf(
                AidStep("F · Quan sát khuôn mặt", "Yêu cầu người đó cười. Quan sát một bên mặt hoặc miệng có xệ xuống, nụ cười có lệch không."),
                AidStep("A · Kiểm tra hai tay", "Yêu cầu giơ cả hai tay. Quan sát một tay có yếu, không nâng lên được hoặc rơi xuống không."),
                AidStep("S · Lắng nghe lời nói", "Yêu cầu nhắc một câu đơn giản. Lắng nghe nói ngọng, nói khó hoặc không hiểu lời nói."),
                AidStep("T · Gọi 115 ngay", "Ghi thời điểm bắt đầu triệu chứng hoặc lần cuối còn bình thường. Gọi 115 và báo nghi đột quỵ. Giữ thoải mái, theo dõi phản ứng; không cho ăn uống khi chờ trợ giúp.")
            ), listOf("méo miệng", "yếu tay", "nói khó", "đột quỵ", "tai biến", "nói ngọng"),
            "https://www.sja.org.uk/first-aid-advice/stroke/"),
        Scenario("bleeding", "Chảy máu nhiều", "Ấn trực tiếp · Gọi trợ giúp", "+",
            "Chảy máu nhiều cần gọi 115 ngay. Không rút vật đang cắm trong vết thương; ép hai bên vật đó.",
            listOf(
                AidStep("Đảm bảo an toàn", "Đeo găng nếu có. Nhờ người gọi 115, hoặc bật loa ngoài để vừa làm theo tổng đài vừa giúp nạn nhân."),
                AidStep("Ấn trực tiếp, liên tục", "Dùng gạc hoặc vải sạch ấn chắc trực tiếp lên vùng chảy máu. Nếu có dị vật cắm trong vết thương, không rút ra; ép hai bên dị vật."),
                AidStep("Duy trì sức ép", "Tiếp tục ấn để kiểm soát chảy máu, làm theo hướng dẫn của tổng đài 115. Khi đã kiểm soát được, cố định băng để duy trì áp lực mà không cản trở tuần hoàn."),
                AidStep("Theo dõi và giữ ấm", "Giúp nạn nhân nằm yên và giữ ấm. Theo dõi phản ứng, nhịp thở cho đến khi nhân viên y tế đến. Nếu không phản ứng và không thở bình thường, làm theo hướng dẫn CPR của 115.")
            ), listOf("chảy máu", "mất máu", "đứt tay", "vết thương", "máu nhiều"),
            "https://www.sja.org.uk/first-aid-advice/severe-bleeding/")
    )
    fun find(id: String?): Scenario? = scenarios.find { it.id == id }
    fun normalize(text: String): String = Normalizer.normalize(text.lowercase(Locale.ROOT), Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "").replace('đ', 'd')

    /** No confidence percentages or default diagnosis on unknown/ambiguous speech. */
    fun classify(text: String): List<Scenario> {
        val input = words(text)
        if (input.isEmpty()) return emptyList()
        val scores = scenarios.map { scenario -> scenario to scenario.keywords.count { containsPhrase(input, words(it)) } }
        val best = scores.maxOf { it.second }
        return if (best == 0) emptyList() else scores.filter { it.second == best }.map { it.first }
    }

    /** Lowercase NFC words, split on anything that is not a letter or digit. */
    private fun words(text: String): List<String> =
        Normalizer.normalize(text.lowercase(Locale.ROOT), Normalizer.Form.NFC).split(Regex("[^\\p{L}\\p{N}]+")).filter { it.isNotEmpty() }

    /**
     * Whole-word phrase match. An accented input word must match the keyword exactly ("học" is not "hóc",
     * "khóc" is not "hóc"); a word typed without accents matches the keyword with its accents removed.
     */
    private fun containsPhrase(input: List<String>, phrase: List<String>): Boolean {
        if (phrase.isEmpty() || phrase.size > input.size) return false
        return (0..input.size - phrase.size).any { start ->
            phrase.indices.all { i ->
                val word = input[start + i]
                word == phrase[i] || (normalize(word) == word && word == normalize(phrase[i]))
            }
        }
    }
}

data class Session(val scenarioId: String, val step: Int, val updatedAt: Long, val active: Boolean = true) {
    fun isValid(now: Long): Boolean {
        val scenario = FirstAid.find(scenarioId) ?: return false
        return step in scenario.steps.indices && updatedAt > now - 7_200_000 && updatedAt <= now + 60_000
    }
}

object CprTiming {
    const val BPM = 110
    const val INTERVAL_MS = 60_000L / BPM
    fun beatAt(elapsedMillis: Long): Long = elapsedMillis.coerceAtLeast(0) / INTERVAL_MS
}

data class QuizQuestion(val question: String, val options: List<String>, val correct: Int, val explanation: String)
val quizQuestions = listOf(
    QuizQuestion("Người lớn không phản ứng và không thở bình thường. Bạn làm gì?", listOf("Cho uống nước", "Gọi 115 và bắt đầu CPR", "Chờ họ tỉnh lại"), 1, "Gọi 115, bật loa ngoài và làm theo hướng dẫn hồi sức."),
    QuizQuestion("Tốc độ ép ngực ở người lớn là bao nhiêu?", listOf("40–60 lần/phút", "70–80 lần/phút", "100–120 lần/phút"), 2, "Ép 100–120 lần/phút, sâu 5–6 cm, để ngực nở lại."),
    QuizQuestion("Chữ T trong FAST nhắc bạn điều gì?", listOf("Ghi thời điểm và gọi cấp cứu ngay", "Đo thân nhiệt", "Cho ăn uống"), 0, "Thời gian rất quan trọng. Gọi 115 ngay khi nghi đột quỵ.")
)
