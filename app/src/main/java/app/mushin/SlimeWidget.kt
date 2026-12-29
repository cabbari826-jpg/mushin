package app.mushin

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.res.ColorStateList
import android.os.Build
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import androidx.compose.ui.graphics.toArgb
import app.mushin.data.Emotions
import app.mushin.data.MushinDb
import app.mushin.data.WidgetData
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * 2×2 widget: only the slimes of today's mood, slowly circling (grey ones until there is an entry today).
 * The spinning is an indeterminate ProgressBar with a rotate drawable, so the launcher animates it itself:
 * no wakeups, no battery cost. Colour and size per slime need Android 12+; older phones get still drops.
 */
class SlimeWidget : AppWidgetProvider() {
    override fun onUpdate(ctx: Context, mgr: AppWidgetManager, ids: IntArray) {
        val done = goAsync()
        scope.launch { try { draw(ctx, mgr, ids) } finally { done.finish() } }
    }

    companion object {
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val slots = intArrayOf(R.id.s_0, R.id.s_1, R.id.s_2, R.id.s_3)

        fun refresh(ctx: Context) {
            val mgr = AppWidgetManager.getInstance(ctx) ?: return
            val ids = mgr.getAppWidgetIds(ComponentName(ctx, SlimeWidget::class.java))
            if (ids.isEmpty()) return
            scope.launch { runCatching { draw(ctx, mgr, ids) } }
        }

        suspend fun draw(ctx: Context, mgr: AppWidgetManager, ids: IntArray) {
            val v = views(ctx, WidgetData.today(MushinDb.get(ctx).entries().allEntries()))
            ids.forEach { mgr.updateAppWidget(it, v) }
        }

        /** Slime size in dp for a feeling of this strength (1..100). */
        fun size(intensity: Int) = 64f + 0.56f * intensity.coerceIn(1, 100)

        fun views(ctx: Context, t: WidgetData.Today, sdk: Int = Build.VERSION.SDK_INT): RemoteViews {
            val v = RemoteViews(ctx.packageName, R.layout.widget_slimes)
            v.setOnClickPendingIntent(R.id.s_root, MushinWidget.open(ctx, ""))
            if (t.felt.isEmpty()) return v // grey slimes from the layout
            if (sdk < Build.VERSION_CODES.S || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                v.setViewVisibility(R.id.s_spin, View.GONE)
                v.setViewVisibility(R.id.s_still, View.VISIBLE)
                v.setImageViewBitmap(R.id.s_still, WidgetData.drops(t, 240))
                return v
            }
            slots.forEachIndexed { i, id ->
                val f = t.felt.getOrNull(i)
                if (f == null) { v.setViewVisibility(id, View.GONE); return@forEachIndexed }
                v.setViewVisibility(id, View.VISIBLE)
                v.setColorStateList(id, "setIndeterminateTintList", ColorStateList.valueOf(Emotions.color(f.name).toArgb()))
                val s = size(f.intensity)
                v.setViewLayoutWidth(id, s, TypedValue.COMPLEX_UNIT_DIP)
                v.setViewLayoutHeight(id, s, TypedValue.COMPLEX_UNIT_DIP)
            }
            return v
        }
    }
}
