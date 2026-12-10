package kz.lakmus.app.notify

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
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kz.lakmus.app.MainActivity
import kz.lakmus.app.R
import kz.lakmus.app.content.SAFETY_TIPS
import java.util.concurrent.TimeUnit

object Notifications {
    private const val CHANNEL = "tips"
    private const val WORK = "weekly_tip"

    fun createChannel(context: Context) {
        val ch = NotificationChannel(CHANNEL, "Советы по безопасности", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "Еженедельные советы и напоминания пройти мини-тест"
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
    }

    /** Включает или выключает еженедельные уведомления. */
    fun schedule(context: Context, enabled: Boolean) {
        val wm = WorkManager.getInstance(context)
        if (!enabled) {
            wm.cancelUniqueWork(WORK)
            return
        }
        val req = PeriodicWorkRequestBuilder<TipWorker>(7, TimeUnit.DAYS)
            .setInitialDelay(1, TimeUnit.DAYS)
            .build()
        wm.enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.KEEP, req)
    }

    fun canPost(context: Context) =
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    /** Показывает уведомление. quiz = true — напоминание пройти мини-тест. */
    fun show(context: Context, quiz: Boolean = false, tipIndex: Int = SAFETY_TIPS.indices.random()) {
        if (!canPost(context)) return
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN, if (quiz) "quiz" else "guide")
        }
        val pi = PendingIntent.getActivity(context, if (quiz) 2 else 1, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val (title, text) = if (quiz) {
            "Проверьте себя 🧪" to "Сможете отличить мошенника? Пройдите мини-тест — 2 минуты."
        } else {
            "Совет недели 🛡️" to SAFETY_TIPS[tipIndex]
        }
        val n = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(if (quiz) 2 else 1, n)
        } catch (_: SecurityException) {
        }
    }
}

/** Фоновая задача: раз в неделю — совет, через раз — напоминание о тесте. */
class TipWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val prefs = applicationContext.getSharedPreferences("worker", Context.MODE_PRIVATE)
        val n = prefs.getInt("count", 0)
        prefs.edit().putInt("count", n + 1).apply()
        Notifications.show(applicationContext, quiz = n % 2 == 1, tipIndex = n % SAFETY_TIPS.size)
        return Result.success()
    }
}
