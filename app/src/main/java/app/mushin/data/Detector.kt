package app.mushin.data

import kotlinx.serialization.Serializable
import kotlin.math.roundToInt

/** One suggested feeling with the words it was found in. */
data class Suggestion(val name: String, val intensity: Int, val evidence: List<IntRange>, val unsure: Boolean = false)

/** Words that showed a feeling: [range] in the original text. */
data class Hit(
    val range: IntRange, val emotion: String, val unsure: Boolean = false,
    /** "words|emotion" of the rule that found it; empty for smileys and brackets, which are not learned. */
    val key: String = "",
    /** Pale because of the sentence («у мамы…», «вроде не…»), not because of the word itself. */
    val context: Boolean = false,
)

/** What the detector learned from the user's own corrections. */
@Serializable
data class Learned(
    /** stem → emotion → how many times the user confirmed it. */
    val links: Map<String, Map<String, Int>> = emptyMap(),
    /** "stem|emotion" pairs removed before 0.6.3. Kept as they were; each counts as one removal, see [strikes]. */
    val blocked: Set<String> = emptySet(),
    /** emotion → average (user value − suggested value). */
    val bias: Map<String, Float> = emptyMap(),
    val biasN: Map<String, Int> = emptyMap(),
    /** "words|emotion" → how many times the user saved a suggestion unchanged: it gets a bit stronger. */
    val confirmed: Map<String, Int> = emptyMap(),
    /** The personal model trained on every saved entry. */
    val personal: Personal = Personal(),
    /** "words|emotion" → removals not yet outweighed by an entry where the user kept that feeling. */
    val rejected: Map<String, Int> = emptyMap(),
) {
    /**
     * 0: suggested as usual, 1: pale, with a question mark, [MUTE] and more: silent. One removal is not a verdict:
     * the drop may have been wrong for that sentence only («спалось хорошо»).
     */
    fun strikes(key: String): Int = rejected[key] ?: if (key in blocked && (confirmed[key] ?: 0) == 0) 1 else 0

    /** Whether a word the user taught by adding a feeling has earned a rule: not by two chance meetings. */
    fun taught(words: String, emotion: String, times: Int): Boolean {
        if (times < 2 || !Common.linkable(words)) return false
        val all = personal.featDocs[words] ?: return true
        val with = personal.featEmo[words]?.get(emotion) ?: 0
        if (with < all * .7f) return false
        // a feeling present in half of the entries meets any word twice sooner or later
        val share = (personal.emoDocs[emotion] ?: 0) / maxOf(personal.docs, 1).toFloat()
        return personal.docs < 8 || Math.pow(share.toDouble(), with.toDouble()) <= .1
    }

    companion object { const val MUTE = 2 }
}

/**
 * Finds feelings in an entry without any network or paid service: a Russian and English
 * dictionary of word stems and phrases, with negation ("не грустно"), intensifiers ("очень",
 * "слегка") and word forms (stems match every ending). It also learns from the user's edits.
 */
object Detector {
    private class Rule(val words: List<String>, val emotion: String, val base: Int)

    private val rules: List<Rule> = Lexicon.all.flatMap { line ->
        line.stems.map { Rule(it.lowercase().replace('ё', 'е').split(' ').filter { w -> w.isNotEmpty() }, line.emotion, line.base) }
    }

    // Short stems match too much ("зл" in "злак"): they must be short words.
    private val shortExact = mapOf("зло" to 3, "рад" to 4, "пусто" to 5, "fun" to 3, "cry" to 3, "w" to 1, "lit" to 3, "fire" to 4, "vibe" to 6, "blue" to 4, "огонь" to 5, "лол" to 3, "кек" to 3, "ору" to 3, "горит" to 5, "чил" to 5, "ура" to 3, "класс" to 6, "мило" to 4, "бомба" to 5, "пушка" to 5, "рубит" to 5, "прет" to 4, "fried" to 5, "wiped" to 6, "ugh" to 4, "meh" to 4, "idc" to 3, "lazy" to 4, "spiral" to 9, "пон" to 3, "ужас" to 4)

    private val notWords = setOf("ради", "радио", "понт", "понты")
    private val negations = Lexicon.negations
    private val up = Lexicon.up
    private val down = Lexicon.down

    private data class Tok(val w: String, val range: IntRange)

    private fun tokens(text: String): List<Tok> =
        Regex("[\\p{L}'’-]+").findAll(text).map { Tok(normal(it.value), it.range) }.toList()

    /** Lower case, ё → е, stretched letters squeezed ("грууустно" → "грустно"), chat shorthand expanded. */
    fun normal(w: String): String {
        var s = w.lowercase().replace('ё', 'е').replace('’', '\'')
        if (!s.startsWith("ах") && !s.startsWith("ха") && !s.startsWith("ha") && !s.startsWith("lo")) s = s.replace(Regex("(\\p{L})\\1{2,}"), "$1")
        return Lexicon.short[s] ?: s
    }

    private fun matches(word: String, stem: String): Boolean {
        val max = shortExact[stem]
        if (max != null) return word.startsWith(stem) && word.length <= max && word !in notWords
        return word.startsWith(stem) && !word.startsWith("страхов") && !word.startsWith("застрах")
    }

    private val fillers = setOf("как-то", "как", "то", "прям", "прямо", "просто", "и", "что-то", "чет", "чё-то", "реально", "just", "kinda", "like", "honestly")

    /** Index of an intensity word right after the feeling at [from] that belongs to it, or null. */
    private fun tailWord(text: String, t: List<Tok>, from: Int, all: List<Rule>, learned: Learned): Int? {
        var j = from; var skipped = 0
        while (j < t.size) {
            val gap = text.substring(t[j - 1].range.last + 1, t[j].range.first)
            if (gap.any { it == '.' || it == '!' || it == '?' || it == '\n' || it == ';' }) return null
            val w = t[j].w
            if (w in up || w in down) {
                // «…, очень грустно»: the word belongs to the next feeling
                var k = j + 1
                while (k < t.size && (t[k].w in up || t[k].w in down)) k++
                if (k < t.size && all.any { r -> r.words.size == 1 && matches(t[k].w, r.words[0]) } &&
                    text.substring(t[k - 1].range.last + 1, t[k].range.first).none { it in ".!?;\n" }) return null
                return j
            }
            if (w in fillers && skipped < 1) { skipped++; j++; continue }
            return null
        }
        return null
    }

    private val body = listOf("аппетит", "спалось", "выспал", "поспал", "сон", "сна", "спал", "спала", "погод", "еда", "музык")
    /** A praising word right next to appetite or sleep describes that, not the person's joy. */
    private fun aboutBody(ws: List<Polarity.Word>, from: Int, to: Int): Boolean {
        val w = ws[from].w
        if (listOf("хорош", "отличн", "класс", "прекрасн").none { w.startsWith(it) }) return false
        fun cut(i: Int) = ws[i].gap.any { it in ".,;:!?\n()" } || ws[i].w == "и" || ws[i].w == "но"
        val near = (to until ws.size).takeWhile { it < to + 5 && !cut(it) } + (from downTo 1).takeWhile { it > from - 5 && !cut(it) }.map { it - 1 }
        return near.any { i -> body.any { if (it.length > 4) ws[i].w.startsWith(it) else ws[i].w == it } }
    }

    /** «нет настроения», «энергии ноль», «пропал интерес»: a missing resource is a feeling of its own. */
    private val lacking = listOf(Triple(listOf("настроени"), "Грусть", 50), Triple(listOf("энерги"), "Усталость", 55), Triple(listOf("интереса", "мотиваци", "желани"), "Апатия", 50))

    /** Feelings in [text]; the ones it says are not there go to [absent]. */
    fun hits(text: String, learned: Learned = Learned(), absent: MutableSet<String>? = null): List<Pair<Hit, Int>> {
        val t = tokens(text)
        val ws = t.mapIndexed { k, x -> Polarity.Word(x.w, x.range, text.substring(if (k == 0) 0 else t[k - 1].range.last + 1, x.range.first), text[x.range.first].isUpperCase()) }
        val out = mutableListOf<Pair<Hit, Int>>()
        // one stem per word: they used to be found again for every phrase of the dictionary, on every letter typed
        val stems = arrayOfNulls<String>(t.size)
        fun stemAt(k: Int) = stems[k] ?: stemOf(t[k].w).also { stems[k] = it }
        val used = HashSet<Int>() // intensity words already spent on a feeling
        val learnedRules = learned.links.flatMap { (stem, m) -> m.filter { learned.taught(stem, it.key, it.value) }.map { Rule(stem.split(' '), it.key, 50) } }
        val all = learnedRules + rules // learned rules win a tie
        var i = 0
        while (i < t.size) {
            var best: Rule? = null
            for (rule in all) {
                val n = rule.words.size
                if (i + n > t.size) continue
                if ((0 until n).all { k -> if (k < n - 1) t[i + k].w == rule.words[k] || stemAt(i + k) == rule.words[k] else matches(t[i + k].w, rule.words[k]) } && (best == null || n > best.words.size) && learned.strikes(rule.words.joinToString(" ") + "|" + rule.emotion) < Learned.MUTE) best = rule
            }
            if (best == null) { i++; continue }
            val n = best.words.size
            val stemKey = best.words.joinToString(" ")
            val key = "$stemKey|${best.emotion}"
            // look back two words for negation and intensity (the rule itself may start with "не")
            val beforeIdx = (maxOf(0, i - 2) until i).filter { it !in used }
            val before = beforeIdx.map { t[it].w }
            val negated = best.words.first() !in negations && before.any { it in negations }
            val presence = if (best.words.first() in negations) Polarity.Presence.PRESENT
                else if (negated && (best.words.size > 1 || before.any { it in Lexicon.negations && it.any { c -> c in 'a'..'z' } })) Polarity.Presence.ABSENT
                else Polarity.presence(ws, i until i + n)
            if (presence == Polarity.Presence.ABSENT) { absent?.add(best.emotion); i += n; continue }
            // «хороший аппетит», «сон отличный»: about the body, not joy
            if (best.emotion in Lexicon.bright && aboutBody(ws, i, i + n)) { i += n; continue }
            // «не хватает энергии» is counted below as a lack, not as energy
            if (best.emotion == "Энергия" && n == 1 && Polarity.state(ws, i) == Polarity.State.POOR) { i += n; continue }
            // «маме тревожно» is not the user's feeling; a doubt is offered pale
            val whose = Whose.owner(ws, i until i + n)
            if (whose == Whose.Owner.OTHER) { absent?.add(best.emotion); i += n; continue }
            val context = presence == Polarity.Presence.UNSURE || whose == Whose.Owner.UNSURE
            val unsure = context || learned.strikes(key) > 0
            var v = best.base.toFloat()
            // and look ahead: «тревожно очень», «грустно как-то немного». Stops at the end of the sentence
            // or when the word belongs to the next feeling («тревожно, очень грустно»).
            val tail = tailWord(text, t, i + n, all, learned)
            if (tail != null) used += tail
            val after = tail?.let { t[it].w }
            if (before.any { it in up } || after in up) v *= 1.4f
            if (before.any { it in down } || after in down) v *= .6f
            v *= 1f + .05f * minOf(learned.confirmed[key] ?: 0, 4)
            out += Hit(t[i].range.first..t[i + n - 1].range.last, best.emotion, unsure, key, context) to (if (unsure) v * .6f else v).roundToInt().coerceIn(5, 100)
            i += n
        }
        for (k in ws.indices) for ((stems, emo, size) in lacking)
            if (stems.any { ws[k].w.startsWith(it) } && Polarity.state(ws, k) == Polarity.State.POOR && Whose.owner(ws, k..k) == Whose.Owner.MINE) {
                val key = stemOf(ws[k].w) + "|" + emo; val s = learned.strikes(key)
                if (s < Learned.MUTE) out += Hit(ws[k].range, emo, s > 0, key) to (if (s > 0) size * .6f else size.toFloat()).roundToInt()
            }
        for ((re, ev) in Lexicon.brackets) re.findAll(text).forEach { out += Hit(it.range, ev.first) to ev.second }
        for ((e, ev) in Lexicon.emoji) {
            var at = text.indexOf(e)
            while (at >= 0) { out += Hit(at until at + e.length, ev.first) to ev.second; at = text.indexOf(e, at + e.length) }
        }
        return out
    }

    /** Feelings found in [text], strongest first, adjusted by what the user corrected before. */
    fun suggest(text: String, learned: Learned = Learned()): List<Suggestion> =
        LinkedHashSet<String>().let { gone -> hits(text, learned, gone).let { all ->
            // "так заебись, болит горло": a happy word next to bad news is likely sarcasm, so it is offered pale, as a question
            val sour = tokens(text).any { tk -> Lexicon.badNews.any { tk.w.startsWith(it) } }
            all.groupBy { it.first.emotion }.map { (emo, hs) ->
                val top = hs.maxOf { it.second }
                var v = top + 8 * (hs.size - 1) + (learned.bias[emo] ?: 0f)
                val unsure = sour && emo in Lexicon.bright || hs.all { it.first.unsure }
                if (unsure) v *= .6f
                Suggestion(emo, v.roundToInt().coerceIn(5, 100), hs.map { it.first.range }, unsure)
            }.let { dict ->
                // the personal model adds feelings the dictionary missed; while it is young they come pale, as a guess
                val w = learned.personal.weight
                val more = learned.personal.predict(text).filter { (emo, p) -> emo !in gone && dict.none { it.name == emo } && p * (.5f + w) >= .6f }
                    .map { (emo, p) -> Suggestion(emo, (learned.personal.typicalSize(emo) * (.6f + .4f * w)).roundToInt().coerceIn(5, 100), emptyList(), unsure = w < .5f || p < .8f) }
                dict + more
            }.sortedByDescending { it.intensity }
        } }

    private val keys by lazy { rules.mapTo(HashSet()) { it.words.joinToString(" ") + "|" + it.emotion } }
    /** Is this "words|emotion" a line of the dictionary? Old removals also hold bare stems, which mean nothing alone. */
    fun isRule(key: String) = key in keys

    /** Is [w] in the dictionary, for any feeling? Such words speak for themselves and teach nothing else. */
    fun inDictionary(w: String): Boolean = dictionary.getOrPut(w) { rules.any { it.words.size == 1 && matches(w, it.words[0]) } }
    private val dictionary = java.util.concurrent.ConcurrentHashMap<String, Boolean>()

    /**
     * Learn from a saved entry: [suggested] is what we offered, [kept] what the user saved.
     * A removed suggestion makes its word doubtful, a second one silences it, keeping the feeling clears it;
     * added feelings link the entry's own telling words to it (see [Learned.taught]); changed sizes shift
     * future sizes for that feeling. [was] is the same entry before it was corrected: only what changed teaches.
     */
    fun learn(text: String, suggested: List<Suggestion>, kept: List<Felt>, prev: Learned, was: Entry? = null): Learned {
        val hs = hits(text, prev).map { it.first }
        val keptNames = kept.map { it.name }.toSet()
        val wasNames = was?.felt?.map { it.name }?.toSet()
        val tok = tokens(text)
        val sour = tok.any { tk -> Lexicon.badNews.any { tk.w.startsWith(it) } }
        val rejected = prev.rejected.toMutableMap()
        for ((key, of) in hs.filter { it.key.isNotEmpty() }.groupBy { it.key }) {
            val emo = of[0].emotion
            if (suggested.none { it.name == emo }) continue
            val now = prev.strikes(key)
            // «класс» is found by «класс» and by «клас»: they are one word to the user and share its fate
            val first = tok.filter { w -> of.any { it.range.first == w.range.first } }.map { it.w }
            val same = rules.filter { it.emotion == emo && it.words.size == 1 && ' ' !in key && first.any { w -> matches(w, it.words[0]) } }.map { it.words[0] + "|" + emo } + key
            if (emo in keptNames) { if (now > 0 && wasNames?.contains(emo) != true) same.forEach { rejected[it] = now - 1 } }
            // the doubt about the sentence was right, the word is not to blame
            else if (wasNames?.contains(emo) != false && of.any { !it.context } && !(sour && emo in Lexicon.bright)) same.forEach { rejected[it] = now + 1 }
        }
        val links = prev.links.mapValues { it.value.toMutableMap() }.toMutableMap()
        val confirmed = prev.confirmed.toMutableMap()
        for (h in hs) {
            if (h.key.isEmpty() || wasNames?.contains(h.emotion) == true) continue
            val s = suggested.find { it.name == h.emotion } ?: continue
            val k = kept.find { it.name == h.emotion } ?: continue
            if (kotlin.math.abs(k.intensity - s.intensity) <= 10) {
                confirmed[h.key] = (confirmed[h.key] ?: 0) + 1
                // a word the user taught earlier gets one more confirmation too
                links[h.key.substringBeforeLast('|')]?.let { m -> if (h.emotion in m) m[h.emotion] = m.getValue(h.emotion) + 1 }
            }
        }
        val words = tok.map { it.w }
        // one bare word saved with a handful of feelings says nothing about that word
        if (!Common.bare(words, kept.size)) for (f in kept) if (suggested.none { it.name == f.name } && wasNames?.contains(f.name) != true) {
            val single = words.filter { it.length >= 5 && it !in negations && it !in up && it !in down && !inDictionary(it) }.map(::stemOf)
            // pairs like "опять дедлайн" or "не выспался" are more precise than single words
            val pairs = words.zipWithNext().filter { (a, b) -> b.length >= 4 && (a in negations || a.length >= 3) && a !in up && a !in down && !inDictionary(a) && !inDictionary(b) }
                .map { (a, b) -> (if (a in negations) a else stemOf(a)) + " " + stemOf(b) }
            (single + pairs).distinct().filter(Common::linkable).forEach { st ->
                val m = links.getOrPut(st) { mutableMapOf() }; m[f.name] = (m[f.name] ?: 0) + 1
            }
        }
        val bias = prev.bias.toMutableMap(); val biasN = prev.biasN.toMutableMap()
        for (f in kept) {
            val s = suggested.find { it.name == f.name } ?: continue
            if (was?.felt?.any { it == f } == true) continue // untouched by this correction
            val n = (biasN[f.name] ?: 0) + 1
            val diff = (f.intensity - (s.intensity - (prev.bias[f.name] ?: 0f)))
            bias[f.name] = ((bias[f.name] ?: 0f) * (n - 1) + diff) / n
            biasN[f.name] = n
        }
        return Learned(links, prev.blocked, bias, biasN, confirmed, (if (was != null) prev.personal.forget(was.text, was.felt) else prev.personal).train(text, kept), rejected)
    }

    private val ru = org.tartarus.snowball.ext.russianStemmer()
    private val en = org.tartarus.snowball.ext.englishStemmer()

    /** Stem by the Snowball algorithm (BSD licence) so every form of a learned word matches: дедлайн, дедлайны, дедлайном. */
    @Synchronized
    fun stemOf(w: String): String {
        if (w.length < 4) return w
        val st = if (w.any { it in 'а'..'я' }) ru else en
        st.current = w
        st.stem()
        return st.current.takeIf { it.length >= 3 } ?: w
    }
}
