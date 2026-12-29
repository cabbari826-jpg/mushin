package app.mushin.data

import androidx.compose.ui.graphics.Color
import app.mushin.ui.theme.Mu

/**
 * Articles, quotes and exercises of the «Читать» tab, written for Mushin. The built-in set ships with the
 * app; more comes from content/library.json in the public repository (see [LibraryFeed]), so the shelf
 * grows without an app update. Quotes and the shelf order change every day.
 */
object Library {
    data class Article(val id: String, val title: String, val tag: String, val minutes: Int, val color: Color, val accent: Color, val feelings: Set<String>, val body: List<String>, val tryToday: String, val sources: List<Source> = emptyList())
    /** A page the article is based on; [urlEn] when the site has another language version. */
    data class Source(val site: String, val page: String, val url: String, val urlEn: String? = null)

    private val cciWorry = Source("Centre for Clinical Interventions", "Worry and Rumination: пособия", "https://www.cci.health.wa.gov.au/Resources/Looking-After-Yourself/Worry-and-Rumination")
    private val cciSleep = Source("Centre for Clinical Interventions", "Sleep: пособия", "https://www.cci.health.wa.gov.au/Resources/Looking-After-Yourself/Sleep")
    private val twuWorry = Source("This Way Up", "Worry and Rumination", "https://thiswayup.org.au/what-we-treat/worry-and-rumination")
    private val emmAnxiety = Source("NHS · Every Mind Matters", "Anxiety", "https://www.nhs.uk/every-mind-matters/mental-health-issues/anxiety/")
    private val emmSleep = Source("NHS · Every Mind Matters", "Sleep problems", "https://www.nhs.uk/every-mind-matters/mental-health-issues/sleep/")
    private val emmLowMood = Source("NHS · Every Mind Matters", "Low mood and depression", "https://www.nhs.uk/every-mind-matters/mental-health-issues/low-mood/")
    private val nhsTired = Source("NHS", "Tiredness and fatigue", "https://www.nhs.uk/symptoms/tiredness-and-fatigue/")
    private val nhsInsomnia = Source("NHS", "Insomnia", "https://www.nhs.uk/conditions/insomnia/")
    private val nhsGad = Source("NHS", "Generalised anxiety disorder", "https://www.nhs.uk/mental-health/conditions/generalised-anxiety-disorder-gad/")
    private val nimhDep = Source("NIMH", "Depression", "https://www.nimh.nih.gov/health/topics/depression")
    private val whoDep = Source("ВОЗ", "Депрессивное расстройство", "https://www.who.int/ru/news-room/fact-sheets/detail/depression", "https://www.who.int/news-room/fact-sheets/detail/depression")
    data class Quote(val text: String, val author: String, val book: String, val color: Color)
    data class Exercise(val id: String, val title: String, val meta: String, val color: Color, val speed: Float, val steps: List<String> = emptyList())

    val builtInArticles = listOf(
        Article(
            "waiting", "Почему ожидание выматывает сильнее плохих новостей", "Тревога", 6, Mu.Magenta, Color(0xFFDE82E8),
            setOf("Тревога", "Напряжение", "Страх"),
            listOf(
                "Плохая новость хотя бы закрывает вопрос. Ожидание оставляет его открытым, и мозг продолжает над ним работать: перебирает варианты, ищет подсказки, проверяет снова.",
                "Это не слабость характера. Неопределённость сама по себе сигнал «что-то не решено», и внимание тянется к нему, как язык к больному зубу.",
                "Попробуй заметить разницу между двумя видами мыслей. Одни приближают к решению: «что я могу сделать сейчас?». Другие ходят по кругу: «а что, если…». Вторые ощущаются как работа, но ничего не меняют.",
                "Когда замечаешь круг, назови его вслух или запиши: «я снова гадаю». Это не останавливает мысль, но даёт шаг в сторону от неё.",
                "Помогает и простое правило: выделить на размышления конкретное время, например 15 минут вечером. Если мысль приходит раньше, записать её и отложить до этого времени.",
                "И главное: неопределённость в чужих поступках нельзя закрыть изнутри своей головы. Её закрывает только действие: вопрос, разговор, решение. Или время.",
                "Если ожидание совпадает с тяжёлым периодом, сменой лечения или плохим сном, оно бьёт сильнее. Это стоит отметить в дневнике и обсудить с врачом.",
            ),
            "Запиши одну мысль, которая ходит по кругу, и рядом одно действие, которое реально в твоих руках.",
            listOf(cciWorry, emmAnxiety, twuWorry),
        ),
        Article(
            "tired", "Усталость или апатия: как отличить", "Энергия", 5, Mu.Green, Color(0xFF5FE09A),
            setOf("Усталость", "Апатия", "Сонливость", "Пустота"),
            listOf(
                "Снаружи они похожи: лежишь, ничего не делаешь, ничего не хочется. Но внутри это разные состояния, и помогает им разное.",
                "Усталость говорит «хочу, но нет сил». Если представить приятное дело, где-то внутри откликается интерес, просто тело не тянет. После сна, еды или отдыха становится легче.",
                "Апатия говорит «не хочу, и неважно». Даже приятное не откликается, отдых не заряжает, а утро не лучше вечера. Это чаще связано с настроением, чем с нагрузкой.",
                "Простая проверка: вспомни, что обычно радует, и спроси себя, хочется ли этого сейчас, если бы силы были. «Да» больше похоже на усталость, «всё равно» на апатию.",
                "Усталости помогает отдых без чувства вины. Апатии чаще помогает очень маленькое действие: выйти на пять минут, написать одному человеку, сделать одну мелочь. Интерес иногда приходит после действия, а не до него.",
                "Если апатия держится дольше двух недель, мешает работе и общению или приходят мысли, что ничего не имеет смысла, это повод рассказать врачу. В Mushin это будет видно по цветам дневника.",
            ),
            "Отметь сегодня в записи, что ближе: «нет сил» или «не хочется». Через неделю будет видно, что чаще.",
            listOf(nhsTired, emmLowMood, nimhDep, whoDep),
        ),
        Article(
            "sleep", "Сон при смене лечения: что обсудить с врачом", "Сон", 4, Mu.SoftBlue, Mu.SoftBlue,
            setOf("Сонливость", "Тревога", "Усталость"),
            listOf(
                "Когда меняют лечение, сон часто меняется первым. Кто-то засыпает хуже, кто-то спит больше обычного, кому-то снятся яркие сны. Обычно это временно, но говорить об этом стоит.",
                "Врачу важны не впечатления, а цифры: во сколько лёг, сколько примерно спал, сколько раз просыпался, как чувствовал себя утром. Именно это Mushin спрашивает по утрам.",
                "Запиши, когда именно начались изменения и совпало ли это с новой дозой или новым препаратом. Время приёма тоже важно: некоторые лекарства лучше пить утром, некоторые вечером, и это решает врач.",
                "Не меняй дозу и время приёма сам, даже если кажется, что дело в таблетках. Лучше принести на приём наблюдения за одну-две недели.",
                "Пока ждёшь приёма, помогают простые вещи: одно и то же время подъёма, меньше экрана за час до сна, без кофе после обеда.",
                "Если совсем не спишь несколько ночей подряд или появилось сильное беспокойство, не жди планового визита и свяжись с врачом раньше.",
            ),
            "Открой «К приёму у врача» и добавь вопрос про сон, пока помнишь.",
            listOf(emmSleep, nhsInsomnia, cciSleep),
        ),
        Article(
            "rumination", "Руминация: когда анализ перестаёт помогать", "Мысли", 8, Mu.Violet, Color(0xFFA894F4),
            setOf("Тревога", "Грусть", "Обида", "Напряжение", "Одиночество"),
            listOf(
                "Руминация это мысленная жвачка: одна и та же ситуация прокручивается снова и снова. Кажется, что ещё немного, и станет понятно. Но понятнее не становится.",
                "Отличить её от полезного анализа можно по результату. Анализ заканчивается выводом или решением. Руминация заканчивается усталостью и тем же вопросом, с которого началась.",
                "Ещё один признак: вопросы «почему». Почему он так сказал, почему я такой, почему это случилось. На них редко есть ответ. Вопросы «что» и «как» полезнее: что я могу сделать, как я хочу поступить.",
                "Руминация часто усиливается вечером, при плохом сне и в одиночестве. Если замечаешь это в дневнике, это не случайность, а паттерн, и с ним можно работать.",
                "Что помогает: переключение на дело, которое требует внимания (не телефон), движение, разговор с кем-то о другом. И отложенное время для мыслей, как в упражнении «Время для тревог».",
                "Не нужно бороться с мыслью или запрещать её. Достаточно заметить: «я снова кручу это» и мягко вернуть внимание туда, где ты сейчас.",
                "Если круги мыслей занимают большую часть дня или не дают спать, расскажи об этом врачу или психотерапевту. С этим работают, и это не слабость.",
            ),
            "Когда заметишь круг, задай себе один вопрос: «что я могу сделать с этим сегодня?». Если ничего, отложи мысль до вечера.",
            listOf(cciWorry, twuWorry, nhsGad),
        ),
    )

    val builtInQuotes = listOf(
        Quote("Есть многое, что пугает нас больше, чем мучит, и воображение страдает чаще, чем действительность", "Сенека", "Письма к Луцилию, XIII", Mu.Magenta),
        Quote("Если тебя огорчает что-то внешнее, то не оно тебе досаждает, а твоё суждение о нём", "Марк Аврелий", "Наедине с собой, VIII", Mu.Blue),
        Quote("Волны не остановить, но можно научиться сёрфингу", "Джон Кабат-Зинн", "Куда бы ты ни шёл, ты уже там", Mu.Green),
        Quote("У человека можно отнять всё, кроме последней свободы: выбирать своё отношение к обстоятельствам", "Виктор Франкл", "Сказать жизни «Да!»", Mu.Yellow),
    )

    val builtInExercises = listOf(
        Exercise("worries", "Время для тревог", "15 минут вечером · тревога, руминация", Mu.Magenta, 7f),
        Exercise("breath", "Дыхание с каплей", "2 минуты · когда накрывает", Mu.Blue, 6f),
        Exercise(
            "thought", "Мысль и одно действие", "5 минут · когда крутятся мысли", Mu.Yellow, 8f,
            listOf(
                "Запиши мысль, которая крутится, одной фразой. Без объяснений.",
                "Спроси себя: это вопрос, на который можно ответить действием, или вопрос «а что, если»?",
                "Если действием: выбери одно, самое маленькое, что реально сделать сегодня или завтра. Запиши его.",
                "Если «а что, если»: напиши рядом «это догадка, а не факт». Отложи до вечернего времени для тревог.",
                "Сделай действие или отложи мысль. Не обязательно чувствовать облегчение сразу.",
            ),
        ),
        Exercise(
            "night", "Отложить сообщение до утра", "задание на неделю · ночью", Mu.Green, 5.5f,
            listOf(
                "Ночью эмоции громче, а сомнения кажутся фактами. Решения, принятые в два часа ночи, утром часто хочется отменить.",
                "Если хочется написать важное сообщение ночью, напиши его в заметки, а не в мессенджер.",
                "Утром перечитай. Если всё ещё хочется отправить, отправь. Если нет, ты ничего не потерял.",
                "Отмечай в дневнике, сколько раз за неделю удалось отложить. Без счётчиков и оценок, просто для себя.",
            ),
        ),
    )

    private val extra = androidx.compose.runtime.mutableStateOf(LibraryFeed.Shelf())
    /** Built-in plus downloaded; a downloaded item with the same id replaces the built-in one. */
    val articles: List<Article> get() = merge(builtInArticles, extra.value.articles) { it.id }
    val quotes: List<Quote> get() = merge(builtInQuotes, extra.value.quotes) { it.text }
    val exercises: List<Exercise> get() = merge(builtInExercises, extra.value.exercises) { it.id }
    fun setExtra(s: LibraryFeed.Shelf) { extra.value = s }
    private fun <T> merge(a: List<T>, b: List<T>, key: (T) -> String): List<T> { val ids = b.map(key).toSet(); return a.filter { key(it) !in ids } + b }

    /** Turns a list by the day of the year, so each day starts somewhere else. */
    fun <T> ofDay(list: List<T>, day: java.time.LocalDate = java.time.LocalDate.now()): List<T> =
        if (list.isEmpty()) list else { val k = day.dayOfYear % list.size; list.drop(k) + list.take(k) }

    /** The article that fits today: the most frequent feeling of the last few days; with no clue, a different one each day. */
    fun forToday(entries: List<Entry>, day: java.time.LocalDate = java.time.LocalDate.now()): Article {
        val recent = entries.take(8).flatMap { it.felt }.groupingBy { it.name }.eachCount()
        val shelf = ofDay(articles, day)
        return shelf.maxByOrNull { a -> a.feelings.sumOf { recent[it] ?: 0 } }?.takeIf { a -> a.feelings.any { (recent[it] ?: 0) > 0 } } ?: shelf[0]
    }
}
