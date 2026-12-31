package app.mushin.data

/** Words that stand in any entry whatever the mood: the learning must not tie feelings to them. */
object Common {
    private val stems: Set<String> = """
        быть был была было были буду будет будут будем будешь будете будучи есть нету стал стала стало стать становится
        этот эта это эти этого этому этой этим этих тот того тому тем той теми тех такой такая такое такие такого так там тут здесь туда сюда
        который которая которое которые которого которой которых свой своя своё свои своего своей своих своим самый самая самое самые сам сама само сами самого
        весь вся всё все всего всем всеми всех всегда иногда никогда часто редко обычно обычный обычная снова опять раньше ранее позже потом теперь сейчас сегодня вчера завтра завтрашний вчерашний
        меня мне мной мною тебя тебе тобой него нему ним ними неё ней нею них его её их они она оно нас нам нами вас вам вами себя себе собой мой моя моё мои моего моей моих моим твой твоя твои наш наши ваш
        кто что чем чего чему кого кому кем какой какая какое какие какого каких как-то какой-то какая-то какое-то какие-то какие-нибудь что-то что-нибудь кто-то где-то где когда куда откуда зачем почему сколько
        потому поэтому чтобы чтоб хотя хоть если либо или также тоже даже уже ещё только лишь именно вообще вроде будто как словно типа короче просто ведь разве может можно нужно надо должен должна пока пусть
        наверное наверно видимо кажется казаться возможно конечно действительно правда реально точно точнее скорее примерно почти около совсем довольно весьма особо особенно целом общем
        для без через после перед между около вместо кроме против вопреки сверху внутри вокруг из-за из-под насчёт про при над под
        один одна одно два две три раз раза пару пара несколько много мало больше меньше более менее другой другая другое другие другого каждый любой некоторый некоторые остальной остальное разный
        день дня дни дней утро утра утром вечер вечера вечером ночь ночью час часа часов минута время времени неделя месяц год декабря января
        делать делаю делал делала сделал сделать дело дела деле говорить говорю говорил говорит сказать сказал сказала спросил ответил ответ ответы хотеть хочу хочет хочется хотел мочь могу могут может мог могла
        идти иду пошёл пошла пойти поехал приехал ехать еду прийти пришёл пришла видеть вижу видел смотреть смотрю знать знаю узнать понимать понимаю понял думать думаю думал подумать начать начал началось
        чувствовать чувствую чувствовал чувство чувства ощущение ощущения ощущать ощущаю состояние настроение эмоция эмоции мысль мысли мыслей мыслями идея идеи голова голове вопрос вопросы человек люди людей вещь момент моменты стоит стоить получается получилось появилось
        this that these those what when where which while with without from into about after before again always never sometimes today yesterday tomorrow very much more most some other just only even also than then them they their there here have been being were will would could should must might your mine ourselves myself himself herself because though really quite maybe perhaps thing things time times days week month going went come came make made feel feeling feelings felt think thought know said tell told want wanted
    """.split(Regex("\\s+")).filter { it.isNotEmpty() }.map { it.lowercase().replace('ё', 'е') }.flatMap { listOf(it, Detector.stemOf(it)) }.toSet()

    /** [stem] of a word that carries no feeling of its own. */
    fun has(stem: String) = stem in stems

    /** Can a stem or a pair of stems be tied to a feeling: every part but «не» has to say something. */
    fun linkable(words: String): Boolean {
        val parts = words.split(' ').filter { it !in Lexicon.negations }
        return parts.isNotEmpty() && parts.none(::has)
    }

    /** An entry with almost no words but many feelings: its words can't explain them. */
    fun bare(words: List<String>, feelings: Int) = feelings >= 3 && words.count { it.length >= 4 && !has(Detector.stemOf(it)) } < 3
}
