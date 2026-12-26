package com.example.aplikasipengingatrutinitasharian.ui.home

import androidx.lifecycle.LiveData
import androidx.lifecycle.MediatorLiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.example.aplikasipengingatrutinitasharian.data.local.QuoteEntity
import com.example.aplikasipengingatrutinitasharian.data.repository.HabitRepository
import com.example.aplikasipengingatrutinitasharian.data.repository.HabitWithStatus
import com.example.aplikasipengingatrutinitasharian.util.UiState
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

class HomeViewModel(
    private val repository: HabitRepository
) : ViewModel() {

    private val _allHabitsState = MutableLiveData<UiState<List<HabitWithStatus>>>(UiState.Loading)
    private val _selectedFilter = MutableLiveData("Semua")
    val selectedFilter: LiveData<String> = _selectedFilter

    private val _filteredHabitsState = MediatorLiveData<UiState<List<HabitWithStatus>>>()
    val filteredHabitsState: LiveData<UiState<List<HabitWithStatus>>> = _filteredHabitsState

    private val _progressSummary = MutableLiveData(Pair(0, 0))
    val progressSummary: LiveData<Pair<Int, Int>> = _progressSummary

    private val _dailyQuote = MutableLiveData<QuoteEntity>()
    val dailyQuote: LiveData<QuoteEntity> = _dailyQuote

    val isDarkMode: LiveData<Boolean>? = repository.isDarkModeFlow?.asLiveData()

    init {
        _filteredHabitsState.addSource(_allHabitsState) { applyFilter() }
        _filteredHabitsState.addSource(_selectedFilter) { applyFilter() }

        observeHabits()
        loadDailyQuote()
    }

    fun observeHabits() {
        _allHabitsState.value = UiState.Loading
        viewModelScope.launch {
            repository.getHabitsWithTodayStatus()
                .catch { e ->
                    _allHabitsState.value = UiState.Error(e.message ?: "Gagal memuat data kebiasaan.")
                }
                .collect { list ->
                    val doneCount = list.count { it.isCompletedToday }
                    _progressSummary.value = Pair(doneCount, list.size)

                    if (list.isEmpty()) {
                        _allHabitsState.value = UiState.Empty
                    } else {
                        _allHabitsState.value = UiState.Success(list)
                    }
                }
        }
    }

    fun setFilter(filter: String) {
        if (_selectedFilter.value != filter) {
            _selectedFilter.value = filter
        }
    }

    private fun applyFilter() {
        val currentState = _allHabitsState.value ?: UiState.Loading
        val filter = _selectedFilter.value ?: "Semua"

        when (currentState) {
            is UiState.Loading -> _filteredHabitsState.value = UiState.Loading
            is UiState.Error -> _filteredHabitsState.value = currentState
            is UiState.Empty -> _filteredHabitsState.value = UiState.Empty
            is UiState.Success -> {
                val filteredList = when (filter) {
                    "Semua" -> currentState.data
                    "Belum Selesai" -> currentState.data.filter { !it.isCompletedToday }
                    "Selesai" -> currentState.data.filter { it.isCompletedToday }
                    else -> currentState.data.filter {
                        it.habit.category.equals(filter, ignoreCase = true)
                    }
                }
                _filteredHabitsState.value = if (filteredList.isEmpty()) {
                    UiState.Empty
                } else {
                    UiState.Success(filteredList)
                }
            }
        }
    }

    fun toggleHabitCompletion(habitId: Int) {
        viewModelScope.launch {
            repository.toggleHabitCompletion(habitId)
        }
    }

    fun loadDailyQuote(forceRefresh: Boolean = false) {
        viewModelScope.launch {
            _dailyQuote.value = repository.getDailyQuote(forceRefresh = forceRefresh)
        }
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch {
            repository.setDarkMode(enabled)
        }
    }
}