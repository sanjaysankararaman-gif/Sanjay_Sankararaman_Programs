package com.example.etaalarm.ui.edit

import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.Manifest
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.widget.Toast
import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.etaalarm.BuildConfig
import com.example.etaalarm.EtaAlarmApp
import com.example.etaalarm.alarm.AlarmScheduler
import com.example.etaalarm.eta.EtaWorkScheduler
import com.example.etaalarm.eta.TomTomApiClient
import com.example.etaalarm.eta.TomTomPlaceSuggestion
import com.example.etaalarm.data.local.ReminderEntity
import com.example.etaalarm.geofence.GeofenceHelper
import com.example.etaalarm.ui.theme.ETAAlarmTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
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
    val savedReminders by app.reminderRepository.observeAllReminders().collectAsStateWithLifecycle(initialValue = emptyList())

    // For a new reminder, center the starting destination near the user's last location.
    // Existing reminders retain their saved coordinates; denied permission keeps Bengaluru as fallback.
    LaunchedEffect(reminderId) {
        val hasLocationPermission = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (reminderId == null && hasLocationPermission) {
            try {
                LocationServices.getFusedLocationProviderClient(context)
                    .getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null)
                    .addOnSuccessListener { location ->
                        val current = viewModel.uiState.value
                        if (location != null && current.name.isBlank() && current.latText == "12.9716" && current.lngText == "77.5946") {
                            viewModel.onLocationPicked(location.latitude, location.longitude)
                        }
                    }
            } catch (_: SecurityException) { }
        }
    }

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
        savedReminders = savedReminders,
        tomTomApiKey = BuildConfig.TOMTOM_API_KEY,
        onBack = onBack,
        onNameChange = viewModel::onNameChange,
        onLocationPicked = viewModel::onLocationPicked,
        onLatTextChange = viewModel::onLatTextChange,
        onLngTextChange = viewModel::onLngTextChange,
        onModeChange = viewModel::onModeChange,
        onLeadTimeChange = viewModel::onLeadTimeChange,
        onRepeatDayToggle = viewModel::onRepeatDayToggle,
        onRepeatOnceChange = viewModel::onRepeatOnceChange,
        onNoteChange = viewModel::onNoteChange,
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
    savedReminders: List<ReminderEntity> = emptyList(),
    tomTomApiKey: String,
    onBack: () -> Unit,
    onNameChange: (String) -> Unit,
    onLocationPicked: (Double, Double) -> Unit,
    onLatTextChange: (String) -> Unit,
    onLngTextChange: (String) -> Unit,
    onModeChange: (Boolean) -> Unit,
    onLeadTimeChange: (Int) -> Unit,
    onRepeatDayToggle: (Int) -> Unit,
    onRepeatOnceChange: (Boolean) -> Unit,
    onNoteChange: (String) -> Unit,
    onSoundSelected: (String, String) -> Unit,
    onOpenSystemRingtonePicker: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasApiKey = tomTomApiKey.isNotBlank()
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedPlaceQuery by remember { mutableStateOf("") }
    var searchCompletedQuery by remember { mutableStateOf("") }
    var searchRetry by remember { mutableStateOf(0) }
    var searchResults by remember { mutableStateOf<List<TomTomPlaceSuggestion>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }
    var mapHeightDp by remember { mutableStateOf(240f) }
    val density = androidx.compose.ui.platform.LocalDensity.current
    val destinationLabel by produceState(
        initialValue = String.format(java.util.Locale.US, "%.5f, %.5f", uiState.parsedLat ?: 12.9716, uiState.parsedLng ?: 77.5946),
        uiState.parsedLat,
        uiState.parsedLng,
    ) {
        val lat = uiState.parsedLat ?: 12.9716
        val lng = uiState.parsedLng ?: 77.5946
        value = withContext(Dispatchers.IO) {
            try {
                @Suppress("DEPRECATION")
                val address = if (Geocoder.isPresent()) Geocoder(context, java.util.Locale.getDefault()).getFromLocation(lat, lng, 1)?.firstOrNull() else null
                address?.featureName?.takeIf(String::isNotBlank)
                    ?: address?.subLocality?.takeIf(String::isNotBlank)
                    ?: address?.locality?.takeIf(String::isNotBlank)
                    ?: address?.subAdminArea?.takeIf(String::isNotBlank)
                    ?: String.format(java.util.Locale.US, "%.5f, %.5f", lat, lng)
            } catch (_: Exception) {
                String.format(java.util.Locale.US, "%.5f, %.5f", lat, lng)
            }
        }
    }

    LaunchedEffect(searchQuery, selectedPlaceQuery, searchRetry, uiState.parsedLat, uiState.parsedLng, savedReminders) {
        val query = searchQuery.trim()
        if (query.length < 2 || query == selectedPlaceQuery) {
            searchResults = emptyList()
            isSearching = false
            searchCompletedQuery = ""
        } else {
            kotlinx.coroutines.delay(350)
            isSearching = true
            try {
                val localResults = savedReminders
                    .asSequence()
                    .filter { it.name.contains(query, ignoreCase = true) }
                    .take(4)
                    .map { reminder ->
                        val savedDistance = if (uiState.parsedLat != null && uiState.parsedLng != null) {
                            val result = FloatArray(1)
                            Location.distanceBetween(uiState.parsedLat!!, uiState.parsedLng!!, reminder.lat, reminder.lng, result)
                            result[0].toDouble()
                        } else null
                        TomTomPlaceSuggestion(
                            title = reminder.name,
                            subtitle = "Saved destination",
                            lat = reminder.lat,
                            lng = reminder.lng,
                            distanceMeters = savedDistance,
                            isSaved = true,
                        )
                    }
                    .toList()
                val plusCodeResult = TomTomApiClient.plusCodeSuggestion(
                    query = query,
                    nearLat = uiState.parsedLat,
                    nearLng = uiState.parsedLng,
                )
                val remoteResults = coroutineScope {
                    val predictive = async {
                        TomTomApiClient.searchPlaces(
                            query = query,
                            nearLat = uiState.parsedLat,
                            nearLng = uiState.parsedLng,
                            typeahead = true,
                            limit = 10,
                        )
                    }
                    val complete = async {
                        TomTomApiClient.searchPlaces(
                            query = query,
                            nearLat = uiState.parsedLat,
                            nearLng = uiState.parsedLng,
                            typeahead = false,
                            idxSet = "POI,Geo,Addr",
                            limit = 10,
                        )
                    }
                    (complete.await() + predictive.await())
                        .sortedByDescending(TomTomPlaceSuggestion::score)
                        .distinctBy { "${it.title.lowercase()}|${it.subtitle.lowercase()}" }
                        .take(8)
                }
                val combined = (localResults + listOfNotNull(plusCodeResult) + remoteResults)
                    .distinctBy { "${it.title.lowercase()}|${"%.4f".format(java.util.Locale.US, it.lat)}|${"%.4f".format(java.util.Locale.US, it.lng)}" }
                    .take(8)
                if (searchQuery.trim() == query) {
                    searchResults = combined
                    searchCompletedQuery = query
                }
            } finally {
                if (searchQuery.trim() == query) isSearching = false
            }
        }
    }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(if (isEditing) "UPDATE DESTINATION" else "NEW DESTINATION", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimary, letterSpacing = 1.8.sp)
                        Text(if (isEditing) "Edit reminder" else "Add a reminder", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onPrimary)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                ),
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
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            FormSection(eyebrow = "01  /  DETAILS", title = "Name this place") {
            OutlinedTextField(
                value = uiState.name,
                onValueChange = onNameChange,
                label = { Text("Reminder name") },
                placeholder = { Text("e.g., College Campus, Home, Station") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = uiState.note,
                onValueChange = onNoteChange,
                label = { Text("Note (optional)") },
                placeholder = { Text("e.g., Bring your ID card") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
            )
            }

            // --- Destination picker (TomTom Search + Interactive Map) ---
            FormSection(eyebrow = "02  /  DESTINATION", title = "Where should we watch?") {

            if (hasApiKey) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = {
                            selectedPlaceQuery = ""
                            searchCompletedQuery = ""
                            searchQuery = it
                        },
                        label = { Text("Search places nearby") },
                        placeholder = { Text("e.g., MG Road, Bengaluru") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = { if (searchQuery.trim().length >= 2) searchRetry++ },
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
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onLocationPicked(place.lat, place.lng)
                                            if (uiState.name.isBlank()) {
                                                onNameChange(place.title)
                                            }
                                            searchResults = emptyList()
                                            selectedPlaceQuery = place.title
                                            searchQuery = place.title
                                        }
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(place.title, style = MaterialTheme.typography.titleSmall)
                                        if (place.subtitle.isNotBlank()) {
                                            Text(
                                                place.subtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        if (place.isSaved) {
                                            Text("SAVED", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                        }
                                        if (place.isPlusCode) {
                                            Text("PLUS CODE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                        }
                                        place.distanceMeters?.let { meters ->
                                            val label = if (meters < 1000) "${meters.toInt()} m" else String.format(java.util.Locale.getDefault(), "%.1f km", meters / 1000)
                                            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                                if (index < searchResults.lastIndex) {
                                    HorizontalDivider()
                                }
                            }
                        }
                    }
                }
                if (searchQuery.trim().length >= 2 && !isSearching && searchCompletedQuery == searchQuery.trim() && searchResults.isEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "No suggestions found. Check your connection and TomTom Search API access, or try a fuller place name.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedButton(
                            onClick = {
                                val encodedQuery = Uri.encode(searchQuery.trim())
                                val googleMapsIntent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=$encodedQuery"))
                                    .setPackage("com.google.android.apps.maps")
                                try {
                                    context.startActivity(googleMapsIntent)
                                } catch (_: ActivityNotFoundException) {
                                    try {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=$encodedQuery")))
                                    } catch (_: ActivityNotFoundException) {
                                        Toast.makeText(context, "No maps app is available on this device.", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Default.Search, contentDescription = null)
                            Spacer(Modifier.padding(horizontal = 4.dp))
                            Text("Search in Google Maps")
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
                            .height(mapHeightDp.dp),
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(32.dp)
                        .pointerInput(density) {
                            detectVerticalDragGestures { change, dragAmount ->
                                change.consume()
                                mapHeightDp = (mapHeightDp + with(density) { dragAmount.toDp().value })
                                    .coerceIn(160f, 520f)
                            }
                        },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "━  Drag to resize map  ━",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column {
                            Text("ALARM DESTINATION", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, letterSpacing = 1.sp)
                            Text(
                                destinationLabel,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                if (uiState.isEtaMode) "Ring ${uiState.leadTimeMinutes} min before arrival" else "Ring on arrival",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                Text(
                    text = "Drag the map horizontally or vertically to position the pin, pinch to zoom, or search above.",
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
            FormSection(eyebrow = "03  /  TIMING", title = "Choose your arrival cue") {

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

            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Once", style = MaterialTheme.typography.titleSmall)
                    Text("Turn off after it rings", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = uiState.repeatOnce, onCheckedChange = onRepeatOnceChange)
            }
            Text("Repeat on", style = MaterialTheme.typography.labelLarge)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf("M", "T", "W", "Th", "F", "S", "S").forEachIndexed { index, day ->
                    val selected = index + 1 in uiState.repeatDays
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
                            .border(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, CircleShape)
                            .clickable(enabled = !uiState.repeatOnce) { onRepeatDayToggle(index + 1) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(day, color = if (selected) MaterialTheme.colorScheme.onPrimary else if (uiState.repeatOnce) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
            Text(
                when {
                    uiState.repeatOnce -> "Rings once, then turns itself off"
                    uiState.repeatDays.isEmpty() -> "No specific days · active every day"
                    else -> "Repeats weekly on selected days"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            }

            // --- Sound picker ---
            FormSection(eyebrow = "04  /  SOUND", title = "Pick your signal") {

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
                Text(if (isEditing) "Save changes" else "Create reminder")
            }
        }
    }
}

@Composable
private fun FormSection(eyebrow: String, title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(eyebrow, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, letterSpacing = 1.4.sp)
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            content()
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
            onRepeatDayToggle = {},
            onRepeatOnceChange = {},
            onNoteChange = {},
            onSoundSelected = { _, _ -> },
            onOpenSystemRingtonePicker = {},
            onSave = {},
        )
    }
}
