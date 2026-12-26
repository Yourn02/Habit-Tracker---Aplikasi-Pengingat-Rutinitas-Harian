package com.example.aplikasipengingatrutinitasharian.ui.addedit

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.aplikasipengingatrutinitasharian.data.local.HabitEntity
import com.example.aplikasipengingatrutinitasharian.data.repository.HabitRepository
import kotlinx.coroutines.launch

class AddEditViewModel(
    private val repository: HabitRepository
) : ViewModel() {

    private val _existingHabit = MutableLiveData<HabitEntity?>()
    val existingHabit: LiveData<HabitEntity?> = _existingHabit

    private val _savedHabitEvent = MutableLiveData<HabitEntity?>()
    val savedHabitEvent: LiveData<HabitEntity?> = _savedHabitEvent

    fun loadHabit(habitId: Int) {
        viewModelScope.launch {
            val habit = repository.getHabitByIdOnce(habitId)
            _existingHabit.value = habit
        }
    }

    fun saveHabit(
        habitId: Int,
        title: String,
        category: String,
        targetDescription: String,
        reminderHour: Int,
        reminderMinute: Int,
        isReminderEnabled: Boolean
    ) {
        viewModelScope.launch {
            val habitToSave: HabitEntity
            if (habitId == -1) {
                val newHabit = HabitEntity(
                    title = title,
                    category = category,
                    targetDescription = targetDescription,
                    reminderHour = reminderHour,
                    reminderMinute = reminderMinute,
                    isReminderEnabled = isReminderEnabled
                )
                val newId = repository.insertHabit(newHabit)
                habitToSave = newHabit.copy(id = newId)
            } else {
                val current = _existingHabit.value
                habitToSave = HabitEntity(
                    id = habitId,
                    title = title,
                    category = category,
                    targetDescription = targetDescription,
                    reminderHour = reminderHour,
                    reminderMinute = reminderMinute,
                    isReminderEnabled = isReminderEnabled,
                    bestStreak = current?.bestStreak ?: 0
                )
                repository.updateHabit(habitToSave)
            }
            _savedHabitEvent.value = habitToSave
        }
    }
}