package app.mushin.data

import app.mushin.data.Polarity.Word

/**
 * Whose feeling or symptom is it? «У мамы болит голова», «маме тревожно», «друг устал» are about somebody else;
 * «из-за мамы болит голова», «мама болеет, мне тревожно», «мама меня бесит» are the user's own. An entry is
 * the user's by default: OTHER needs a person in the right place of the sentence, not just a person nearby.
 */
object Whose {
    enum class Owner { MINE, OTHER, UNSURE }

    private enum class Case { NOM, GEN, DAT, ACC }
    /** gender: м, ж, or р for plural. */
    private class Form(val case: Case, val g: Char)

    // nominative genitive dative accusative
    private val table = """
        м: папа папы папе папу; отец отца отцу отца; папаша папаши папаше папашу; брат брата брату брата; братик братика братику братика; сын сына сыну сына; сынок сынка сынку сынка; муж мужа мужу мужа; дед деда деду деда;
        м: дедушка дедушки дедушке дедушку; дядя дяди дяде дядю; друг друга другу друга; парень парня парню парня; ребенок ребенка ребенку ребенка; малыш малыша малышу малыша; сосед соседа соседу соседа; коллега коллеги коллеге коллегу;
        м: начальник начальника начальнику начальника; шеф шефа шефу шефа; босс босса боссу босса; бывший бывшего бывшему бывшего; племянник племянника племяннику племянника; кот кота коту кота; пес пса псу пса; щенок щенка щенку щенка;
        м: одногруппник одногруппника одногруппнику одногруппника; одноклассник одноклассника однокласснику одноклассника; приятель приятеля приятелю приятеля; клиент клиента клиенту клиента; он него ему его;
        ж: мама мамы маме маму; мамочка мамочки мамочке мамочку; мать матери матери мать; матушка матушки матушке матушку; сестра сестры сестре сестру; сестренка сестренки сестренке сестренку; дочь дочери дочери дочь; дочка дочки дочке дочку; жена жены жене жену;
        ж: бабушка бабушки бабушке бабушку; бабуля бабули бабуле бабулю; тетя тети тете тетю; подруга подруги подруге подругу; девушка девушки девушке девушку; соседка соседки соседке соседку; начальница начальницы начальнице начальницу;
        ж: бывшая бывшей бывшей бывшую; племянница племянницы племяннице племянницу; свекровь свекрови свекрови свекровь; теща тещи теще тещу; кошка кошки кошке кошку; собака собаки собаке собаку; она нее ей ее;
        р: родители родителей родителям родителей; дети детей детям детей; друзья друзей друзьям друзей; подруги подруг подругам подруг; сыновья сыновей сыновьям сыновей; дочки дочек дочкам дочек; братья братьев братьям братьев; сестры сестер сестрам сестер;
        р: коллеги коллег коллегам коллег; соседи соседей соседям соседей; ребята ребят ребятам ребят; кошки кошек кошкам кошек; они них им их
    """
    private val names = ("м: саша женя валя миша паша дима ваня коля петя вова леша алеша никита илья саня леня витя костя антон артем максим макс иван сергей андрей алексей денис егор кирилл олег игорь роман руслан тимур павел михаил дмитрий николай владимир том; " +
        "ж: лена аня маша даша катя оля таня юля ира света наташа ксюша лиза соня полина алина арина диана карина марина ирина елена анна мария дарья екатерина ольга татьяна юлия светлана наталья вика виктория алена яна кристина вероника мэри")

    private val forms: Map<String, List<Form>> = HashMap<String, MutableList<Form>>().also { m ->
        fun add(w: String, c: Case, g: Char) { m.getOrPut(w) { mutableListOf() } += Form(c, g) }
        table.trim().lines().forEach { l -> val g = l.trim()[0]; l.trim().drop(2).split(';').map { it.trim().split(' ') }.filter { it.size == 4 }.forEach { r -> Case.entries.forEach { c -> add(r[c.ordinal], c, g) } } }
        names.split("; ").forEach { l -> l.drop(3).split(' ').forEach { add(it, Case.NOM, l[0]) } }
        listOf("которого", "которой", "которых").forEach { add(it, Case.GEN, 'р') }
    }
    private fun Word.isA(c: Case) = forms[w]?.any { it.case == c } == true

    private val self = setOf("я", "мне", "меня", "мы", "нам", "нас")
    private val firstPerson = setOf("могу", "хочу", "сплю", "терплю", "люблю", "лежу", "сижу", "плачу", "хожу", "живу", "вижу", "грущу", "скучаю", "ненавижу", "нахожусь", "мучаюсь")
    private val notVerb = setOf("шею", "идею", "статью", "семью", "аллею", "батарею", "галерею", "неделею", "стаю", "чаю", "краю", "раю", "случаю", "маю", "трамваю")
    /** «переживаю», «боюсь», «чувствую»: only the writer speaks like this. */
    private fun first(w: String) = w in firstPerson || w == "чувствую" || w.length > 4 && w !in notVerb && (w.endsWith("аю") || w.endsWith("яю") || w.endsWith("ею") || w.endsWith("юсь") || w.endsWith("усь"))

    private val preps = setOf("из-за", "за", "от", "про", "о", "об", "обо", "с", "со", "без", "для", "к", "ко", "по", "на", "в", "во", "при", "ради", "после", "до", "перед", "между", "из", "над", "под", "благодаря", "насчет", "кроме", "вместо", "против", "возле", "около", "рядом", "вокруг")
    private val possessive = setOf("моей", "моего", "моих", "моему", "моим", "мою", "моя", "мой", "мои", "нашей", "нашего", "наших", "нашему", "нашим", "нашу", "наша", "наш", "наши", "своей", "своего", "своих", "своему", "своим", "свою", "его", "ее", "их", "одной", "одного", "лучшей", "лучшего", "лучший", "лучшая", "младшей", "младшего", "младший", "младшая", "старшей", "старшего", "старший", "старшая", "маленького", "маленькой", "самой", "самого", "этой", "этого", "бедная", "бедный", "бедной", "бедного")
    /** The preposition that governs the person at [i], looking over «моей лучшей». */
    private fun prep(ws: List<Word>, i: Int, from: Int): String? {
        var k = i - 1; var n = 0
        while (k >= from && n < 2 && ws[k].w in possessive) { k--; n++ }
        return ws.getOrNull(k)?.w?.takeIf { k >= from && (it == "у" || it in preps) }
    }

    /** Verbs of being somewhere: «был у мамы» is a visit. */
    private val visit = listOf("был", "сиде", "сиж", "ночева", "ночую", "гостил", "гощ", "остал", "остаю", "живу", "жил", "побыва", "находи", "отдохн", "отдыха", "посиде", "поел", "работа", "спрос", "спраш", "узна", "проси", "попрос", "отпрос", "учу", "учил", "взял", "забрал")

    // what a person can be seen to feel; causing verbs («мама бесит», «друг обидел») are about the writer
    private val states = listOf("устал", "груст", "грущ", "печал", "плака", "плаче", "рыда", "боит", "боял", "волну", "волнов", "нерв", "тревожит", "тревожн", "беспокоит", "беспокоил", "пережива", "злит", "злил", "злы", "злая", "злой", "зол", "психу", "психов", "панику", "депресс", "скуча", "тоску", "радует", "радовал", "смее", "смеял", "улыба", "счастл", "доволь", "довол", "спокой",
        "расстро", "обидел", "обижа", "обижен", "рад", "веселая", "веселый", "веселит", "выгор", "одинок", "более", "болел", "болит", "заболел", "приболел", "страда", "испуга", "напуган", "напряжен", "раздражен", "раздражит", "разочаров", "измот", "вымот", "выжат", "разбит", "уныл", "апатич", "сонн", "спал", "спит", "спят", "высп", "выспал", "потее", "потел", "вспотел", "дрож", "тряс", "страдал", "взволнов", "восторг", "бешен", "взбес", "задолбал", "заебал", "ленит", "зева", "вдохновл", "вдохнов", "воодуш", "мучает", "мучил", "просыпа", "засыпа", "уснул", "заснул")
    private val reflexive = listOf("злит", "злил", "радует", "радовал", "расстроил", "обидел", "обижа", "беспокоил", "беспокоит", "тревожит", "волнует", "волновал", "нервиру", "испуга", "разочаровал", "напряг", "взбесил", "вымотал", "измотал", "мучает", "мучил", "вдохновил", "вдохновля", "раздража", "задолбал", "заебал", "воодушевил", "веселит", "раздражит")
    private val states1 = setOf("рад", "рада", "рады", "зол", "зла", "злы")
    private fun state(w: String) = w in states1 || w == "мог" || w.startsWith("могл") || w == "может" || states.any { it.length > 3 && w.startsWith(it) } && !(reflexive.any { w.startsWith(it) } && !w.endsWith("ся") && !w.endsWith("сь") && !w.endsWith("н") && !w.endsWith("на") && !w.endsWith("ны"))
    private fun agrees(w: String, g: Char): Boolean = when {
        w.endsWith("ть") || w.endsWith("ться") -> true
        w.endsWith("ой") -> g != 'р'
        w == "мог" -> g == 'м'
        w in states1 -> (g == 'м') == (w == "рад" || w == "зол") && (g == 'р') == w.endsWith("ы")
        listOf("ит", "ет", "ится", "ется").any { w.endsWith(it) } -> g != 'р'
        listOf("ят", "ат", "ют", "ут", "ятся", "ются", "атся", "утся", "ли", "лись", "ны", "ые", "ие", "вы").any { w.endsWith(it) } -> g == 'р'
        listOf("ла", "лась", "на", "ая", "ва").any { w.endsWith(it) } -> g == 'ж'
        else -> g == 'м' && listOf("л", "лся", "ен", "ан", "ый", "ой", "ий", "ок", "ив").any { w.endsWith(it) }
    }
    /** «тошнит», «трясёт»: happens to someone in the accusative. */
    private val happens = listOf("тошн", "подташн", "мутит", "мутил", "трясет", "трясл", "накрыва", "накрыл", "беси", "раздража", "тревожит", "пугает", "беспоко", "муча", "клонит", "клонил", "рвет", "рвал", "злит", "радует", "расстро", "вымот", "волнует", "нервиру", "достал", "задолбал")
    private val feels = listOf("чувств", "ощуща", "испыт", "страда", "мучае", "мучил", "жалу", "пережива", "впал", "впада", "ходит", "сидит", "лежит", "живет", "борется", "лечит", "боле", "схлопот", "ловит", "словил", "пребыва", "находит")
    private val says = listOf("говор", "сказал", "скажет", "пиш", "написал", "жалу", "призна", "рассказ", "считает", "думает", "утвержда", "ответил", "кинул", "уверя")
    private fun List<String>.of(w: String) = any { w.startsWith(it) }
    /** «тревожно», «плохо», «не спится»: happens to someone in the dative. */
    private fun impersonal(w: String) = w.length > 3 && (w.endsWith("но") || w.endsWith("хо") || w.endsWith("ко") || w.endsWith("ло") || w.endsWith("во")) || w == "лень" || w == "пофиг" || w == "похуй" || w == "плевать" || w == "жаль" || w.endsWith("ится") || w.endsWith("ется") || w == "лучше" || w == "хуже" || w == "легче"
    private val glue = setOf("очень", "так", "было", "стало", "бывает", "сейчас", "сегодня", "вчера", "опять", "снова", "тоже", "все", "еще", "уже", "совсем", "как-то", "часто", "иногда", "реально", "прям", "просто", "явно", "постоянно", "сильно", "немного", "чуть", "весь", "день", "утром", "вечером", "ночью", "правда", "не", "ни", "всегда", "и", "видимо", "похоже", "видно", "кажется", "какая-то", "какой-то", "такая", "такой", "такие", "была", "был", "были", "вся", "там", "теперь", "целый", "из-за")

    private fun cut(ws: List<Word>, i: Int) = Polarity.edge(ws, i)
    private fun stop(ws: List<Word>, i: Int) = i > 0 && ws[i].gap.any { it in ".!?;\n…" }

    /** Whose is the thing named by the words [at]? */
    fun owner(ws: List<Word>, at: IntRange): Owner {
        val hit = (at.first..at.last).map { ws[it].w }
        if (hit.any { first(it) } || hit.any { it in self }) return Owner.MINE
        var from = at.first; while (from > 0 && !cut(ws, from)) from--
        var to = at.last + 1; while (to < ws.size && !cut(ws, to)) to++
        inside(ws, from, at, to)?.let { return it }
        english(ws, from, at.first)?.let { return it }

        // «мама говорит, что ей тревожно» is caught above; «друг сказал, что устал» by who speaks
        var end = from
        val told = ws[from].w in setOf("что", "будто", "мол")
        while (end > 0 && !stop(ws, end)) {
            var b = end - 1; while (b > 0 && !cut(ws, b)) b--
            val part = b until end
            if (part.any { ws[it].w == "я" || first(ws[it].w) }) return Owner.MINE
            if (told && end == from) {
                val who = part.any { ws[it].isA(Case.NOM) && prep(ws, it, b) == null }
                if (who && part.any { says.of(ws[it].w) }) return Owner.OTHER
            }
            if (part.any { ws[it].w in self && prep(ws, it, b).let { p -> p == null || p == "у" } }) return Owner.MINE
            // «у мамы температура, болит голова»: most likely still about her, but not surely
            if (part.any { i -> gen(ws, i, b) && part.none { ws[it].w.let { w -> visit.of(w) } } }) return Owner.UNSURE
            if (part.any { i -> ws[i].isA(Case.DAT) && prep(ws, i, b) == null && (i + 1 until end).firstOrNull { ws[it].w !in glue }?.let { impersonal(ws[it].w) } == true }) return Owner.UNSURE
            if (part.any { i -> ws[i].isA(Case.NOM) && prep(ws, i, b) == null && (i + 1 until end).firstOrNull { ws[it].w !in glue }?.let { state(ws[it].w) } == true } && !hit.any { impersonal(it) }) return Owner.UNSURE
            end = b
        }
        return Owner.MINE
    }

    /** «у мамы», «у моей лучшей подруги», «у Лены». */
    private fun gen(ws: List<Word>, i: Int, from: Int) = prep(ws, i, from) == "у" && ws[i].w !in self && ws[i].w !in possessive && (ws[i].isA(Case.GEN) || ws[i].cap)

    private fun inside(ws: List<Word>, from: Int, at: IntRange, to: Int): Owner? {
        val hit = ws[at.last].w; val one = at.first == at.last
        val words = at.map { ws[it].w }
        val adverb = one && impersonal(hit)
        val verb = words.any { state(it) } && !words.any { it.startsWith("голов") || it.startsWith("рук") }
        for (k in at.first - 1 downTo from) {
            val w = ws[k]; val gap = (k + 1 until at.first).map { ws[it].w }
            val and = "и" in gap; val p = prep(ws, k, from)
            if (w.w in self && (p == null || p == "у")) return Owner.MINE
            if (first(w.w)) return Owner.MINE
            if (w.w.startsWith("мамин") || w.w.startsWith("папин")) if (gap.isEmpty()) return Owner.OTHER
            if (gen(ws, k, from)) {
                if ((from until k).any { visit.of(ws[it].w) }) continue
                if ((from until k).any { ws[it].w == "меня" || ws[it].w == "нас" }) return Owner.MINE // «у меня и у мамы»
                return if (and || adverb || verb && !agreesAny(hit)) Owner.UNSURE else Owner.OTHER
            }
            if (p != null) continue
            val mine = (from until to).any { it !in at && ws[it].w in setOf("меня", "мне", "мной", "нас", "нам", "нами") }
            // «маме стало очень тревожно»; «позвонил маме, грустно» is about the writer
            if (w.isA(Case.DAT) && (adverb || words.any { impersonal(it) }) && gap.all { it in glue || state(it) } && !and) {
                val lead = (from until k).map { ws[it].w }.filter { it !in glue && it !in possessive && it !in setOf("что", "как", "потому", "когда", "а", "но", "если") }
                return if (lead.isEmpty()) Owner.OTHER else Owner.UNSURE
            }
            if (w.isA(Case.ACC) && happens.of(words.first()) && !and && gap.all { it in glue }) {
                if (w.isA(Case.NOM)) continue
                return Owner.OTHER
            }
            if (w.w in setOf("его", "ее", "их") && gap.isEmpty() && (!one || !adverb && !state(hit) && !happens.of(hit) || hit.startsWith("депресс"))) return Owner.OTHER
            val nom = forms[w.w]?.firstOrNull { it.case == Case.NOM }
            if (nom != null && !mine) {
                if (words.any { state(it) && agrees(it, nom.g) }) return if (and) Owner.UNSURE else Owner.OTHER
                if (!and && !adverb && gap.any { feels.of(it) || it == "в" && gap.last() == "в" }) return Owner.OTHER
            }
        }
        for (k in at.last + 1 until minOf(to, at.last + 5)) {
            val w = ws[k]; val gap = (at.last + 1 until k).map { ws[it].w }; val p = prep(ws, k, at.last + 1)
            if (w.w in self) return if (p == null || p == "у") Owner.MINE else null
            if (gen(ws, k, at.last + 1)) return if (gap.any { visit.of(it) } || verb && !words.any { it.startsWith("бол") } ) null else if (adverb) Owner.UNSURE else Owner.OTHER
            if (p != null || !gap.all { it in glue || it in possessive } || "и" in gap) continue
            val noun = !adverb && !verb && !happens.of(words.first())
            if (noun && one && gap.all { it in possessive } && w.isA(Case.GEN)) return Owner.OTHER
            if (happens.of(words.first()) && w.isA(Case.ACC) && !w.isA(Case.NOM)) return Owner.OTHER
            if (adverb && w.isA(Case.DAT) && k == to - 1) return Owner.UNSURE
            val nom = forms[w.w]?.firstOrNull { it.case == Case.NOM }
            if (nom != null && words.any { state(it) && agrees(it, nom.g) }) return if (gap.size <= 1) Owner.OTHER else Owner.UNSURE
        }
        return null
    }
    /** «у мамы плакал» is the writer; «у мамы болела» a part of her. */
    private fun agreesAny(w: String) = w.startsWith("бол") || w.startsWith("тряс") || w.startsWith("дрож") || !w.endsWith("л") && !w.endsWith("ла") && !w.endsWith("лся") && !w.endsWith("лась")

    private val enPeople = setOf("mom", "mum", "mother", "dad", "father", "friend", "friends", "brother", "sister", "son", "daughter", "wife", "husband", "boyfriend", "girlfriend", "grandma", "grandpa", "parents", "boss", "colleague", "cat", "dog", "he", "she", "they", "her", "his", "their")
    private val enBe = setOf("is", "was", "are", "were", "feels", "felt", "has", "had", "have", "got", "gets", "seems", "looks", "suffers", "cries", "cried", "cry", "been", "being")
    private val enPreps = setOf("of", "for", "with", "about", "to", "from", "by", "at", "than", "without", "around", "near", "after", "like")
    private fun english(ws: List<Word>, from: Int, i: Int): Owner? {
        for (k in i - 1 downTo from) {
            val w = ws[k].w
            if (w in setOf("i", "i'm", "me", "i've", "i'd", "we", "we're", "us")) return Owner.MINE
            val base = w.removeSuffix("'s").removeSuffix("'re")
            if (base in enPeople && (k == from || ws[k - 1].w !in enPreps && !(ws[k - 1].w == "my" && k - 1 > from && ws[k - 2].w in enPreps))) {
                val owned = w != base || w in setOf("her", "his", "their")
                val gap = (k + 1 until i).map { ws[it].w }
                if (owned && gap.size <= 2 || gap.any { it in enBe } || !owned && gap.isEmpty() && ws[i].w in enBe) return if ("and" in gap) Owner.UNSURE else Owner.OTHER
            }
        }
        return null
    }

    /** [text] without the parts whose [stems] belong to somebody else: «мама спала 3 часа, а я 8» keeps the second part. */
    fun onlyMine(text: String, stems: List<String>): String {
        val ws = Polarity.words(text); if (ws.isEmpty()) return text
        val out = StringBuilder(text)
        for (i in ws.indices) if (stems.any { ws[i].w.startsWith(it) } && owner(ws, i..i) != Owner.MINE) {
            var a = i; while (a > 0 && !cut(ws, a)) a--
            var b = i; while (b + 1 < ws.size && !cut(ws, b + 1)) b++
            for (k in ws[a].range.first..ws[b].range.last) out.setCharAt(k, ' ')
        }
        return out.toString()
    }
}
