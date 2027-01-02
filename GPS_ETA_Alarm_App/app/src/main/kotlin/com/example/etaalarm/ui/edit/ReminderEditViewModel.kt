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
    val repeatDays: Set<Int> = emptySet(),
    val repeatOnce: Boolean = false,
    val note: String = "",
    val locationName: String = "",
    val travelMode: String = "auto",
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
                            repeatDays = existing.repeatDays.split(',').mapNotNull(String::toIntOrNull).toSet(),
                            repeatOnce = existing.repeatOnce,
                            note = existing.note,
                            locationName = existing.locationName,
                            travelMode = existing.travelMode,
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
                locationName = "",
                errorMessage = null,
            )
        }
    }

    fun onLatTextChange(value: String) {
        _uiState.update { it.copy(latText = value, locationName = "", errorMessage = null) }
    }

    fun onLngTextChange(value: String) {
        _uiState.update { it.copy(lngText = value, locationName = "", errorMessage = null) }
    }

    fun onLocationNameChange(value: String) {
        _uiState.update { it.copy(locationName = value.trim()) }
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

    fun onRepeatDayToggle(day: Int) {
        _uiState.update { state ->
            state.copy(repeatDays = if (day in state.repeatDays) state.repeatDays - day else state.repeatDays + day)
        }
    }

    fun onRepeatOnceChange(enabled: Boolean) {
        _uiState.update { it.copy(repeatOnce = enabled, repeatDays = if (enabled) emptySet() else it.repeatDays) }
    }

    fun onNoteChange(value: String) { _uiState.update { it.copy(note = value) } }

    fun onTravelModeChange(value: String) {
        if (value in setOf("auto", "car", "bicycle", "pedestrian")) {
            _uiState.update { it.copy(travelMode = value) }
        }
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
            repeatDays = state.repeatDays.sorted().joinToString(","),
            repeatOnce = state.repeatOnce,
            note = state.note.trim(),
            travelMode = state.travelMode,
            locationName = state.locationName,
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
