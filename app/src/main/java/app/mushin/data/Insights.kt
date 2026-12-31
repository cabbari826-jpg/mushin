package app.mushin.data

import androidx.compose.ui.graphics.Color
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

/** Small summaries the diary shows, computed from the entries on the phone. */
object Insights {
    private val ru = Locale.forLanguageTag("ru")
    private val bright = setOf("Радость", "Энергия", "Спокойствие")

    fun day(e: Entry): LocalDate = Instant.ofEpochMilli(e.at).atZone(ZoneId.systemDefault()).toLocalDate()

    /** Feelings from the entries made earlier on the day of [latest] that [latest] itself doesn't name, strongest first. */
    fun earlierToday(entries: List<Entry>, latest: Entry, max: Int = 4): List<Felt> {
        val now = latest.felt.map { it.name }.toSet()
        return entries.filter { it.id != latest.id && it.at <= latest.at && day(it) == day(latest) }.flatMap { it.felt }.filter { it.name !in now }
            .groupBy { it.name }.map { (n, v) -> Felt(n, v.maxOf { it.intensity }) }.sortedByDescending { it.intensity }.take(max)
    }

    /** Colours for one day: the strongest feelings of that day's entries, up to [max]. */
    fun dayColors(entries: List<Entry>, max: Int = 3): List<Color> =
        entries.flatMap { it.felt }.groupBy { it.name }.mapValues { (_, v) -> v.maxOf { it.intensity } }
            .entries.sortedByDescending { it.value }.take(max).map { Emotions.color(it.key) }

    fun summary(entries: List<Entry>, month: Boolean, sleep: List<Sleep>): String {
        if (entries.isEmpty()) return if (month) "За этот месяц записей пока нет." else "На этой неделе записей пока нет. Отметь, как ты, и здесь появятся цвета."
        val counts = entries.flatMap { it.felt }.groupingBy { it.name }.eachCount().entries.sortedByDescending { it.value }
        val top = counts.take(2).map { it.key.lowercase(ru) }
        val head = (if (month) "За месяц больше всего: " else "Чаще всего на этой неделе: ") + top.joinToString(" и ") + "."
        if (month) {
            val good = sleep.filter { it.hours >= 7 }.map { it.day }.toSet()
            val calmOnGood = entries.filter { day(it).toString() in good }.flatMap { it.felt }.count { Emotions.family(it.name)?.name in bright }
            return if (good.isNotEmpty() && calmOnGood > 0) "$head Дни, когда ты спал 7+ часов, чаще отмечены спокойными цветами." else head
        }
        val byDay = entries.groupBy(::day).mapValues { (_, es) ->
            val f = es.flatMap { it.felt }; if (f.isEmpty()) 0f else f.count { Emotions.family(it.name)?.name in bright }.toFloat() / f.size
        }
        val best = byDay.maxByOrNull { it.value }?.takeIf { it.value > 0f }?.key
        return if (best == null) head else "$head Самый светлый день: ${best.dayOfWeek.getDisplayName(TextStyle.FULL, ru)}."
    }

    fun title(e: Entry): String =
        e.felt.sortedByDescending { it.intensity }.joinToString(", ") { it.name.lowercase(ru) }.replaceFirstChar { it.titlecase(ru) }.ifEmpty { "Запись" }

    /** «18 дек» */
    fun shortDay(e: Entry): String = day(e).let { I18n.tr("${it.dayOfMonth} ${monthGen(it.monthValue).take(3)}") }
    fun whenLabel(e: Entry, withTime: Boolean = true): String {
        val z = Instant.ofEpochMilli(e.at).atZone(ZoneId.systemDefault())
        val d = z.toLocalDate(); val today = LocalDate.now()
        val time = "%02d:%02d".format(z.hour, z.minute)
        val dayLabel = when {
            d == today -> "Сегодня"
            d == today.minusDays(1) -> "Вчера"
            d.isAfter(today.minusDays(7)) -> d.dayOfWeek.getDisplayName(TextStyle.FULL, ru).replaceFirstChar { it.titlecase(ru) }
            else -> "${d.dayOfMonth} ${d.month.getDisplayName(TextStyle.FULL, ru).let { monthGen(d.monthValue) }}"
        }
        return if (withTime && d.isAfter(today.minusDays(7))) "$dayLabel, $time" else dayLabel
    }

    fun monthGen(m: Int) = listOf("января", "февраля", "марта", "апреля", "мая", "июня", "июля", "августа", "сентября", "октября", "ноября", "декабря")[m - 1]
    fun monthName(m: Int) = listOf("Январь", "Февраль", "Март", "Апрель", "Май", "Июнь", "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь")[m - 1]
}
