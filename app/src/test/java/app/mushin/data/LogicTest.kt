package app.mushin.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

/** Logic behind the screens: month stories, drop of the month, visit sheet, report, reminders, sleep heard in voice. */
class LogicTest {
    @org.junit.Before fun russian() { I18n.lang = "ru" }
    private val dec = YearMonth.of(2026, 12)
    private fun at(d: LocalDate, h: Int = 10) = d.atTime(h, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    private fun e(id: Long, d: LocalDate, text: String, vararg f: Pair<String, Int>, h: Int = 10) = Entry(id, at(d, h), text, f.map { Felt(it.first, it.second) })

    // ---- month stories
    @Test fun emptyMonthDoesNotCrash() {
        val s = Wrapped.story(dec, emptyList(), emptyList(), emptyList())
        assertEquals(0, s.count); assertEquals(31, s.calendar.size); assertNull(s.top); assertNull(s.biggest)
        assertEquals(0, s.streak); assertTrue(s.helps.isEmpty()); assertTrue(s.drop.colors.isNotEmpty())
    }

    @Test fun countsStreakTopAndBiggest() {
        val es = listOf(
            e(1, dec.atDay(3), "устал", "Усталость" to 60), e(2, dec.atDay(4), "устал", "Усталость" to 50),
            e(3, dec.atDay(5), "тревожно", "Тревога" to 95, "Усталость" to 30), e(4, dec.atDay(7), "лучше", "Тревога" to 40),
            e(5, YearMonth.of(2026, 11).atDay(30), "прошлый месяц", "Радость" to 99),
        )
        val s = Wrapped.story(dec, es, emptyList(), emptyList())
        assertEquals(4, s.count)
        assertEquals(3, s.streak); assertEquals(dec.atDay(3), s.streakFrom); assertEquals(dec.atDay(5), s.streakTo)
        assertEquals("Усталость", s.top); assertEquals(3, s.topEntries)
        assertEquals("Тревога", s.biggest!!.name); assertEquals(dec.atDay(5), s.biggestDay)
        assertTrue(s.biggestNote, s.biggestNote.contains("вдвое меньше")) // 95 → 40 two days later
        assertNull(s.calendar[0]); assertNotNull(s.calendar[2])
    }

    @Test fun monthForLooksBackInFirstWeek() {
        val es = listOf(e(1, LocalDate.of(2026, 12, 20), "x", "Радость" to 50))
        assertEquals(dec, Wrapped.monthFor(LocalDate.of(2027, 1, 3), es))
        assertEquals(YearMonth.of(2027, 1), Wrapped.monthFor(LocalDate.of(2027, 1, 12), es))
        assertEquals(YearMonth.of(2027, 1), Wrapped.monthFor(LocalDate.of(2027, 1, 3), emptyList()))
    }

    @Test fun dropNamesNeverRepeat() {
        val es = listOf(e(1, dec.atDay(1), "", "Усталость" to 90, "Тревога" to 60, "Спокойствие" to 30))
        val taken = mutableSetOf<String>()
        repeat(9) { val d = Wrapped.drop(dec, es, taken); assertFalse(d.name in taken); taken += d.name }
        assertEquals(9, taken.size)
        val d = Wrapped.drop(dec, es, emptySet())
        assertTrue(d.name.startsWith("Мятный") || d.name.startsWith("Травяной") || d.name.startsWith("Еловый"))
        assertEquals(3, d.colors.size); assertEquals(d.colors.size, d.sizes.size); assertTrue(d.sizes.all { it in .45f..1f })
    }

    @Test fun pluralWords() {
        assertEquals("запись", Wrapped.countWord(1)); assertEquals("записи", Wrapped.countWord(23)); assertEquals("записей", Wrapped.countWord(11)); assertEquals("записей", Wrapped.countWord(25))
        assertEquals("день", Wrapped.dayWord(31)); assertEquals("дня", Wrapped.dayWord(2)); assertEquals("дней", Wrapped.dayWord(12))
    }

    // ---- visit sheet and report
    @Test fun visitSheetWithAndWithoutData() {
        val empty = VisitPrep.build(emptyList(), emptyList(), emptyList(), emptyList(), 31)
        assertEquals(3, empty.blocks.size); assertTrue(empty.start.isNotBlank())
        val today = LocalDate.now()
        val es = (1..6).map { e(it.toLong(), today.minusDays(it.toLong()), "тошнит и дрожь в руках", "Тревога" to 70) }
        val sl = (1..6).map { Sleep(today.minusDays(it.toLong()).toString(), 2, 5) }
        val sheet = VisitPrep.build(es, sl, listOf(Med(1, "Буспирон", "09:00")), emptyList(), 31)
        val all = sheet.blocks.flatMap { it.items }.joinToString(" | ")
        assertTrue(all, all.contains("Меньше 6 часов"))
        assertTrue(all, all.contains("тошнота") || all.contains("дрожь"))
    }

    @Test fun reportHasNoCrashOnEdgeCases() {
        val t = Report.text(Profile(), emptyList(), emptyList(), emptyList(), 14)
        assertTrue(t.contains("не диагноз"))
        val big = Report.text(Profile(name = "J"), listOf(e(1, LocalDate.now(), "x".repeat(5000), "Тревога" to 100)), emptyList(), emptyList(), 100000)
        assertTrue(big.contains("всё время"))
    }

    // ---- reminders
    @Test fun quietHoursAcrossMidnight() {
        val r = Reminders(quietFrom = 23 * 60, quietTo = 8 * 60)
        assertTrue(Notify.quiet(r, 23 * 60 + 30)); assertTrue(Notify.quiet(r, 3 * 60)); assertFalse(Notify.quiet(r, 9 * 60)); assertFalse(Notify.quiet(r, 21 * 60))
        val day = Reminders(quietFrom = 13 * 60, quietTo = 15 * 60)
        assertTrue(Notify.quiet(day, 14 * 60)); assertFalse(Notify.quiet(day, 16 * 60))
        assertFalse(Notify.quiet(Reminders(quietFrom = 600, quietTo = 600), 600))
    }

    // ---- sleep heard in a voice entry
    @Test fun sleepFromVoice() {
        assertEquals(5, SleepHeard.parse("Спал часов пять, проснулся разбитым")?.first)
        assertEquals(7, SleepHeard.parse("спала 7 часов, нормально")?.first)
        assertEquals(8, SleepHeard.parse("восемь часов сна и всё равно устал")?.first)
        assertNull(SleepHeard.parse("сегодня гулял в парке"))
    }

    // ---- diary summaries
    @Test fun insightsTitleAndSummary() {
        val x = e(1, LocalDate.now(), "", "Тревога" to 40, "Усталость" to 80)
        assertEquals("Усталость, тревога", Insights.title(x))
        assertEquals("Запись", Insights.title(x.copy(felt = emptyList())))
        assertTrue(Insights.summary(emptyList(), true, emptyList()).isNotBlank())
        assertTrue(Insights.summary(listOf(x), false, emptyList()).contains("усталость"))
    }

    // ---- learning
    @Test fun personalModelSurvivesEmptyAndOddText() {
        var p = Personal()
        listOf("", "   ", "!!!", "😀😀", "a".repeat(10000)).forEach { p = p.train(it, listOf(Felt("Радость", 50))) }
        assertNotEquals(null, p)
        assertTrue(Detector.suggest("").isEmpty())
        Detector.suggest("🙂".repeat(500) + " очень грустно")
    }
}
