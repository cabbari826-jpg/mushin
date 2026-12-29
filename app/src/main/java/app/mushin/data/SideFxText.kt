package app.mushin.data

import app.mushin.data.Polarity.Presence
import app.mushin.data.Polarity.Word

/**
 * Side effects the user mentions in an entry. A doctor reads the result, so only a clearly stated complaint
 * counts: denied («тошноты не было») and doubtful ones stay out.
 */
object SideFxText {
    private class Fx(val name: String, val test: (List<Word>) -> List<IntRange>)

    private fun word(vararg stems: String): (List<Word>) -> List<IntRange> = { ws -> ws.indices.filter { i -> stems.any { ws[i].w.startsWith(it) } }.map { it..it } }
    private fun exact(vararg w: String): (List<Word>) -> List<IntRange> = { ws -> ws.indices.filter { ws[it].w in w }.map { it..it } }
    /** Two words of one part of the sentence, in any order, up to three apart. */
    private fun pair(a: List<String>, b: List<String>): (List<Word>) -> List<IntRange> = { ws ->
        ws.indices.filter { i -> a.any { ws[i].w.startsWith(it) } }.mapNotNull { i ->
            (maxOf(0, i - 3)..minOf(ws.size - 1, i + 3)).filter { j -> j != i && b.any { ws[j].w.startsWith(it) } }.map { minOf(i, it)..maxOf(i, it) }
                .filter { r -> (r.first + 1..r.last).none { ws[it].gap.any { c -> c in ".,;:!?\n()" } } }.minByOrNull { it.last - it.first }
        }
    }
    private fun any(vararg f: (List<Word>) -> List<IntRange>): (List<Word>) -> List<IntRange> = { ws -> f.flatMap { it(ws) } }

    private val list = listOf(
        Fx("сухость во рту", any(pair(listOf("сухост", "сухо", "пересох"), listOf("рот", "рту", "рта", "горл")), { ws -> if (ws.none { w -> listOf("кож", "глаз", "губ", "воздух").any { w.w.startsWith(it) } }) word("сухост")(ws) else emptyList() })),
        Fx("дрожь в руках", any(exact("дрожь", "дрожи", "дрожью"), word("тремор"), pair(listOf("дрожа", "дрожит", "трясут", "трясет", "трясло", "трясли"), listOf("рук", "ладон", "пальц", "колен", "меня")))),
        Fx("тошнота", any(word("тошнота", "тошноты", "тошноту", "тошнотой", "тошноте", "тошнит", "тошнил", "подташн", "мутит", "мутило"))),
        Fx("головная боль", any(pair(listOf("голов"), listOf("бол", "раскалыв")), word("мигрен"))),
        Fx("потливость", any(word("потею", "потел", "потлив", "вспотел"), exact("пот"))),
        Fx("сонливость днём", any(word("сонлив"), pair(listOf("клонит", "клонило"), listOf("сон", "сну")))),
        Fx("головокружение", any(word("головокруж"), pair(listOf("голов"), listOf("кружит", "кружил")))),
        Fx("бессонница", word("бессонниц")),
    )
    private val asleep = Regex("(?:^| )не (?:мог(?:у|ла?|ли)?|получ\\S+|удал\\S+) (?:\\S+ ){0,2}(?:за|у)снуть(?: |$)|(?:^| )не (?:спится|спалось)(?: |$)")
    private val hungry = Regex("(?:^| )не (?:хочу|хочется|хотелось|могу) (?:\\S+ )?(?:есть|кушать)(?: |$)")

    /** «у мамы болит голова» is not the user's complaint, and a doubt stays out too. */
    private fun mine(ws: List<Word>, at: IntRange) = Whose.owner(ws, at) == Whose.Owner.MINE

    /** Names of the side effects stated in [text]. */
    fun find(text: String): Set<String> {
        val ws = Polarity.words(text)
        val out = linkedSetOf<String>()
        for (fx in list) if (fx.test(ws).any { r ->
                // «не» between the two words: «голова не болит», «голова сегодня почти не болит»
                val inside = ws.subList(r.first, r.last + 1).map { it.w }
                (r.first == r.last || inside.withIndex().none { (k, w) -> w == "нет" || w == "не" && inside.getOrNull(k + 1)?.startsWith("переста") != true && inside.getOrNull(k + 1)?.startsWith("проход") != true } || "только" in inside) &&
                    Polarity.presence(ws, r, noun = r.first != r.last) == Presence.PRESENT && mine(ws, r)
            }) out += fx.name
        if (ws.indices.any { (ws[it].w == "аппетит" || ws[it].w == "аппетита" || ws[it].w == "аппетитом") && Polarity.state(ws, it) == Polarity.State.POOR && mine(ws, it..it) }) out += "нет аппетита"
        // the same for phrases found in the joined line: the word at the match tells whose it is
        fun own(re: Regex, line: String) = re.findAll(line).any { m ->
            fun at(end: Int) = (line.substring(0, end).split(' ').count { it.isNotEmpty() && it != "|" } - 1).coerceIn(0, ws.lastIndex)
            val last = at(m.range.first + m.value.trimEnd(' ', '|').length); val n = m.value.split(' ').count { it.isNotEmpty() && it != "|" }
            mine(ws, (last - n + 1).coerceAtLeast(0)..last)
        }
        val line = ws.joinToString(" ") { (if (it.gap.any { c -> c in ".,;:!?\n" }) "| " else "") + it.w }
        if (own(asleep, line)) out += "бессонница"
        if (own(hungry, line)) out += "нет аппетита"
        return out
    }
}
