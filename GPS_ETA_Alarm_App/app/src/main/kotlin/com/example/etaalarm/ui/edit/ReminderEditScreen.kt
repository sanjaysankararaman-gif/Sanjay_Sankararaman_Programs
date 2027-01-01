package com.example.etaalarm.ui.edit

import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.etaalarm.BuildConfig
import com.example.etaalarm.EtaAlarmApp
import com.example.etaalarm.alarm.AlarmScheduler
import com.example.etaalarm.eta.EtaWorkScheduler
import com.example.etaalarm.eta.TomTomApiClient
import com.example.etaalarm.eta.TomTomPlaceSuggestion
import com.example.etaalarm.geofence.GeofenceHelper
import com.example.etaalarm.ui.theme.ETAAlarmTheme
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun ReminderEditScreen(
    reminderId: Long?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val app = context.applicationContext as EtaAlarmApp
    val viewModel: ReminderEditViewModel = viewModel(
        key = "edit_${reminderId ?: "new"}",
        factory = ReminderEditViewModel.factory(app.reminderRepository, reminderId),
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.setOnSavedListener { savedReminder ->
            GeofenceHelper.syncReminder(context, savedReminder)
            if (!savedReminder.enabled) {
                AlarmScheduler.cancelAlarm(context, savedReminder.id)
            }
            if (savedReminder.enabled && !savedReminder.isArrivalReminder) {
                EtaWorkScheduler.syncEtaWork(context, listOf(savedReminder))
                // Run an immediate check when user saves a new/edited ETA reminder
                EtaWorkScheduler.triggerOneTimeCheckNow(context)
            }
        }
    }

    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) {
            viewModel.consumeSaved()
            onBack()
        }
    }

    // Launches Android's built-in system ringtone picker
    val ringtonePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            }
            if (uri != null) {
                val title = RingtoneManager.getRingtone(context, uri)?.getTitle(context) ?: "Custom Ringtone"
                viewModel.onSoundSelected(uri.toString(), title)
            }
        }
    }

    ReminderEditContent(
        isEditing = reminderId != null,
        uiState = uiState,
        tomTomApiKey = BuildConfig.TOMTOM_API_KEY,
        onBack = onBack,
        onNameChange = viewModel::onNameChange,
        onLocationPicked = viewModel::onLocationPicked,
        onLatTextChange = viewModel::onLatTextChange,
        onLngTextChange = viewModel::onLngTextChange,
        onModeChange = viewModel::onModeChange,
        onLeadTimeChange = viewModel::onLeadTimeChange,
        onSoundSelected = viewModel::onSoundSelected,
        onOpenSystemRingtonePicker = {
            val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Select Alarm Sound")
                putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                if (uiState.soundUri.startsWith("content://")) {
                    putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, Uri.parse(uiState.soundUri))
                }
            }
            ringtonePickerLauncher.launch(intent)
        },
        onSave = viewModel::saveReminder,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun ReminderEditContent(
    isEditing: Boolean,
    uiState: ReminderEditUiState,
    tomTomApiKey: String,
    onBack: () -> Unit,
    onNameChange: (String) -> Unit,
    onLocationPicked: (Double, Double) -> Unit,
    onLatTextChange: (String) -> Unit,
    onLngTextChange: (String) -> Unit,
    onModeChange: (Boolean) -> Unit,
    onLeadTimeChange: (Int) -> Unit,
    onSoundSelected: (String, String) -> Unit,
    onOpenSystemRingtonePicker: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasApiKey = tomTomApiKey.isNotBlank()
    val scope = rememberCoroutineScope()
    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<TomTomPlaceSuggestion>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(if (isEditing) "Edit Reminder" else "New Reminder") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { innerPadding ->
        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            OutlinedTextField(
                value = uiState.name,
                onValueChange = onNameChange,
                label = { Text("Reminder name") },
                placeholder = { Text("e.g., College Campus, Home, Station") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            // --- Destination picker (TomTom Search + Interactive Map) ---
            Text("Destination", style = MaterialTheme.typography.titleMedium)

            if (hasApiKey) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = { Text("Search place (TomTom)") },
                        placeholder = { Text("e.g., MG Road, Bengaluru") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = {
                            if (searchQuery.trim().length >= 2) {
                                scope.launch {
                                    isSearching = true
                                    searchResults = TomTomApiClient.searchPlaces(searchQuery)
                                    isSearching = false
                                }
                            }
                        },
                    ) {
                        if (isSearching) {
                            CircularProgressIndicator(modifier = Modifier.padding(4.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.Search, contentDescription = "Search place")
                        }
                    }
                }

                if (searchResults.isNotEmpty()) {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column {
                            searchResults.forEachIndexed { index, place ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onLocationPicked(place.lat, place.lng)
                                            if (uiState.name.isBlank()) {
                                                onNameChange(place.title)
                                            }
                                            searchResults = emptyList()
                                            searchQuery = place.title
                                        }
                                        .padding(12.dp),
                                ) {
                                    Text(place.title, style = MaterialTheme.typography.titleSmall)
                                    if (place.subtitle.isNotBlank()) {
                                        Text(
                                            place.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                if (index < searchResults.lastIndex) {
                                    HorizontalDivider()
                                }
                            }
                        }
                    }
                }

                Card(modifier = Modifier.fillMaxWidth()) {
                    TomTomMapPicker(
                        apiKey = tomTomApiKey,
                        lat = uiState.parsedLat ?: 12.9716,
                        lng = uiState.parsedLng ?: 77.5946,
                        onLocationPicked = onLocationPicked,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(240.dp),
                    )
                }
                Text(
                    text = "Tap anywhere on the TomTom map to drop the destination pin, or search above.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    ),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                            Text(
                                text = " TomTom map hidden (no API key yet)",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                        Text(
                            text = "Paste TOMTOM_API_KEY=your_key into local.properties and rebuild to enable the interactive TomTom map, place search, and live traffic-aware ETA.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = uiState.latText,
                    onValueChange = onLatTextChange,
                    label = { Text("Latitude") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = uiState.lngText,
                    onValueChange = onLngTextChange,
                    label = { Text("Longitude") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }

            // --- When to remind ---
            Text("When to remind me", style = MaterialTheme.typography.titleMedium)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !uiState.isEtaMode,
                    onClick = { onModeChange(false) },
                    label = { Text("On arrival") },
                )
                FilterChip(
                    selected = uiState.isEtaMode,
                    onClick = { onModeChange(true) },
                    label = { Text("ETA before arrival") },
                )
            }

            if (uiState.isEtaMode) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Ring when ${uiState.leadTimeMinutes} minutes away",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Slider(
                        value = uiState.leadTimeMinutes.toFloat(),
                        onValueChange = { raw ->
                            val snapped = ((raw / 5f).roundToInt() * 5).coerceIn(5, 60)
                            onLeadTimeChange(snapped)
                        },
                        valueRange = 5f..60f,
                        steps = 10,
                    )
                }
            }

            // --- Sound picker ---
            Text("Alarm sound", style = MaterialTheme.typography.titleMedium)

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                BundledSoundOptions.forEach { option ->
                    FilterChip(
                        selected = uiState.soundUri == option.uri,
                        onClick = { onSoundSelected(option.uri, option.label) },
                        label = { Text(option.label) },
                    )
                }
            }

            OutlinedButton(
                onClick = onOpenSystemRingtonePicker,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Default.MusicNote, contentDescription = null)
                Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                Text(
                    if (uiState.soundUri.startsWith("content://")) {
                        "System ringtone: ${uiState.soundLabel}"
                    } else {
                        "Pick from phone ringtones"
                    },
                )
            }

            uiState.errorMessage?.let { msg ->
                Text(
                    text = msg,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = onSave,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Save Reminder")
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun ReminderEditPreview() {
    ETAAlarmTheme {
        ReminderEditContent(
            isEditing = false,
            uiState = ReminderEditUiState(
                name = "College Campus",
                isEtaMode = true,
                leadTimeMinutes = 20,
            ),
            tomTomApiKey = "",
            onBack = {},
            onNameChange = {},
            onLocationPicked = { _, _ -> },
            onLatTextChange = {},
            onLngTextChange = {},
            onModeChange = {},
            onLeadTimeChange = {},
            onSoundSelected = { _, _ -> },
            onOpenSystemRingtonePicker = {},
            onSave = {},
        )
    }
}
