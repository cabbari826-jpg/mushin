package app.mushin.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class DoctorReportTest {
    private val today = LocalDate.of(2026, 12, 28)
    private fun at(back: Long, h: Int = 12) = today.minusDays(back).atTime(h, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    private fun e(id: Long, back: Long, name: String, v: Int, t: String = "запись $id") = Entry(id, at(back), t, listOf(Felt(name, v)))
    private val es = (0L..19L).map { e(it + 1, it, if (it < 8) "Спокойствие" else "Тревога", 60) }
    private val sleep = (0L..19L).map { Sleep(today.minusDays(it).toString(), 3, if (it < 8) 7 else 5) }
    private val ex = Extras(medLog = listOf(MedEvent(today.minusDays(7).toString(), "Витамин D")), questions = listOf(Question("Как долго?"), Question("Старый", true)), sideFx = listOf(SideFx(today.minusDays(2).toString(), "Тошнота")))
    private fun build(o: DoctorOptions, ex: Extras = this.ex, es: List<Entry> = this.es) = DoctorReport.build(Profile(name = "J", diagnoses = setOf("Проверка")), es, sleep, listOf(Med(1, "Витамин D", "09:00")), ex, o, today)

    @Test fun onlyChosenEntriesGetIn() {
        assertTrue(build(DoctorOptions()).quotes.isEmpty())
        val r = build(DoctorOptions(days = 14, entries = setOf(3, 5, 18)))
        assertEquals("outside the period stays out", listOf("запись 5", "запись 3"), r.quotes.map { it.text })
    }
    @Test fun switchedOffPartsLeaveNoTrace() {
        val r = build(DoctorOptions(name = false, diagnoses = false, meds = false, questions = false))
        assertEquals("", r.name); assertTrue(r.diagnoses.isEmpty() && r.meds.isEmpty() && r.changes.isEmpty() && r.effects.isEmpty() && r.mentioned.isEmpty() && r.questions.isEmpty())
        assertFalse(r.showMeds)
    }
    @Test fun beforeAndAfter() {
        val c = build(DoctorOptions()).changes.single()
        assertEquals(7, c.mood.beforeDays); assertEquals(8, c.mood.afterDays); assertTrue(c.mood.enough); assertFalse(c.overlaps)
        assertEquals(5.0, c.sleep.before!!, .01); assertEquals(7.0, c.sleep.after!!, .01); assertTrue(c.mood.after!! > c.mood.before!!)
        assertEquals(listOf("Как долго?"), build(DoctorOptions()).questions)
    }
    @Test fun littleDataAndOverlapsAreSaid() {
        val two = ex.copy(medLog = ex.medLog + MedEvent(today.minusDays(1).toString(), "Магний"))
        val r = build(DoctorOptions(), two)
        assertTrue(r.changes.all { it.overlaps }); assertFalse("two days after are too few", r.changes.last().mood.enough)
    }
    @Test fun deniedComplaintsStayOut() {
        val r = build(DoctorOptions(), es = listOf(e(1, 1, "Радость", 50, "тошноты нет, аппетит хороший"), e(2, 2, "Грусть", 50, "болит голова")))
        assertEquals(listOf("головная боль" to 1), r.mentioned)
    }
    @Test fun emptyDiary() { val r = build(DoctorOptions(days = 100000), Extras(), emptyList()); assertEquals(0, r.records); assertTrue(r.feelings.isEmpty()) }
}
