package com.example.data.backup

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
import com.example.MainActivity
import com.example.R
import com.example.core.datastore.PreferencesDataSource
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Local WorkManager worker that posts an offline backup reminder ONLY when enabled,
 * notification permission is granted, and the configured interval has elapsed since the
 * last successful backup. Never uploads any data and never falsely claims a backup exists.
 */
class BackupReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val prefsSource = PreferencesDataSource(applicationContext)
        val backupPrefs = prefsSource.getBackupPreferences()
        if (!backupPrefs.reminderEnabled) return Result.success()

        val intervalMs = TimeUnit.DAYS.toMillis(backupPrefs.reminderIntervalDays.toLong())
        val now = System.currentTimeMillis()
        val last = backupPrefs.lastBackupEpochMs
        val isDue = last == null || (now - last) >= intervalMs
        if (!isDue) return Result.success()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return Result.success()
        }

        ensureChannel(applicationContext)

        val contentText = if (last == null) {
            "No offline backup created yet. Open Settings → Data & Backup to protect your progress."
        } else {
            val daysAgo = TimeUnit.MILLISECONDS.toDays((now - last).coerceAtLeast(0L))
            "Your last offline backup was $daysAgo day(s) ago. Consider exporting a fresh .desiaata copy."
        }

        val launchIntent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            NOTIFICATION_ID,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("DesiAata Backup Reminder")
            .setContentText(contentText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(contentText))
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(applicationContext).notify(NOTIFICATION_ID, notification)
        return Result.success()
    }

    companion object {
        const val CHANNEL_ID = "desiaata_backup_reminders"
        const val WORK_NAME = "desiaata_periodic_backup_reminder"
        private const val NOTIFICATION_ID = 8042

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                    val channel = NotificationChannel(
                        CHANNEL_ID,
                        "Backup Reminders",
                        NotificationManager.IMPORTANCE_LOW
                    ).apply {
                        description = "Optional local reminders to export an offline DesiAata backup."
                    }
                    manager.createNotificationChannel(channel)
                }
            }
        }
    }
}

@Singleton
class BackupReminderScheduler @Inject constructor(
    private val context: Context
) {
    fun syncSchedule(enabled: Boolean, intervalDays: Int) {
        val workManager = try {
            WorkManager.getInstance(context)
        } catch (_: IllegalStateException) {
            return // Safe guard for JVM unit tests where WorkManager isn't initialized
        }
        if (!enabled) {
            workManager.cancelUniqueWork(BackupReminderWorker.WORK_NAME)
            return
        }
        val days = intervalDays.coerceIn(1, 90).toLong()
        val request = PeriodicWorkRequestBuilder<BackupReminderWorker>(days, TimeUnit.DAYS)
            .setInitialDelay(days, TimeUnit.DAYS)
            .build()
        workManager.enqueueUniquePeriodicWork(
            BackupReminderWorker.WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }
}
