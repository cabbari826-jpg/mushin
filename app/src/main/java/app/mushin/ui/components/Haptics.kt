package app.mushin.ui.components

import android.content.Context
import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View

/**
 * Light haptic feedback. Uses the system's own touch-feedback effects (they follow the phone's
 * vibration setting), never long buzzes. Can be switched off in «Я → Виброотклик».
 */
object Haptics {
    /** Set by the app's root composable; null in previews and tests, then everything is a no-op. */
    var view: View? = null
    var on: Boolean = true
    /** Count of feedbacks asked for, for tests. */
    var count = 0; private set

    fun init(ctx: Context) { on = ctx.getSharedPreferences("mushin", Context.MODE_PRIVATE).getBoolean("haptics", true) }
    fun set(ctx: Context, v: Boolean) { on = v; ctx.getSharedPreferences("mushin", Context.MODE_PRIVATE).edit().putBoolean("haptics", v).apply() }

    private fun fire(c: Int) { if (!on) return; count++; view?.performHapticFeedback(c) }

    /** Any tap on a button or chip: the lightest click. */
    fun tap() = fire(if (Build.VERSION.SDK_INT >= 23) HapticFeedbackConstants.CONTEXT_CLICK else HapticFeedbackConstants.VIRTUAL_KEY)
    /** A wheel passing a value, a slider passing a step, a breathing phase changing. */
    fun tick() = fire(HapticFeedbackConstants.CLOCK_TICK)
    /** Something saved or finished. */
    fun done() = fire(if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.CONTEXT_CLICK)
}
