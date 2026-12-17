package app.mushin.data

import android.content.Context

/**
 * Diagnoses for the profile: all of ICD-11 chapter 6 (plus sleep-wake 7A/7B, tics, PMDD) and ICD-10 F00–F99
 * (three-character categories and common sub-codes), Russian and English, from assets/dx.tsv (tools/dx/build.py).
 * Search is local: by code with or without the dot, in either system, in the wrong keyboard layout,
 * by any part of the name, with typos, and by everyday names (ПТСР, ОКР, СДВГ, ШТРЛ…).
 */
object Dx {
    data class Item(val sys: Int, val code: String, val other: String, val ru: String, val en: String, val depth: Int, val residual: Boolean) {
        /** Stored in the profile, e.g. "11:6B00". */
        val id: String get() = "$sys:$code"
        fun title(lang: String = I18n.lang) = if (lang == "en" && en.isNotBlank()) en else ru
    }

    var items: List<Item> = emptyList(); private set
    var syn: Map<String, String> = emptyMap(); private set
    private var words: List<List<String>> = emptyList()

    fun init(ctx: Context) { if (items.isEmpty()) runCatching { load(ctx.assets.open("dx.tsv").bufferedReader().readText()) } }

    fun load(tsv: String) {
        val it = mutableListOf<Item>(); val sy = LinkedHashMap<String, String>()
        tsv.lineSequence().filter { it.isNotBlank() && !it.startsWith("#") }.forEach { l ->
            val c = l.split('\t')
            if (c[0] == "syn") sy[norm(c[1])] = c[2]
            else it += Item(c[0].toInt(), c[1], c[2], c[3], c[4], c[5].toIntOrNull() ?: 1, c[6] == "1")
        }
        items = it; syn = sy
        words = it.map { x -> (tokens(x.ru) + tokens(x.en)).distinct() }
    }

    /** Old profiles stored plain names from the first short list; new ones store ids. */
    private val legacy = mapOf(
        "Депрессивный эпизод" to "6A70", "Рекуррентное депрессивное расстройство" to "6A71", "Дистимия" to "6A72", "Смешанное тревожно-депрессивное расстройство" to "6A73",
        "Биполярное расстройство I типа" to "6A60", "Биполярное расстройство II типа" to "6A61", "Генерализованное тревожное расстройство" to "6B00", "Паническое расстройство" to "6B01",
        "Социальное тревожное расстройство" to "6B04", "Обсессивно-компульсивное расстройство" to "6B20", "Посттравматическое стрессовое расстройство" to "6B40", "СДВГ" to "6A05",
        "Расстройство аутистического спектра" to "6A02", "Пограничное расстройство личности" to "6D11.5", "Хроническая бессонница" to "7A00", "Нервная анорексия" to "6B80",
        "Нервная булимия" to "6B81", "Шизофрения" to "6A20",
    )

    fun find(id: String): Item? {
        val i = id.indexOf(':')
        if (i > 0) { val s = id.substring(0, i).toIntOrNull(); val c = id.substring(i + 1); return items.firstOrNull { it.sys == s && it.code == c } }
        return legacy[id]?.let { c -> items.firstOrNull { it.sys == 11 && it.code == c } } ?: items.firstOrNull { it.ru == id || it.en == id }
    }

    /** "6B00 Генерализованное тревожное расстройство (F41.1)" for the doctor summary; unknown strings as they are. */
    fun label(id: String, lang: String = I18n.lang): String = find(id)?.let { "${it.code} ${it.title(lang)}" + if (it.other.isNotBlank()) " (${it.other})" else "" } ?: id

    // ---------- search ----------

    private fun norm(s: String) = s.lowercase().replace('ё', 'е').trim()
    private fun tokens(s: String) = norm(s).split(Regex("[^\\p{L}\\p{N}]+")).filter { it.length >= 2 }

    private const val RU_KEYS = "йцукенгшщзхъфывапролджэячсмитьбю"
    private const val EN_KEYS = "qwertyuiop[]asdfghjkl;'zxcvbnm,."
    private val looks = mapOf('А' to 'A', 'В' to 'B', 'С' to 'C', 'Е' to 'E', 'Н' to 'H', 'К' to 'K', 'М' to 'M', 'О' to 'O', 'Р' to 'P', 'Т' to 'T', 'Х' to 'X')

    /** «а41.1», «f411», «6В00» (Cyrillic В) all become a code key like "F411" / "6B00". */
    fun codeKey(q: String): String? {
        var s = q.trim().replace(" ", "")
        if (s.isEmpty() || s.none { it.isDigit() } || s.length > 8) return null
        // a Russian-layout letter at the start: «а41» was meant as «f41»
        val f = s[0].lowercaseChar()
        val k = RU_KEYS.indexOf(f)
        if (k >= 0) s = EN_KEYS[k] + s.substring(1)
        s = s.uppercase().map { looks[it] ?: it }.joinToString("").replace(".", "").replace(",", "")
        return s.takeIf { Regex("^[0-9A-Z]{2,7}$").matches(it) }
    }

    private fun bare(c: String) = c.replace(".", "")

    /** Damerau–Levenshtein distance, small strings only. */
    fun dist(a: String, b: String): Int {
        val d = Array(a.length + 1) { IntArray(b.length + 1) }
        for (i in 0..a.length) d[i][0] = i
        for (j in 0..b.length) d[0][j] = j
        for (i in 1..a.length) for (j in 1..b.length) {
            val c = if (a[i - 1] == b[j - 1]) 0 else 1
            d[i][j] = minOf(d[i - 1][j] + 1, d[i][j - 1] + 1, d[i - 1][j - 1] + c)
            if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) d[i][j] = minOf(d[i][j], d[i - 2][j - 2] + 1)
        }
        return d[a.length][b.length]
    }

    /** How well one typed word fits a title word: 4 starts it, 3 inside it, 2 one or two typos off, 0 no. */
    private fun fit(t: String, w: String): Int = when {
        w.startsWith(t) -> 4
        t.length >= 3 && w.contains(t) -> 3
        t.length >= 4 -> {
            val allow = if (t.length >= 7) 2 else 1
            // compare with the word, and with its start of the same length (typo while still typing)
            if (dist(t, w) <= allow || (w.length > t.length && dist(t, w.take(t.length)) <= allow)) 2 else 0
        }
        else -> 0
    }

    /** Results for the chosen system (11 or 10), best first. A code from the other system finds its match too. */
    fun search(q: String, sys: Int, limit: Int = 60): List<Item> {
        val nq = norm(q)
        val pool = items.indices.filter { items[it].sys == sys }
        if (nq.isEmpty()) return pool.map { items[it] }.filter { it.depth == 1 && !it.residual }.take(limit)
        val score = HashMap<Int, Int>()
        fun add(i: Int, s: Int) { if (s > (score[i] ?: 0)) score[i] = s }

        // everyday names and abbreviations
        syn.forEach { (k, c11) ->
            val hit = when { k == nq -> 1000; nq.length >= 3 && k.startsWith(nq) -> 700; nq.length >= 5 && dist(nq, k) <= 1 -> 600; else -> 0 }
            if (hit > 0) pool.forEach { i ->
                val it = items[i]
                if ((sys == 11 && it.code == c11) || (sys == 10 && (it.other == c11 || items.any { x -> x.sys == 11 && x.code == c11 && x.other == it.code }))) add(i, hit)
            }
        }
        // codes
        codeKey(q)?.let { k ->
            pool.forEach { i ->
                val it = items[i]
                val own = bare(it.code); val oth = bare(it.other)
                when {
                    own == k -> add(i, 900)
                    own.startsWith(k) -> add(i, 800 - own.length)
                    oth.isNotEmpty() && oth == k -> add(i, 750)
                    oth.isNotEmpty() && oth.startsWith(k) -> add(i, 650 - oth.length)
                }
            }
        }
        // words of the name, in either language; every typed word must fit some word
        val ts = tokens(q)
        if (ts.isNotEmpty()) pool.forEach { i ->
            var sum = 0
            for (t in ts) { val best = words[i].maxOfOrNull { fit(t, it) } ?: 0; if (best == 0) { sum = 0; break }; sum += best }
            if (sum > 0) add(i, 100 + sum * 20 - items[i].depth * 3 - (if (items[i].residual) 40 else 0))
        }
        return score.entries.sortedWith(compareByDescending<Map.Entry<Int, Int>> { it.value }.thenBy { items[it.key].code })
            .take(limit).map { items[it.key] }
    }
}
