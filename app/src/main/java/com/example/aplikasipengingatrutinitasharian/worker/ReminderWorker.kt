package com.example.aplikasipengingatrutinitasharian.worker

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
import androidx.work.WorkerParameters
import com.example.aplikasipengingatrutinitasharian.MainActivity
import com.example.aplikasipengingatrutinitasharian.R
import com.example.aplikasipengingatrutinitasharian.data.local.HabitDatabase
import java.time.LocalDate

class ReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    companion object {
        const val CHANNEL_ID = "habit_reminder_channel"
        const val CHANNEL_NAME = "Pengingat Kebiasaan Harian"
    }

    override suspend fun doWork(): Result {
        val habitId = inputData.getInt(ReminderScheduler.KEY_HABIT_ID, -1)
        val habitTitle = inputData.getString(ReminderScheduler.KEY_HABIT_TITLE) ?: "Waktunya Kebiasaan Harian"
        val habitCategory = inputData.getString(ReminderScheduler.KEY_HABIT_CATEGORY) ?: "Rutinitas"
        val hour = inputData.getInt(ReminderScheduler.KEY_REMINDER_HOUR, 8)
        val minute = inputData.getInt(ReminderScheduler.KEY_REMINDER_MINUTE, 0)

        val dao = HabitDatabase.getDatabase(applicationContext).habitDao()

        if (habitId != -1) {
            val habit = dao.getHabitByIdOnce(habitId) ?: return Result.success()

            // Cek apakah kebiasaan hari ini belum dicentang; hanya kirim notifikasi jika belum selesai
            val todayStr = LocalDate.now().toString()
            val todayLogs = dao.getLogsForHabitOnce(habitId)
            val isCompletedToday = todayLogs.any { it.completedDate == todayStr }

            if (!isCompletedToday) {
                showNotification(habitId, habit.title, habit.category)
            }

            // Jadwalkan ulang otomatis untuk besok jika pengingat masih aktif
            if (habit.isReminderEnabled) {
                ReminderScheduler.scheduleNextDay(
                    context = applicationContext,
                    habitId = habit.id,
                    title = habit.title,
                    category = habit.category,
                    hour = habit.reminderHour,
                    minute = habit.reminderMinute
                )
            }
        } else {
            showNotification(1001, habitTitle, habitCategory)
            ReminderScheduler.scheduleNextDay(applicationContext, habitId, habitTitle, habitCategory, hour, minute)
        }

        return Result.success()
    }

    private fun showNotification(notificationId: Int, title: String, category: String) {
        createNotificationChannel()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val hasPermission = ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!hasPermission) return
        }

        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("[$category] $title")
            .setContentText("Jangan putus streak hari ini! Ketuk untuk membuka daftar kebiasaan.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        NotificationManagerCompat.from(applicationContext).notify(notificationId, notification)
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Notifikasi pengingat jadwal kebiasaan harian"
        }
        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(channel)
    }
}