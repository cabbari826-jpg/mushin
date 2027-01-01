package app.mushin.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PatternsTest {
    @org.junit.Before fun russian() { I18n.lang = "ru" }
    private val now = System.currentTimeMillis()
    private fun e(id: Long, hoursAgo: Long, text: String, vararg f: Pair<String, Int>) = Entry(id, now - hoursAgo * 3600_000, text, f.map { Felt(it.first, it.second) })

    @Test fun waitingChainFromEntries() {
        val es = listOf(
            e(1, 100, "Весь вечер ждал ответа, проверял телефон каждые пять минут. А вдруг я что-то не то написал", "Тревога" to 70),
            e(2, 90, "Поиграл с друзьями, стало легче", "Облегчение" to 50),
            e(3, 50, "Опять не отвечает. Проверяю телефон, а что если она решила", "Тревога" to 75),
            e(4, 45, "Погулял вечером, отпустило", "Спокойствие" to 50),
            e(5, 10, "Обычный день, кофе", "Радость" to 40),
        )
        val p = Patterns.find(es, emptyList()).first()
        assertEquals("Долгое ожидание ответа", p.title)
        assertEquals(2, p.times)
        assertEquals("Тревога", p.feeling)
        assertEquals("«А что, если…»", p.thought)
        assertEquals("Проверяю телефон снова и снова", p.action)
        assertTrue(p.seen.all { it })
    }

    @Test fun shortSleepFromSleepData() {
        val d = java.time.LocalDate.now()
        val sleep = (1..3).map { Sleep(d.minusDays(it.toLong()).toString(), 2, 5) }
        val p = Patterns.find(listOf(e(1, 30, "Тяжёлый день", "Усталость" to 60)), sleep).first { it.title == "Короткий сон" }
        assertEquals(3, p.times)
        assertFalse(p.seen[3]) // nothing seen yet that helped: shown as a suggestion
    }

    @Test fun nothingFromOneMention() {
        assertTrue(Patterns.find(listOf(e(1, 5, "На работе завал", "Напряжение" to 60)), emptyList()).isEmpty())
    }

    private fun helped(vararg t: String, title: String = "Завал на работе") = Patterns.find(t.mapIndexed { i, x -> e(i + 1L, 200L - i * 30, x, "Напряжение" to 60) }, emptyList()).firstOrNull { it.title == title }
    private val busy = "Опять дедлайн."

    /** «сказал» is not «зал», «воодушевлён» is not «душ», «долго» is not «долг», «испортил» is not «спорт». */
    @Test fun partsOfOtherWordsAreNotFound() {
        val p = helped("$busy Она сказала, что всё нормально, стало легче", "$busy Он сказал мне то же, легче. Долго думал, воодушевлён, испортил ужин")!!
        assertFalse(p.helped, p.seen[3]); assertEquals(null, p.from[3])
        assertEquals(null, helped("День длился долго", "Долго ждал автобус", title = "Деньги"))
        assertEquals(null, helped("На работе спокойно", "На работе был праздник"))
    }

    @Test fun realHelpIsFoundWithItsWords() {
        val p = helped("$busy Сходил в зал, стало легче", "$busy Был в зале. Отпустило")!!
        assertEquals("Спорт", p.helped); assertTrue(p.said); assertTrue(p.from[3], "в зале" in p.from[3]!!)
        assertEquals("Душ или ванна", helped(busy, "$busy Принял душ, полегчало")!!.helped)
    }

    @Test fun deniedPlannedAndOthersDoNotCount() {
        for (x in listOf("Не ходил в зал, стало легче от чая", "Завтра пойду в зал, станет легче", "Хочу на прогулку, тогда будет легче", "Был в зале, но легче не стало", "Утром был в зале. Потом работал. Потом ел суп. Мама позвонила, стало легче"))
            assertFalse(x, helped(busy, "$busy $x")!!.seen[3])
    }

    /** A lighter mood later is only «после этого», and never goes to the doctor or the month story as help. */
    @Test fun lighterMoodIsNotProof() {
        val es = listOf(e(1, 100, busy, "Тревога" to 80), e(2, 90, "Гулял по парку", "Радость" to 40), e(3, 50, busy, "Тревога" to 80))
        val p = Patterns.find(es, emptyList()).single()
        assertEquals("Прогулка", p.helped); assertTrue(p.seen[3]); assertFalse(p.said)
    }

    @Test fun doctorGetsOnlyWhatWasWritten() {
        val es = listOf(e(1, 100, busy, "Тревога" to 80), e(2, 50, busy, "Тревога" to 80))
        val r = Report.text(Profile(name = "J"), es, emptyList(), emptyList(), 14)
        assertTrue(r, "Завал на работе: 2" in r); assertFalse(r, "Я не успею" in r || "Список дел" in r || "Сижу допоздна" in r)
    }

    @Test fun factsAreCountedCorrectedAndRemoved() {
        val es = listOf(e(1, 100, "$busy Листаю ленту", "Тревога" to 80), e(2, 50, "$busy Был в зале, стало легче", "Тревога" to 80), e(3, 20, "Гулял по парку. Не листал ленту"))
        fun f(ed: Map<String, String> = emptyMap()) = Patterns.facts(es, emptyList(), ed)
        assertEquals(setOf("Завал на работе", "Листаю ленту, залипаю", "Спорт", "Прогулка"), f().map { it.key }.toSet())
        assertEquals(1, f().single { it.key == "Листаю ленту, залипаю" }.times)
        val own = mapOf("Спорт" to "Тренажёры", "Завал на работе" to "")
        assertTrue(f(own).none { it.key == "Завал на работе" }); assertTrue(f(own).filter { it.key == "Спорт" }.all { it.label == "Тренажёры" && it.edited })
        assertTrue("a removed topic leaves the patterns", Patterns.find(es, emptyList(), edits = own).isEmpty())
        val p = Patterns.find(es, emptyList(), edits = mapOf("Спорт" to "Тренажёры")).single(); assertEquals("Тренажёры", p.helped)
        assertFalse(Patterns.find(es, emptyList(), edits = mapOf("Спорт" to "")).single().seen[3])
        val r = Report.text(Profile(), es, emptyList(), emptyList(), 14, Extras(factEdits = own)); assertFalse(r, "Завал" in r)
    }

    @Test fun shortNightsInWords() {
        assertEquals(null, helped("Спал часов десять", "Спал часов девять", title = "Короткий сон"))
        assertTrue(helped("Спал часа четыре", "Спал часов пять", title = "Короткий сон") != null)
    }
}
