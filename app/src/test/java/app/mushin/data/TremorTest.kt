package app.mushin.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

/** Made-up accelerometer signals at 100 Hz: calm hand, tremor, walking, typing. */
class TremorTest {
    private val rnd = java.util.Random(7)
    private fun run(sec: Float = 3.5f, hz: Int = 100, f: (Float) -> Float): Tremor.Analyzer {
        val a = Tremor.Analyzer()
        val n = (sec * hz).toInt()
        for (i in 0 until n) { val t = i / hz.toFloat(); a.add((t * 1e9).toLong() + 1, 0f, 0f, 9.81f + f(t) + rnd.nextGaussian().toFloat() * .008f) }
        return a
    }

    @Test fun calmHandIsCalm() = assertEquals(0, run { 0f }.level())

    @Test fun lightAndStrongTremorAreSeen() {
        assertEquals(1, run { t -> .08f * sin(2 * PI * 8 * t).toFloat() }.level())
        assertEquals(2, run { t -> .4f * sin(2 * PI * 6 * t).toFloat() }.level())
        assertEquals(1, run(hz = 50) { t -> .08f * sin(2 * PI * 9 * t).toFloat() }.level()) // slower sensor
    }

    @Test fun walkingIsNotTremor() {
        val a = run { t -> 2.5f * sin(2 * PI * 1.8 * t).toFloat() + .6f * sin(2 * PI * 3.6 * t).toFloat() }
        assertTrue(a.moving()); assertEquals(0, a.level())
    }

    @Test fun tapsWhileTypingAreNotTremor() {
        // a sharp jolt about three times a second, as when typing with the phone in hand
        val a = run { t -> val p = (t * 3f) % 1f; if (p < .03f) 1.5f * sin(PI * p / .03f).toFloat() else 0f }
        assertEquals(0, a.level())
    }

    @Test fun slowTurningIsNotTremor() = assertEquals(0, run { t -> 1.5f * sin(2 * PI * .2 * t).toFloat() }.level())
}
