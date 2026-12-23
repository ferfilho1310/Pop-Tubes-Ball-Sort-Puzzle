package com.games.poppuzzle.reminders

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.games.poppuzzle.MainActivity
import com.games.poppuzzle.R
import com.games.poppuzzle.daily.DailyChallenge
import com.games.poppuzzle.daily.DayClock
import com.games.poppuzzle.data.SharedPrefsPlayerStats
import com.games.poppuzzle.data.SharedPrefsProgressStore
import java.util.concurrent.TimeUnit

/** Agenda e cancela os lembretes de retorno (WorkManager), nos horários de [ReminderPlanner]. */
object Reminders {
    const val CHANNEL_ID = "reminders"
    const val EXTRA_FROM_NOTIFICATION = "from_notification"
    private const val WORK_PREFIX = "reminder_"

    /** Chamar quando o jogador sai do jogo (onStop): substitui os lembretes antigos. */
    fun schedule(context: Context, nowMs: Long = System.currentTimeMillis()) {
        val wm = WorkManager.getInstance(context)
        ReminderPlanner.times(nowMs).forEachIndexed { i, at ->
            val request = OneTimeWorkRequestBuilder<ReminderWorker>()
                .setInitialDelay((at - nowMs).coerceAtLeast(0), TimeUnit.MILLISECONDS)
                .build()
            wm.enqueueUniqueWork("$WORK_PREFIX$i", ExistingWorkPolicy.REPLACE, request)
        }
    }

    /** Chamar ao abrir o jogo: quem está jogando não precisa de lembrete. */
    fun cancel(context: Context) {
        val wm = WorkManager.getInstance(context)
        ReminderPlanner.DAYS_AFTER.indices.forEach { wm.cancelUniqueWork("$WORK_PREFIX$it") }
    }

    fun canNotify(context: Context) =
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val channel = NotificationChannel(
            CHANNEL_ID, context.getString(R.string.reminder_channel), NotificationManager.IMPORTANCE_DEFAULT,
        )
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }
}

/** Mostra o lembrete. O texto é escolhido na hora: sequência do desafio diário em risco, desafio do dia ou fase salva. */
class ReminderWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        val ctx = applicationContext
        if (!Reminders.canNotify(ctx)) return Result.success()
        Reminders.ensureChannel(ctx)
        val stats = SharedPrefsPlayerStats(ctx)
        val level = SharedPrefsProgressStore(ctx).currentLevel
        val today = DayClock.today()
        val streak = DailyChallenge.currentStreak(stats, today)
        val (title, text) = when {
            streak > 0 && !DailyChallenge.isDoneToday(stats, today) ->
                ctx.getString(R.string.reminder_streak_title, streak) to ctx.getString(R.string.reminder_streak_text)
            !DailyChallenge.isDoneToday(stats, today) ->
                ctx.getString(R.string.reminder_daily_title) to ctx.getString(R.string.reminder_daily_text)
            else -> ctx.getString(R.string.reminder_level_title, level) to ctx.getString(R.string.reminder_level_text)
        }
        val open = PendingIntent.getActivity(
            ctx, 0,
            Intent(ctx, MainActivity::class.java)
                .putExtra(Reminders.EXTRA_FROM_NOTIFICATION, true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(ctx, Reminders.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        @Suppress("MissingPermission") // verificado em canNotify
        NotificationManagerCompat.from(ctx).notify(NOTIFICATION_ID, notification)
        return Result.success()
    }

    private companion object {
        const val NOTIFICATION_ID = 1001
    }
}
