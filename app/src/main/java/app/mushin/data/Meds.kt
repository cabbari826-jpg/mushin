package app.mushin.data

import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

/** A medicine started ("start") or stopped ("stop") on a day. */
@Serializable
data class MedEvent(val day: String, val name: String, val kind: String = "start")

/** One side effect noticed on a day. */
@Serializable
data class SideFx(val day: String, val name: String)

/**
 * Medicines and wellbeing on one timeline: mood, tension and sleep per day, with the days a medicine
 * was started or stopped and the side effects marked. Observation only, never a verdict on a drug.
 */
object MedTimeline {
    val effects = listOf("Тошнота", "Дрожь", "Напряжение", "Бессонница", "Сонливость", "Головная боль", "Головокружение", "Потливость", "Сухость во рту", "Нет аппетита")

    data class Day(val day: LocalDate, val mood: Int?, val tension: Int?, val sleep: Int?, val fx: List<String>)

    /** How pleasant the feelings were: −100 (heavy) … +100 (light), weighted by size. */
    private val valence = mapOf("Радость" to 1f, "Энергия" to .6f, "Спокойствие" to .8f, "Грусть" to -1f, "Тревога" to -.9f, "Злость" to -.8f, "Усталость" to -.6f)

    fun mood(felt: List<Felt>): Int? {
        val w = felt.sumOf { it.intensity }
        if (w == 0) return null
        return (felt.sumOf { (it.intensity * (valence[Emotions.family(it.name)?.name] ?: 0f)).toDouble() } / w * 100).roundToInt()
    }

    /** Strongest anxious or angry feeling of the day, 0..100. */
    fun tension(felt: List<Felt>): Int? {
        val t = felt.filter { Emotions.family(it.name)?.name in setOf("Тревога", "Злость") }
        return if (felt.isEmpty()) null else t.maxOfOrNull { it.intensity } ?: 0
    }

    fun days(entries: List<Entry>, sleep: List<Sleep>, fx: List<SideFx>, from: LocalDate, to: LocalDate, zone: ZoneId = ZoneId.systemDefault()): List<Day> {
        val byDay = entries.groupBy { Instant.ofEpochMilli(it.at).atZone(zone).toLocalDate() }
        val sl = sleep.associateBy { it.day }
        val fxBy = fx.groupBy { it.day }
        return generateSequence(from) { it.plusDays(1) }.takeWhile { !it.isAfter(to) }.map { d ->
            val felt = byDay[d].orEmpty().flatMap { it.felt }
            Day(d, mood(felt), tension(felt), sl[d.toString()]?.hours?.takeIf { it > 0 }, fxBy[d.toString()].orEmpty().map { it.name }.distinct())
        }.toList()
    }

    data class Change(val event: MedEvent, val moodBefore: Int?, val moodAfter: Int?, val tensionBefore: Int?, val tensionAfter: Int?, val sleepBefore: Float?, val sleepAfter: Float?, val fxAfter: Map<String, Int>)

    /** Averages for the 7 days before a change and the days since (up to 14). */
    fun compare(e: MedEvent, entries: List<Entry>, sleep: List<Sleep>, fx: List<SideFx>, today: LocalDate = LocalDate.now()): Change {
        val d = LocalDate.parse(e.day)
        val before = days(entries, sleep, fx, d.minusDays(7), d.minusDays(1))
        val after = days(entries, sleep, fx, d, minOf(today, d.plusDays(13)))
        fun avg(l: List<Int?>) = l.filterNotNull().takeIf { it.isNotEmpty() }?.average()
        return Change(
            e, avg(before.map { it.mood })?.roundToInt(), avg(after.map { it.mood })?.roundToInt(),
            avg(before.map { it.tension })?.roundToInt(), avg(after.map { it.tension })?.roundToInt(),
            avg(before.map { it.sleep })?.toFloat(), avg(after.map { it.sleep })?.toFloat(),
            after.flatMap { it.fx }.groupingBy { it }.eachCount(),
        )
    }

    /** Plain words for a mood score. */
    fun moodWord(v: Int) = when { v <= -50 -> "тяжело"; v <= -15 -> "скорее тяжело"; v < 15 -> "ровно"; v < 50 -> "скорее легко"; else -> "легко" }

    /** One line about a change, in the current language, e.g. «После начала Бупропион (14 декабря): настроение скорее тяжело → ровно, сон 5.5 → 6.5 ч, напряжение 70 → 55.» */
    fun line(c: Change): String {
        val t = I18n::tr
        val d = LocalDate.parse(c.event.day)
        val parts = mutableListOf<String>()
        if (c.moodBefore != null && c.moodAfter != null) parts += t("настроение") + " " + t(moodWord(c.moodBefore)) + " → " + t(moodWord(c.moodAfter))
        if (c.sleepBefore != null && c.sleepAfter != null) parts += t("сон") + " ${"%.1f".format(java.util.Locale.US, c.sleepBefore)} → ${"%.1f".format(java.util.Locale.US, c.sleepAfter)} " + t("ч")
        if (c.tensionBefore != null && c.tensionAfter != null) parts += t("напряжение") + " ${c.tensionBefore} → ${c.tensionAfter}"
        val head = t(if (c.event.kind == "stop") "После отмены" else "После начала") + " ${c.event.name} (${d.dayOfMonth} ${t(Insights.monthGen(d.monthValue))})"
        return if (parts.isEmpty()) "$head: " + t("пока мало записей до и после, чтобы сравнить.") else "$head: ${parts.joinToString(", ")}."
    }
}

/** Medicine times: whatever was typed («1900», «9:00», «9») → «19:00», «09:00»; null if it isn't a time. */
object MedTime {
    fun normalize(raw: String): String? {
        val s = raw.trim().replace('.', ':').replace('-', ':').replace(' ', ':')
        val (h, m) = if (':' in s) {
            val p = s.split(':'); if (p.size != 2 || p[0].isEmpty() || p.any { it.length > 2 || !it.all(Char::isDigit) }) return null
            p[0].toInt() to (p[1].ifEmpty { "0" }.toInt())
        } else {
            if (s.isEmpty() || !s.all(Char::isDigit)) return null
            when (s.length) { 1, 2 -> s.toInt() to 0; 3 -> s.take(1).toInt() to s.drop(1).toInt(); 4 -> s.take(2).toInt() to s.drop(2).toInt(); else -> return null }
        }
        if (h !in 0..23 || m !in 0..59) return null
        return "%02d:%02d".format(h, m)
    }

    /** What the field shows while typing: digits only get a colon after the hour («19» → «19», «190» → «19:0»). */
    fun typing(raw: String): String {
        if (':' in raw) { val p = raw.filter { it.isDigit() || it == ':' }; val i = p.indexOf(':'); return (p.take(i).take(2) + ":" + p.drop(i + 1).filter(Char::isDigit).take(2)) }
        val d = raw.filter(Char::isDigit).take(4)
        return if (d.length > 2) d.take(2) + ":" + d.drop(2) else d
    }
}
