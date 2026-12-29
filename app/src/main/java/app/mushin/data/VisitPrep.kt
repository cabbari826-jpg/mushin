package app.mushin.data

import java.time.LocalDate
import java.util.Locale
import kotlin.math.roundToInt

/** Prototype screen 14: a cheat sheet for the doctor's visit, built from the diary on the phone. */
object VisitPrep {
    data class Block(val title: String, val color: androidx.compose.ui.graphics.Color, val items: List<String>)
    data class Sheet(val start: String, val blocks: List<Block>, val sinceLabel: String)

    private val ru = Locale.forLanguageTag("ru")
    private val sideFx = listOf(
        "сухость во рту" to listOf("сухость", "сухо во рту"), "дрожь в руках" to listOf("дрож", "тремор", "трясут"),
        "тошнота" to listOf("тошн", "мутит"), "головная боль" to listOf("голова болит", "болит голова", "головн"),
        "потливость" to listOf("потею", "потлив", "пот "), "сонливость днём" to listOf("сонлив", "клонит в сон"),
        "бессонница" to listOf("не могу заснуть", "не мог заснуть", "не спится", "бессонниц"),
        "головокружение" to listOf("кружится", "головокруж"), "нет аппетита" to listOf("аппетит"),
    )
    private val dark = setOf("Тревога", "Страх", "Напряжение", "Грусть", "Пустота", "Одиночество", "Усталость", "Апатия", "Раздражение", "Злость", "Обида", "Сонливость")

    fun weeksLabel(days: Long): String = when {
        days <= 14 -> "2 недели"; days <= 31 -> "месяц"; else -> "3 месяца"
    }

    fun build(entries: List<Entry>, sleep: List<Sleep>, meds: List<Med>, taken: List<Taken>, days: Long, today: LocalDate = LocalDate.now()): Sheet {
        val since = today.minusDays(days)
        val es = entries.filter { Insights.day(it).isAfter(since) }
        val before = entries.filter { Insights.day(it).isAfter(since.minusDays(days)) && !Insights.day(it).isAfter(since) }
        val sl = sleep.filter { LocalDate.parse(it.day).isAfter(since) && it.hours > 0 }
        val slBefore = sleep.filter { LocalDate.parse(it.day).let { d -> d.isAfter(since.minusDays(days)) && !d.isAfter(since) } && it.hours > 0 }

        fun share(list: List<Entry>, emo: String) = if (list.isEmpty()) 0f else list.count { e -> e.felt.any { it.name == emo } }.toFloat() / list.size
        val counts = es.flatMap { it.felt.map { f -> f.name } }.groupingBy { it }.eachCount().entries.sortedByDescending { it.value }

        // what changed
        val changed = mutableListOf<String>()
        val rising = counts.map { it.key }.filter { share(es, it) - share(before, it) >= .15f && before.size >= 3 }.take(2)
        rising.forEach { e -> changed += "${e} чаще, чем раньше" + eveningNote(es, e) }
        counts.take(2).filter { it.key !in rising }.forEach { (n, c) -> changed += "$n в $c ${recordsWord(c)} из ${es.size}" }
        val bestDay = es.groupBy(Insights::day).maxByOrNull { (_, l) -> l.flatMap { it.felt }.count { it.name !in dark } - l.flatMap { it.felt }.count { it.name in dark } }
        if (bestDay != null && bestDay.value.flatMap { it.felt }.any { it.name !in dark }) changed += "Лучше всего было ${bestDay.key.dayOfMonth} ${Insights.monthGen(bestDay.key.monthValue)}"
        if (es.isEmpty()) changed += "За этот период записей нет"

        // sleep
        val sleepItems = mutableListOf<String>()
        val avg = sl.map { it.hours }.average().takeIf { sl.isNotEmpty() }
        val avgBefore = slBefore.map { it.hours }.average().takeIf { slBefore.size >= 3 }
        if (avg != null) sleepItems += "В среднем ${fmt(avg)} ч" + (avgBefore?.let { if (kotlin.math.abs(it - avg) >= .5) ", раньше было около ${fmt(it)}" else "" } ?: "")
        if (sl.isNotEmpty()) sleepItems += "Меньше 6 часов: ${sl.count { it.hours < 6 }} ${nightsWord(sl.count { it.hours < 6 })} из ${sl.size}"
        if (sleepItems.isEmpty()) sleepItems += "Сон не отмечен"

        // meds and side effects
        val medItems = mutableListOf<String>()
        if (meds.isNotEmpty()) {
            val first = taken.map { it.day }.filter { LocalDate.parse(it).isAfter(since) }.minOrNull()
            if (first != null) {
                val ds = generateSequence(LocalDate.parse(first)) { it.plusDays(1) }.takeWhile { it.isBefore(today) }.map { it.toString() }.toList()
                val missed = meds.sumOf { m -> ds.count { d -> taken.none { it.day == d && it.med == m.id } } }
                medItems += if (missed == 0) "Без пропусков" else "Не отмечено приёмов: $missed"
            } else medItems += "Принимаю: " + meds.joinToString { it.name }
        }
        val fx = sideFx.mapNotNull { (name, keys) ->
            val n = es.count { e -> val t = (e.text + " " + e.notes.joinToString(" ") { it.text }).lowercase(ru); keys.any { it in t } }
            if (n > 0) name to n else null
        }.sortedByDescending { it.second }
        if (fx.isNotEmpty()) medItems += "Отмечал: " + fx.joinToString { (n, c) -> if (c > 1) "$n ($c ${timesWord(c)})" else n }
        if (medItems.isEmpty()) medItems += "Лекарства не добавлены"

        // the first sentence to say
        val parts = mutableListOf<String>()
        val top = (rising.ifEmpty { counts.take(1).map { it.key } }).map { it.lowercase(ru) }
        if (top.isNotEmpty()) parts += (if (rising.isNotEmpty()) "стало больше: " else "чаще всего: ") + top.joinToString(" и ")
        if (avg != null && avg < 6.5) parts += "сплю в среднем ${fmt(avg)} часа"
        if (fx.isNotEmpty()) parts += "замечаю " + fx.first().first
        val start = if (parts.isEmpty()) "Записей пока мало, расскажу своими словами" else "За ${weeksLabel(days)} " + parts.joinToString(", ")

        return Sheet(
            "«" + start.replaceFirstChar { it.titlecase(ru) } + "»",
            listOf(
                Block("Что изменилось", app.mushin.ui.theme.Mu.Magenta, changed),
                Block("Сон", app.mushin.ui.theme.Mu.Blue, sleepItems),
                Block("Лекарства и побочки", app.mushin.ui.theme.Mu.Green, medItems),
            ),
            weeksLabel(days),
        )
    }

    private fun eveningNote(es: List<Entry>, emo: String): String {
        val hours = es.filter { e -> e.felt.any { it.name == emo } }.map { java.time.Instant.ofEpochMilli(it.at).atZone(java.time.ZoneId.systemDefault()).hour }
        return if (hours.size >= 3 && hours.count { it >= 18 } * 2 > hours.size) ", особенно вечером" else ""
    }

    private fun fmt(v: Double) = if ((v * 10).roundToInt() % 10 == 0) "${v.roundToInt()}" else "%.1f".format(ru, v)
    private fun plural(n: Int, one: String, few: String, many: String) = when { n % 10 == 1 && n % 100 != 11 -> one; n % 10 in 2..4 && n % 100 !in 12..14 -> few; else -> many }
    fun recordsWord(n: Int) = plural(n, "записи", "записях", "записях")
    fun nightsWord(n: Int) = plural(n, "ночь", "ночи", "ночей")
    fun timesWord(n: Int) = plural(n, "раз", "раза", "раз")
}
