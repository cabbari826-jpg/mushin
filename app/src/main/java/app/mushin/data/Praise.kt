package app.mushin.data

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Praise for keeping the diary. Counts days with entries in total, never streaks:
 * a gap is never mentioned and nothing "burns out".
 */
object Praise {
    fun days(entries: List<Entry>, zone: ZoneId = ZoneId.systemDefault()): Set<LocalDate> =
        entries.map { Instant.ofEpochMilli(it.at).atZone(zone).toLocalDate() }.toSet()

    fun total(entries: List<Entry>, zone: ZoneId = ZoneId.systemDefault()) = days(entries, zone).size

    fun thisMonth(entries: List<Entry>, day: LocalDate = LocalDate.now(), zone: ZoneId = ZoneId.systemDefault()) =
        days(entries, zone).count { it.year == day.year && it.month == day.month }

    private val fixed = mapOf(
        1 to "Первая запись. Начало положено.",
        3 to "Третий день с дневником. Привычка начинает складываться.",
        7 to "Неделя с дневником. Это уже забота о себе.",
        14 to "Две недели записей. Теперь приложение понимает тебя лучше.",
        21 to "Три недели с дневником. Ты правда держишься.",
        30 to "30 дней с дневником. Целый месяц наблюдений за собой, это много.",
        100 to "100 дней с дневником. Это большая работа над собой.",
        365 to "365 дней с дневником. Целый год заботы о себе.",
    )
    private val round = setOf(50, 75, 150, 200, 250, 300) + (4..50).map { it * 100 }

    /** A line for today when today's entry reached a milestone (1, 3, 7, 14, 21, 30, 50, 75, 100…), else null. */
    fun milestone(entries: List<Entry>, day: LocalDate = LocalDate.now(), zone: ZoneId = ZoneId.systemDefault()): String? {
        val d = days(entries, zone)
        if (day !in d) return null
        val n = d.count { !it.isAfter(day) }
        return fixed[n] ?: if (n in round) "$n ${Wrapped.dayWord(n)} с дневником. Спасибо, что продолжаешь." else null
    }
}
