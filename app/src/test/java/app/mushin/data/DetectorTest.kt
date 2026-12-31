package app.mushin.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DetectorTest {
    @org.junit.Before fun russian() { I18n.lang = "ru" }
    private fun names(t: String, l: Learned = Learned()) = Detector.suggest(t, l).map { it.name }

    @Test fun prototypeEntry() {
        val s = names("Спал часов пять, проснулся разбитым. Полдня ждал ответа на сообщение и не мог сосредоточиться. Вечером поиграл с друзьями, стало легче.")
        assertTrue(s.toString(), "Усталость" in s && "Тревога" in s && "Облегчение" in s && "Напряжение" in s)
    }

    @Test fun negation() {
        assertFalse("Грусть" in names("мне не грустно"))
        assertTrue("Грусть" in names("мне грустно"))
    }

    @Test fun intensity() {
        val strong = Detector.suggest("очень устал").first().intensity
        val plain = Detector.suggest("устал").first().intensity
        val weak = Detector.suggest("немного устал").first().intensity
        assertTrue("$weak < $plain < $strong", weak < plain && plain < strong)
        assertTrue(Detector.suggest("устал пиздец").first().intensity > plain)
    }

    @Test fun wordForms() {
        assertTrue("Тревога" in names("тревожно весь день"))
        assertTrue("Тревога" in names("тревожился"))
        assertTrue("Раздражение" in names("меня это бесило"))
    }

    @Test fun slangAndGenZ() {
        assertTrue("Напряжение" in names("дико кринжую"))
        assertTrue("Усталость" in names("сдох"))
        assertTrue("Апатия" in names("похуй уже"))
        assertTrue("Раздражение" in names("тильтую весь вечер"))
        assertTrue("Воодушевление" in names("увидел краша"))
        assertTrue("Тревога" in names("I'm so anxious today"))
        assertTrue("Радость" in names("lmao that was fire"))
        assertTrue("Радость" in names("😂😂"))
    }

    @Test fun noFalseFriends() {
        assertTrue(names("купил злаки и пустырник").isEmpty())
    }

    @Test fun learnsFromEdits() {
        val text = "сегодня был созвон с начальницей"
        assertTrue(names(text).isEmpty())
        var l = Learned()
        repeat(2) { l = Detector.learn(text, Detector.suggest(text, l), listOf(Felt("Тревога", 60)), l) }
        assertTrue(names("опять созвон", l).toString(), "Тревога" in names("опять созвон", l))
        // one removal leaves a question, the second one silences the word
        val t2 = "класс, на работе дедлайн и напряжение"
        val sug = Detector.suggest(t2, l)
        l = Detector.learn(t2, sug, sug.filter { it.name != "Радость" }.map { Felt(it.name, it.intensity) }, l)
        assertTrue(Detector.suggest(t2, l).single { it.name == "Радость" }.unsure)
        val again = Detector.suggest(t2, l)
        l = Detector.learn(t2, again, again.filter { it.name != "Радость" }.map { Felt(it.name, it.intensity) }, l)
        assertFalse("Радость" in names(t2, l))
        assertEquals(true, "Напряжение" in names(t2, l))
    }

    @Test fun shorthand() {
        val plain = Detector.suggest("устал").first().intensity
        assertTrue(Detector.suggest("оч устал").first().intensity > plain)
        assertTrue(Detector.suggest("ппц устал").first().intensity > plain)
        assertTrue("Грусть" in names("грууустно"))
        assertTrue("Тревога" in names("щас тревожно"))
        assertTrue("Радость" in names("ну ты даешь)))"))
        assertTrue("Грусть" in names("опять один((("))
        assertTrue("Благодарность" in names("спс тебе"))
        assertTrue("Радость" in names("хд"))
    }

    @Test fun learnsWordForms() {
        var l = Learned()
        repeat(2) { l = Detector.learn("опять дедлайн", Detector.suggest("опять дедлайн", l), listOf(Felt("Напряжение", 60)), l) }
        assertTrue("Напряжение" in names("три дедлайна на неделе", l))
        assertTrue("Напряжение" in names("с дедлайнами беда", l))
    }

    @Test fun learnsPairs() {
        var l = Learned()
        repeat(2) { l = Detector.learn("я не выспался", Detector.suggest("я не выспался", l), listOf(Felt("Усталость", 60)), l) }
        assertTrue("Усталость" in names("опять не выспалась ночью", l))
    }

    @Test fun confirmationsStrengthen() {
        val text = "мне грустно"
        var l = Learned()
        val before = Detector.suggest(text, l).first().intensity
        repeat(3) { val s = Detector.suggest(text, l); l = Detector.learn(text, s, s.map { Felt(it.name, it.intensity) }, l) }
        assertTrue(Detector.suggest(text, l).first().intensity > before)
    }

    @Test fun sarcasmIsPale() {
        val s = Detector.suggest("так заебись, болит горло")
        assertTrue(s.first { it.name == "Радость" }.unsure)
        assertFalse(Detector.suggest("так заебись, выходной").first { it.name == "Радость" }.unsure)
    }

    @Test fun personalModelLearnsFromEntries() {
        var p = Personal()
        repeat(12) { p = p.train("вечером созвон с начальником, проект горит", listOf(Felt("Тревога", 70))) }
        repeat(12) { p = p.train("гуляли с собакой в парке", listOf(Felt("Спокойствие", 50))) }
        assertEquals("Тревога", p.predict("завтра опять созвон с начальником").first().first)
        assertEquals("Спокойствие", p.predict("долго гуляли в парке").first().first)
        // and it reaches the suggestions, pale while the model is young
        val s = Detector.suggest("завтра опять созвон с начальником", Learned(personal = p)).first { it.name == "Тревога" }
        assertTrue(s.unsure)
    }
}
