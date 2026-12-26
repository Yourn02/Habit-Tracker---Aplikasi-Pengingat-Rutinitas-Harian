package com.example.aplikasipengingatrutinitasharian.worker

import android.content.Context
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.aplikasipengingatrutinitasharian.data.local.HabitEntity
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

object ReminderScheduler {

    const val KEY_HABIT_ID = "habit_id"
    const val KEY_HABIT_TITLE = "habit_title"
    const val KEY_HABIT_CATEGORY = "habit_category"
    const val KEY_REMINDER_HOUR = "reminder_hour"
    const val KEY_REMINDER_MINUTE = "reminder_minute"

    fun scheduleReminder(context: Context, habit: HabitEntity) {
        if (!habit.isReminderEnabled) {
            cancelReminder(context, habit.id)
            return
        }

        val now = LocalDateTime.now()
        val targetTime = LocalTime.of(habit.reminderHour, habit.reminderMinute)
        var nextTrigger = now.with(targetTime)

        // Jika jam pengingat hari ini sudah lewat, jadwalkan untuk besok
        if (!nextTrigger.isAfter(now)) {
            nextTrigger = nextTrigger.plusDays(1)
        }

        val delayMillis = Duration.between(now, nextTrigger).toMillis().coerceAtLeast(1000L)

        enqueueWorker(
            context = context,
            habitId = habit.id,
            title = habit.title,
            category = habit.category,
            hour = habit.reminderHour,
            minute = habit.reminderMinute,
            delayMillis = delayMillis
        )
    }

    fun scheduleNextDay(
        context: Context,
        habitId: Int,
        title: String,
        category: String,
        hour: Int,
        minute: Int
    ) {
        val now = LocalDateTime.now()
        val nextTrigger = now.plusDays(1).with(LocalTime.of(hour, minute))
        val delayMillis = Duration.between(now, nextTrigger).toMillis().coerceAtLeast(60_000L)

        enqueueWorker(
            context = context,
            habitId = habitId,
            title = title,
            category = category,
            hour = hour,
            minute = minute,
            delayMillis = delayMillis
        )
    }

    // Helper khusus untuk pengujian cepat (5 detik) saat demo UAS di depan dosen
    fun scheduleQuickDemoReminder(context: Context, habit: HabitEntity) {
        enqueueWorker(
            context = context,
            habitId = habit.id,
            title = habit.title,
            category = habit.category,
            hour = habit.reminderHour,
            minute = habit.reminderMinute,
            delayMillis = 5_000L
        )
    }

    private fun enqueueWorker(
        context: Context,
        habitId: Int,
        title: String,
        category: String,
        hour: Int,
        minute: Int,
        delayMillis: Long
    ) {
        val inputData = Data.Builder()
            .putInt(KEY_HABIT_ID, habitId)
            .putString(KEY_HABIT_TITLE, title)
            .putString(KEY_HABIT_CATEGORY, category)
            .putInt(KEY_REMINDER_HOUR, hour)
            .putInt(KEY_REMINDER_MINUTE, minute)
            .build()

        val workRequest = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .setInputData(inputData)
            .addTag(getUniqueWorkName(habitId))
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            getUniqueWorkName(habitId),
            ExistingWorkPolicy.REPLACE,
            workRequest
        )
    }

    fun cancelReminder(context: Context, habitId: Int) {
        WorkManager.getInstance(context).cancelUniqueWork(getUniqueWorkName(habitId))
    }

    private fun getUniqueWorkName(habitId: Int): String = "habit_reminder_$habitId"
}