package com.example.etaalarm.ui.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.etaalarm.EtaAlarmApp
import com.example.etaalarm.data.ReminderRepository
import com.example.etaalarm.data.local.ReminderEntity
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainScreenViewModel(private val repository: ReminderRepository) : ViewModel() {

    val uiState: StateFlow<MainScreenUiState> =
        repository.observeAllReminders()
            .map<List<ReminderEntity>, MainScreenUiState>(MainScreenUiState::Success)
            .catch { emit(MainScreenUiState.Error(it)) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = MainScreenUiState.Loading,
            )

    fun addSampleArrivalReminder() {
        viewModelScope.launch {
            repository.saveReminder(
                ReminderEntity(
                    name = "Sample Campus Arrival",
                    lat = 12.9716,
                    lng = 77.5946,
                    leadTimeMinutes = 0, // 0 = Arrival reminder
                    soundUri = "",
                    enabled = true,
                )
            )
        }
    }

    fun addSampleEtaReminder() {
        viewModelScope.launch {
            repository.saveReminder(
                ReminderEntity(
                    name = "Sample Home (20m ETA)",
                    lat = 12.9352,
                    lng = 77.6245,
                    leadTimeMinutes = 20, // > 0 = ETA reminder
                    soundUri = "",
                    enabled = true,
                )
            )
        }
    }

    fun toggleEnabled(
        reminder: ReminderEntity,
        onUpdated: (ReminderEntity) -> Unit = {},
    ) {
        val updated = reminder.copy(enabled = !reminder.enabled)
        viewModelScope.launch {
            repository.setEnabled(reminder.id, updated.enabled)
            onUpdated(updated)
        }
    }

    fun deleteReminder(
        reminder: ReminderEntity,
        onDeleted: (Long) -> Unit = {},
    ) {
        viewModelScope.launch {
            repository.deleteReminder(reminder)
            onDeleted(reminder.id)
        }
    }

    fun syncEnabledGeofences(onLoaded: (List<ReminderEntity>) -> Unit) {
        viewModelScope.launch {
            onLoaded(repository.getEnabledReminders())
        }
    }

    companion object {
        fun factory(repository: ReminderRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                MainScreenViewModel(repository)
            }
        }
    }
}

sealed interface MainScreenUiState {
    data object Loading : MainScreenUiState
    data class Error(val throwable: Throwable) : MainScreenUiState
    data class Success(val reminders: List<ReminderEntity>) : MainScreenUiState
}
