package app.mushin.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.concurrent.TimeUnit

/**
 * Gentle reminders: one job per slot, re-planned for the next day each time it runs.
 * Rules: quiet hours, skip if there is already an entry today, no streaks, one nudge after a quiet week.
 */
object Notify {
    private const val CHANNEL = "gentle"
    private const val CHANNEL_SILENT = "silent"

    fun channels(ctx: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL, I18n.tr("Мягкие напоминания"), NotificationManager.IMPORTANCE_DEFAULT))
        nm.createNotificationChannel(NotificationChannel(CHANNEL_SILENT, I18n.tr("Тихо: только капля на иконке"), NotificationManager.IMPORTANCE_MIN).apply { setShowBadge(true) })
    }

    fun schedule(ctx: Context, r: Reminders, only: Int? = null) {
        val wm = WorkManager.getInstance(ctx)
        for (slot in 0..2) {
            if (only != null && slot != only) continue
            val name = "remind-$slot"
            if (!r.on[slot]) { wm.cancelUniqueWork(name); continue }
            val now = LocalDateTime.now()
            var at = now.toLocalDate().atStartOfDay().plusMinutes(r.time[slot].toLong())
            if (!at.isAfter(now)) at = at.plusDays(1)
            val delay = java.time.Duration.between(now, at).toMillis()
            wm.enqueueUniqueWork(
                name, ExistingWorkPolicy.REPLACE,
                OneTimeWorkRequestBuilder<RemindWorker>().setInitialDelay(delay, TimeUnit.MILLISECONDS).setInputData(workDataOf("slot" to slot)).build(),
            )
        }
    }

    /** «Время для тревог»: one daily reminder at the chosen minute; off cancels it. */
    fun worry(ctx: Context, on: Boolean, minuteOfDay: Int) {
        val wm = WorkManager.getInstance(ctx)
        if (!on) { wm.cancelUniqueWork("worry"); return }
        val now = LocalDateTime.now()
        var at = now.toLocalDate().atStartOfDay().plusMinutes(minuteOfDay.toLong())
        if (!at.isAfter(now)) at = at.plusDays(1)
        wm.enqueueUniqueWork(
            "worry", ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequestBuilder<RemindWorker>().setInitialDelay(java.time.Duration.between(now, at).toMillis(), TimeUnit.MILLISECONDS).setInputData(workDataOf("slot" to 7)).build(),
        )
    }

    /** "Как сейчас, легче?" two hours after a heavy entry. */
    fun askAgain(ctx: Context) {
        WorkManager.getInstance(ctx).enqueueUniqueWork(
            "ask-again", ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequestBuilder<RemindWorker>().setInitialDelay(2, TimeUnit.HOURS).setInputData(workDataOf("slot" to 9)).build(),
        )
    }

    fun post(ctx: Context, text: String, silent: Boolean, screen: String? = null) {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val open = if (screen != null) app.mushin.MushinWidget.open(ctx, screen)
            else PendingIntent.getActivity(ctx, 0, ctx.packageManager.getLaunchIntentForPackage(ctx.packageName) ?: Intent(), PendingIntent.FLAG_IMMUTABLE)
        val n = NotificationCompat.Builder(ctx, if (silent) CHANNEL_SILENT else CHANNEL)
            .setSmallIcon(app.mushin.R.drawable.ic_notify).setContentTitle("mushin")
            .setContentText(I18n.also { it.init(ctx) }.tr(text).ifEmpty { " " }).setAutoCancel(true).setContentIntent(open)
            .setPriority(if (silent) NotificationCompat.PRIORITY_MIN else NotificationCompat.PRIORITY_DEFAULT)
            .build()
        ctx.getSystemService(NotificationManager::class.java).notify(if (screen != null) 2 else 1, n)
    }

    fun quiet(r: Reminders, minute: Int): Boolean =
        if (r.quietFrom > r.quietTo) minute >= r.quietFrom || minute < r.quietTo else minute in r.quietFrom until r.quietTo
}

class RemindWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val slot = inputData.getInt("slot", 0)
        val store = ExtrasStore(applicationContext)
        if (slot == 7) {
            val ex = store.get()
            val now = LocalDateTime.now()
            if (ex.worryOn && !Notify.quiet(ex.reminders, now.hour * 60 + now.minute))
                Notify.post(applicationContext, "Время для тревог: 15 минут, чтобы разобрать отложенное.", false, "worries")
            Notify.worry(applicationContext, ex.worryOn, ex.worryTime)
            return Result.success()
        }
        val r = store.get().reminders
        val entries = MushinDb.get(applicationContext).entries().all().first()
        val today = LocalDate.now()
        val now = LocalDateTime.now()
        val minute = now.hour * 60 + now.minute
        val wroteToday = entries.any { Insights.day(it) == today }
        val lastEntry = entries.maxOfOrNull { it.at } ?: 0L
        val quietWeek = lastEntry > 0 && lastEntry < System.currentTimeMillis() - 7 * 86_400_000L
        val text = if (slot == 9) "Как сейчас, легче?" else Tone.texts[r.tone][Tone.slotText[slot]]
        val skip = Notify.quiet(r, minute) ||
            (slot != 9 && r.rules[0] && wroteToday && slot != 0) ||
            (quietWeek && r.lastNudge > lastEntry)
        if (!skip) {
            Notify.post(applicationContext, if (quietWeek) "Давно не виделись. Как ты? Можно просто выбрать цвет." else text, r.tone == 2)
            if (quietWeek) store.update { it.copy(reminders = it.reminders.copy(lastNudge = System.currentTimeMillis())) }
        }
        // only this slot: re-planning the others here could push a late-running one to tomorrow
        if (slot != 9) Notify.schedule(applicationContext, r, slot)
        return Result.success()
    }
}

@Suppress("unused") private val keepZone = ZoneId.systemDefault()
