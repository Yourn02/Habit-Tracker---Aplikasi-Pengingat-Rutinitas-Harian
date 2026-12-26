package com.example.aplikasipengingatrutinitasharian.data.local

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeHabitDao : HabitDao {

    private val habitsFlow = MutableStateFlow<List<HabitEntity>>(emptyList())
    private val logs = mutableListOf<HabitLogEntity>()
    private var cachedQuote: QuoteEntity? = null
    private var nextId = 1

    override fun getAllHabits(): Flow<List<HabitEntity>> =
        habitsFlow.map { list -> list.sortedByDescending { it.createdAt } }

    override suspend fun getAllHabitsOnce(): List<HabitEntity> =
        habitsFlow.value.sortedByDescending { it.createdAt }

    override fun getHabitById(habitId: Int): Flow<HabitEntity?> =
        habitsFlow.map { list -> list.firstOrNull { it.id == habitId } }

    override suspend fun getHabitByIdOnce(habitId: Int): HabitEntity? =
        habitsFlow.value.firstOrNull { it.id == habitId }

    override suspend fun insertHabit(habit: HabitEntity): Long {
        val assignedId = if (habit.id == 0) nextId++ else habit.id
        val item = habit.copy(id = assignedId)
        val updated = habitsFlow.value.filterNot { it.id == assignedId } + item
        habitsFlow.value = updated
        return assignedId.toLong()
    }

    override suspend fun updateHabit(habit: HabitEntity) {
        habitsFlow.value = habitsFlow.value.map { if (it.id == habit.id) habit else it }
    }

    override suspend fun deleteHabit(habit: HabitEntity) {
        habitsFlow.value = habitsFlow.value.filterNot { it.id == habit.id }
    }

    override suspend fun updateBestStreak(habitId: Int, bestStreak: Int) {
        habitsFlow.value = habitsFlow.value.map {
            if (it.id == habitId) it.copy(bestStreak = bestStreak) else it
        }
    }

    override fun getLogsByDate(date: String): Flow<List<HabitLogEntity>> =
        habitsFlow.map { logs.filter { it.completedDate == date } }

    override fun getLogsForHabit(habitId: Int): Flow<List<HabitLogEntity>> =
        habitsFlow.map { logs.filter { it.habitId == habitId }.sortedByDescending { it.completedDate } }

    override suspend fun getLogsForHabitOnce(habitId: Int): List<HabitLogEntity> =
        logs.filter { it.habitId == habitId }.sortedByDescending { it.completedDate }

    override suspend fun insertLog(log: HabitLogEntity) {
        val exists = logs.any { it.habitId == log.habitId && it.completedDate == log.completedDate }
        if (!exists) logs.add(log)
    }

    override suspend fun deleteLog(habitId: Int, date: String) {
        logs.removeAll { it.habitId == habitId && it.completedDate == date }
    }

    override suspend fun getCachedQuote(): QuoteEntity? = cachedQuote

    override suspend fun insertQuote(quote: QuoteEntity) {
        cachedQuote = quote
    }
}