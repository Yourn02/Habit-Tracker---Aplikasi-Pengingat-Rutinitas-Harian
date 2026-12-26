package com.example.aplikasipengingatrutinitasharian.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val title: String,
    val category: String, // Belajar, Kesehatan, Ibadah, Produktivitas
    val targetDescription: String,
    val reminderHour: Int,
    val reminderMinute: Int,
    val isReminderEnabled: Boolean = true,
    val bestStreak: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)