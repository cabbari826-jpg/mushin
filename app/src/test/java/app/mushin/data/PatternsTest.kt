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
}
