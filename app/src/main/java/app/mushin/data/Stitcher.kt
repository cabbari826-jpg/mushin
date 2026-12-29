package app.mushin.data

/**
 * Glues what a recognizer says into one text and never loses words. Recognizers differ: after a pause
 * some send an empty partial or an empty final result, some start the next partial from scratch, and
 * some later repeat the whole phrase in the final result. Rules: an empty answer changes nothing; a
 * partial that no longer continues the previous one starts a new phrase and the previous is kept; a
 * result that repeats what this session already kept replaces it instead of doubling it.
 */
class Stitcher {
    private val done = StringBuilder()  // finished sessions
    private var kept = ""               // phrases finished inside the current session
    private var live = ""               // the phrase being spoken

    val text: String get() = join(join(done.toString(), kept), live)

    fun clear() { done.setLength(0); kept = ""; live = "" }

    fun partial(raw: String) {
        val p = raw.trim(); if (p.isEmpty()) return
        when {
            kept.isNotEmpty() && continues(kept, p) -> { kept = ""; live = p } // the whole session again
            live.isEmpty() || continues(live, p) -> live = p
            else -> { kept = join(kept, live); live = p }
        }
    }

    /** A final result; ends the session. */
    fun result(raw: String) { partial(raw); end() }

    /** The session ended without a result (silence, error, stop): what was heard stays. */
    fun end() {
        val s = join(kept, live); kept = ""; live = ""
        if (s.isNotEmpty()) { val all = join(done.toString(), s); done.setLength(0); done.append(all) }
    }

    private fun join(a: String, b: String) = if (a.isBlank()) b.trim() else if (b.isBlank()) a.trim() else a.trim() + " " + b.trim()
    private fun words(s: String) = Regex("[\\p{L}\\p{N}]+").findAll(s.lowercase()).map { it.value }.toList()

    /** Is [new] the same phrase as [old], grown or corrected? The last words may still change while speaking. */
    private fun continues(old: String, new: String): Boolean {
        val a = words(old); val b = words(new)
        if (a.isEmpty() || b.isEmpty()) return true
        // mostly the same words, in order, over the shorter-but-not-much-shorter of the two
        if (b.size < a.size / 2) return false
        if (a.size <= 2) return b.first().take(2) == a.first().take(2) || b.size > a.size && b.take(a.size + 1).any { it in a }
        val same = a.zip(b).count { (x, y) -> x == y }
        return same * 2 >= minOf(a.size, b.size)
    }
}
