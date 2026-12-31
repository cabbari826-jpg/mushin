package app.mushin.data

import androidx.compose.ui.graphics.Color
import app.mushin.ui.theme.Mu
import java.time.LocalDate

/**
 * Prototype screen 10 «Что я замечаю». No questionnaire: the app looks in the entries for topics a
 * doctor usually asks about (sleep, energy, interest, mood, self-view, focus), shows the words it
 * used, lets the user dismiss wrong matches, and gives an approximate level. A signal, not a diagnosis.
 */
object Signals {
    data class Theme(val name: String, val color: Color, val stems: List<String>)
    data class Quote(val entryId: Long, val day: LocalDate, val text: String, val hit: IntRange)
    data class Found(val theme: Theme, val quotes: List<Quote>)
    data class Report(val entries: Int, val found: List<Found>, val level: Int, val before: Int?, val risk: Quote?, val extras: List<Pair<Extra, Found>> = emptyList(), val observeLeft: Int = 0) {
        val overload: Found? get() = extras.firstOrNull { it.first.theme.name == "Перегрузка и общение" }?.second
    }

    /**
     * Quiet extra cards, outside the level and without scores: topics that screening scales ask
     * about (GAD-7, ISI, ASRS and others), found in the user's own words. A card appears only when
     * the topic comes up in at least [min] entries within [days]; the user can dismiss matches.
     */
    data class Extra(val theme: Theme, val min: Int, val days: Long, val intro: String, val note: String, val advice: String, val urgent: Boolean = false)

    val extraThemes = listOf(
        Extra(Theme("Подъём настроения", Mu.Orange, listOf(
            "почти не спал, но", "не хочется спать", "спать не хочется", "спать не нужно", "энергии через край", "энергия бьет ключом", "энергии много",
            "мысли скачут", "мысли несутся", "мысли летят", "не могу остановиться", "говорю без остановки", "столько идей", "куча идей", "миллион идей",
            "потратил кучу денег", "потратила кучу денег", "накупил", "накупила", "импульсивно", "все могу", "я все могу", "я гений", "как на крыльях",
            "racing thoughts", "no need for sleep", "don't need sleep", "full of energy", "spent a lot of money",
        )), 2, 14,
            "Несколько раз было много энергии и быстрых мыслей, иногда при малом сне. Это может быть просто хороший период. Но при смене лечения такой подъём важно показать врачу.",
            "Не откладывай до планового приёма: напиши или позвони врачу и расскажи, что заметил.",
            "Пока стоит беречь сон и не принимать больших решений, особенно про деньги, пару дней.", urgent = true),
        Extra(Theme("Тревога", Mu.Magenta, listOf(
            "не могу расслабиться", "не могу успокоиться", "постоянно волнуюсь", "все время волнуюсь", "переживаю из-за всего", "волнуюсь из-за всего",
            "накручиваю", "на взводе", "места себе не нахожу", "все время тревожно", "постоянно тревожно", "раздражаюсь по мелочам",
            "боюсь, что случится", "боюсь что случится", "что-то плохое случится", "can't relax", "worried all the time", "on edge", "something bad will happen",
        )), 3, 14,
            "В записях часто звучит, что трудно расслабиться и тревога не отпускает.",
            "Это темы, о которых спрашивает опросник GAD-7. Его можно пройти с врачом, это займёт пару минут.",
            "Пока может помочь «Время для тревог» во вкладке «Читать» и дыхание с длинным выдохом."),
        Extra(Theme("Бессонница", Mu.Blue, listOf(
            "не могу уснуть", "не мог уснуть", "не могла уснуть", "долго не мог уснуть", "долго не могла уснуть", "не могу заснуть", "не мог заснуть",
            "проснулся в 4", "проснулся в 5", "проснулась в 4", "проснулась в 5", "просыпаюсь рано", "просыпаюсь ночью", "просыпался ночью", "просыпалась ночью",
            "разбит с утра", "разбита с утра", "весь день сонный", "весь день сонная", "can't sleep", "couldn't sleep", "woke up at 4", "woke up at 5",
        )), 3, 14,
            "Несколько раз в записях было, что трудно уснуть, сон прерывается или утром нет сил.",
            "Это темы опросника ISI про бессонницу. Его тоже проходят с врачом. Ещё полезно взять на приём данные сна из Mushin.",
            "Пока: вставать в одно и то же время и не лежать в кровати без сна дольше 20 минут."),
        Extra(Theme("Выгорание", Mu.Red, listOf(
            "ненавижу работу", "бесит работа", "работа бесит", "работа бессмысленна", "все бессмысленно", "выгорел", "выгорела", "выгорание", "опустошен", "опустошена",
            "пофиг на работу", "не хочу идти на работу", "не хочу на работу", "работаю на автомате", "burnout", "burned out", "burnt out", "hate my job",
        )), 3, 30,
            "Часто звучит усталость от работы, пустота или ощущение, что всё бессмысленно.",
            "Выгорание и депрессия похожи и часто идут вместе. Стоит рассказать об этом врачу, особенно если пустота не только про работу.",
            "Пока: отметить, после чего хоть немного легче, и оставить на это время в неделе."),
        Extra(Theme("Внимание", Mu.Yellow, listOf(
            "всё забываю", "все забываю", "опять забыл", "опять забыла", "бросил на середине", "бросила на середине", "не могу сосредоточиться", "не могу сосредоточится",
            "постоянно отвлекаюсь", "все время отвлекаюсь", "прокрастин", "не могу начать", "потерял ключи", "потеряла ключи", "опять опоздал", "опять опоздала",
            "can't focus", "keep forgetting", "procrastinat", "can't get started",
        )), 4, 30,
            "Несколько раз было, что трудно сосредоточиться, начать дело или ничего не забыть.",
            "Так бывает при депрессии, тревоге и недосыпе. Если это с тобой с детства, можно спросить врача про опросник ASRS.",
            "Пока: делить дела на куски по 15 минут и записывать всё сразу, не держа в голове."),
        Extra(Theme("Перегрузка и общение", Color(0xFF4FD1C5), listOf(
            "слишком громко", "громкие звуки", "от шума", "шум бесит", "шум раздражает", "яркий свет", "свет бесит", "перегруз", "сенсорная перегрузка",
            "слишком много людей", "много людей вокруг", "в толпе", "толпа",
            "устал от людей", "устала от людей", "устал от общения", "устала от общения", "нет сил на людей", "не хочу ни с кем говорить",
            "не хочу ни с кем разговаривать", "притворяться нормальным", "притворяюсь нормальным", "маскир", "не понимаю намек", "не понял намек",
            "не поняла намек", "светские разговоры", "неловко в компании", "социальная батарейка", "батарейка села",
            "планы поменялись", "поменяли планы", "изменили планы", "выбило из колеи", "сбился режим", "все не по плану", "без предупреждения",
            "шатдаун", "мелтдаун",
            "too loud", "too many people", "overstimulated", "sensory overload", "masking", "social battery", "socially drained", "plans changed", "meltdown",
        )), 3, 92,
            "За 3 месяца ты несколько раз писал, что устаёшь от шума, людей или смены планов. Так бывает при усталости и тревоге. А если это знакомо тебе с детства, такие черты иногда связаны с аутичным спектром.",
            "Это не тест и не диагноз. Узнать точнее можно только со специалистом, например пройти с ним опросник RAADS-R.",
            "Пока можно: оставлять тихое время после людных мест, держать под рукой наушники, говорить близким, когда «батарейка» села."),
    )
    val overload get() = extraThemes.last().theme
    /** The extra cards wait until the app has listened for this long and has enough entries (his rule). Safety never waits. */
    const val observeDays = 14
    const val observeEntries = 8
    const val overloadMin = 3

    val levels = listOf("почти нет", "лёгкие", "умеренные", "сильные")
    val levelColors = listOf(Mu.Green, Mu.Yellow, Mu.Orange, Color(0xFFF55549))

    val themes = listOf(
        Theme("Сон", Mu.Blue, listOf("не спал", "не спала", "не выспал", "не могу уснуть", "не мог уснуть", "не могла уснуть", "не могу заснуть", "не мог заснуть", "полночи", "бессонниц", "спал часа", "спал часов", "спала часов", "проснулся в", "просыпаюсь ночью", "просыпался ночью", "кошмар", "сплю по", "пересып", "сплю весь день", "insomnia", "can't sleep", "couldn't sleep")),
        Theme("Силы", Mu.Green, listOf("разбит", "нет сил", "сил нет", "без сил", "устал", "устала", "вымотан", "выжат", "истощ", "тяжело встать", "еле встал", "еле встала", "сдох", "exhausted", "no energy", "drained")),
        Theme("Интерес к делам", Mu.Yellow, listOf("не радует", "не радуют", "ничего не хочется", "ничего не хочу", "неинтересно", "не интересно", "лень", "похуй", "пофиг", "все равно", "не хочется ничего", "забросил", "забросила", "don't care", "no interest")),
        Theme("Настроение", Mu.Violet, listOf("пустота", "пусто", "грустно", "тоскл", "тоска", "плакал", "плакала", "плачу", "хреново", "плохо на душе", "уныни", "безнадеж", "депресс", "sad", "empty", "hopeless")),
        Theme("Мысли о себе", Mu.Orange, listOf("сам виноват", "сама виновата", "я виноват", "я виновата", "сам всё испортил", "сама всё испортила", "все испортил", "ненавижу себя", "я никчем", "я ничтожеств", "я неудачник", "я хуже всех", "я тупой", "я тупая", "стыдно за себя", "я обуза", "i hate myself", "my fault", "i'm worthless")),
        Theme("Концентрация", Mu.Magenta, listOf("не мог сосредоточ", "не могу сосредоточ", "не могла сосредоточ", "не могу сконцентр", "не мог сконцентр", "рассеян", "все забываю", "туплю", "голова не варит", "не соображаю", "can't focus", "can't concentrate")),
    )
    private val riskPhrases = listOf(
        "не хочу жить", "не хочется жить", "жить не хочется", "жить не хочу", "покончить с собой", "покончить со всем", "убить себя", "суицид", "самоубий",
        "лучше бы меня не было", "лучше бы я умер", "лучше бы я умерла", "хочу умереть", "не вижу смысла жить", "уйти из жизни", "порезать себя", "резать себя",
        "хочу исчезнуть", "устал жить", "устала жить", "не проснуться бы", "лучше не просыпаться", "всем будет лучше без меня", "навредить себе",
        "want to die", "kill myself", "end it all", "suicid", "don't want to live", "hurt myself", "better off without me",
    )

    /** True when a just-written text has words about not wanting to live or self-harm. */
    fun isRisk(text: String): Boolean = find(Entry(0, 0, text, emptyList()), riskPhrases, sure = false) != null

    private fun norm(s: String) = s.lowercase().replace('ё', 'е')

    /**
     * The first of [stems] in the entry. With [sure], a phrase the entry denies («совсем не устал», «тоски нет»)
     * or leaves in doubt doesn't count. Words about not wanting to live are searched without it: there it is
     * better to offer help once too often.
     */
    private fun find(e: Entry, stems: List<String>, sure: Boolean = true): IntRange? {
        // word positions must match the original, which still has its capitals
        val raw = e.text + e.notes.joinToString("") { " " + it.text }
        val t = norm(e.text + e.notes.joinToString("") { " " + it.text })
        // most phrases are not in the entry at all: split it into words only when one is
        val ws by lazy(LazyThreadSafetyMode.NONE) { if (sure) Polarity.words(if (raw.length == t.length) raw else t) else emptyList() }
        for (st in stems) {
            var i = t.indexOf(st)
            while (i >= 0) {
                if (i == 0 || !t[i - 1].isLetter()) {
                    var end = i + st.length
                    while (end < t.length && t[end].isLetter()) end++
                    val a = ws.indexOfFirst { i in it.range }; val b = ws.indexOfFirst { end - 1 in it.range }
                    if (!sure || a < 0 || b < a || Polarity.presence(ws, a..b) == Polarity.Presence.PRESENT && Whose.owner(ws, a..b) == Whose.Owner.MINE) if (!(sure && (st == "нет сил" || st == "сил нет") && patience(t, end))) return i until end
                }
                i = t.indexOf(st, i + 1)
            }
        }
        return null
    }

    /** «нет сил терпеть», «нет сил больше это слушать»: about patience with something, not about energy. */
    private fun patience(t: String, end: Int): Boolean {
        val next = t.substring(end).split(Regex("[.,;:!?()\\n]"), 2)[0].split(' ').filter { it.isNotBlank() }.take(3)
        return next.any { w -> listOf("терпеть", "выносить", "выдержать", "выдерживать", "слушать", "слышать", "ждать", "спорить", "доказывать", "смотреть", "видеть").any { w == it } }
    }

    private fun score(es: List<Entry>, dismissed: Set<String>): Float {
        if (es.isEmpty()) return 0f
        val perEntry = es.map { e -> themes.count { th -> "${th.name}|${e.id}" !in dismissed && find(e, th.stems) != null } }.average().toFloat()
        val dark = setOf("Грусть", "Пустота", "Апатия", "Усталость", "Тревога", "Одиночество", "Страх")
        val heavy = es.map { e -> e.felt.filter { it.name in dark }.maxOfOrNull { it.intensity } ?: 0 }.average().toFloat() / 100f
        return perEntry + heavy * 1.5f
    }

    private fun levelOf(s: Float) = when { s < .6f -> 0; s < 1.3f -> 1; s < 2.2f -> 2; else -> 3 }

    fun report(all: List<Entry>, dismissed: Set<String>, days: Long = 14, today: LocalDate = LocalDate.now()): Report {
        val since = today.minusDays(days)
        val es = all.filter { Insights.day(it).isAfter(since) }
        val prev = all.filter { Insights.day(it).let { d -> d.isAfter(since.minusDays(days)) && !d.isAfter(since) } }
        val found = themes.map { th ->
            Found(th, es.mapNotNull { e -> if ("${th.name}|${e.id}" in dismissed) null else find(e, th.stems)?.let { Quote(e.id, Insights.day(e), e.text + e.notes.joinToString("") { " " + it.text }, it) } })
        }.filter { it.quotes.isNotEmpty() }.sortedByDescending { it.quotes.size }
        val risk = es.firstNotNullOfOrNull { e -> find(e, riskPhrases, sure = false)?.let { Quote(e.id, Insights.day(e), e.text, it) } }
        var level = levelOf(score(es, dismissed))
        if (risk != null) level = 3
        val first = all.minOfOrNull { Insights.day(it) }
        val watched = first?.let { (today.toEpochDay() - it.toEpochDay()).toInt() } ?: 0
        val ready = watched >= observeDays && all.size >= observeEntries
        val left = if (ready) 0 else maxOf(observeDays - watched, 1)
        val extras = if (!ready) emptyList() else extraThemes.mapNotNull { x ->
            val win = all.filter { Insights.day(it).isAfter(today.minusDays(x.days)) }
            val f = Found(x.theme, win.mapNotNull { e -> if ("${x.theme.name}|${e.id}" in dismissed) null else find(e, x.theme.stems)?.let { Quote(e.id, Insights.day(e), e.text + e.notes.joinToString("") { " " + it.text }, it) } })
            if (f.quotes.size >= x.min) x to f else null
        }
        return Report(es.size, found, level, if (prev.size >= 3) levelOf(score(prev, dismissed)) else null, risk, extras, left)
    }

    fun recordsLabel(n: Int) = n.toString() + " " + when { n % 10 == 1 && n % 100 != 11 -> "записи"; else -> "записям" }
}
