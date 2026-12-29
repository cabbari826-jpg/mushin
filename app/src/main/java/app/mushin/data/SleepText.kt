package app.mushin.data

/**
 * Sleep from what the person wrote or said: hours (0..14) and, when the words say it, a 1..5 mark
 * like the «Как спалось?» card (1 ужасно … 5 отлично). Russian and English.
 */
object SleepHeard {
    private val nums = mapOf(
        "ноль" to 0, "один" to 1, "одного" to 1, "час" to 1, "два" to 2, "две" to 2, "двух" to 2, "три" to 3, "трех" to 3, "четыре" to 4, "четырех" to 4,
        "пять" to 5, "пяти" to 5, "шесть" to 6, "шести" to 6, "семь" to 7, "семи" to 7, "восемь" to 8, "восьми" to 8, "девять" to 9, "девяти" to 9,
        "десять" to 10, "десяти" to 10, "одиннадцать" to 11, "двенадцать" to 12, "полтора" to 2, "полчаса" to 0,
        "one" to 1, "two" to 2, "three" to 3, "four" to 4, "five" to 5, "six" to 6, "seven" to 7, "eight" to 8, "nine" to 9, "ten" to 10, "eleven" to 11, "twelve" to 12,
    )
    private const val N = "(\\d{1,2}(?:[.,]5)?|[a-zа-я]+)"
    private const val HOURS = "(?:час[аов]*|ч\\b|hours?|hrs?|h\\b)"
    private const val SLEPT = "(?:по|про|вы)?спал(?:ся|ась|[аи])?|сплю|slept|got"
    private const val FILL = "(?:\\s+(?:по|где-?то|около|примерно|почти|всего|только|лишь|часов|часа|for|about|around|only|just|like|maybe|of))*"
    private val patterns = listOf(
        // «спал 5 часов», «поспала всего три часа», «спал часов пять», «slept about 6 hours»
        Regex("(?:$SLEPT)$FILL\\s+$N(?:\\s+с\\s+половиной)?\\s*$HOURS?(?!\\s*(?:дн|сут|раз|мин|day|night|time|min))"),
        // «5 часов сна», «три часа поспал», «6 hours of sleep»
        Regex("$N(?:\\s+с\\s+половиной)?\\s*$HOURS\\s+(?:сна|(?:по|про)?спал[аи]?|of sleep|sleep)"),
    )
    private val awful = listOf("не спал", "почти не спал", "не сомкнул", "бессонн", "всю ночь не", "didn't sleep", "did not sleep", "no sleep", "barely slept", "insomnia")
    private val bad = listOf("плохо спал", "плохо сплю", "плохо поспал", "не выспал", "разбит", "кошмар", "просыпал", "проснулся в", "проснулась в", "спал ужасно", "спала ужасно",
        "slept badly", "slept poorly", "bad sleep", "woke up at", "kept waking", "nightmare")
    private val great = listOf("отлично выспал", "прекрасно выспал", "отлично спал", "отлично поспал", "slept great", "slept really well")
    private val good = listOf("выспал", "хорошо спал", "хорошо поспал", "нормально спал", "нормально поспал", "крепко спал", "slept well", "good sleep", "well rested")

    /** Only the mark, from words like «не выспался», «отлично выспалась»; null if the text says nothing about sleep quality. */
    fun mark(text: String): Int? {
        val t = mine(text)
        return when {
            awful.any { it in t } -> 1
            bad.any { it in t } -> 2
            great.any { it in t } -> 5
            // «выспался» but not «не выспался»
            good.any { g -> Regex("(?<!не )" + Regex.escape(g)).containsMatchIn(t) } -> 4
            else -> null
        }
    }

    /** Hours and mark, or null when no hours are named. A short night with no words about it counts as «Плохо». */
    fun parse(text: String): Pair<Int, Int?>? {
        val t = mine(text)
        val h = patterns.asSequence().flatMap { it.findAll(t) }.firstNotNullOfOrNull { hours(it.groupValues[1], "с половиной" in it.value) }
            ?: if (awful.take(4).any { it in t } && "час" !in t) 0 else null
        if (h == null || h !in 0..14) return null
        val mark = mark(t) ?: if (h <= 4) 2 else null
        return h to mark
    }

    private fun hours(raw: String, half: Boolean): Int? {
        val d = raw.replace(',', '.').toDoubleOrNull()
        val v = d ?: nums[raw]?.toDouble() ?: return null
        return Math.round(v + if (half) .5 else 0.0).toInt()
    }

    /** Somebody else's night («мама спала 3 часа») must not fill in the user's. */
    private fun mine(s: String) = norm(Whose.onlyMine(s, listOf("спал", "поспал", "проспал", "спит", "сна", "высп", "уснуть", "заснуть", "бессонн", "кошмар", "просып", "проснул")))

    private fun norm(s: String) = s.lowercase().replace('ё', 'е').replace(Regex("\\s+"), " ")

    /** Words about a sleep problem in an entry (falling asleep, waking up, too little). */
    fun complaint(text: String): Boolean {
        val t = mine(text)
        return awful.any { it in t } || bad.any { it in t } ||
            listOf("не могу уснуть", "не мог уснуть", "не могла уснуть", "не могу заснуть", "долго не мог", "долго не могла", "мало сплю", "мало спал", "недосып",
                "can't sleep", "couldn't sleep", "can't fall asleep", "not enough sleep").any { it in t }
    }

    /**
     * Show the sleep tip: the entry complains about sleep or names a short night (≤ 5 h),
     * or 3 of the last 5 recorded nights were ≤ 5 h.
     */
    fun needTip(text: String, recent: List<Sleep>): Boolean {
        val p = parse(text)
        if (complaint(text) || (p != null && p.first <= 5)) return true
        val last = recent.filter { it.hours > 0 || it.mark > 0 }.sortedBy { it.day }.takeLast(5)
        return last.count { it.hours in 1..5 || it.mark in 1..2 } >= 3
    }
}
