package app.mushin.data

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.sqrt

/**
 * Hand tremor from the accelerometer, only while a screen listens (never in the background).
 * The slow part of the signal (gravity, turning the phone) is removed with a moving average; what
 * is left is the fine shake. Walking gives big, slow swings, so it is reported as moving.
 */
class Tremor(ctx: Context) : SensorEventListener {
    private val sm = ctx.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val acc = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private var avg = Float.NaN
    private val fine = ArrayDeque<Float>()
    private val raw = ArrayDeque<Float>()
    val available get() = acc != null
    var samples = 0; private set

    fun start() { acc?.let { sm.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) } }
    fun stop() { sm.unregisterListener(this) }
    fun reset() { fine.clear(); raw.clear(); samples = 0; avg = Float.NaN }

    override fun onSensorChanged(e: SensorEvent) {
        val m = sqrt(e.values[0] * e.values[0] + e.values[1] * e.values[1] + e.values[2] * e.values[2])
        avg = if (avg.isNaN()) m else avg * .9f + m * .1f
        fine.addLast(m - avg); raw.addLast(m); samples++
        while (fine.size > 250) fine.removeFirst()
        while (raw.size > 250) raw.removeFirst()
    }
    override fun onAccuracyChanged(s: Sensor?, a: Int) {}

    private fun sd(q: Collection<Float>): Float { if (q.size < 2) return 0f; val m = q.average().toFloat(); return sqrt(q.sumOf { ((it - m) * (it - m)).toDouble() }.toFloat() / q.size) }

    /** 0 calm, 1 light, 2 noticeable (thresholds from the prototype, m/s²). */
    fun level(): Int { val s = sd(fine); return if (s < .06f) 0 else if (s < .2f) 1 else 2 }
    /** Big swings: walking or a ride. */
    fun moving(): Boolean = sd(raw) > 1.2f
    fun enough(): Boolean = fine.size >= 100
}
