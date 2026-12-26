package com.example.aplikasipengingatrutinitasharian.util

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.aplikasipengingatrutinitasharian.data.local.HabitDatabase
import com.example.aplikasipengingatrutinitasharian.data.local.SettingsPreferences
import com.example.aplikasipengingatrutinitasharian.data.remote.RetrofitClient
import com.example.aplikasipengingatrutinitasharian.data.repository.HabitRepository
import com.example.aplikasipengingatrutinitasharian.ui.addedit.AddEditViewModel
import com.example.aplikasipengingatrutinitasharian.ui.detail.DetailViewModel
import com.example.aplikasipengingatrutinitasharian.ui.home.HomeViewModel

class ViewModelFactory(
    private val repository: HabitRepository
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(HomeViewModel::class.java) -> {
                HomeViewModel(repository) as T
            }
            modelClass.isAssignableFrom(AddEditViewModel::class.java) -> {
                AddEditViewModel(repository) as T
            }
            modelClass.isAssignableFrom(DetailViewModel::class.java) -> {
                DetailViewModel(repository) as T
            }
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }

    companion object {
        fun getInstance(context: Context): ViewModelFactory {
            val appContext = context.applicationContext
            val database = HabitDatabase.getDatabase(appContext)
            val preferences = SettingsPreferences(appContext)
            val repository = HabitRepository(
                habitDao = database.habitDao(),
                quoteApiService = RetrofitClient.apiService,
                settingsPreferences = preferences
            )
            return ViewModelFactory(repository)
        }
    }
}