package app.mushin.data

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

class NoiseTest {
    /** [seconds] of a room with noise of [room] amplitude and, on top, a voice of [voice] with gaps every [gapMs]. */
    private fun run(seconds: Int, room: Double, voice: Double, gapMs: Int = 150): Boolean {
        val m = ToneMeter(); val rnd = Random(1); val n = 16000 * seconds; val pcm = ShortArray(n)
        for (i in 0 until n) { val ms = i / 16; val on = ms % 700 > gapMs; pcm[i] = ((rnd.nextDouble() * 2 - 1) * room + if (on) voice * sin(2 * PI * 180 * i / 16000) else 0.0).toInt().coerceIn(-32768, 32767).toShort() }
        m.feed(pcm, n); return m.noisy
    }
    @Test fun loudVoiceInAQuietRoomIsNotNoise() { assertEquals(false, run(20, 40.0, 3000.0)); assertEquals(false, run(20, 40.0, 25000.0)) }
    @Test fun loudRoomIsNoise() { assertEquals(true, run(20, 1200.0, 6000.0)); assertEquals(true, run(20, 1200.0, 0.0)) }
    @Test fun aShortNoiseDoesNotCount() = assertEquals(false, run(7, 1200.0, 0.0))
}
