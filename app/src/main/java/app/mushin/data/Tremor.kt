package app.mushin.data

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sqrt

/**
 * Hand tremor from the accelerometer, only while a screen listens (never in the background).
 * The work is done by [Analyzer], which tests can feed with made-up signals.
 */
class Tremor(ctx: Context) : SensorEventListener {
    private val sm = ctx.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val acc = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val a = Analyzer()
    val available get() = acc != null
    val samples get() = a.samples

    /** About 100 samples a second: enough to see a 4–12 Hz shake. */
    fun start() { acc?.let { sm.registerListener(this, it, 10_000) } }
    fun stop() { sm.unregisterListener(this) }
    fun reset() = a.reset()

    override fun onSensorChanged(e: SensorEvent) = a.add(e.timestamp, e.values[0], e.values[1], e.values[2])
    override fun onAccuracyChanged(s: Sensor?, acc: Int) {}

    fun level() = a.level()
    fun moving() = a.moving()
    fun enough() = a.enough()

    /**
     * Tremor of the hands is rhythmic, roughly 4–12 shakes a second. Walking and rides are slower and
     * bigger (about 1–3 a second); a tap on the screen is one sharp jolt. So:
     *  - the signal is split by two smoothing filters into a slow band (< 3 Hz) and a tremor band (4–12 Hz),
     *    using the real time between samples (phones differ);
     *  - the tremor size is a robust one (median of absolute values), so a few taps don't count as shaking;
     *  - the shake has to be rhythmic: its zero crossings must fit 4–12 Hz;
     *  - big slow swings mean walking or a ride and are reported as moving.
     */
    class Analyzer(private val windowSec: Float = 3f) {
        private var lpFast = Float.NaN; private var lpMid = Float.NaN; private var lpSlow = Float.NaN
        private var lastT = 0L
        private val band = ArrayDeque<Pair<Long, Float>>()
        private val slow = ArrayDeque<Pair<Long, Float>>()
        var samples = 0; private set

        fun reset() { lpFast = Float.NaN; lpMid = Float.NaN; lpSlow = Float.NaN; lastT = 0L; band.clear(); slow.clear(); samples = 0 }

        private fun k(dt: Float, hz: Float) = 1f - exp(-2f * Math.PI.toFloat() * hz * dt)

        fun add(tNanos: Long, x: Float, y: Float, z: Float) {
            val m = sqrt(x * x + y * y + z * z)
            val dt = if (lastT == 0L) .01f else ((tNanos - lastT) / 1e9f).coerceIn(.001f, .1f)
            lastT = tNanos
            if (lpFast.isNaN()) { lpFast = m; lpMid = m; lpSlow = m }
            lpFast += k(dt, 12f) * (m - lpFast)   // keeps everything below ~12 Hz
            lpMid += k(dt, 3.5f) * (m - lpMid)    // keeps everything below ~3.5 Hz
            lpSlow += k(dt, .3f) * (m - lpSlow)   // gravity and turning the phone
            band.addLast(tNanos to (lpFast - lpMid)); slow.addLast(tNanos to (lpMid - lpSlow)); samples++
            val from = tNanos - (windowSec * 1e9f).toLong()
            while (band.isNotEmpty() && band.first().first < from) band.removeFirst()
            while (slow.isNotEmpty() && slow.first().first < from) slow.removeFirst()
        }

        private fun span() = if (band.size < 2) 0f else (band.last().first - band.first().first) / 1e9f

        /** Robust size of the tremor band, m/s². */
        fun size(): Float {
            if (band.size < 10) return 0f
            val v = band.map { abs(it.second) }.sorted()
            return v[v.size / 2] * 1.48f
        }

        /** Shakes per second in the tremor band. */
        fun rate(): Float {
            if (band.size < 10) return 0f
            val s = size() * .3f
            var cross = 0; var sign = 0
            for ((_, b) in band) { val n = if (b > s) 1 else if (b < -s) -1 else 0; if (n != 0 && n != sign) { if (sign != 0) cross++; sign = n } }
            return cross / 2f / span().coerceAtLeast(.1f)
        }

        fun moving(): Boolean { if (slow.size < 10) return false; val r = sqrt(slow.sumOf { (it.second * it.second).toDouble() } / slow.size).toFloat(); return r > .5f }
        fun enough() = span() >= windowSec * .8f

        /** 0 calm, 1 light, 2 noticeable. Not rhythmic, or moving: 0. */
        fun level(): Int {
            if (!enough() || moving()) return 0
            val s = size(); val r = rate()
            if (r < 3.5f || r > 13f) return 0
            return if (s < .04f) 0 else if (s < .12f) 1 else 2
        }
    }
}
