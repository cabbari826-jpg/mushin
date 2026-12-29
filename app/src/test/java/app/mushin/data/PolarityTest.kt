package app.mushin.data

import app.mushin.data.Polarity.Presence.ABSENT
import app.mushin.data.Polarity.Presence.PRESENT
import app.mushin.data.Polarity.Presence.UNSURE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Phrases written for these tests; each stands for a construction, not for anybody's message. */
class PolarityTest {
    private val stems = listOf("тревог", "тревож", "тошнот", "груст", "страх", "устал", "злост", "тоск")
    private fun p(t: String): Polarity.Presence { val ws = Polarity.words(t); val i = ws.indexOfFirst { w -> stems.any { w.w.startsWith(it) } }; return Polarity.presence(ws, i..i) }
    private fun all(want: Polarity.Presence, vararg t: String) { val bad = t.filter { p(it) != want }.map { it + " = " + p(it) }; assertTrue("want $want: $bad", bad.isEmpty()) }

    @Test fun absent() = all(ABSENT, "тревоги нет", "Тревожных мыслей нет", "нет тревожных мыслей", "отсутствуют тревожные мысли", "тревожные мысли отсутствуют", "тревоги сегодня совсем нет",
        "сегодня нет никакой тревоги", "без тревоги", "Прошла тревога", "тревога прошла", "тревога к вечеру ушла", "Тревоги не было", "не тревожно", "совсем не тревожно", "не чувствую тревоги", "мне не грустно",
        "я не устал", "никакого страха", "ни тревоги, ни страха", "тревога меня не мучает", "нет злости и тоски", "сейчас уже не так тревожно", "тревоги почти не было")
    @Test fun present() = all(PRESENT, "тревога", "есть тревога", "нет, тревожно", "нет сил, тревога", "нет денег и тревога", "тревога не проходит", "тревога никак не проходит", "тревога так и не прошла", "не только тревога",
        "не просто тревога, а паника", "не могу работать, тревога", "устал нет сил", "устал, но доволен", "не без тревоги", "не знаю почему тревожно", "тревожно, не могу уснуть", "аппетита нет, тошнота", "прошёл день, грустно", "тревога, есть не хочу", "очень устал и не пошёл гулять")
    @Test fun unsure() = all(UNSURE, "раньше тревоги не было", "не хочу грустить", "прошёл тревожный день")

    @Test fun clausesAreSeparate() { val ws = Polarity.words("тревоги нет, но тошнота есть"); assertEquals(ABSENT, Polarity.presence(ws, 0..0)); assertEquals(PRESENT, Polarity.presence(ws, 3..3)) }

    private fun st(t: String): Polarity.State? { val ws = Polarity.words(t); return Polarity.state(ws, ws.indexOfFirst { w -> listOf("аппетит", "настроени", "энерги").any { w.w.startsWith(it) } }) }
    @Test fun resources() {
        listOf("хороший аппетит", "аппетит хороший", "аппетит сегодня хороший", "есть аппетит", "аппетит вернулся", "нет проблем с аппетитом", "настроение отличное", "энергии полно").forEach { assertEquals(it, Polarity.State.GOOD, st(it)) }
        listOf("нет аппетита", "аппетита нет", "аппетит отсутствует", "отсутствует аппетит", "плохой аппетит", "аппетит плохой", "аппетит пропал", "аппетит не очень", "у меня не осталось энергии", "энергии не хватает", "недостаточно энергии", "проблемы с аппетитом", "нет настроения", "настроение ужасное", "энергии ноль", "нехватка сил, энергии нет").forEach { assertEquals(it, Polarity.State.POOR, st(it)) }
        listOf("аппетит", "аппетит не пропал", "нет плохого настроения", "про аппетит не знаю").forEach { assertEquals(it, null, st(it)) }
    }

    private fun names(t: String) = Detector.suggest(t).map { it.name }
    @Test fun dropsFollowTheMeaning() {
        listOf("тревоги нет", "тревожных мыслей нет", "нет тревожных мыслей", "отсутствуют тревожные мысли", "тревога прошла").forEach { assertFalse(it, "Тревога" in names(it)) }
        listOf("нет, тревожно", "нет сил и тревожно", "тревога не проходит").forEach { assertTrue(it, "Тревога" in names(it)) }
        assertTrue("Грусть" in names("нет настроения")); assertTrue("Усталость" in names("энергии совсем нет")); assertTrue("Апатия" in names("пропала мотивация"))
        assertFalse("Радость" in names("аппетит хороший")); assertTrue("Радость" in names("настроение хорошее"))
        assertFalse("Радость" in names("аппетит у меня сегодня был хороший")); assertFalse("Энергия" in names("совсем не осталось энергии")); assertFalse("Спокойствие" in names("не могу спокойно спать"))
        assertTrue("Грусть" in names("я сегодня не в настроении")); assertFalse("Страх" in names("оформил страховку"))
        assertTrue("doubt is a pale drop", Detector.suggest("не хочу грустить").single { it.name == "Грусть" }.unsure)
    }

    @Test fun signalsSkipDenialsButNeverRisk() {
        fun found(t: String) = Signals.report(listOf(Entry(1, System.currentTimeMillis(), t, emptyList())), emptySet()).found.map { it.theme.name }
        assertFalse("Силы" in found("совсем не устал")); assertTrue("Силы" in found("очень устал")); assertTrue("Силы" in found("нет сил"))
        assertFalse("Настроение" in found("тоски нет")); assertTrue("Настроение" in found("тоски нет, но пусто"))
        listOf("не хочу жить", "нет, я не хочу жить", "мыслей о суициде нет", "раньше хотел покончить с собой").forEach { assertTrue(it, Signals.isRisk(it)) }
    }
}
