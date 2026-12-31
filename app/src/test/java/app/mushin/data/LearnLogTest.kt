package app.mushin.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LearnLogTest {
    private fun e(i: Int, t: String, vararg f: String) = Entry(i.toLong(), i * 86_400_000L, t, f.map { Felt(it, 60) })
    private val es = (1..12).map { if (it % 2 == 0) e(it, "завтра буду сдавать отчёт", "Тревога") else e(it, "гулял вдоль набережной", "Спокойствие") }
    private fun learned() = es.fold(Learned()) { l, x -> Detector.learn(x.text, Detector.suggest(x.text, l), x.felt, l) }

    /** «буду» on its own can raise a guess of the personal model; the log must say so. */
    @Test fun explainsAGuessOfTheModel() {
        val l = learned(); val t = "завтра буду"
        val now = Detector.suggest(t, l)
        val d = LearnLog.appeared(Detector.suggest("", l), now, t, l).single { it.name == "Тревога" }
        assertEquals("буду", d.after); assertTrue(d.words.toString(), d.words.isNotEmpty())
        assertTrue(LearnLog.appeared(now, now, t, l).isEmpty())
    }

    @Test fun logShowsLessonsAndKeepsTextOutByDefault() {
        val l = learned(); val before = l.copy()
        val ev = LearnEvent(5, listOf(SeenDrop("Тревога", 40, true, true, listOf("буд"), "буду"), SeenDrop("Грусть", 50, false, false, listOf("грустно"), "грустно")), listOf("Тревога"), listOf("Грусть"), listOf(Felt("Радость", 30)), false)
        val s = LearnLog.text(es, l, listOf(ev), false, "x")
        assertFalse("завтра буду сдавать отчёт" in s); assertTrue("завтра буду сдавать отчёт" in LearnLog.text(es, l, emptyList(), true, "x"))
        listOf("появилась после «буду»", "убрана рукой", "добавлено рукой: Радость 30", "Личная модель: верно", "Модель училась раз: 12").forEach { assertTrue(it + "\n" + s, it in s) }
        assertEquals("reading the log changes nothing", before, l)
        assertTrue("Пока пусто" in LearnLog.text(emptyList(), Learned(), emptyList(), false, "x"))
    }

    /** What a phone already holds from 0.6.1 must load unchanged. */
    @Test fun learningOfTheLastVersionStillLoads() {
        val old = """{"links":{"отчет":{"Тревога":2}},"blocked":["тих|Спокойствие"],"bias":{"Тревога":4.5},"biasN":{"Тревога":2},"confirmed":{"груст|Грусть":3},"personal":{"docs":9,"emoDocs":{"Тревога":5},"emoSize":{"Тревога":300},"featDocs":{"отчет":4},"featEmo":{"отчет":{"Тревога":4}}}}"""
        val l = kotlinx.serialization.json.Json.decodeFromString<Learned>(old)
        assertEquals(9, l.personal.docs); assertEquals(2, l.links["отчет"]!!["Тревога"]); assertEquals(setOf("тих|Спокойствие"), l.blocked); assertEquals(3, l.confirmed["груст|Грусть"])
    }

    @Test fun typingStaysQuick() {
        val t = "сегодня был долгий день на работе и потом я ещё ехал домой через весь город, немного тревожно, но вечером погулял и стало легче. ".repeat(4)
        repeat(20) { Detector.suggest(t) }
        val ms = (1..20).map { val a = System.nanoTime(); Detector.suggest(t); (System.nanoTime() - a) / 1e6 }.sorted()[10]
        println("SUGGEST ms: $ms"); assertTrue("$ms ms", ms < 60)
    }
}
