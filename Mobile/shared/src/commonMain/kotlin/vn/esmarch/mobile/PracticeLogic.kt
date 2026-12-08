package vn.esmarch.mobile

import vn.esmarch.core.QuizQuestion
import vn.esmarch.shared.CalendarDate

/** One day of the 7-day strip (day-log.ts recentDays). */
data class PracticeDay(val key: String, val label: String, val number: Int)

/**
 * The daily stroke-practice log of the web (stroke-practice/day-log.ts): the movements ticked on each day, keyed by
 * yyyy-MM-dd. The camera drill result of the web is not kept, the phone has no camera drill. Stored as
 * "2026-12-07=fists,neck;2026-12-06=side".
 */
object PracticeDayLog {
    /** strokePractice.daily.moves ids, in order. */
    val MOVE_IDS = listOf("fists", "shoulders", "neck", "side", "fengchi")
    private val WEEKDAYS = listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN") // DayOfWeek.MONDAY..SUNDAY
    private val KEY = Regex("^\\d{4}-\\d{2}-\\d{2}$")

    fun dateKey(date: CalendarDate): String = date.toString()

    /** Reads a stored log, dropping malformed days, unknown movements and empty days (parseDayLog + knownMoves). */
    fun parse(raw: String?): Map<String, List<String>> {
        if (raw.isNullOrBlank()) return emptyMap()
        val log = linkedMapOf<String, List<String>>()
        raw.split(';').forEach { entry ->
            val parts = entry.split('=', limit = 2)
            if (parts.size != 2 || !KEY.matches(parts[0])) return@forEach
            val moves = parts[1].split(',').filter { it in MOVE_IDS }.distinct()
            if (moves.isNotEmpty()) log[parts[0]] = moves
        }
        return log
    }

    fun encode(log: Map<String, List<String>>): String =
        log.filterValues { it.isNotEmpty() }.entries.sortedBy { it.key }.joinToString(";") { "${it.key}=${it.value.joinToString(",")}" }

    /** Ticks or unticks [id] on [day]; a day without movements is removed. */
    fun toggle(log: Map<String, List<String>>, day: String, id: String): Map<String, List<String>> {
        val moves = log[day].orEmpty()
        val next = if (id in moves) moves - id else moves + id
        return if (next.isEmpty()) log - day else log + (day to next)
    }

    fun recentDays(today: CalendarDate, count: Int = 7): List<PracticeDay> = (count - 1 downTo 0).map { back ->
        val date = today.minusDays(back.toLong())
        PracticeDay(dateKey(date), WEEKDAYS[date.dayOfWeek - 1], date.day)
    }

    /** Days in a row with practice, ending today, or yesterday when today has nothing yet (streakEnding). */
    fun streakEnding(log: Map<String, List<String>>, today: CalendarDate): Int {
        var cursor = if (log.containsKey(dateKey(today))) today else today.minusDays(1)
        var days = 0
        while (log.containsKey(dateKey(cursor))) { days++; cursor = cursor.minusDays(1) }
        return days
    }

    /** strokePractice.daily.streak */
    fun streakLabel(days: Int) = if (days > 0) "$days ngày liên tiếp" else "Chưa có chuỗi ngày"
}

/** Grade of a submitted quiz (course-learning.tsx QuizResult): passed only with every answer right. */
data class QuizGrade(val correct: List<Boolean>, val correctCount: Int, val total: Int) {
    val passed get() = correctCount == total
}

fun gradeQuiz(questions: List<QuizQuestion>, answers: List<Int?>): QuizGrade {
    val correct = questions.mapIndexed { index, question -> answers.getOrNull(index) == question.correct }
    return QuizGrade(correct, correct.count { it }, questions.size)
}
