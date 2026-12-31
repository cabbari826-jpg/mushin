package app.mushin.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Rules of 0.6.3: what one removal, a chance meeting and a common word may teach. */
class LearningRulesTest {
    private fun s(t: String, l: Learned) = Detector.suggest(t, l)
    private fun save(t: String, l: Learned, vararg f: String, was: Entry? = null) = Detector.learn(t, s(t, l), f.map { n -> Felt(n, s(t, l).find { it.name == n }?.intensity ?: 50) }, l, was)

    @Test fun oldBlocksAreForgivenOrPaleButKept() {
        val l = Learned(blocked = setOf("тревож|Тревога", "тревожн|Тревога", "нравится|Радость"), confirmed = mapOf("тревож|Тревога" to 2))
        assertFalse(s("мне тревожно", l).single().unsure)
        assertTrue(s("мне нравится гулять", l).single().unsure)
        val after = save("мне нравится гулять", l, "Радость")
        assertFalse(s("мне нравится гулять", after).single { it.name == "Радость" }.unsure)
        assertEquals("nothing is erased", l.blocked, after.blocked)
    }

    @Test fun twoRemovalsSilenceAndKeepingBringsBack() {
        var l = save("скучный фильм", Learned()); assertTrue(s("скучный фильм", l).single().unsure)
        l = save("скучный фильм", l); assertTrue(s("скучный фильм", l).isEmpty())
        assertFalse("other words for it still work", s("апатия", l).isEmpty())
    }

    @Test fun aDoubtfulSentenceDoesNotBlameTheWord() {
        val t = "кажется, маме тревожно"
        val l = save(t, Learned()); assertTrue(l.rejected.toString(), l.rejected.isEmpty())
    }

    @Test fun commonWordsAndOneWordEntriesTeachNothing() {
        var l = Learned()
        repeat(3) { l = save("сегодня потом будет обычный вечер", l, "Страх") }
        assertTrue(l.links.toString(), l.links.isEmpty()); assertTrue(s("сегодня буду дома", l).isEmpty())
        l = save("велосипед", Learned(), "Тревога", "Злость", "Обида"); assertTrue(l.links.isEmpty()); assertTrue(l.personal.featDocs.isEmpty())
        l = save("велосипед", Learned(), "Радость"); assertTrue("велосипед" in l.links)
    }

    @Test fun wordsOfTheDictionaryDoNotVoteForOtherFeelings() {
        assertTrue(Personal.features("боюсь опоздать и тревожно").none { "бо" in it || "трев" in it })
        assertTrue("набережн" in Personal.features("гулял по набережной"))
    }

    @Test fun correctionCountsOnce() {
        val t = "гулял вдоль набережной"; val old = Entry(1, 1, t, listOf(Felt("Спокойствие", 50)))
        val a = Detector.learn(t, emptyList(), old.felt, Learned())
        val b = Detector.learn(t, s(t, a), listOf(Felt("Радость", 40)), a, old)
        assertEquals(1, b.personal.docs); assertEquals(mapOf("Радость" to 1), b.personal.emoDocs); assertEquals(1, b.personal.featDocs["набережн"])
        val r = save("скучный фильм", Learned())
        val again = Detector.learn("скучный фильм", s("скучный фильм", r), emptyList(), r, Entry(2, 2, "скучный фильм", emptyList()))
        assertEquals("the same removal is not counted twice", r.rejected, again.rejected)
    }

    @Test fun patienceIsNotEnergy() {
        val t = System.currentTimeMillis()
        fun found(x: String) = Signals.report((1..4).map { Entry(it.toLong(), t - it * 3600000L, x, emptyList()) }, emptySet()).found.any { it.theme.name == "Силы" }
        assertFalse(found("нет сил больше ждать автобус")); assertTrue(found("нет сил встать с кровати")); assertTrue(found("нет сил, хочу спать"))
        assertTrue(s("утром спалось хорошо", Learned()).isEmpty())
    }
}
