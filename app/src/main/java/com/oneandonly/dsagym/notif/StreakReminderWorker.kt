package com.oneandonly.dsagym.notif

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.oneandonly.dsagym.data.repo.TrainingRepository
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

private const val CHANNEL_ID = "streak_reminders"
private const val NOTIFICATION_ID = 1001
const val STREAK_WORK_NAME = "streak_reminder_work"

class StreakReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val repo = TrainingRepository.get(applicationContext)
        val profile = repo.profileFlow().first()
        val todayEpochDay = TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis())
        if (profile.lastActiveEpochDay != todayEpochDay) {
            showStreakNotification(applicationContext)
        }
        return Result.success()
    }
}

fun scheduleStreakReminder(context: Context) {
    createNotificationChannel(context)
    val request = PeriodicWorkRequestBuilder<StreakReminderWorker>(24, TimeUnit.HOURS)
        .setInitialDelay(12, TimeUnit.HOURS)
        .build()
    WorkManager.getInstance(context).enqueueUniquePeriodicWork(
        STREAK_WORK_NAME,
        ExistingPeriodicWorkPolicy.KEEP,
        request
    )
}

private fun createNotificationChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Streak reminders",
            NotificationManager.IMPORTANCE_DEFAULT
        )
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(channel)
    }
}

fun showStreakNotification(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ActivityCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
    ) {
        return
    }
    val notification = NotificationCompat.Builder(context, CHANNEL_ID)
        .setContentTitle("🔥 Do not lose your streak")
        .setContentText("A quick round keeps your brain heat up.")
        .setSmallIcon(android.R.drawable.ic_dialog_info)
        .setAutoCancel(true)
        .build()
    androidx.core.app.NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
}
