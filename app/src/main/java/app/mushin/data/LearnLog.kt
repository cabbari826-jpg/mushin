package app.mushin.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** A drop that appeared while the entry was being written: what showed it and after which word. */
@Serializable
data class SeenDrop(val name: String, val size: Int, val byModel: Boolean, val pale: Boolean, val words: List<String>, val after: String)

/** One saved entry as the learning saw it. No entry text, only the words behind the drops. */
@Serializable
data class LearnEvent(val at: Long, val seen: List<SeenDrop>, val atSave: List<String>, val removed: List<String>, val kept: List<Felt>, val edit: Boolean)

private val Context.logStore by preferencesDataStore("learnlog")

/** The last saves, kept on the phone apart from what was learned: reading or losing this file never touches the learning. */
class LearnLogStore(private val ctx: Context) {
    private val key = stringPreferencesKey("v1")
    private val json = Json { ignoreUnknownKeys = true }
    private fun decode(s: String?): List<LearnEvent> = s?.let { runCatching { json.decodeFromString<List<LearnEvent>>(it) }.getOrNull() }.orEmpty()
    suspend fun all(): List<LearnEvent> = decode(ctx.logStore.data.first()[key])
    suspend fun add(e: LearnEvent) = ctx.logStore.edit { it[key] = json.encodeToString(kotlinx.serialization.builtins.ListSerializer(LearnEvent.serializer()), (decode(it[key]) + e).takeLast(100)) }
}

/**
 * The learning log: is the app learning the right things from this person's speech? Plain text the user reads,
 * saves or sends by hand. It only reads; what the app has learned stays exactly as it was.
 */
object LearnLog {
    private val time = DateTimeFormatter.ofPattern("dd.MM HH:mm")
    private fun at(ms: Long) = time.format(Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()))

    /** The drops that are new in [now] compared with [before], for text [t]. */
    fun appeared(before: List<Suggestion>, now: List<Suggestion>, t: String, l: Learned): List<SeenDrop> {
        val last = Regex("[\\p{L}'’-]+").findAll(t).lastOrNull()?.value.orEmpty()
        return now.filter { s -> before.none { it.name == s.name } }.map { drop(it, t, l, last) }
    }
    private fun drop(s: Suggestion, t: String, l: Learned, after: String = "") = SeenDrop(
        s.name, s.intensity, s.evidence.isEmpty(), s.unsure,
        if (s.evidence.isEmpty()) l.personal.why(t, s.name).take(5).map { it.first } else s.evidence.map { t.substring(it.first, it.last + 1) }.distinct(), after,
    )

    private fun line(d: SeenDrop) = "${d.name} ${d.size}${if (d.pale) "?" else ""} [${if (d.byModel) "модель" else "словарь"}: ${d.words.joinToString(", ")}]"

    /** [withText]: the user agreed to put whole entries in as well. */
    fun text(entries: List<Entry>, l: Learned, events: List<LearnEvent>, withText: Boolean, version: String): String = buildString {
        val es = entries.filter { it.text.isNotBlank() }.sortedBy { it.at }
        val p = l.personal
        appendLine("Mushin, журнал обучения. Версия $version")
        appendLine("Записей с текстом: ${es.size}. Модель училась раз: ${p.docs}. Доверие к модели: ${(p.weight * 100).toInt()}% (подсказывает с 8 раз).")
        if (p.docs > es.size) appendLine("Раз больше, чем записей: правка записи учит модель ещё раз, а удаление не отучивает.")
        appendLine(if (withText) "Тексты записей включены." else "Тексты записей не включены, есть только отдельные слова.")

        appendLine(); appendLine("== 1. ПОВТОР: что подсказало бы приложение на каждой записи, зная только прошлые ==")
        appendLine("Считается заново на текущей версии словаря. Сравнение с тем, что ты оставил в записи.")
        var now = Learned()
        val dict = IntArray(3); val model = IntArray(2)
        val rows = StringBuilder()
        for (e in es) {
            val sug = Detector.suggest(e.text, now)
            val kept = e.felt.map { it.name }.toSet()
            val d = sug.filter { it.evidence.isNotEmpty() }; val m = sug.filter { it.evidence.isEmpty() }
            dict[0] += d.count { it.name in kept }; dict[1] += d.count { it.name !in kept }; dict[2] += kept.count { k -> d.none { it.name == k } }
            model[0] += m.count { it.name in kept }; model[1] += m.count { it.name !in kept }
            rows.appendLine(); rows.appendLine("${at(e.at)}${if (e.voice) ", голосом" else ""}, слов: ${Regex("[\\p{L}'’-]+").findAll(e.text).count()}")
            if (withText) rows.appendLine("  текст: ${e.text.replace('\n', ' ')}")
            rows.appendLine("  оставлено: " + e.felt.joinToString(", ") { "${it.name} ${it.intensity}" }.ifEmpty { "ничего" })
            sug.forEach { s -> rows.appendLine("  ${if (s.name in kept) "верно " else "лишнее"} ${line(drop(s, e.text, now))}") }
            (kept - sug.map { it.name }.toSet()).takeIf { it.isNotEmpty() }?.let { rows.appendLine("  не нашло: ${it.joinToString(", ")}") }
            now = Detector.learn(e.text, sug, e.felt, now)
        }
        appendLine("Словарь: верно ${dict[0]}, лишнее ${dict[1]}, не нашёл ${dict[2]}.")
        appendLine("Личная модель: верно ${model[0]}, лишнее ${model[1]}.")
        append(rows)

        appendLine(); appendLine("== 2. КАК БЫЛО НА САМОМ ДЕЛЕ: капли во время ввода ==")
        if (events.isEmpty()) appendLine("Пока пусто: пишется с версии 0.6.2, с первой новой записи.")
        events.forEach { v ->
            appendLine(); appendLine(at(v.at) + if (v.edit) ", правка старой записи" else "")
            v.seen.forEach { d ->
                val end = when (d.name) { in v.kept.map { it.name } -> "осталась"; in v.removed -> "убрана рукой"; in v.atSave -> "была при сохранении"; else -> "исчезла сама, пока писал" }
                appendLine("  ${line(d)}${if (d.after.isNotEmpty()) " появилась после «${d.after}»" else ""}: $end")
            }
            val own = v.kept.filter { k -> v.seen.none { it.name == k.name } }
            if (own.isNotEmpty()) appendLine("  добавлено рукой: " + own.joinToString(", ") { "${it.name} ${it.intensity}" })
        }

        appendLine(); appendLine("== 3. ЧТО ПРИЛОЖЕНИЕ ЗАПОМНИЛО ==")
        val strong = l.links.flatMap { (w, m) -> m.filter { l.taught(w, it.key, it.value) }.map { Triple(w, it.key, it.value) } }.sortedByDescending { it.third }
        appendLine("Слова, ставшие правилами: ${strong.size}")
        strong.forEach { (w, e, n) -> appendLine("  $w -> $e ($n)") }
        val young = l.links.flatMap { (w, m) -> m.filter { Common.linkable(w) && !l.taught(w, it.key, it.value) }.map { w to it.key } }
        appendLine("Слова-кандидаты, ещё не действуют: ${young.size}")
        young.groupBy({ it.second }, { it.first }).forEach { (e, w) -> appendLine("  $e: ${w.joinToString(", ")}") }
        appendLine("Слова, которые ты снимал (одно снятие: бледная капля с вопросом, два: молчит, оставленная капля снимает одно)")
        (l.blocked + l.rejected.keys).filter { Detector.isRule(it) || it.substringBeforeLast('|') in l.links }.sorted().forEach { appendLine("  ${it.replace("|", " -> ")}: " + when (l.strikes(it)) { 0 -> "прощено, подсказывает"; 1 -> "с вопросом"; else -> "молчит" }) }
        appendLine("Подтверждённые слова словаря: " + l.confirmed.entries.sortedByDescending { it.value }.joinToString(", ") { it.key.replace("|", " -> ") + " (${it.value})" }.ifEmpty { "нет" })
        appendLine("Поправка силы: " + l.bias.entries.joinToString(", ") { "${it.key} ${if (it.value > 0) "+" else ""}${it.value.toInt()} (${l.biasN[it.key] ?: 0})" }.ifEmpty { "нет" })
        appendLine(); appendLine("Личная модель, чувство за чувством (слово: сколько раз вместе с чувством / сколько раз всего)")
        p.emoDocs.entries.sortedByDescending { it.value }.forEach { (emo, n) ->
            val top = p.featEmo.mapNotNull { (f, m) -> m[emo]?.let { Triple(f, it, p.featDocs[f] ?: it) } }
                .sortedWith(compareByDescending<Triple<String, Int, Int>> { it.second * it.second.toFloat() / it.third }.thenBy { it.first }).take(25)
            appendLine("  $emo, в записях: $n, обычная сила ${p.typicalSize(emo)}${if (n < 3) ", ещё не подсказывает" else ""}")
            appendLine("    " + top.joinToString(", ") { "${it.first} ${it.second}/${it.third}" })
        }
    }
}
