package app.mushin.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OverloadTest {
    @org.junit.Before fun russian() { I18n.lang = "ru" }
    private val day = 86_400_000L
    private fun e(id: Long, ago: Int, t: String) = Entry(id, System.currentTimeMillis() - ago * day, t, listOf(Felt("Усталость", 50)))
    /** ordinary entries spread over 3 weeks, so the observation period is over */
    private val base = (1..8).map { e(100L + it, 3 * it, "Обычный день, ничего особенного.") }
    private fun names(r: Signals.Report) = r.extras.map { it.first.theme.name }

    @Test fun overloadNeedsThreeEntriesAndStaysOutOfLevel() {
        val two = base + listOf(e(1, 1, "На работе было слишком громко."), e(2, 20, "Устал от людей после свадьбы."))
        assertFalse("Перегрузка и общение" in names(Signals.report(two, emptySet())))
        val three = two + e(4, 40, "Планы поменялись в последний момент, выбило из колеи.")
        val r = Signals.report(three, emptySet())
        assertEquals(3, r.overload!!.quotes.size)
        assertEquals(Signals.report(two, emptySet()).level, r.level)
    }

    @Test fun waitsForTwoWeeksOfWatching() {
        val young = listOf(e(1, 1, "слишком громко"), e(2, 2, "в толпе тяжело"), e(3, 3, "устала от общения"), e(4, 4, "мысли скачут, спать не хочется"), e(5, 5, "мысли несутся"))
        val r = Signals.report(young, emptySet())
        assertTrue(r.extras.isEmpty()); assertTrue(r.observeLeft > 0)
    }

    @Test fun elevatedMoodAndDismiss() {
        val es = base + listOf(e(1, 1, "Спал 3 часа, но мысли скачут и столько идей!"), e(2, 4, "Накупил всего, энергии через край."))
        val r = Signals.report(es, emptySet())
        assertTrue("Подъём настроения" in names(r)); assertTrue(r.extras.first { it.first.theme.name == "Подъём настроения" }.first.urgent)
        assertFalse("Подъём настроения" in names(Signals.report(es, setOf("Подъём настроения|1"))))
    }

    @Test fun riskIsInstant() {
        assertTrue(Signals.isRisk("Иногда кажется, что всем будет лучше без меня"))
        assertFalse(Signals.isRisk("Хороший день, гуляли"))
        val r = Signals.report(listOf(e(1, 0, "не хочу жить")), emptySet())
        assertTrue(r.risk != null)
    }
}
