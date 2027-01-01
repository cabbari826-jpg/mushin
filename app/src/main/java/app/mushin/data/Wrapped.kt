package app.mushin.data

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

/** A drop of the month kept in the collection: name, its colours (ARGB) and their sizes 0..1. */
@Serializable
data class MonthDrop(val month: String, val name: String, val colors: List<Int>, val sizes: List<Float>)

/** Everything the month stories show, computed on the phone from that month's entries and sleep. */
data class MonthStory(
    val month: YearMonth,
    val count: Int,
    /** one item per day: the day's strongest colour, or null when nothing was written */
    val calendar: List<Color?>,
    val streak: Int, val streakFrom: LocalDate?, val streakTo: LocalDate?,
    val top: String?, val topEntries: Int, val topNote: String,
    val biggest: Felt?, val biggestDay: LocalDate?, val biggestNote: String, val biggestSide: List<String>,
    val longSleep: List<Color>, val shortSleep: List<Color>, val sleepNote: String,
    val helps: List<Triple<Int, String, String>>,
    val drop: MonthDrop, val dropIndex: Int,
    val next: String, val nextNote: String,
)

object Wrapped {
    private val bright = setOf("Радость", "Энергия", "Спокойствие")

    /** Which month to sum up: the first week of a month still looks back at the previous one. */
    fun monthFor(today: LocalDate, entries: List<Entry>): YearMonth {
        val prev = YearMonth.from(today).minusMonths(1)
        return if (today.dayOfMonth <= 7 && entries.any { YearMonth.from(Insights.day(it)) == prev }) prev else YearMonth.from(today)
    }

    private val adjective = mapOf(
        "Радость" to listOf("Солнечный", "Медовый", "Лимонный"),
        "Энергия" to listOf("Янтарный", "Мандариновый", "Рыжий"),
        "Спокойствие" to listOf("Небесный", "Морской", "Ясный"),
        "Грусть" to listOf("Лиловый", "Черничный", "Сумеречный"),
        "Тревога" to listOf("Сиреневый", "Вересковый", "Ежевичный"),
        "Злость" to listOf("Огненный", "Гранатовый", "Коралловый"),
        "Усталость" to listOf("Мятный", "Травяной", "Еловый"),
    )
    private val noun = mapOf(
        "Радость" to listOf("блик", "луч", "мёд"),
        "Энергия" to listOf("закат", "огонёк", "всплеск"),
        "Спокойствие" to listOf("штиль", "прибой", "рассвет"),
        "Грусть" to listOf("сумрак", "дождь", "вечер"),
        "Тревога" to listOf("вихрь", "трепет", "ветер"),
        "Злость" to listOf("жар", "уголёк", "гром"),
        "Усталость" to listOf("туман", "мох", "сон"),
    )

    /**
     * The drop of the month: up to three colours weighted by how big the feelings were, and a name
     * from the two leading colour families. It never repeats a name already in the collection.
     */
    fun drop(month: YearMonth, entries: List<Entry>, taken: Collection<String>): MonthDrop {
        val weights = entries.flatMap { it.felt }.groupBy { it.name }.mapValues { (_, v) -> v.sumOf { it.intensity } }
            .entries.sortedByDescending { it.value }.take(3)
        val names = weights.map { it.key }.ifEmpty { listOf("Спокойствие") }
        val total = weights.sumOf { it.value }.coerceAtLeast(1)
        val sizes = if (weights.isEmpty()) listOf(1f) else weights.map { (.45f + .55f * it.value / total.toFloat() * weights.size / 1.5f).coerceIn(.45f, 1f) }
        val fams = names.mapNotNull { Emotions.family(it)?.name }.distinct()
        val a = fams.first(); val b = fams.getOrElse(1) { a }
        val seed = month.year * 12 + month.monthValue
        val options = adjective.getValue(a).indices.flatMap { i -> noun.getValue(b).indices.map { j -> i to j } }
            .sortedBy { (i, j) -> (i * 3 + j + seed) % 9 }.sortedBy { (i, j) -> i + j }
        val (i, j) = options.firstOrNull { (i, j) -> "${adjective.getValue(a)[i]} ${noun.getValue(b)[j]}" !in taken } ?: (0 to 0)
        return MonthDrop(month.toString(), "${adjective.getValue(a)[i]} ${noun.getValue(b)[j]}", names.map { Emotions.color(it).toArgb() }, sizes)
    }

    private fun hour(e: Entry) = Instant.ofEpochMilli(e.at).atZone(ZoneId.systemDefault()).hour


    fun story(month: YearMonth, all: List<Entry>, sleep: List<Sleep>, collection: List<MonthDrop>, edits: Map<String, String> = emptyMap()): MonthStory {
        val es = all.filter { YearMonth.from(Insights.day(it)) == month }.sortedBy { it.at }
        val byDay = es.groupBy { Insights.day(it) }
        val days = (1..month.lengthOfMonth()).map { month.atDay(it) }
        val cal = days.map { d -> byDay[d]?.let { Insights.dayColors(it, 1).firstOrNull() ?: Color(0xFF8E8E93) } }

        // longest run of days in a row with at least one entry
        var best = 0; var bestEnd: LocalDate? = null; var run = 0
        days.forEach { d -> if (byDay.containsKey(d)) { run++; if (run > best) { best = run; bestEnd = d } } else run = 0 }
        val bestStart = bestEnd?.minusDays(best - 1L)

        // colour of the month
        val counts = es.flatMap { e -> e.felt.map { it.name }.distinct() }.groupingBy { it }.eachCount()
        val top = counts.maxByOrNull { it.value }?.key
        val topEs = es.filter { e -> e.felt.any { it.name == top } }
        val topNote = if (top == null) "Цвета появятся, когда будут записи." else buildString {
            append("Была в ${topEs.size} ${entriesWord(topEs.size)} из ${es.size}.")
            val morning = topEs.count { hour(it) in 5..11 }; val evening = topEs.count { hour(it) >= 19 || hour(it) < 5 }
            val short = sleep.filter { it.hours in 1..5 }.map { it.day }.toSet()
            val afterShort = topEs.count { Insights.day(it).toString() in short }
            when {
                topEs.size >= 3 && afterShort * 2 >= topEs.size && morning * 2 >= topEs.size -> append(" Чаще всего по утрам после короткого сна.")
                topEs.size >= 3 && afterShort * 2 >= topEs.size -> append(" Чаще всего после короткого сна.")
                topEs.size >= 3 && morning * 2 >= topEs.size -> append(" Чаще всего по утрам.")
                topEs.size >= 3 && evening * 2 >= topEs.size -> append(" Чаще всего вечером.")
            }
        }

        // the biggest drop and what happened to it later
        val big = es.flatMap { e -> e.felt.map { e to it } }.maxByOrNull { it.second.intensity }
        val bigNote = big?.let { (e, f) ->
            val head = "Ты отметил её как «${Emotions.word(f.intensity)}»."
            val later = all.filter { it.at > e.at && it.at - e.at <= 10 * 86_400_000L }.firstNotNullOfOrNull { n -> n.felt.firstOrNull { it.name == f.name }?.let { n to it } }
            if (later == null) head else {
                val d = (Insights.day(later.first).toEpochDay() - Insights.day(e).toEpochDay()).toInt()
                val whenTxt = when (d) { 0 -> "В тот же день"; 1 -> "На следующий день"; else -> "Через $d ${dayWord(d)}" }
                val r = later.second.intensity.toFloat() / f.intensity
                when {
                    r <= .55f -> "$head $whenTxt эта же капля была вдвое меньше."
                    r < .9f -> "$head $whenTxt эта же капля была меньше."
                    else -> "$head $whenTxt она была такой же большой. Это стоит обсудить с врачом."
                }
            }
        } ?: ""
        val side = big?.first?.felt?.filter { it != big.second }?.sortedByDescending { it.intensity }?.take(2)?.map { it.name } ?: emptyList()

        // sleep and colours
        val hours = sleep.associate { it.day to it.hours }
        fun colorsWhere(p: (Int) -> Boolean): List<String> = es.filter { hours[Insights.day(it).toString()]?.let(p) == true }
            .flatMap { it.felt }.groupBy { it.name }.mapValues { (_, v) -> v.size }.entries.sortedByDescending { it.value }.take(4).map { it.key }
        val long = colorsWhere { it >= 7 }; val short = colorsWhere { it in 1..6 }
        fun fam(list: List<String>) = list.mapNotNull { Emotions.family(it)?.name }.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key
        val sleepNote = when {
            long.isEmpty() && short.isEmpty() -> "Отмечай сон по утрам, и здесь будет видно, как он связан с цветами."
            long.isEmpty() -> "В этом месяце не было ночей по 7 часов и больше. После короткого сна чаще всего ${famWord(fam(short))}."
            short.isEmpty() -> "Коротких ночей почти не было. После долгого сна записи чаще ${famWord(fam(long))}."
            fam(long) == fam(short) -> "И после долгого, и после короткого сна записи чаще ${famWord(fam(long))}. Сон здесь мало что меняет."
            else -> "После долгого сна твои записи чаще ${famWord(fam(long))}. После короткого ${famWord(fam(short))}."
        }

        // what helped: chains with a «helped» step seen in the user's own entries
        val upTo = all.filter { !Insights.day(it).isAfter(month.atEndOfMonth()) }
        val pats = Patterns.find(upTo, sleep.filter { !java.time.LocalDate.parse(it.day).isAfter(month.atEndOfMonth()) }, month.atDay(1).minusDays(1), edits).filter { it.seen[3] && it.said }
        val helps = pats.distinctBy { it.helped }.take(3).map { Triple(it.times, it.helped, "Когда: ${it.trigger.lowercase().replaceFirstChar { c -> c }}") }

        val taken = collection.filter { it.month != month.toString() }.map { it.name }
        val drop = collection.firstOrNull { it.month == month.toString() && es.isEmpty() } ?: drop(month, es, taken)
        val idx = collection.filter { it.month != month.toString() && it.month.take(4) == month.year.toString() }.size + 1

        // a suggestion for next month, from what goes with calm days
        val calm = es.filter { e -> e.felt.isNotEmpty() && e.felt.count { Emotions.family(it.name)?.name in bright } * 2 >= e.felt.size }
        val calmLong = calm.count { (hours[Insights.day(it).toString()] ?: 0) >= 7 }
        val nextMonth = Insights.monthName(month.plusMonths(1).monthValue).lowercase()
        val (next, nextNote) = when {
            calm.size >= 3 && calmLong * 2 >= calm.size -> "Спать 7 часов хотя бы 4 ночи в неделю" to
                "Это самое заметное, что связано с твоими спокойными днями. Отмечай сон утром, и в конце месяца увидим, сработало ли."
            pats.isNotEmpty() -> "${pats.first().helped}, когда тяжело" to
                "Это чаще всего помогало тебе в этом месяце. Попробуй раньше, не дожидаясь, пока накроет, и в конце месяца посмотрим, что изменилось."
            es.size < 10 -> "Отмечать, как ты, хотя бы через день" to
                "Чем больше записей, тем точнее подсказки и итоги. Хватит пары слов или голоса."
            else -> "Отмечать сон каждое утро" to
                "Так в итогах за $nextMonth станет видно, что делает дни спокойнее."
        }
        return MonthStory(month, es.size, cal, best, bestStart, bestEnd, top, topEs.size, topNote,
            big?.second, big?.first?.let { Insights.day(it) }, bigNote, side, long.map(Emotions::color), short.map(Emotions::color), sleepNote,
            helps, drop, idx, next, nextNote)
    }

    fun entriesWord(n: Int) = when { n % 10 == 1 && n % 100 != 11 -> "записи"; else -> "записях" }
    fun countWord(n: Int) = when { n % 10 == 1 && n % 100 != 11 -> "запись"; n % 10 in 2..4 && (n % 100 !in 12..14) -> "записи"; else -> "записей" }
    fun dayWord(n: Int) = when { n % 10 == 1 && n % 100 != 11 -> "день"; n % 10 in 2..4 && (n % 100 !in 12..14) -> "дня"; else -> "дней" }
    private fun famWord(f: String?) = when (f) {
        "Радость" -> "жёлтые"; "Энергия" -> "оранжевые"; "Спокойствие" -> "синие"; "Грусть" -> "фиолетовые"
        "Тревога" -> "лиловые"; "Злость" -> "красные"; "Усталость" -> "зелёные"; else -> "разные"
    }
}
