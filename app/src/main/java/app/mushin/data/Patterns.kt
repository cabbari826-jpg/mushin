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
)

/**
 * Finds recurring chains in the entries, on the phone. For each trigger it counts the entries that
 * mention it (and nights of short sleep), then looks in those entries for the feeling that comes
 * with it more often than usual, thoughts and actions from a small catalogue, and what helped:
 * words in the same entry after «легче / помогло», or in the next entry within a day when the
 * heavy feeling went down. The first trigger comes from the owner's own behaviour (waiting for a
 * reply → rumination).
 */
object Patterns {
    private class Trigger(val title: String, val words: List<String>, val thought: String, val action: String, val helped: String, val sleepUnder: Int? = null)
    private data class Cue(val label: String, val words: List<String>)

    private val triggers = listOf(
        Trigger("Долгое ожидание ответа", listOf("ждал ответа", "жду ответа", "ждала ответа", "не отвечает", "не ответил", "не ответила", "не отвечают", "проверял телефон", "проверяю телефон", "сообщение так и не", "в игноре", "игнорит", "прочитал и не", "прочитала и не", "left on read", "ghosted", "no reply"),
            "«Со мной что-то не так»", "Пишу длинное сообщение ночью", "Отложить до утра, заняться делом"),
        Trigger("Короткий сон", listOf("не выспал", "спал часа", "спал часов", "спала часов", "спал мало", "спала мало", "бессонниц", "не мог уснуть", "не могу уснуть", "не могла уснуть", "полночи"),
            "«Сегодня ничего не получится»", "Лежу и листаю телефон", "Душ и короткая прогулка", sleepUnder = 6),
        Trigger("Завал на работе", listOf("завал", "дедлайн", "на работе", "начальниц", "начальник", "запара", "аврал", "отчет", "созвон", "work", "deadline", "boss"),
            "«Я не успею»", "Сижу допоздна, забываю поесть", "Список дел и перерыв на 10 минут"),
        Trigger("Одинокий вечер", listOf("одинок", "не с кем", "некому написать", "никто не пишет", "один дома", "одна дома", "скучно вечером", "lonely", "alone"),
            "«Я никому не нужен»", "Листаю ленту часами", "Написать другу, выйти пройтись"),
        Trigger("Ссора или напряжённый разговор", listOf("поругал", "поссор", "ссора", "конфликт", "наорал", "накричал", "обидел", "обидела", "спорили", "argue", "fight"),
            "«Я всё испортил»", "Прокручиваю разговор снова и снова", "Выждать и поговорить спокойно"),
        Trigger("Здоровье и лечение", listOf("лекарств", "таблетк", "дозу", "дозировк", "побочк", "врач", "психиатр", "анализ", "болит", "заболел", "заболела", "температур"),
            "«А вдруг это не пройдёт»", "Ищу симптомы в интернете", "Записать вопрос врачу"),
        Trigger("Деньги", listOf("денег", "деньги", "зарплат", "долг", "кредит", "оплатить", "money", "rent"),
            "«Не вытяну»", "Откладываю и не смотрю на счета", "Расписать траты на неделю"),
    )

    private val thoughts = listOf(
        Cue("«А что, если…»", listOf("а что если", "что если", "а вдруг", "вдруг", "what if")),
        Cue("«Со мной что-то не так»", listOf("со мной что-то не так", "что со мной не так", "я какой-то не такой", "я не такой")),
        Cue("«Я виноват»", listOf("я виноват", "я виновата", "сам виноват", "сама виновата", "моя вина", "испортил", "испортила", "my fault")),
        Cue("«Я никому не нужен»", listOf("никому не нужен", "никому не нужна", "никому не интересн", "всем плевать", "всем пофиг")),
        Cue("«Он(а) обо мне плохо думает»", listOf("он думает", "она думает", "наверное думает", "решил что я", "решила что я", "подумает что", "подумают что")),
        Cue("«Всегда так / никогда не получится»", listOf("всегда так", "никогда не", "ничего не получится", "опять всё", "как всегда")),
        Cue("«Я не справлюсь»", listOf("не справлюсь", "не успею", "не вытяну", "не смогу", "провалю")),
    )
    private val actions = listOf(
        Cue("Проверяю телефон снова и снова", listOf("проверяю телефон", "проверял телефон", "проверяла телефон", "смотрю в телефон", "обновляю чат", "захожу проверить")),
        Cue("Пишу длинные сообщения ночью", listOf("написал длинн", "написала длинн", "длинное сообщение", "письмо ночью", "написал ночью", "написала ночью")),
        Cue("Листаю ленту, залипаю", listOf("листаю", "листал", "залип", "скроллю", "скроллил", "тикток", "рилсы", "ютуб")),
        Cue("Лежу и ничего не делаю", listOf("лежу", "лежал", "лежала", "валялся", "валялась", "не встаю")),
        Cue("Прокручиваю в голове", listOf("прокручиваю", "кручу в голове", "крутится в голове", "думаю об этом", "не могу перестать думать", "гоняю мысли")),
        Cue("Сижу допоздна", listOf("до ночи", "допоздна", "до утра", "до трех", "до двух")),
        Cue("Не ем или заедаю", listOf("не ел", "не ела", "забыл поесть", "забыла поесть", "заедаю", "переел", "переела")),
        Cue("Избегаю, откладываю", listOf("откладываю", "отложил", "избегаю", "не открываю", "не отвечаю никому")),
    )
    private val helpers = listOf(
        Cue("Прогулка", listOf("прогулк", "погулял", "погуляла", "гулял", "гуляла", "вышел пройтись", "вышла пройтись", "walk")),
        Cue("Игры с друзьями", listOf("поиграл", "поиграла", "играли", "катку", "каточк", "в доту", "в кс", "gaming")),
        Cue("Разговор с близким", listOf("поговорил", "поговорила", "созвонился", "созвонилась", "с другом", "с подругой", "с друзьями", "с мамой", "talked")),
        Cue("Сон или отдых", listOf("поспал", "поспала", "выспался", "выспалась", "вздремнул", "отдохнул", "отдохнула")),
        Cue("Спорт", listOf("спорт", "зал", "тренировк", "пробежк", "бегал", "бегала", "качал", "gym")),
        Cue("Душ или ванна", listOf("душ", "ванн")),
        Cue("Музыка", listOf("музык", "послушал", "послушала", "плейлист")),
        Cue("Дыхание", listOf("подышал", "подышала", "дыхани", "дышал")),
        Cue("Отложить до утра", listOf("отложил до утра", "отложила до утра", "решил подождать", "решила подождать", "утром напишу")),
        Cue("Список дел", listOf("список дел", "расписал", "расписала", "по пунктам", "план на")),
    )
    private val reliefMarks = listOf("легче", "полегчало", "помогло", "отпустило", "стало лучше", "успокоил", "успокоилась", "better", "helped")
    private val heavy = setOf("Тревога", "Страх", "Напряжение", "Грусть", "Пустота", "Одиночество", "Злость", "Раздражение", "Обида", "Апатия", "Усталость")

    private fun text(e: Entry) = (e.text + " " + e.notes.joinToString(" ") { it.text }).lowercase().replace('ё', 'е')
    private fun has(t: String, w: List<String>) = w.any { t.contains(it) }
    private fun top(cues: List<Cue>, texts: List<String>): Pair<String, Int>? =
        cues.map { c -> c.label to texts.count { has(it, c.words) } }.filter { it.second > 0 }.maxByOrNull { it.second }
    private fun heaviness(e: Entry) = e.felt.filter { it.name in heavy }.maxOfOrNull { it.intensity } ?: 0

    fun find(entries: List<Entry>, sleep: List<Sleep>, since: LocalDate = LocalDate.now().minusDays(31)): List<Pattern> {
        val all = entries.sortedBy { it.at }
        val recent = all.filter { Insights.day(it).isAfter(since) }
        if (recent.isEmpty() && sleep.none { LocalDate.parse(it.day).isAfter(since) }) return emptyList()
        val base = recent.flatMap { it.felt.map { f -> f.name } }.groupingBy { it }.eachCount()
        return triggers.mapNotNull { tr ->
            val hit = recent.filter { has(text(it), tr.words) }
            val shortNights = tr.sleepUnder?.let { h -> sleep.filter { it.hours in 1 until h && LocalDate.parse(it.day).isAfter(since) } } ?: emptyList()
            // entries written on a day after a short night count too
            val afterShort = if (shortNights.isEmpty()) emptyList() else recent.filter { e -> shortNights.any { it.day == Insights.day(e).toString() } }
            val group = (hit + afterShort).distinctBy { it.id }
            val times = maxOf(hit.size, shortNights.size)
            if (times < 2) return@mapNotNull null
            val texts = group.map(::text)

            // the feeling that comes with it more often than usual
            val counts = group.flatMap { it.felt.map { f -> f.name } }.groupingBy { it }.eachCount()
            val feeling = counts.maxByOrNull { (n, c) -> c.toFloat() / group.size - (base[n] ?: 0).toFloat() / recent.size.coerceAtLeast(1) }?.key

            val thought = top(thoughts, texts)
            val action = top(actions, texts)
            // what helped: in the same entry next to «легче», or the next entry within a day with a lighter mood
            val helpedTexts = mutableListOf<String>()
            group.forEach { e ->
                val t = text(e)
                if (has(t, reliefMarks)) helpedTexts += t
                val next = all.firstOrNull { it.at > e.at && it.at - e.at < 24 * 3600_000L }
                if (next != null && (heaviness(next) + 15 < heaviness(e) || next.felt.any { it.name == "Облегчение" || it.name == "Спокойствие" })) helpedTexts += text(next)
            }
            val helped = top(helpers, helpedTexts)

            val evening = group.count { Instant.ofEpochMilli(it.at).atZone(ZoneId.systemDefault()).hour >= 19 }
            val note = buildList {
                if (feeling != null && group.size >= 2) add("Чаще всего рядом: ${feeling.lowercase()}")
                if (group.size >= 3 && evening * 3 >= group.size * 2) add("обычно вечером")
            }.joinToString(", ").ifEmpty { null }

            Pattern(
                tr.title,
                if (tr.sleepUnder != null && shortNights.size >= hit.size) "Спал меньше ${tr.sleepUnder} часов" else tr.title,
                thought?.first ?: tr.thought, action?.first ?: tr.action, helped?.first ?: tr.helped, times,
                feeling, listOf(true, thought != null, action != null, helped != null), note,
            )
        }.sortedByDescending { it.times }
    }

    fun timesLabel(n: Int): String {
        val w = if (n % 10 in 2..4 && (n % 100 < 10 || n % 100 >= 20)) "раза" else "раз"
        return "$n $w за месяц"
    }
}
