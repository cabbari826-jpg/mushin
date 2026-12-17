package app.mushin.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

class VoiceToneTest {
    private fun speech(f0: Float, amp: Double, seconds: Int, pauseEvery: Int = 0): ShortArray {
        val rate = 16000; val out = ShortArray(rate * seconds)
        var ph = 0.0
        for (i in out.indices) {
            val t = i.toFloat() / rate
            val silent = pauseEvery > 0 && (i / (rate / 2)) % pauseEvery == pauseEvery - 1
            val f = f0 * (1 + .08f * sin(2 * PI.toFloat() * .5f * t))
            ph += 2 * PI * f / rate
            out[i] = if (silent) ((i * 7919) % 40 - 20).toShort() else (amp * sin(ph) + (i * 7919) % 40 - 20).toInt().toShort()
        }
        return out
    }

    @Test fun pitchAndLoudness() {
        val m = ToneMeter(); val s = speech(140f, 6000.0, 6)
        m.feed(s, s.size)
        val t = m.result(15)!!
        assertTrue(t.pitch.toString(), t.pitch in 120f..165f)
        assertTrue(t.loud > 20f)
    }

    @Test fun quieterThanUsualAfterBaseline() {
        var base = VoiceBase()
        repeat(6) { k -> val m = ToneMeter(); val s = speech(140f + k, 6000.0 + k * 300, 5); m.feed(s, s.size); base = base.add(m.result(14 + k % 3)!!) }
        val m = ToneMeter(); val s = speech(140f, 900.0, 5); m.feed(s, s.size)
        val hint = base.hint(m.result(15)!!)
        assertTrue(hint.toString(), hint!!.contains("тише"))
    }

    @Test fun noHintBeforeBaseline() {
        val m = ToneMeter(); val s = speech(140f, 6000.0, 4); m.feed(s, s.size)
        assertNull(VoiceBase().add(m.result(10)!!).hint(m.result(10)!!))
    }

    @Test fun sleepFromSpeech() {
        assertEquals(5 to 2, SleepHeard.parse("Спал часов пять, проснулся разбитым"))
        assertEquals(7 to 4, SleepHeard.parse("спала 7 часов, выспалась"))
        assertNull(SleepHeard.parse("Сегодня гулял в парке"))
    }
}
