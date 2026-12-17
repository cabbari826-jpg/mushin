package app.mushin

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import app.mushin.data.I18n
import app.mushin.data.MushinDb
import app.mushin.data.WidgetData
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Home-screen widget: today's drops, and three ways in: write, say, «Мне плохо». */
class MushinWidget : AppWidgetProvider() {
    override fun onUpdate(ctx: Context, mgr: AppWidgetManager, ids: IntArray) {
        val done = goAsync()
        scope.launch {
            try { draw(ctx, mgr, ids) } finally { done.finish() }
        }
    }

    companion object {
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        const val OPEN = "open"

        /** Redraw every placed widget (after an entry, a restore, on app start). */
        fun refresh(ctx: Context) {
            SlimeWidget.refresh(ctx)
            BigWidget.refresh(ctx)
            val mgr = AppWidgetManager.getInstance(ctx) ?: return
            val ids = mgr.getAppWidgetIds(ComponentName(ctx, MushinWidget::class.java))
            if (ids.isEmpty()) return
            scope.launch { runCatching { draw(ctx, mgr, ids) } }
        }

        suspend fun draw(ctx: Context, mgr: AppWidgetManager, ids: IntArray) {
            val views = views(ctx, WidgetData.today(MushinDb.get(ctx).entries().allEntries()))
            ids.forEach { mgr.updateAppWidget(it, views) }
        }

        fun views(ctx: Context, t: WidgetData.Today): RemoteViews {
            I18n.init(ctx)
            val v = RemoteViews(ctx.packageName, R.layout.widget)
            v.setImageViewBitmap(R.id.w_drops, WidgetData.drops(t, (72 * ctx.resources.displayMetrics.density).toInt().coerceIn(96, 320)))
            v.setTextViewText(R.id.w_title, WidgetData.title(t))
            v.setTextViewText(R.id.w_sub, WidgetData.subtitle(t))
            v.setTextViewText(R.id.w_count, WidgetData.count(t))
            v.setTextViewText(R.id.w_write, I18n.tr("Написать"))
            v.setTextViewText(R.id.w_voice, I18n.tr("Сказать"))
            v.setTextViewText(R.id.w_sos, I18n.tr("Мне плохо"))
            v.setOnClickPendingIntent(R.id.w_root, open(ctx, ""))
            v.setOnClickPendingIntent(R.id.w_write, open(ctx, "write"))
            v.setOnClickPendingIntent(R.id.w_voice, open(ctx, "voice"))
            v.setOnClickPendingIntent(R.id.w_sos, open(ctx, "sos"))
            return v
        }

        fun open(ctx: Context, what: String): PendingIntent {
            val i = Intent(ctx, MainActivity::class.java).setAction("app.mushin.OPEN.$what").putExtra(OPEN, what)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            return PendingIntent.getActivity(ctx, what.hashCode(), i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        }
    }
}
