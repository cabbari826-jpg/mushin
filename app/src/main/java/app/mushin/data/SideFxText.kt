package app.mushin.data

/**
 * Side effects the user mentions in an entry. A doctor reads the result, so a complaint counts only when it
 * is stated: «тошноты не было», «голова не болит», «дрожь прошла» and «хороший аппетит» are not complaints,
 * while «тошнота не проходит» is.
 */
object SideFxText {
    private class Fx(val name: String, val test: (List<String>) -> IntRange?)

    private fun word(vararg stems: String): (List<String>) -> IntRange? = { ws -> ws.indexOfFirst { w -> stems.any { w.startsWith(it) } }.takeIf { it >= 0 }?.let { it..it } }
    /** Two words of one clause, in any order, up to [gap] apart. */
    private fun pair(a: List<String>, b: List<String>, gap: Int = 3): (List<String>) -> IntRange? = r@{ ws ->
        for (i in ws.indices) if (a.any { ws[i].startsWith(it) }) for (j in ws.indices) if (i != j && kotlin.math.abs(i - j) <= gap && b.any { ws[j].startsWith(it) }) return@r minOf(i, j)..maxOf(i, j)
        null
    }
    private fun any(vararg f: (List<String>) -> IntRange?): (List<String>) -> IntRange? = { ws -> f.firstNotNullOfOrNull { it(ws) } }

    private val list = listOf(
        Fx("сухость во рту", any(pair(listOf("сухост", "сухо", "пересох"), listOf("рот", "рту", "рта", "горл")), { ws -> if (ws.none { it.startsWith("кож") || it.startsWith("глаз") || it.startsWith("губ") }) word("сухост")(ws) else null })),
        Fx("дрожь в руках", any({ ws -> ws.indexOfFirst { it.startsWith("дрож") && !it.startsWith("дрожж") || it.startsWith("тремор") }.takeIf { it >= 0 }?.let { it..it } }, pair(listOf("трясут", "трясет", "трясло", "трясли"), listOf("рук", "ладон", "пальц", "меня")))),
        Fx("тошнота", word("тошн", "подташн", "мутит", "мутило")),
        Fx("головная боль", any(pair(listOf("голов"), listOf("бол", "раскалыв")), word("мигрен"))),
        Fx("потливость", any(word("потею", "потел", "потлив", "вспотел"), { ws -> ws.indexOfFirst { it == "пот" }.takeIf { it >= 0 }?.let { it..it } })),
        Fx("сонливость днём", any(word("сонлив"), pair(listOf("клонит", "клонило"), listOf("сон", "сну")))),
        Fx("головокружение", any(word("головокруж"), pair(listOf("голов"), listOf("круж")))),
    )

    /** Words that cancel everything after them in the clause, and those that cancel only the next words. */
    private val noneOf = setOf("нет", "без", "ни", "никакой", "никакого", "никаких", "нету")
    private val gone = listOf("прошл", "прошел", "пропал", "исчез", "отпустил", "ушла", "ушел", "ушло", "перестал", "закончил")
    private val asleep = Regex("(?:^| )не (?:мог(?:у|ла?|ли)?|получ\\S+|удал\\S+) (?:\\S+ ){0,2}(?:за|у)снуть(?: |$)|(?:^| )не (?:спится|спалось)(?: |$)")

    private fun words(clause: String) = Regex("[а-яa-z]+").findAll(clause).map { it.value }.toList()

    /** Is the complaint at [at] denied inside its clause? */
    private fun denied(ws: List<String>, at: IntRange): Boolean {
        val before = ws.subList(0, at.first); val inside = ws.subList(at.first, at.last + 1); val after = ws.subList(at.last + 1, ws.size)
        if (before.any { it in noneOf }) return true
        // «не тошнит», «совсем не болит голова»; «не только тошнит» is still a complaint
        val near = before.takeLast(2)
        val i = near.lastIndexOf("не"); if (i >= 0 && near.getOrNull(i + 1).let { it != "только" && it != "могу" && it != "просто" }) return true
        if (inside.contains("не") || inside.contains("нет")) return true
        if (near.any { w -> gone.any { w.startsWith(it) } } && "не" !in before) return true
        for ((k, w) in after.withIndex()) {
            if (w == "нет" || w == "нету") return true
            if (w == "не") { val n = after.getOrNull(k + 1).orEmpty(); return n in setOf("было", "была", "был", "бывает", "беспокоит", "беспокоила", "мучает", "чувствую", "чувствовал", "чувствовала", "замечал", "замечала", "замечаю", "болит", "болела", "кружится", "кружилась", "дрожат", "дрожали", "трясутся") }
            if (gone.any { w.startsWith(it) }) return true
        }
        return false
    }

    private fun appetite(ws: List<String>): Boolean {
        val i = ws.indexOfFirst { it == "аппетит" || it == "аппетита" }
        if (i < 0) return Regex("(?:^| )не (?:хочу|хочется|хотелось|могу) (?:\\S+ )?(?:есть|кушать)(?: |$)").containsMatchIn(ws.joinToString(" "))
        val near = ws.subList(maxOf(0, i - 3), i) + ws.subList(i + 1, minOf(ws.size, i + 4))
        val bad = listOf("пропал", "плохо", "слаб", "сниз", "исчез", "ушел", "нулев", "никак")
        val hit = near.indexOfFirst { w -> bad.any { w.startsWith(it) } }
        if (hit >= 0) return near.getOrNull(hit - 1) != "не"
        return ws[i] == "аппетита" && near.any { it == "нет" || it == "нету" || it == "без" || it == "не" }
    }

    /** Names of the side effects stated in [text]. */
    fun find(text: String): Set<String> {
        val out = linkedSetOf<String>()
        var list0 = false // the clause before was «нет …»: «нет тошноты, дрожи и боли» goes on denying
        for (clause in text.lowercase().replace('ё', 'е').split(Regex("[.,;:!?\\n()]+|\\s(?:но|а|зато|однако)\\s"))) {
            val ws = words(clause); if (ws.isEmpty()) continue
            val goesOn = list0 && ws.size <= 4 && ws.last().let { it.endsWith("ы") || it.endsWith("и") }
            if (!goesOn) for (fx in list) fx.test(ws)?.let { if (!denied(ws, it)) out += fx.name }
            if (!goesOn && appetite(ws)) out += "нет аппетита"
            val line = ws.joinToString(" ")
            if (asleep.containsMatchIn(line) || (word("бессонниц")(ws)?.let { !denied(ws, it) } == true && !goesOn)) out += "бессонница"
            list0 = goesOn || ws.any { it in noneOf }
        }
        return out
    }
}
