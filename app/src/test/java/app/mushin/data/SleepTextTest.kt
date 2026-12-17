package app.mushin.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SleepTextTest {
    @Test fun hoursInRussian() {
        mapOf(
            "Спал часов пять, проснулся разбитым" to (5 to 2),
            "спала 7 часов, выспалась" to (7 to 4),
            "восемь часов сна и всё равно устал" to (8 to null),
            "поспал всего три часа" to (3 to 2),
            "спал 6 часов" to (6 to null),
            "спал где-то около 4 ч" to (4 to 2),
            "сплю по 4 часа уже неделю" to (4 to 2),
            "спал пять с половиной часов" to (6 to null),
            "проспал 10 часов и отлично выспался" to (10 to 5),
            "Выспался, спал 9 часов" to (9 to 4),
            "спал 7 часов, но не выспался" to (7 to 2),
            "не спал всю ночь" to (0 to 1),
            "спал час" to (1 to 2),
            "не спал два дня" to (0 to 1),
        ).forEach { (text, want) -> assertEquals(text, want, SleepHeard.parse(text)) }
    }

    @Test fun hoursInEnglish() {
        assertEquals(6 to null, SleepHeard.parse("slept about 6 hours"))
        assertEquals(5 to 2, SleepHeard.parse("5 hours of sleep, slept badly"))
        assertEquals(8 to 4, SleepHeard.parse("Slept 8 hours, slept well"))
    }

    @Test fun notSleep() {
        listOf("Сегодня гулял в парке", "спал хорошо", "3 часа работал", "спал 2 дня назад у друга", "I slept like a baby").forEach {
            assertNull(it, SleepHeard.parse(it))
        }
    }

    @Test fun markWithoutHours() {
        assertEquals(2, SleepHeard.mark("опять не выспался"))
        assertEquals(4, SleepHeard.mark("наконец выспалась"))
        assertEquals(1, SleepHeard.mark("бессонница опять"))
        assertNull(SleepHeard.mark("работа выжала"))
    }

    @Test fun tipWhenSleepIsAProblem() {
        assertTrue(SleepHeard.needTip("Спал часа четыре", emptyList()))
        assertTrue(SleepHeard.needTip("Долго не мог уснуть", emptyList()))
        assertFalse(SleepHeard.needTip("Спал 8 часов, хороший день", emptyList()))
        assertFalse(SleepHeard.needTip("Работа выжала", emptyList()))
        // short nights recorded in the card on 3 of the last 5 days
        val nights = listOf(Sleep("2026-12-12", 3, 7), Sleep("2026-12-13", 0, 5), Sleep("2026-12-14", 2, 6), Sleep("2026-12-15", 3, 4), Sleep("2026-12-16", 4, 8))
        assertTrue(SleepHeard.needTip("Работа выжала", nights))
        assertFalse(SleepHeard.needTip("Работа выжала", nights.map { it.copy(hours = 8, mark = 4) }))
    }
}
