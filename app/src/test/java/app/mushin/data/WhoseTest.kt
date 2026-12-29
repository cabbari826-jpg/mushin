package app.mushin.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Phrases written for these tests; each stands for a construction, not for anybody's message. */
class WhoseTest {
    private fun bad(want: String, t: List<String>, f: (String) -> String) { val b = t.filter { f(it) != want }.map { "$it = ${f(it)}" }; assertTrue("want $want: $b", b.isEmpty()) }
    private fun fx(t: String) = if (SideFxText.find(t).isEmpty()) "none" else "mine"
    private fun drop(vararg emo: String): (String) -> String = { t -> Detector.suggest(t).filter { it.name in emo }.let { if (it.isEmpty()) "none" else if (it.all { s -> s.unsure }) "pale" else "mine" } }
    private val low = drop("Тревога", "Грусть", "Усталость", "Напряжение", "Страх", "Злость", "Раздражение", "Обида", "Апатия")

    @Test fun othersComplaints() = bad("none", listOf("у мамы болит голова", "У мамы сегодня сильно болит голова", "голова болит у мамы", "у моей лучшей подруги тошнота", "маму тошнит", "Лежу, а сына тошнит", "у него бессонница", "у неё нет аппетита",
        "у друга трясутся руки", "у Лены болит голова", "болит голова у ребёнка", "мамина бессонница", "бессонница у папы", "папа жалуется на головокружение", "папа страдает от бессонницы", "его тошнит с утра", "мама говорит, что болит голова",
        "ребёнок не мог уснуть", "у мамы температура, болит голова", "у мамы болит голова и тошнота", "подруга рассказала, что у неё мигрень", "у собаки пропал аппетит", "мама не хочет есть, у неё тошнота"), ::fx)
    @Test fun ownComplaints() = bad("mine", listOf("из-за мамы болит голова", "болит голова", "поругался с мамой, болит голова", "был у мамы, болит голова", "был у мамы и болит голова", "мама болеет, у меня болит голова", "у мамы болит голова, и у меня болит голова", "у меня и у мамы болит голова",
        "у мамы температура, а меня тошнит", "после разговора с отцом трясутся руки", "меня тошнит от него", "у меня болит голова из-за соседей", "мама пришла, голова болит", "позвонила мама. Болит голова.", "сказал маме, что болит голова", "у мамы болит спина. Тошнит с утра", "без неё бессонница", "мама сказала, что у меня мигрень"), ::fx)

    @Test fun othersFeelings() = bad("none", listOf("маме тревожно", "маме сегодня очень грустно", "мама устала", "мама очень устала", "Сегодня мама грустная", "друг сказал, что устал", "мама боится", "брат злится", "папа в депрессии", "она плачет", "они устали", "у мамы тревога", "у подруги паника", "муж расстроен", "устала мама", "ему страшно", "Маша грустит", "у мамы нет настроения", "мама чувствует тревогу", "сестра переживает"), low)
    @Test fun ownFeelings() = bad("mine", listOf("мама болеет, мне тревожно", "мама болеет, тревожно", "переживаю за маму", "мне грустно без неё", "мама меня бесит", "мама бесит", "друг обидел меня", "друг обидел", "брат раздражает", "мне тревожно у мамы", "боюсь за друга", "мама уехала и грустно", "устал от мамы", "мы с мамой устали",
        "у мамы болит голова, и мне тревожно", "он мне надоел, я устал", "она не отвечает, тревожно", "она ушла, грустно", "мама устала, и я устал", "я устал", "устал", "жалко маму", "мама сказала, что я грустный", "позвонил маме, грустно", "злюсь на брата", "тревога из-за мамы", "страшно за маму", "мама вызывает тревогу"), low)
    @Test fun doubtIsPale() = bad("pale", listOf("у мамы гости, устал", "маме плохо, тревожно"), low)
    @Test fun english() { bad("none", listOf("my mom is sad", "she is anxious", "my friend's anxiety", "my dad feels lonely"), drop("Грусть", "Тревога", "Одиночество")); bad("mine", listOf("i'm sad because of my mom", "my mom is sick and i'm anxious", "anxious about my mom", "she left and i am sad"), drop("Грусть", "Тревога", "Одиночество")) }

    @Test fun joyAboutPeopleStays() = bad("mine", listOf("мама обрадовала", "она классная, мне хорошо", "друг рассмешил, было весело", "рад за брата", "с ней спокойно", "она мне улыбнулась, радостно", "у меня хороший друг"), drop("Радость", "Спокойствие", "Счастье"))
    @Test fun sleepOfOthers() { assertNull(SleepHeard.parse("мама спала 3 часа")); assertEquals(8, SleepHeard.parse("мама спала 3 часа, а я спал 8 часов")!!.first); assertFalse(SleepHeard.complaint("у сына бессонница")); assertEquals(5, SleepHeard.parse("спал 5 часов, у мамы болит голова")!!.first) }
    @Test fun signalsAndTheDoctor() {
        fun found(t: String) = Signals.report(listOf(Entry(1, System.currentTimeMillis(), t, emptyList())), emptySet()).found.map { it.theme.name }
        assertFalse("Силы" in found("Мама очень устала")); assertTrue("Силы" in found("Мама болеет, я устал"))
        listOf("мама говорит, а я не хочу жить", "у мамы гости, не хочу жить").forEach { assertTrue(it, Signals.isRisk(it)) }
        val v = VisitPrep.build(listOf(Entry(1, System.currentTimeMillis(), "у мамы болит голова", emptyList())), emptyList(), emptyList(), emptyList(), 14)
        assertFalse("боль" in v.start + v.blocks.flatMap { it.items }.joinToString())
    }
}
