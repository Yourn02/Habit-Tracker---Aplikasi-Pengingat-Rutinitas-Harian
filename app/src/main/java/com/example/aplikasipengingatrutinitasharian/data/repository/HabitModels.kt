package com.example.aplikasipengingatrutinitasharian.data.repository

import com.example.aplikasipengingatrutinitasharian.data.local.HabitEntity

data class HabitWithStatus(
    val habit: HabitEntity,
    val isCompletedToday: Boolean,
    val currentStreak: Int
)

enum class DayStatus {
    COMPLETED,
    MISSED,
    UPCOMING
}

data class DayConsistency(
    val dayLabel: String, // "Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min"
    val dateIso: String,
    val status: DayStatus
)

data class HabitDetailModel(
    val habit: HabitEntity,
    val isCompletedToday: Boolean,
    val currentStreak: Int,
    val bestStreak: Int,
    val totalCompletions: Int,
    val weeklyConsistency: List<DayConsistency>
)