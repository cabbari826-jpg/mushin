package app.mushin.data

import kotlinx.serialization.Serializable
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.sqrt

/**
 * How the voice sounded, from the sound alone (16 kHz mono PCM), on the phone: loudness, pitch and
 * how much it moves, pauses, and speech rate (words per minute from the transcript). The audio is
 * analysed as it comes and never stored.
 */
private const val NOISE_WINDOW = 200 // 6 s of 30 ms frames
private const val NOISE_DB = 50f // of 16-bit samples: a busy café or street; a quiet room is 25–38

class ToneMeter(private val rate: Int = 16000) {
    private val frame = rate * 30 / 1000
    private val buf = ShortArray(frame); private var fill = 0
    private var noise = 35f
    private var voicedFrames = 0; private var frames = 0
    private var loudSum = 0.0
    private val pitches = ArrayList<Float>()
    private var pauses = 0; private var silentRun = 0
    // --- noise around: the quietest moments of the last seconds. Between words, sobs and breaths a voice
    // falls back to the sound of the room, so a loud person in a quiet room is not «noise».
    private val recent = FloatArray(NOISE_WINDOW); private var recentN = 0; private var loudRoom = 0
    /** True once the room itself has stayed loud for a while. Only while recording, nothing is stored. */
    @Volatile var noisy = false; private set
    private fun room(db: Float) {
        recent[recentN++ % NOISE_WINDOW] = db
        if (recentN < NOISE_WINDOW || recentN % 17 != 0) return
        val floor = recent.sortedArray()[NOISE_WINDOW / 10]
        loudRoom = if (floor >= NOISE_DB) loudRoom + 1 else 0
        noisy = loudRoom >= 8 // about four more seconds after the first full window
    }

    /** 0..1 level for the drops. */
    @Volatile var level = 0f; private set

    fun feed(pcm: ShortArray, n: Int) {
        for (i in 0 until n) { buf[fill++] = pcm[i]; if (fill == frame) { onFrame(); fill = 0 } }
    }

    /** For phones where only the loudness is known (SpeechRecognizer onRmsChanged, dB). */
    fun feedRms(db: Float) {
        frames++
        val voiced = db > 2f
        level = ((db + 2f) / 12f).coerceIn(0f, 1f)
        if (voiced) { voicedFrames++; loudSum += db; if (silentRun >= 12) pauses++; silentRun = 0 } else silentRun++
    }

    private fun onFrame() {
        frames++
        var s = 0.0; for (v in buf) s += v.toDouble() * v
        val rms = sqrt(s / frame).toFloat()
        val db = 20 * log10(rms.coerceAtLeast(1f))
        noise = if (db < noise) db else noise + .01f
        room(db)
        val voiced = db > maxOf(noise + 10, 45f)
        level = ((db - noise) / 30f).coerceIn(0f, 1f)
        if (voiced) {
            voicedFrames++; loudSum += db - noise
            if (silentRun >= 17) pauses++ // a pause of half a second or more
            silentRun = 0
            pitch()?.let { pitches += it }
        } else silentRun++
    }

    /** Autocorrelation pitch in 75–400 Hz. */
    private fun pitch(): Float? {
        val minLag = rate / 400; val maxLag = minOf(rate / 75, frame - 1)
        var best = 0.0; var lag = 0
        var e0 = 0.0; for (v in buf) e0 += v.toDouble() * v
        if (e0 <= 0) return null
        for (l in minLag..maxLag) {
            var c = 0.0; for (i in 0 until frame - l) c += buf[i].toDouble() * buf[i + l]
            c /= (frame - l)
            if (c > best * 1.05) { best = c; lag = l } // prefer the first strong peak, not its multiples
        }
        return if (lag > 0 && best / (e0 / frame) > .3) rate.toFloat() / lag else null
    }

    fun result(words: Int): Sound? {
        if (voicedFrames < 30) return null
        val minutes = frames * .03f / 60f
        val p = pitches.sorted()
        val med = if (p.isEmpty()) 0f else p[p.size / 2]
        val spread = if (p.size < 10) 0f else (p[p.size * 9 / 10] - p[p.size / 10]) / med.coerceAtLeast(1f)
        return Sound(
            loud = (loudSum / voicedFrames).toFloat(), pitch = med, spread = spread,
            pausesPerMin = pauses / minutes.coerceAtLeast(.1f), wpm = words / (voicedFrames * .03f / 60f).coerceAtLeast(.05f),
        )
    }
}

@Serializable
data class Sound(val loud: Float, val pitch: Float, val spread: Float, val pausesPerMin: Float, val wpm: Float)

/** The user's usual voice: running mean and variance per feature (Welford). */
@Serializable
data class VoiceBase(val n: Int = 0, val mean: List<Float> = List(5) { 0f }, val m2: List<Float> = List(5) { 0f }) {
    fun add(t: Sound): VoiceBase {
        val x = t.vec(); val n1 = n + 1
        val mean1 = mean.toMutableList(); val m21 = m2.toMutableList()
        for (i in x.indices) { val d = x[i] - mean[i]; mean1[i] += d / n1; m21[i] += d * (x[i] - mean1[i]) }
        return VoiceBase(n1, mean1, m21)
    }

    /**
     * A gentle hint about how this recording differs from the usual voice, or null. Needs a few
     * recordings first. Never names an emotion: only how the voice sounded.
     */
    fun hint(t: Sound): String? {
        if (n < 5) return null
        val x = t.vec()
        fun z(i: Int): Float { val sd = sqrt(m2[i] / (n - 1)).coerceAtLeast(1e-3f); return (x[i] - mean[i]) / sd }
        val parts = mutableListOf<String>()
        if (z(0) < -1.2f) parts += "тише" else if (z(0) > 1.2f) parts += "громче"
        if (z(4) < -1.2f) parts += "медленнее" else if (z(4) > 1.2f) parts += "быстрее"
        if (t.pitch > 0 && z(2) < -1.2f) parts += "ровнее, с меньшей интонацией" else if (t.pitch > 0 && z(2) > 1.4f) parts += "живее по интонации"
        if (z(3) > 1.4f) parts += "с паузами чаще"
        if (parts.isEmpty()) return null
        return "Голос сегодня " + parts.joinToString(" и ") + ", чем обычно."
    }

    val ready get() = n >= 5
}

private fun Sound.vec() = listOf(loud, if (pitch > 0) pitch else 0f, spread, pausesPerMin, wpm)

