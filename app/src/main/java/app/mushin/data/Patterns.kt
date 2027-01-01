package app.mushin.data

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * A chain: what set it off → the thought → what I do → what helped. [seen] says which steps were
 * found in the user's own entries; the others are a typical suggestion and shown as such.
 */
data class Pattern(
    val title: String, val trigger: String, val thought: String, val action: String, val helped: String, val times: Int,
    val feeling: String? = null, val seen: List<Boolean> = listOf(true, true, true, true), val note: String? = null,
    /** The user's own words behind each step, with the day; null for a typical suggestion. */
    val from: List<String?> = listOf(null, null, null, null),
    /** The entry itself says it got easier; otherwise only the mood was lighter afterwards, which proves nothing. */
    val said: Boolean = false,
)

/** One thing the app noticed in the entries. [key] stays the same when the user words it differently in [label]. */
data class Fact(val kind: Kind, val key: String, val label: String, val times: Int, val quote: String?, val edited: Boolean) {
    enum class Kind { TRIGGER, THOUGHT, DOING, HELPED }
}

/**
 * Finds recurring chains in the entries, on the phone. For each trigger it counts the entries that
 * mention it (and nights of short sleep), then looks in those entries for the feeling that comes
 * with it more often than usual, thoughts and actions from a small catalogue, and what helped:
 * words next to «легче / помогло», or in the next entry within a day when the heavy feeling went down.
 * Words are compared whole («сказал» is not «зал»); what is denied, planned or about somebody else is left out. The first trigger comes from the owner's own behaviour (waiting for a
 * reply → rumination).
 */
object Patterns {
    private class Trigger(val title: String, val words: List<String>, val thought: String, val action: String, val helped: String, val sleepUnder: Int? = null)
    private data class Cue(val label: String, val words: List<String>)

    private val triggers = listOf(
        Trigger("Долгое ожидание ответа", listOf("ждал ответа", "жду ответа", "ждала ответа", "не отвечает", "не ответил", "не ответила", "не отвечают", "проверял телефон", "проверяю телефон", "сообщение так и не", "в игноре", "игнорит", "прочитал и не", "прочитала и не", "left on read", "ghosted", "no reply"),
            "«Со мной что-то не так»", "Пишу длинное сообщение ночью", "Отложить до утра, заняться делом"),
        Trigger("Короткий сон", listOf("не выспал", "спал мало", "спала мало", "бессонниц", "не мог уснуть", "не могу уснуть", "не могла уснуть", "полночи"),
            "«Сегодня ничего не получится»", "Лежу и листаю телефон", "Душ и короткая прогулка", sleepUnder = 6),
        Trigger("Завал на работе", listOf("завал=", "завалы", "завален", "дедлайн", "запара", "аврал", "много работы", "куча работы", "работы много", "работы куча", "гора работы", "переработ", "не успеваю по работе", "deadline", "overtime", "swamped", "too much work"),
            "«Я не успею»", "Сижу допоздна, забываю поесть", "Список дел и перерыв на 10 минут"),
        Trigger("Одинокий вечер", listOf("одинок", "не с кем", "некому написать", "никто не пишет", "один дома", "одна дома", "скучно вечером", "lonely", "alone"),
            "«Я никому не нужен»", "Листаю ленту часами", "Написать другу, выйти пройтись"),
        Trigger("Ссора или напряжённый разговор", listOf("поругал", "поссор", "ссора", "конфликт", "наорал", "накричал", "обидел", "обидела", "спорили", "argue", "fight"),
            "«Я всё испортил»", "Прокручиваю разговор снова и снова", "Выждать и поговорить спокойно"),
        Trigger("Здоровье и лечение", listOf("лекарств", "таблетк", "дозу", "дозировк", "побочк", "антидепрессант", "врач", "психиатр", "анализы", "анализов=", "сдал анализ", "болит", "заболел", "заболела", "температур"),
            "«А вдруг это не пройдёт»", "Ищу симптомы в интернете", "Записать вопрос врачу"),
        Trigger("Деньги", listOf("денег", "деньги", "зарплат", "долг=", "долги=", "долгов=", "долгу=", "долгами", "кредит", "оплатить", "money", "rent="),
            "«Не вытяну»", "Откладываю и не смотрю на счета", "Расписать траты на неделю"),
    )

    private val thoughts = listOf(
        Cue("«А что, если…»", listOf("а что если", "что если", "а вдруг", "вдруг я", "вдруг он", "вдруг она", "вдруг они", "вдруг это", "what if")),
        Cue("«Со мной что-то не так»", listOf("со мной что-то не так", "что со мной не так", "я какой-то не такой", "я не такой")),
        Cue("«Я виноват»", listOf("я виноват", "я виновата", "сам виноват", "сама виновата", "моя вина", "испортил", "испортила", "my fault")),
        Cue("«Я никому не нужен»", listOf("никому не нужен", "никому не нужна", "никому не интересн", "всем плевать", "всем пофиг")),
        Cue("«Он(а) обо мне плохо думает»", listOf("он думает", "она думает", "наверное думает", "решил что я", "решила что я", "подумает что", "подумают что")),
        Cue("«Всегда так / никогда не получится»", listOf("всегда так", "никогда не", "ничего не получится", "опять все плохо", "опять все не так", "как всегда")),
        Cue("«Я не справлюсь»", listOf("не справлюсь", "не успею", "не вытяну", "не смогу", "провалю")),
    )
    private val actions = listOf(
        Cue("Проверяю телефон снова и снова", listOf("проверяю телефон", "проверял телефон", "проверяла телефон", "смотрю в телефон", "обновляю чат", "захожу проверить")),
        Cue("Пишу длинные сообщения ночью", listOf("написал длинн", "написала длинн", "длинное сообщение", "письмо ночью", "написал ночью", "написала ночью")),
        Cue("Листаю ленту, залипаю", listOf("листаю", "листал", "залип", "скроллю", "скроллил", "тикток", "рилсы", "ютуб")),
        Cue("Лежу и ничего не делаю", listOf("лежу", "лежал", "лежала", "валялся", "валялась", "не встаю")),
        Cue("Прокручиваю в голове", listOf("прокручиваю", "кручу в голове", "крутится в голове", "думаю об этом", "не могу перестать думать", "гоняю мысли")),
        Cue("Сижу допоздна", listOf("до ночи", "допоздна", "сидел до утра", "сидела до утра", "до трех ночи", "до двух ночи")),
        Cue("Не ем или заедаю", listOf("не ел", "не ела", "забыл поесть", "забыла поесть", "заедаю", "переел", "переела")),
        Cue("Избегаю, откладываю", listOf("откладываю", "отложил", "избегаю", "не открываю", "не отвечаю никому")),
    )
    private val helpers = listOf(
        Cue("Прогулка", listOf("прогулк", "погулял", "погуляла", "гулял", "гуляла", "вышел пройтись", "вышла пройтись", "walk")),
        Cue("Игры с друзьями", listOf("поиграл", "поиграла", "играли", "катку", "каточк", "в доту", "в кс", "gaming")),
        Cue("Разговор с близким", listOf("поговорил", "поговорила", "созвонился", "созвонилась", "пообщал", "обсудил", "выговорил", "talked")),
        Cue("Сон или отдых", listOf("поспал", "поспала", "выспался", "выспалась", "вздремнул", "отдохнул", "отдохнула")),
        Cue("Спорт", listOf("спорт", "в зал", "в зале", "из зала", "спортзал", "качалк", "тренажер", "тренировк", "потренировал", "пробежк", "пробежал", "утром бегал", "вечером бегал", "бегал утром", "бегал вечером", "gym", "workout")),
        Cue("Душ или ванна", listOf("душ", "душем=", "ванн")),
        Cue("Музыка", listOf("музык", "плейлист")),
        Cue("Дыхание", listOf("подышал", "подышала", "дыхани", "дышал")),
        Cue("Отложить до утра", listOf("отложил до утра", "отложила до утра", "решил подождать", "решила подождать", "утром напишу")),
        Cue("Список дел", listOf("список дел", "расписал", "расписала", "по пунктам", "план на")),
    )
    private val reliefMarks = listOf("легче", "полегчало", "помогло", "отпустило", "стало лучше", "успокоился", "успокоилась", "успокоило", "better", "helped")
    private val heavy = setOf("Тревога", "Страх", "Напряжение", "Грусть", "Пустота", "Одиночество", "Злость", "Раздражение", "Обида", "Апатия", "Усталость")

    /** An entry split into words once; [at] gives the sentence of a word. */
    private class Read(val e: Entry) {
        val text = e.text + e.notes.joinToString("") { ".\n" + it.text }
        val ws = Polarity.words(text)
        fun sentence(i: Int) = text.substring(0, ws[i].range.first).count { it in ".!?\n" }
        /** The found words with a little of what stands around them, and the day. */
        fun quote(at: IntRange): String {
            val a = ws[maxOf(0, at.first - 2)].range.first; val b = ws[minOf(ws.lastIndex, at.last + 2)].range.last
            return "«" + (if (a > 0) "…" else "") + text.substring(a, b + 1).replace('\n', ' ') + (if (b < text.lastIndex) "…" else "") + "»"
        }
    }

    private val negations = setOf("не", "нет", "ни", "без", "никто", "никому", "никогда", "no", "not", "never", "can't")
    private val plans = setOf("хочу", "хочется", "хотел", "хотела", "хотелось", "надо", "нужно", "пойду", "поеду", "схожу", "завтра", "буду", "планирую", "собираюсь", "думал", "думаю", "может", "бы", "если", "надеюсь", "want", "will", "tomorrow", "should", "if")

    /**
     * Where one of [phrases] stands in the entry. Every word is compared from its beginning; the last one may
     * have any ending unless it is short or marked with «=». [mine]: only what the writer did or felt.
     */
    private fun at(r: Read, phrases: List<String>, mine: Boolean = true, done: Boolean = false): List<IntRange> = phrases.flatMap { ph ->
        val exact = ph.endsWith("="); val p = ph.removeSuffix("=").replace('ё', 'е').split(' ')
        (0..r.ws.size - p.size).filter { i ->
            p.indices.all { k -> val w = r.ws[i + k].w; if (k < p.lastIndex || exact || p[k].length <= 3) w == p[k] else w.startsWith(p[k]) } &&
                (p.any { it in negations } || Polarity.presence(r.ws, i until i + p.size) == Polarity.Presence.PRESENT) &&
                (!mine || Whose.owner(r.ws, i until i + p.size) == Whose.Owner.MINE) &&
                (!done || (maxOf(0, i - 4) until i).none { r.ws[it].w in plans && r.sentence(it) == r.sentence(i) })
        }.map { it until it + p.size }
    }

    private class Found(val label: String, val r: Read, val at: IntRange, val said: Boolean = false) { val quote get() = r.quote(at) + ", " + Insights.shortDay(r.e) }
    /** The cue met in most entries, with its latest quote. */
    private fun top(cues: List<Cue>, rs: List<Read>, mine: Boolean, done: Boolean = false): Found? =
        cues.map { c -> rs.mapNotNull { r -> at(r, c.words, mine, done).firstOrNull()?.let { Found(c.label, r, it) } } }.filter { it.isNotEmpty() }.maxByOrNull { it.size }?.maxByOrNull { it.r.e.at }
    private fun heaviness(e: Entry) = e.felt.filter { it.name in heavy }.maxOfOrNull { it.intensity } ?: 0

    fun find(entries: List<Entry>, sleep: List<Sleep>, since: LocalDate = LocalDate.now().minusDays(31), edits: Map<String, String> = emptyMap()): List<Pattern> {
        fun List<Cue>.own() = filter { edits[it.label] != "" }
        fun own(label: String) = edits[label] ?: label
        val all = entries.sortedBy { it.at }
        val recent = all.filter { Insights.day(it).isAfter(since) }
        if (recent.isEmpty() && sleep.none { LocalDate.parse(it.day).isAfter(since) }) return emptyList()
        val base = recent.flatMap { it.felt.map { f -> f.name } }.groupingBy { it }.eachCount()
        val read = all.associate { it.id to Read(it) }
        fun Entry.read() = read.getValue(id)
        return triggers.mapIndexedNotNull { n, tr ->
            if (edits[tr.title] == "") return@mapIndexedNotNull null
            // «она не отвечает» is about somebody else by its nature
            val spots = recent.mapNotNull { e -> at(e.read(), tr.words, mine = n > 0).firstOrNull()?.let { e to it } }.toMap()
            val hit = recent.filter { it in spots || tr.sleepUnder != null && (SleepHeard.parse(it.text)?.first ?: 24) in 1 until tr.sleepUnder }
            val shortNights = tr.sleepUnder?.let { h -> sleep.filter { it.hours in 1 until h && LocalDate.parse(it.day).isAfter(since) } } ?: emptyList()
            // entries written on a day after a short night count too
            val afterShort = if (shortNights.isEmpty()) emptyList() else recent.filter { e -> shortNights.any { it.day == Insights.day(e).toString() } }
            val group = (hit + afterShort).distinctBy { it.id }
            val times = maxOf(hit.size, shortNights.size)
            if (times < 2) return@mapIndexedNotNull null
            val texts = group.map { it.read() }

            // the feeling that comes with it more often than usual
            val counts = group.flatMap { it.felt.map { f -> f.name } }.groupingBy { it }.eachCount()
            val feeling = counts.maxByOrNull { (n, c) -> c.toFloat() / group.size - (base[n] ?: 0).toFloat() / recent.size.coerceAtLeast(1) }?.takeIf { it.value >= 2 }?.key

            val thought = top(thoughts.own(), texts, mine = false)
            val action = top(actions.own(), texts, mine = true, done = true)
            // what helped: next to «легче» in the same or the neighbouring sentence, or the next entry within a day with a lighter mood
            val helps = mutableListOf<Found>()
            fun look(r: Read, lighter: Boolean) {
                // «легче не стало» is the opposite
                val relief = at(r, reliefMarks).filter { r.ws.getOrNull(it.last + 1)?.w != "не" }.map { r.sentence(it.first) }
                helpers.own().forEach { c ->
                    val spots = at(r, c.words, done = true)
                    val near = spots.firstOrNull { sp -> relief.any { kotlin.math.abs(it - r.sentence(sp.first)) <= 1 } }
                    if (near != null) helps += Found(c.label, r, near, said = true) else if (lighter && spots.isNotEmpty()) helps += Found(c.label, r, spots[0])
                }
            }
            group.forEach { e ->
                look(e.read(), false)
                val next = all.firstOrNull { it.at > e.at && it.at - e.at < 24 * 3600_000L }
                if (next != null && next !in group) look(next.read(), heaviness(next) + 15 < heaviness(e))
            }
            val helped = helps.groupBy { it.label }.values.maxByOrNull { l -> l.size + if (l.any { it.said }) 100 else 0 }?.let { l -> l.filter { it.said }.ifEmpty { l }.maxByOrNull { it.r.e.at } }

            val evening = group.count { Instant.ofEpochMilli(it.at).atZone(ZoneId.systemDefault()).hour >= 19 }
            val note = buildList {
                if (feeling != null && group.size >= 2) add("Чаще всего рядом: ${feeling.lowercase()}")
                if (group.size >= 3 && evening * 3 >= group.size * 2) add("обычно вечером")
            }.joinToString(", ").ifEmpty { null }

            Pattern(
                own(tr.title),
                if (tr.sleepUnder != null && shortNights.size >= hit.size) "Спал меньше ${tr.sleepUnder} часов" else own(tr.title),
                thought?.label?.let(::own) ?: tr.thought, action?.label?.let(::own) ?: tr.action, helped?.label?.let(::own) ?: tr.helped, times,
                feeling, listOf(true, thought != null, action != null, helped != null), note,
                listOf(spots.maxByOrNull { it.key.at }?.let { (e, sp) -> e.read().quote(sp) + ", " + Insights.shortDay(e) }, thought?.quote, action?.quote, helped?.quote), helped?.said == true,
            )
        }.sortedByDescending { it.times }
    }

    /** Everything the entries of the last three months say about the user, for «Обо мне». What they called wrong is left out. */
    fun facts(entries: List<Entry>, sleep: List<Sleep>, edits: Map<String, String> = emptyMap(), since: LocalDate = LocalDate.now().minusDays(92)): List<Fact> {
        val rs = entries.filter { Insights.day(it).isAfter(since) }.map { Read(it) }
        fun List<Cue>.met(kind: Fact.Kind, mine: Boolean, done: Boolean) = filter { edits[it.label] != "" }.mapNotNull { c ->
            val hits = rs.mapNotNull { r -> at(r, c.words, mine, done).firstOrNull()?.let { Found(c.label, r, it) } }
            hits.maxByOrNull { it.r.e.at }?.let { Fact(kind, c.label, edits[c.label] ?: c.label, hits.size, it.quote, c.label in edits) }
        }.sortedByDescending { it.times }
        // found without the user's wording, so that the keys are the original ones
        val chains = find(entries, sleep, since, edits.filterValues { it.isEmpty() })
        return chains.map { Fact(Fact.Kind.TRIGGER, it.title, edits[it.title] ?: it.title, it.times, it.from[0], it.title in edits) } +
            thoughts.met(Fact.Kind.THOUGHT, mine = false, done = false) + (actions + helpers).met(Fact.Kind.DOING, mine = true, done = true).sortedByDescending { it.times } +
            chains.filter { it.said }.groupBy { it.helped }.map { (h, l) -> Fact(Fact.Kind.HELPED, h, edits[h] ?: h, l.size, l[0].from[3], h in edits) }
    }

    fun timesWord(n: Int) = if (n % 10 in 2..4 && (n % 100 < 10 || n % 100 >= 20)) "раза" else "раз"
    fun timesLabel(n: Int): String = "$n ${timesWord(n)} за месяц"
}
