package com.example.etaalarm.ui.edit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.etaalarm.EtaAlarmApp
import com.example.etaalarm.data.ReminderRepository
import com.example.etaalarm.data.local.ReminderEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ReminderEditUiState(
    val id: Long = 0L,
    val name: String = "",
    val latText: String = "12.9716",
    val lngText: String = "77.5946",
    val isEtaMode: Boolean = false,
    val leadTimeMinutes: Int = 15,
    val soundUri: String = "",
    val soundLabel: String = "Default Alarm",
    val enabled: Boolean = true,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val isSaved: Boolean = false,
) {
    val parsedLat: Double? get() = latText.toDoubleOrNull()
    val parsedLng: Double? get() = lngText.toDoubleOrNull()
}

class ReminderEditViewModel(
    private val repository: ReminderRepository,
    reminderId: Long?,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReminderEditUiState(isLoading = reminderId != null))
    val uiState: StateFlow<ReminderEditUiState> = _uiState.asStateFlow()

    init {
        if (reminderId != null) {
            viewModelScope.launch {
                val existing = repository.getReminderById(reminderId)
                if (existing != null) {
                    _uiState.update {
                        it.copy(
                            id = existing.id,
                            name = existing.name,
                            latText = existing.lat.toString(),
                            lngText = existing.lng.toString(),
                            isEtaMode = !existing.isArrivalReminder,
                            leadTimeMinutes = if (existing.leadTimeMinutes > 0) existing.leadTimeMinutes else 15,
                            soundUri = existing.soundUri,
                            soundLabel = displayNameForSoundUri(existing.soundUri),
                            enabled = existing.enabled,
                            isLoading = false,
                        )
                    }
                } else {
                    _uiState.update { it.copy(isLoading = false) }
                }
            }
        }
    }

    fun onNameChange(value: String) {
        _uiState.update { it.copy(name = value, errorMessage = null) }
    }

    fun onLocationPicked(lat: Double, lng: Double) {
        _uiState.update {
            it.copy(
                latText = String.format(java.util.Locale.US, "%.5f", lat),
                lngText = String.format(java.util.Locale.US, "%.5f", lng),
                errorMessage = null,
            )
        }
    }

    fun onLatTextChange(value: String) {
        _uiState.update { it.copy(latText = value, errorMessage = null) }
    }

    fun onLngTextChange(value: String) {
        _uiState.update { it.copy(lngText = value, errorMessage = null) }
    }

    fun onModeChange(isEtaMode: Boolean) {
        _uiState.update { it.copy(isEtaMode = isEtaMode) }
    }

    fun onLeadTimeChange(minutes: Int) {
        _uiState.update { it.copy(leadTimeMinutes = minutes.coerceIn(5, 60)) }
    }

    fun onSoundSelected(uri: String, label: String) {
        _uiState.update { it.copy(soundUri = uri, soundLabel = label) }
    }

    fun saveReminder() {
        val state = _uiState.value
        val trimmedName = state.name.trim()
        val lat = state.parsedLat
        val lng = state.parsedLng

        if (trimmedName.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Please enter a name for this reminder.") }
            return
        }
        if (lat == null || lat !in -90.0..90.0 || lng == null || lng !in -180.0..180.0) {
            _uiState.update { it.copy(errorMessage = "Please pick a valid destination (lat -90..90, lng -180..180).") }
            return
        }

        val entity = ReminderEntity(
            id = state.id,
            name = trimmedName,
            lat = lat,
            lng = lng,
            leadTimeMinutes = if (state.isEtaMode) state.leadTimeMinutes else 0,
            soundUri = state.soundUri,
            enabled = state.enabled,
        )

        viewModelScope.launch {
            val savedId = repository.saveReminder(entity)
            val resolvedId = if (entity.id == 0L) savedId else entity.id
            onSaved(entity.copy(id = resolvedId))
            _uiState.update { it.copy(isSaved = true) }
        }
    }

    private var onSaved: (ReminderEntity) -> Unit = {}

    fun setOnSavedListener(listener: (ReminderEntity) -> Unit) {
        onSaved = listener
    }

    /** Reset the one-shot navigation flag after navigating back. */
    fun consumeSaved() {
        _uiState.update { it.copy(isSaved = false) }
    }

    companion object {
        fun factory(
            repository: ReminderRepository,
            reminderId: Long?,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                ReminderEditViewModel(repository, reminderId)
            }
        }
    }
}
