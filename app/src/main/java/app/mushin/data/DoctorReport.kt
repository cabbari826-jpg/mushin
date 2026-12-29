package app.mushin.data

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** What the user lets into the PDF. Entries are never added by themselves: only the ids in [entries]. */
data class DoctorOptions(
    val days: Long = 31, val name: Boolean = true, val diagnoses: Boolean = true, val meds: Boolean = true, val questions: Boolean = true,
    val entries: Set<Long> = emptySet(),
)

/** Everything the PDF shows, as plain data, so it can be tested without drawing. */
data class DoctorReport(
    val name: String, val from: LocalDate, val to: LocalDate, val records: Int, val recordDays: Int,
    val diagnoses: List<String>, val meds: List<String>,
    val feelings: List<Feeling>, val sleep: SleepStat?, val days: List<MedTimeline.Day>,
    val changes: List<Change>, val effects: List<Pair<String, String>>, val mentioned: List<Pair<String, Int>>,
    val questions: List<String>, val quotes: List<Quote>, val showMeds: Boolean,
) {
    data class Feeling(val name: String, val times: Int, val strength: Int)
    data class SleepStat(val avg: Double, val short: Int, val nights: Int)
    /** One number before and after a change, with how many days stand behind it. */
    data class Pair2(val before: Double?, val beforeDays: Int, val after: Double?, val afterDays: Int) { val enough get() = beforeDays >= MIN_DAYS && afterDays >= MIN_DAYS }
    data class Change(val day: LocalDate, val name: String, val stopped: Boolean, val mood: Pair2, val tension: Pair2, val sleep: Pair2, val afterDays: Int, val overlaps: Boolean)
    data class Quote(val at: LocalDateTime, val felt: List<Felt>, val text: String)

    companion object {
        /** Fewer days than this on either side say nothing: the table then shows «мало данных». */
        const val MIN_DAYS = 3
        private const val BEFORE = 7L
        private const val AFTER = 14L

        fun build(p: Profile, entries: List<Entry>, sleep: List<Sleep>, meds: List<Med>, ex: Extras, o: DoctorOptions, today: LocalDate = LocalDate.now()): DoctorReport {
            val first = (entries.map { Insights.day(it) } + sleep.map { LocalDate.parse(it.day) }).minOrNull() ?: today
            val from = maxOf(today.minusDays(o.days - 1), if (o.days > 1000) first else today.minusDays(o.days - 1))
            fun inside(d: LocalDate) = !d.isBefore(from) && !d.isAfter(today)
            val es = entries.filter { inside(Insights.day(it)) }
            val sl = sleep.filter { inside(LocalDate.parse(it.day)) && it.hours > 0 }
            val feelings = es.flatMap { e -> e.felt.distinctBy { it.name } }.groupBy { it.name }
                .map { (n, v) -> Feeling(n, v.size, v.map { it.intensity }.average().toInt()) }.sortedWith(compareByDescending<Feeling> { it.times }.thenByDescending { it.strength }).take(8)
            val log = if (o.meds) ex.medLog.sortedBy { it.day } else emptyList()
            val changes = log.filter { inside(LocalDate.parse(it.day)) }.map { c ->
                val d = LocalDate.parse(c.day)
                val end = minOf(today, d.plusDays(AFTER - 1))
                val b = MedTimeline.days(entries, sleep, emptyList(), d.minusDays(BEFORE), d.minusDays(1))
                val a = MedTimeline.days(entries, sleep, emptyList(), d, end)
                fun pair(f: (MedTimeline.Day) -> Int?): Pair2 {
                    val x = b.mapNotNull(f); val y = a.mapNotNull(f)
                    return Pair2(x.takeIf { it.isNotEmpty() }?.average(), x.size, y.takeIf { it.isNotEmpty() }?.average(), y.size)
                }
                Change(d, c.name, c.kind == "stop", pair { it.mood }, pair { it.tension }, pair { it.sleep }, a.size,
                    overlaps = log.any { it !== c && LocalDate.parse(it.day).let { x -> !x.isBefore(d.minusDays(AFTER)) && !x.isAfter(end) } })
            }
            val fx = if (o.meds) ex.sideFx.filter { inside(LocalDate.parse(it.day)) } else emptyList()
            return DoctorReport(
                name = if (o.name) p.name.trim() else "", from = from, to = today, records = es.size, recordDays = es.map { Insights.day(it) }.distinct().size,
                diagnoses = if (o.diagnoses) p.diagnoses.map { Dx.label(it) } else emptyList(),
                meds = if (o.meds) meds.map { it.name + if (it.time.isNotBlank()) ", ${it.time}" else "" } else emptyList(),
                feelings = feelings, sleep = if (sl.isEmpty()) null else SleepStat(sl.map { it.hours }.average(), sl.count { it.hours < 6 }, sl.size),
                days = MedTimeline.days(entries, sleep, emptyList(), from, today), changes = changes,
                effects = fx.groupBy { it.name }.entries.sortedByDescending { it.value.size }.map { (n, v) -> n to v.map { it.day }.distinct().sorted().joinToString(", ") { LocalDate.parse(it).let { d -> "%02d.%02d".format(d.dayOfMonth, d.monthValue) } } },
                mentioned = if (!o.meds) emptyList() else es.flatMap { e -> (SideFxText.find(e.text) + e.notes.flatMap { SideFxText.find(it.text) }).toSet() }.groupingBy { it }.eachCount().toList().sortedByDescending { it.second },
                questions = if (o.questions) ex.questions.filter { !it.done }.map { it.text } else emptyList(),
                quotes = entries.filter { it.id in o.entries && inside(Insights.day(it)) }.sortedBy { it.at }.map { e ->
                    Quote(Instant.ofEpochMilli(e.at).atZone(ZoneId.systemDefault()).toLocalDateTime(), e.felt.sortedByDescending { it.intensity }, (listOf(e.text) + e.notes.map { it.text }).filter { it.isNotBlank() }.joinToString("\n"))
                },
                showMeds = o.meds,
            )
        }
    }
}
