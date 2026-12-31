package app.mushin.data

import kotlinx.serialization.Serializable
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.roundToInt

/**
 * A small personal model that learns from every saved entry, from the first one: which words
 * (and pairs of words) go with which feelings for this user. It is naive Bayes over word stems,
 * counted on the phone, nothing leaves the device. While there are few entries its voice is
 * quiet and the dictionary decides; it gets louder as entries pile up.
 */
@Serializable
data class Personal(
    val docs: Int = 0,
    /** emotion → entries that had it. */
    val emoDocs: Map<String, Int> = emptyMap(),
    /** emotion → sum of the sizes the user gave it, for a typical size. */
    val emoSize: Map<String, Int> = emptyMap(),
    /** feature → entries that had it. */
    val featDocs: Map<String, Int> = emptyMap(),
    /** feature → emotion → entries with both. */
    val featEmo: Map<String, Map<String, Int>> = emptyMap(),
) {
    /** How much the model is trusted: 0 at the start, about .5 after 50 entries, .75 after 150. */
    val weight: Float get() = docs / (docs + 50f)

    fun train(text: String, felt: List<Felt>): Personal {
        val fs = if (Common.bare(words(text), felt.size)) emptySet() else features(text)
        if (fs.isEmpty() && felt.isEmpty()) return this
        val ed = emoDocs.toMutableMap(); val es = emoSize.toMutableMap()
        felt.forEach { ed[it.name] = (ed[it.name] ?: 0) + 1; es[it.name] = (es[it.name] ?: 0) + it.intensity }
        val fd = featDocs.toMutableMap(); val fe = featEmo.mapValues { it.value.toMutableMap() }.toMutableMap()
        fs.forEach { f ->
            fd[f] = (fd[f] ?: 0) + 1
            val m = fe.getOrPut(f) { mutableMapOf() }
            felt.forEach { m[it.name] = (m[it.name] ?: 0) + 1 }
        }
        return Personal(docs + 1, ed, es, fd, fe)
    }

    /** Takes an entry back before its corrected version is learned, so that a correction does not count twice. */
    fun forget(text: String, felt: List<Felt>): Personal {
        if (docs == 0) return this
        val names = felt.associate { it.name to it.intensity }
        val all = names.keys
        val fs = allFeatures(text)
        fun MutableMap<String, Int>.take(k: String, n: Int = 1) { val v = (this[k] ?: return) - n; if (v > 0) this[k] = v else remove(k) }
        val ed = emoDocs.toMutableMap(); val es = emoSize.toMutableMap()
        names.forEach { (n, v) -> ed.take(n); es.take(n, v) }
        val fd = featDocs.toMutableMap(); val fe = featEmo.mapValues { it.value.toMutableMap() }.toMutableMap()
        fs.forEach { f -> fd.take(f); fe[f]?.let { m -> all.forEach { m.take(it) }; if (m.isEmpty()) fe.remove(f) } }
        return Personal(docs - 1, ed, es, fd, fe)
    }

    /** What [f] adds to the odds of [emo]. Halved: neighbouring words repeat each other and the model would be too sure. */
    private fun pull(f: String, emo: String, n: Int): Float {
        val withE = featEmo[f]?.get(emo) ?: 0
        val withoutE = (featDocs[f] ?: 0) - withE
        return .5f * (ln((withE + .5f) / (n + 1f)) - ln((withoutE + .5f) / (docs - n + 1f)))
    }

    /** Feelings the model expects for [text], with probability, strongest first. Needs a few entries first. */
    fun predict(text: String): List<Pair<String, Float>> {
        if (docs < 8) return emptyList()
        // a word met once proves nothing yet
        val fs = features(text).filter { (featDocs[it] ?: 0) >= 2 }
        if (fs.isEmpty()) return emptyList()
        return emoDocs.filterValues { it >= 3 }.mapNotNull { (emo, n) ->
            // at least two words of this user have to point there, a single one is a coincidence
            if (fs.count { pull(it, emo, n) > .2f } < 2) return@mapNotNull null
            var logit = ln((n + 1f) / (docs - n + 1f))
            for (f in fs) logit += pull(f, emo, n)
            emo to (1f / (1f + exp(-logit)))
        }.filter { it.second >= .5f }.sortedByDescending { it.second }
    }

    /** The words of [text] that speak for [emo], strongest first: the explanation of a guess. */
    fun why(text: String, emo: String): List<Pair<String, Float>> {
        val n = emoDocs[emo] ?: return emptyList()
        return features(text).filter { (featDocs[it] ?: 0) >= 2 }.map { it to pull(it, emo, n) }.filter { it.second > 0 }.sortedByDescending { it.second }
    }

    fun typicalSize(emo: String): Int = ((emoSize[emo] ?: 50) / (emoDocs[emo] ?: 1).toFloat()).roundToInt()

    companion object {
        /** Word stems and neighbouring pairs; short filler words are left out, "не" is kept in pairs. */
        fun features(text: String): Set<String> {
            val telling = words(text).filter { it.length >= 4 && !Common.has(Detector.stemOf(it)) && !Detector.inDictionary(it) }.map(Detector::stemOf).toSet()
            // the dictionary answers for its own words: «боюсь» must not speak for calm because both were in one entry
            return allFeatures(text).filter { f -> f.split(' ').all { it in telling || it in Lexicon.negations } }.toSet()
        }

        fun words(text: String) = Regex("[\\p{L}'’-]+").findAll(text).map { Detector.normal(it.value) }.toList()

        /** Everything, as it was counted before 0.6.3. */
        private fun allFeatures(text: String): Set<String> {
            val ws = words(text)
            val singles = ws.filter { it.length >= 4 }.map(Detector::stemOf)
            val pairs = ws.zipWithNext().filter { (a, b) -> b.length >= 4 && (a.length >= 4 || a in Lexicon.negations) }
                .map { (a, b) -> (if (a in Lexicon.negations) a else Detector.stemOf(a)) + " " + Detector.stemOf(b) }
            return (singles + pairs).toSet()
        }
    }
}
