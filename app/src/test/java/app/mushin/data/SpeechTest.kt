package app.mushin.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sin

class SpeechTest {
    @Test fun inventedCaptionsAreDropped() {
        assertEquals("", Speech.clean(" Продолжение следует..."))
        assertEquals("", Speech.clean("[музыка]"))
        assertEquals("Мне сегодня тревожно.", Speech.clean(" Мне сегодня  тревожно. (вздох)"))
    }
    @Test fun silenceIsNotSentToWhisper() {
        val r = java.util.Random(1)
        assertFalse(Speech.hasVoice(FloatArray(16000 * 4) { r.nextGaussian().toFloat() * .002f }))
        assertTrue(Speech.hasVoice(FloatArray(16000 * 4) { i -> if (i in 16000..40000) .1f * sin(i * .08f) else r.nextGaussian().toFloat() * .002f }))
    }
    @Test fun whisperOnlyOnPhonesThatCanRunIt() {
        assertTrue(WhisperNative.cpuFits("processor : 0\nFeatures\t: fp asimd fphp asimdhp asimddp\nprocessor : 1\nFeatures\t: fp asimd fphp asimdhp asimddp sve"))
        assertFalse(WhisperNative.cpuFits("Features\t: fp asimd aes"))
        assertFalse(WhisperNative.cpuFits(""))
    }
}
