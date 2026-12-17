package app.mushin.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class MedTimelineTest {
    @Before fun russian() { I18n.lang = "ru" }
    private val day = LocalDate.of(2026, 12, 17)
    private fun at(d: LocalDate) = d.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    @Test fun moodAndTension() {
        assertEquals(100, MedTimeline.mood(listOf(Felt("Радость", 50))))
        assertEquals(-100, MedTimeline.mood(listOf(Felt("Грусть", 80))))
        assertEquals(0, MedTimeline.mood(listOf(Felt("Радость", 50), Felt("Грусть", 50))))
        assertNull(MedTimeline.mood(emptyList()))
        assertEquals(80, MedTimeline.tension(listOf(Felt("Тревога", 80), Felt("Злость", 30), Felt("Радость", 90))))
        assertEquals(0, MedTimeline.tension(listOf(Felt("Радость", 90))))
        assertNull(MedTimeline.tension(emptyList()))
    }

    @Test fun compareBeforeAndAfter() {
        val es = (0..14).map { k ->
            val d = day.minusDays(k.toLong())
            Entry(k + 1L, at(d), "", listOf(if (k > 4) Felt("Грусть", 80) else Felt("Спокойствие", 60), Felt("Тревога", if (k > 4) 80 else 40)))
        }
        val sl = (0..14).map { Sleep(day.minusDays(it.toLong()).toString(), 3, if (it > 4) 5 else 7) }
        val fx = listOf(SideFx(day.minusDays(1).toString(), "Дрожь"))
        val c = MedTimeline.compare(MedEvent(day.minusDays(4).toString(), "Бупропион"), es, sl, fx, day)
        assertTrue(c.moodBefore!! < c.moodAfter!!)
        assertEquals(80, c.tensionBefore); assertEquals(40, c.tensionAfter)
        assertEquals(5f, c.sleepBefore); assertEquals(7f, c.sleepAfter)
        assertEquals(mapOf("Дрожь" to 1), c.fxAfter)
        val line = MedTimeline.line(c)
        assertTrue(line, line.startsWith("После начала Бупропион (13 декабря): настроение"))
        assertTrue(line, "сон 5.0 → 7.0 ч" in line && "напряжение 80 → 40" in line)
        app.mushin.EnMode.load(); I18n.lang = "en"
        val en = MedTimeline.line(c)
        assertTrue(en, en.startsWith("After starting Бупропион (13 December): mood"))
    }

    @Test fun tooLittleData() {
        val c = MedTimeline.compare(MedEvent(day.toString(), "X"), emptyList(), emptyList(), emptyList(), day)
        assertTrue(MedTimeline.line(c).endsWith("пока мало записей до и после, чтобы сравнить."))
    }

    @Test fun reportHasChangesAndSideEffects() {
        val ex = Extras(medLog = listOf(MedEvent(LocalDate.now().minusDays(3).toString(), "Буспирон")),
            sideFx = listOf(SideFx(LocalDate.now().minusDays(1).toString(), "Дрожь"), SideFx(LocalDate.now().toString(), "Дрожь")))
        val r = Report.text(Profile(name = "J"), emptyList(), emptyList(), emptyList(), 14, ex)
        assertTrue(r, "Смена схемы и самочувствие:" in r && "После начала Буспирон" in r)
        assertTrue(r, "Побочные эффекты (отмечены в приложении):" in r && "• Дрожь: 2 дня" in r)
    }

    @Test fun medTimesAreReadWhateverWayTyped() {
        assertEquals("19:00", MedTime.normalize("1900"))
        assertEquals("09:00", MedTime.normalize("9:00"))
        assertEquals("09:00", MedTime.normalize("9"))
        assertEquals("08:30", MedTime.normalize("830"))
        assertEquals("21:05", MedTime.normalize("21.05"))
        assertEquals(null, MedTime.normalize("2500"))
        assertEquals(null, MedTime.normalize("19:75"))
        assertEquals(null, MedTime.normalize("утро"))
        assertEquals("19:00", MedTime.typing("1900"))
        assertEquals("19", MedTime.typing("19"))
        assertEquals("9:0", MedTime.typing("9:0"))
    }

}
