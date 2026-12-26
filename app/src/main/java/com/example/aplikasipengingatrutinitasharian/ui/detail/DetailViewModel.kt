package com.example.aplikasipengingatrutinitasharian.ui.detail

import androidx.lifecycle.LiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.example.aplikasipengingatrutinitasharian.data.local.HabitEntity
import com.example.aplikasipengingatrutinitasharian.data.repository.HabitDetailModel
import com.example.aplikasipengingatrutinitasharian.data.repository.HabitRepository
import kotlinx.coroutines.launch

class DetailViewModel(
    private val repository: HabitRepository
) : ViewModel() {

    fun getHabitDetail(habitId: Int): LiveData<HabitDetailModel?> {
        return repository.getHabitDetail(habitId).asLiveData()
    }

    fun toggleTodayCompletion(habitId: Int) {
        viewModelScope.launch {
            repository.toggleHabitCompletion(habitId)
        }
    }

    fun deleteHabit(habit: HabitEntity, onDeleted: () -> Unit) {
        viewModelScope.launch {
            repository.deleteHabit(habit)
            onDeleted()
        }
    }
}