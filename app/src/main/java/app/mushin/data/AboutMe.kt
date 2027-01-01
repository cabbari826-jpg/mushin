package app.mushin.data

import java.time.LocalDate
import java.time.Period
import kotlin.math.roundToInt

/** The user's own numbers for «Обо мне»: what they marked themselves, not guessed. */
object AboutMe {
    fun age(birth: String, today: LocalDate = LocalDate.now()): Int? = runCatching { Period.between(LocalDate.parse(birth), today).years }.getOrNull()?.takeIf { it in 1..120 }

    /** Label to value: most frequent feelings and average sleep over three months. */
    fun marks(entries: List<Entry>, sleep: List<Sleep>, since: LocalDate = LocalDate.now().minusDays(92)): List<Pair<String, String>> = buildList {
        val es = entries.filter { Insights.day(it).isAfter(since) }
        val top = es.flatMap { it.felt.map { f -> f.name } }.groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.take(3)
        if (es.size >= 3 && top.isNotEmpty()) add("Чаще всего чувствуешь" to top.joinToString(", ") { I18n.tr(it.key) + " (" + it.value + ")" })
        val hours = sleep.filter { it.hours > 0 && LocalDate.parse(it.day).isAfter(since) }.map { it.hours }
        if (hours.size >= 3) add("Сон в среднем" to (hours.average() * 2).roundToInt().let { h -> (if (h % 2 == 0) "${h / 2}" else "${h / 2},5") + " " + I18n.tr("ч") })
    }
}
