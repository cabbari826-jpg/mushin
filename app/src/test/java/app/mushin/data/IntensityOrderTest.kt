package app.mushin.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** «очень тревожно» and «тревожно очень» are the same strength; «немного» softens on either side. */
class IntensityOrderTest {
    private fun v(t: String, e: String) = Detector.suggest(t).first { it.name == e }.intensity

    @Test fun wordOrderDoesNotMatter() {
        val plain = v("тревожно", "Тревога")
        assertTrue(v("очень тревожно", "Тревога") > plain)
        assertEquals(v("очень тревожно", "Тревога"), v("тревожно очень", "Тревога"))
        assertEquals(v("мне очень тревожно", "Тревога"), v("мне тревожно, очень", "Тревога"))
        assertEquals(v("сильно тревожно", "Тревога"), v("тревожно сильно", "Тревога"))
        assertTrue(v("немного грустно", "Грусть") < v("грустно", "Грусть"))
        assertEquals(v("немного грустно", "Грусть"), v("грустно немного", "Грусть"))
        assertEquals(v("очень устал", "Усталость"), v("устал очень сильно", "Усталость"))
    }

    @Test fun theWordStaysWithItsFeeling() {
        // «очень» before «грустно» must not make «тревожно» stronger
        assertEquals(v("тревожно", "Тревога"), v("тревожно, очень грустно", "Тревога"))
        assertTrue(v("тревожно, очень грустно", "Грусть") > v("грустно", "Грусть"))
        // the next sentence is separate
        assertEquals(v("тревожно", "Тревога"), v("тревожно. Очень хочу домой", "Тревога"))
        assertTrue(v("тревожно как-то очень", "Тревога") > v("тревожно", "Тревога"))
    }
}
