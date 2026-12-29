package app.mushin.data

/**
 * Is the thing a word names there, or not? «Тревоги нет», «нет тревожных мыслей», «отсутствуют тревожные мысли»
 * and «тревога прошла» say the same: no anxiety. «Хороший аппетит» and «аппетит хороший» are the same too, and
 * «аппетит отсутствует» is a complaint, because appetite is a resource and anxiety is a symptom. One reading for
 * the drops, for «Что я замечаю» and for the doctor's sheet. Modifiers are looked for on both sides, a few words
 * away, inside the same part of the sentence. When the words can be read two ways the answer is UNSURE.
 */
object Polarity {
    enum class Presence { PRESENT, ABSENT, UNSURE }
    /** State of a resource (appetite, strength, mood): enough of it, too little, or not clear. */
    enum class State { GOOD, POOR }

    /** A word with the text between it and the word before. */
    class Word(val w: String, val range: IntRange, val gap: String, val cap: Boolean = false)

    fun words(text: String, normal: (String) -> String = { it.lowercase().replace('ё', 'е').replace('’', '\'') }): List<Word> {
        var end = 0
        return Regex("[\\p{L}'’]+(?:-[\\p{L}'’]+)*").findAll(text).map { m -> Word(normal(m.value), m.range, text.substring(end, m.range.first), m.value[0].isUpperCase()).also { end = m.range.last + 1 } }.toList()
    }

    private val split = setOf("но", "а", "зато", "однако", "хотя", "but", "though")
    private fun List<Word>.breaks(i: Int) = i in indices && (this[i].gap.any { it in ".,;:!?\n()…—–" } || this[i].gap.contains(" - ") || this[i].w in split)

    /** A new part of the sentence starts at word [i]. */
    internal fun edge(ws: List<Word>, i: Int) = ws.breaks(i)

    // words that take a thing away
    private val none = setOf("нет", "нету", "без", "ни", "никакой", "никакого", "никаких", "ничего", "неа", "no", "not", "never", "without", "don't", "didn't", "isn't", "wasn't", "dont", "didnt", "isnt", "wasnt", "nothing", "doesn't", "aren't", "weren't")
    private val english = setOf("no", "not", "never", "without", "don't", "didn't", "isn't", "wasn't", "dont", "didnt", "isnt", "wasnt", "nothing", "doesn't", "aren't", "weren't")
    private fun lacks(w: String) = w.startsWith("отсутств")
    private val goneStems = listOf("прошл", "прошел", "проходит", "пропал", "исчез", "отпустил", "ушла", "ушел", "ушло", "ушли", "уходит", "перестал", "перестает", "перестают", "закончил", "улетучил", "испарил", "утих", "улегл", "спал")
    private fun gone(w: String) = goneStems.any { if (it.length <= 4 && it != "ушел") w == it || w == it + "а" else w.startsWith(it) } || w == "gone"
    // «не …» that denies the thing before it: «тревоги не было», «голова не болит»
    private val notVerbs = listOf("был", "бывает", "будет", "беспоко", "муча", "мучи", "чувств", "ощуща", "замеча", "испытыва", "боли", "болел", "кружи", "дрож", "тряс", "осталось", "осталась", "накрыва", "накрыл", "возника", "появля")
    // helpers after which «не» still reaches the feeling: «не чувствую тревоги», «не было грусти», «не так тревожно»
    private val through = listOf("был", "чувств", "ощуща", "испыт", "такой", "такая", "такое", "так", "очень", "особо", "особенно", "сильно", "совсем", "слишком", "больше", "прям", "прямо", "даже", "настолько", "вообще", "уже", "столь", "меня", "мне", "я", "заметил", "замеча", "бывает", "какой", "страда", "от", "надо", "нужно", "стоит", "будь", "моя", "мой", "эта", "really", "feel", "feeling", "very", "that", "so", "too", "any", "even")
    private val only = setOf("только", "просто", "столько", "то", "just", "only")
    private val soft = setOf("сегодня", "сейчас", "уже", "совсем", "больше", "вообще", "почти", "пока", "теперь", "давно", "вчера", "днем", "утром", "вечером", "ночью", "и", "было", "точно", "практически", "как", "никакой", "никаких", "никакого", "у", "меня", "мне", "весь", "день", "today", "anymore", "now", "вроде", "слава", "богу", "нет", "нету", "снова", "опять", "целиком", "полностью", "совершенно")
    private val earlier = setOf("раньше", "никогда", "прежде", "обычно", "before", "usually")

    /** Subject forms: «нет» asks for another case, so «нет, тревога» or «нет сил и тошнота» leave them alone. */
    private val nominative = Regex(".*(?:ога|ота|ость|усть|боль|дрожь|тия|ида|ика|ука|ница|лость|ская|ечаль|страх|стресс|тремор|гнев|кошмар|ужас|ные|ный|ная|ное|ой)$")
    private val predicative = Regex(".*(?:но|ко|во|ло|хо|то)$|.*(?:ю|юсь|усь|ет|ит|ется|ится|ут|ют|ат|ят|л|ла|ли|лся|лась|лись)$")
    private fun isPredicate(w: String) = w.length > 2 && predicative.matches(w) && !w.endsWith("ого") && w !in setOf("сил", "сила")
    private val genitive = Regex(".*(?:ы|и|ей|ых|их|ого|его|ов|ев|ств|ния|ха|са|ра|ва|сил)$")

    private fun near(w: String, stems: List<String>) = stems.any { if (it.length <= 4) w == it || (it == "был" && w.startsWith("был")) else w.startsWith(it) }

    /**
     * Reads the clause around words [at] (indexes into [ws]). [noun]: the match names a thing even if its form
     * looks like a verb («болит голова»).
     */
    fun presence(ws: List<Word>, at: IntRange, noun: Boolean = false): Presence {
        var from = at.first; while (from > 0 && !ws.breaks(from)) from--
        if (from < at.first && ws[from].w in split) from++
        var to = at.last + 1; while (to < ws.size && !ws.breaks(to)) to++
        val before = ws.subList(from, at.first).map { it.w }
        val after = ws.subList(at.last + 1, to).map { it.w }
        val hit = ws[at.last].w
        val pred = !noun && isPredicate(hit) && !nominative.matches(hit)
        val doubt = (before + after).any { it in earlier } && (before + after).none { it == "никогда" && "не" !in before + after }
        fun absent() = if (doubt) Presence.UNSURE else Presence.ABSENT

        // --- before the word
        val notAt = before.lastIndexOf("не").takeIf { it >= 0 }
        for (k in before.indices.reversed()) {
            val w = before[k]; val dist = before.size - k; val between = before.subList(k + 1, before.size)
            val flipped = before.getOrNull(k - 1) == "не"
            when {
                w in english -> { if (between.firstOrNull() in only) return Presence.PRESENT; if (dist <= 4) return absent() }
                w == "ничего" -> if (genitive.matches(hit) && dist <= 3) return absent()
                w in none -> {
                    if (flipped) return Presence.PRESENT // «не без тревоги»
                    if (dist > 5) return Presence.PRESENT
                    // «нет» and «без» rule a noun in its own case: not «нет сил, тревожно», not «нет денег и тревога»
                    if (pred || (nominative.matches(hit) && !(hit.endsWith("ой") && w != "нет") && w !in setOf("никакой"))) return Presence.PRESENT
                    if ("и" in between && !genitive.matches(hit)) return Presence.UNSURE
                    if (between.any { it == "проблем" || it == "причин" } || (dist > 3 && "и" !in between)) return Presence.UNSURE
                    return absent()
                }
                lacks(w) -> {
                    if (flipped) return Presence.PRESENT
                    if (pred) return Presence.PRESENT
                    if ("и" in between) return Presence.UNSURE
                    return if (dist <= 4) absent() else Presence.UNSURE
                }
                gone(w) -> {
                    if (pred) { if (dist == 1 && w.startsWith("перестал")) return if (flipped) Presence.PRESENT else absent() }
                    else if (dist == 1 || dist == 2 && between[0].let { it.endsWith("я") || it.endsWith("ы") || it in soft }) {
                        if (flipped || before.getOrNull(k - 1) == "никак") return Presence.PRESENT
                        if (w.startsWith("прош") || w.startsWith("ушел")) if (hit.endsWith("ый") || hit.endsWith("ой") || hit.endsWith("ное") || hit.endsWith("ная")) return Presence.UNSURE
                        return absent()
                    }
                }
            }
        }
        if (notAt != null) {
            val between = before.subList(notAt + 1, before.size)
            if (between.firstOrNull() in only) return Presence.PRESENT
            if (between.isEmpty()) return absent()
            // «не могу спокойно спать»: there is no calm
            if (between.size == 1 && (between[0].startsWith("мог") || between[0].startsWith("смог")) && hit.endsWith("но")) return absent()
            if (between.size <= 3 && between.all { near(it, through) }) return absent()
            // «не хочу грустить», «не понимаю свою тревогу»: about the feeling, but is it there?
            if (between.size == 1 && between[0] !in soft && !between[0].startsWith("мо") && !between[0].startsWith("зна") && !pred) return Presence.UNSURE
            if (between.size == 1 && (between[0].startsWith("хо") || between[0].startsWith("буд"))) return Presence.UNSURE
        }

        // --- after the word
        for ((k, w) in after.withIndex()) {
            if (k > 5) break
            val rest = after.subList(k + 1, after.size)
            val flipped = after.getOrNull(k - 1) == "не"
            val still = after.getOrNull(k - 1) == "никак" || "так" in after.take(k) && flipped
            when {
                // «тревоги нет», «тревожных мыслей сегодня нет», but not «устал нет сил»
                w == "нет" || w == "нету" || lacks(w) -> {
                    if (flipped) return Presence.PRESENT
                    if (pred && k > 0 || rest.any { it !in soft }) return Presence.PRESENT
                    return absent()
                }
                w == "не" -> {
                    val n = rest.firstOrNull() ?: return Presence.UNSURE
                    if (gone(n) || lacks(n)) return Presence.PRESENT
                    if (near(n, notVerbs) || notVerbs.any { n.startsWith(it) }) return if (k <= 3 && !(pred && !hit.endsWith("но"))) { if (rest.drop(1).any { it !in soft && !genitive.matches(it) }) Presence.UNSURE else absent() } else Presence.PRESENT
                    return Presence.PRESENT
                }
                gone(w) && !pred -> {
                    if (flipped || still) return Presence.PRESENT
                    // «тревога прошла», «тревога к вечеру ушла»; «тревога ушла в работу» is anyone's guess
                    if (rest.firstOrNull().let { it == null || it in soft || it == "после" || it == "к" || it == "за" || it == "сама" || it == "сразу" }) return if (k <= 3) absent() else Presence.UNSURE
                    return if (k == 0) Presence.UNSURE else Presence.PRESENT
                }
            }
        }

        // «нет тошноты, дрожи и головной боли»: the list goes on after a comma
        if (from > 0 && ws[from].gap.trim() == "," && !pred && genitive.matches(hit) && !nominative.matches(hit) && before.size <= 3 && before.none { isPredicate(it) }) {
            var j = from - 1
            while (j >= 0) {
                if (ws[j].w in none && ws[j].w != "ничего" || lacks(ws[j].w)) return absent()
                if (isPredicate(ws[j].w)) break
                if (ws.breaks(j) && ws[j].gap.trim() != ",") break
                j--
            }
        }
        return Presence.PRESENT
    }

    private val good = listOf("хорош", "отличн", "норм", "прекрасн", "замечательн", "супер", "крепк", "высок", "верну", "появил", "полно", "прилив", "прибавил", "зверск", "есть", "good", "great")
    private val poor = listOf("плох", "слаб", "низк", "низок", "мало", "сниж", "снизил", "ужасн", "никак", "нулев", "ноль", "нуле", "паршив", "хренов", "хреново", "отврат", "убит", "упал", "упадок", "недостат", "нехват", "проблем", "bad", "poor", "low")

    /** What the words around a resource at [i] say about it, or null when nothing or both. */
    fun state(ws: List<Word>, i: Int): State? {
        var from = i; while (from > 0 && !ws.breaks(from) && i - from < 4) from--
        if (from < i && ws[from].w in split) from++
        var to = i + 1; while (to < ws.size && !ws.breaks(to) && to - i <= 4) to++
        val cut = (from until i).lastOrNull { ws[it].w == "и" }; if (cut != null) from = cut + 1
        val cut2 = (i + 1 until to).firstOrNull { ws[it].w == "и" }; if (cut2 != null) to = cut2
        val around = (from until i).toList() + (i + 1 until to)
        var g = 0; var p = 0; var minus = 0
        for (k in around) {
            val w = ws[k].w
            val not = k > from && k - 1 != i && ws[k - 1].w == "не"
            when {
                lacks(w) || w == "нет" || w == "нету" || w == "без" || w == "никакого" || w == "никаких" -> {
                    // «аппетит хороший, нет …» is cut by the comma; «нет» needs «аппетита», «отсутствует» any form
                    if (not) g++ else if (lacks(w) || genitive.matches(ws[i].w) || ws[i].w.endsWith("а") || (from until to).any { ws[it].w.startsWith("проблем") }) minus++ 
                }
                goneR(w) -> if (not) return null else p++
                w == "не" -> if (ws.getOrNull(k + 1)?.w?.let { listOf("был", "буд", "хвата", "остал").any { s -> it.startsWith(s) } } == true) p++ else if (ws.getOrNull(k + 1)?.w == "очень" && k + 2 >= to) p++
                good.any { if (it == "есть") w == it else w.startsWith(it) } -> if (not) p++ else g++
                poor.any { w.startsWith(it) } -> if (not) return null else p++
            }
        }
        // «нет плохого настроения», «нет проблем с аппетитом»: two minuses; «нет хорошего настроения»: still a lack
        if (minus > 0 && p > 0) return if (around.any { ws[it].w.startsWith("проблем") }) State.GOOD else null
        if (minus > 0) return State.POOR
        return when { g > 0 && p > 0 -> null; g > 0 -> State.GOOD; p > 0 -> State.POOR; else -> null }
    }
    private fun goneR(w: String) = listOf("пропал", "исчез", "ушел", "ушла", "ушли", "кончил", "закончил", "потерял", "иссяк").any { w.startsWith(it) }
}
