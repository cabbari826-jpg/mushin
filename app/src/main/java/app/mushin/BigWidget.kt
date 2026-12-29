package app.mushin

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.widget.RemoteViews
import androidx.core.content.res.ResourcesCompat
import app.mushin.data.Entry
import app.mushin.data.I18n
import app.mushin.data.MushinDb
import app.mushin.data.Praise
import app.mushin.data.Wrapped
import app.mushin.data.WidgetData
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate

/** 4×4 widget in detail: today's drops with how strong each feeling is, the week in colours, days with the diary, buttons. No entry text: the home screen is seen by others. */
class BigWidget : AppWidgetProvider() {
    override fun onUpdate(ctx: Context, mgr: AppWidgetManager, ids: IntArray) {
        val done = goAsync()
        scope.launch { try { draw(ctx, mgr, ids) } finally { done.finish() } }
    }

    companion object {
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        fun refresh(ctx: Context) {
            val mgr = AppWidgetManager.getInstance(ctx) ?: return
            val ids = mgr.getAppWidgetIds(ComponentName(ctx, BigWidget::class.java))
            if (ids.isEmpty()) return
            scope.launch { runCatching { draw(ctx, mgr, ids) } }
        }

        suspend fun draw(ctx: Context, mgr: AppWidgetManager, ids: IntArray) {
            val v = views(ctx, MushinDb.get(ctx).entries().allEntries())
            ids.forEach { mgr.updateAppWidget(it, v) }
        }

        fun views(ctx: Context, entries: List<Entry>, day: LocalDate = LocalDate.now()): RemoteViews {
            I18n.init(ctx)
            val t = WidgetData.today(entries, day)
            val dens = ctx.resources.displayMetrics.density
            val v = RemoteViews(ctx.packageName, R.layout.widget_big)
            v.setImageViewBitmap(R.id.b_drops, WidgetData.drops(t, (84 * dens).toInt().coerceIn(120, 360)))
            v.setTextViewText(R.id.b_title, WidgetData.title(t))
            v.setTextViewText(R.id.b_lines, if (t.felt.isEmpty()) WidgetData.subtitle(t) else WidgetData.lines(t).joinToString("\n"))
            v.setTextViewText(R.id.b_week_title, I18n.tr("Неделя"))
            val font = runCatching { ResourcesCompat.getFont(ctx, R.font.manrope) }.getOrNull()
            v.setImageViewBitmap(R.id.b_week, WidgetData.weekStrip(WidgetData.week(entries, day), (300 * dens).toInt().coerceAtMost(1000), (64 * dens).toInt().coerceAtMost(220), font))
            val total = Praise.total(entries)
            v.setTextViewText(R.id.b_praise, Praise.milestone(entries, day) ?: "")
            v.setTextViewText(R.id.b_days, if (total == 0) "" else
                I18n.tr("$total ${Wrapped.dayWord(total)} с дневником") + " · " + I18n.tr("в этом месяце ${Praise.thisMonth(entries, day)}"))
            v.setTextViewText(R.id.b_write, I18n.tr("Написать"))
            v.setTextViewText(R.id.b_voice, I18n.tr("Сказать"))
            v.setTextViewText(R.id.b_sos, I18n.tr("Мне плохо"))
            v.setOnClickPendingIntent(R.id.b_root, MushinWidget.open(ctx, ""))
            v.setOnClickPendingIntent(R.id.b_write, MushinWidget.open(ctx, "write"))
            v.setOnClickPendingIntent(R.id.b_voice, MushinWidget.open(ctx, "voice"))
            v.setOnClickPendingIntent(R.id.b_sos, MushinWidget.open(ctx, "sos"))
            return v
        }
    }
}
