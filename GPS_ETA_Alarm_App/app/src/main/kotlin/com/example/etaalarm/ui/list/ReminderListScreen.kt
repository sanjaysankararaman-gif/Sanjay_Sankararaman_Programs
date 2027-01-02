package com.example.etaalarm.ui.list

import android.Manifest
import android.location.Geocoder
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.automirrored.filled.DirectionsBike
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.etaalarm.EtaAlarmApp
import com.example.etaalarm.R
import com.example.etaalarm.alarm.AlarmScheduler
import com.example.etaalarm.data.local.ReminderEntity
import com.example.etaalarm.eta.EtaWorkScheduler
import com.example.etaalarm.geofence.GeofenceHelper
import com.example.etaalarm.geofence.PermissionHelper
import com.example.etaalarm.ui.edit.displayNameForSoundUri
import com.example.etaalarm.ui.main.MainScreenUiState
import com.example.etaalarm.ui.main.MainScreenViewModel
import com.example.etaalarm.ui.theme.ETAAlarmTheme
import java.util.Locale

@Composable
fun ReminderListScreen(
    onAddClick: () -> Unit,
    onEditClick: (Long) -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val app = context.applicationContext as EtaAlarmApp
    val viewModel: MainScreenViewModel = viewModel(
        factory = MainScreenViewModel.factory(app.reminderRepository),
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var hasFineLocation by remember { mutableStateOf(PermissionHelper.hasFineLocation(context)) }
    var hasBackgroundLocation by remember { mutableStateOf(PermissionHelper.hasBackgroundLocation(context)) }
    var hasNotifications by remember { mutableStateOf(PermissionHelper.hasNotifications(context)) }
    var showBackgroundExplanation by remember { mutableStateOf(false) }

    val refreshPermissions: () -> Unit = {
        hasFineLocation = PermissionHelper.hasFineLocation(context)
        hasBackgroundLocation = PermissionHelper.hasBackgroundLocation(context)
        hasNotifications = PermissionHelper.hasNotifications(context)
        if (hasFineLocation) {
            viewModel.syncEnabledGeofences { enabled ->
                GeofenceHelper.syncAll(context, enabled)
                EtaWorkScheduler.syncEtaWork(context, enabled)
            }
        }
    }

    // Re-check permissions when user returns from system Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val fineLocationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        refreshPermissions()
    }

    val backgroundLocationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        refreshPermissions()
    }

    val notificationOnlyLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        refreshPermissions()
    }

    ReminderListContent(
        uiState = uiState,
        hasFineLocation = hasFineLocation,
        hasBackgroundLocation = hasBackgroundLocation,
        hasNotifications = hasNotifications,
        onRequestFineLocation = {
            fineLocationLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                ),
            )
        },
        onRequestBackgroundLocation = { showBackgroundExplanation = true },
        onRequestNotifications = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notificationOnlyLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        },
        onAddClick = onAddClick,
        onSettingsClick = onSettingsClick,
        onEditClick = onEditClick,
        onToggleEnabled = { reminder ->
            viewModel.toggleEnabled(reminder) { updated ->
                GeofenceHelper.syncReminder(context, updated)
                if (!updated.enabled) {
                    AlarmScheduler.cancelAlarm(context, updated.id)
                }
                viewModel.syncEnabledGeofences { enabled ->
                    EtaWorkScheduler.syncEtaWork(context, enabled)
                }
            }
        },
        onDelete = { reminder ->
            viewModel.deleteReminder(reminder) { id ->
                GeofenceHelper.removeReminder(context, id)
                AlarmScheduler.cancelAlarm(context, id)
                viewModel.syncEnabledGeofences { enabled ->
                    EtaWorkScheduler.syncEtaWork(context, enabled)
                }
            }
        },
        onCheckEtaNowClick = {
            EtaWorkScheduler.triggerOneTimeCheckNow(context)
            Toast.makeText(context, "Checking ETA reminders now...", Toast.LENGTH_SHORT).show()
        },
        modifier = modifier,
    )

    if (showBackgroundExplanation) {
        AlertDialog(
            onDismissRequest = { showBackgroundExplanation = false },
            title = { Text("Allow background location") },
            text = {
                Text(
                    "To ring your arrival alarm even when the app is closed or your phone is locked, select \"Allow all the time\" on the next screen.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showBackgroundExplanation = false
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            backgroundLocationLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
                        }
                    },
                ) {
                    Text("Continue")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBackgroundExplanation = false }) {
                    Text("Not now")
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReminderListContent(
    uiState: MainScreenUiState,
    onAddClick: () -> Unit,
    onSettingsClick: () -> Unit = {},
    onEditClick: (Long) -> Unit,
    onToggleEnabled: (ReminderEntity) -> Unit,
    onDelete: (ReminderEntity) -> Unit,
    onCheckEtaNowClick: () -> Unit = {},
    modifier: Modifier = Modifier,
    hasFineLocation: Boolean = true,
    hasBackgroundLocation: Boolean = true,
    hasNotifications: Boolean = true,
    onRequestFineLocation: () -> Unit = {},
    onRequestBackgroundLocation: () -> Unit = {},
    onRequestNotifications: () -> Unit = {},
) {
    var pendingDelete by remember { mutableStateOf<ReminderEntity?>(null) }
    var showEnabledOnly by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column {
                        Text("FIELD NOTES", style = MaterialTheme.typography.labelSmall, letterSpacing = 2.2.sp)
                        Text("Your places", style = MaterialTheme.typography.titleLarge)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onSettingsClick) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings")
                    }
                },
                actions = {
                    IconButton(onClick = onCheckEtaNowClick) {
                        Icon(
                            imageVector = Icons.Default.Route,
                            contentDescription = "Check ETA now",
                        )
                    }
                    IconButton(onClick = { showEnabledOnly = !showEnabledOnly }) {
                        Icon(
                            imageVector = Icons.Default.FilterList,
                            contentDescription = if (showEnabledOnly) "Show all reminders" else "Show enabled reminders only",
                            tint = if (showEnabledOnly) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    actionIconContentColor = MaterialTheme.colorScheme.primary,
                    navigationIconContentColor = MaterialTheme.colorScheme.primary,
                ),
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddClick) {
                Icon(Icons.Default.Add, contentDescription = "Add reminder")
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            if (uiState is MainScreenUiState.Success) {
                val count = uiState.reminders.count { it.enabled }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp)
                        .background(MaterialTheme.colorScheme.primary, shape = MaterialTheme.shapes.extraLarge)
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text("ON THE RADAR", color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.labelSmall, letterSpacing = 1.6.sp)
                        Spacer(Modifier.height(4.dp))
                        Text("${uiState.reminders.size} saved places", color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.titleMedium)
                    }
                    Text("$count ACTIVE", color = MaterialTheme.colorScheme.onPrimaryContainer, style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.background(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.shapes.large).padding(horizontal = 10.dp, vertical = 7.dp))
                }
            }
            if (!hasFineLocation || !hasBackgroundLocation || !hasNotifications) {
                PermissionSetupCard(
                    hasFineLocation = hasFineLocation,
                    hasBackgroundLocation = hasBackgroundLocation,
                    hasNotifications = hasNotifications,
                    onRequestFineLocation = onRequestFineLocation,
                    onRequestBackgroundLocation = onRequestBackgroundLocation,
                    onRequestNotifications = onRequestNotifications,
                )
            }

            when (uiState) {
                MainScreenUiState.Loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                }

                is MainScreenUiState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("Could not load reminders: ${uiState.throwable.message}")
                    }
                }

                is MainScreenUiState.Success -> {
                    val visibleReminders = if (showEnabledOnly) uiState.reminders.filter { it.enabled } else uiState.reminders
                    if (uiState.reminders.isEmpty()) {
                        EmptyRemindersState(
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else if (visibleReminders.isEmpty()) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("No enabled reminders. Turn on a reminder or show all.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 100.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(visibleReminders, key = { it.id }) { reminder ->
                                ReminderCard(
                                    reminder = reminder,
                                    onClick = { onEditClick(reminder.id) },
                                    onToggleEnabled = { onToggleEnabled(reminder) },
                                    onDeleteClick = { pendingDelete = reminder },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { reminder ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete reminder?") },
            text = { Text("Remove \"${reminder.name}\"?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDelete(reminder)
                        pendingDelete = null
                    },
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun PermissionSetupCard(
    hasFineLocation: Boolean,
    hasBackgroundLocation: Boolean,
    hasNotifications: Boolean,
    onRequestFineLocation: () -> Unit,
    onRequestBackgroundLocation: () -> Unit,
    onRequestNotifications: () -> Unit,
) {
    val (title, description, buttonLabel, onClick) = when {
        !hasFineLocation -> Quadruple(
            "Step 1 of 3: Location permission",
            "Allow precise location so the app can detect when you arrive at your destination.",
            "Allow Location",
            onRequestFineLocation,
        )
        !hasBackgroundLocation -> Quadruple(
            "Step 2 of 3: Background location",
            "Choose \"Allow all the time\" so arrival alarms work even when the app is closed or locked.",
            "Allow All the Time",
            onRequestBackgroundLocation,
        )
        else -> Quadruple(
            "Step 3 of 3: Notifications",
            "Allow notifications so your full-screen alarm can appear when your phone is locked.",
            "Allow Notifications",
            onRequestNotifications,
        )
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            Spacer(modifier = Modifier.height(8.dp))
            androidx.compose.material3.Button(onClick = onClick) {
                Text(buttonLabel)
            }
        }
    }
}

private data class Quadruple<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

@Composable
private fun EmptyRemindersState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = Icons.Default.Alarm,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "No location reminders yet",
            style = MaterialTheme.typography.titleLarge,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Tap the + button to pick a destination and get reminded on arrival or X minutes before you get there.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun ReminderCard(
    reminder: ReminderEntity,
    onClick: () -> Unit,
    onToggleEnabled: () -> Unit,
    onDeleteClick: () -> Unit,
) {
    val context = LocalContext.current
    val placeLabel by produceState(
        initialValue = reminder.locationName.ifBlank { "Resolving place…" },
        reminder.id,
        reminder.lat,
        reminder.lng,
        reminder.locationName,
    ) {
        if (reminder.locationName.isNotBlank()) {
            value = reminder.locationName
            return@produceState
        }
        value = withContext(Dispatchers.IO) {
            try {
                if (!Geocoder.isPresent()) return@withContext "Saved destination"
                @Suppress("DEPRECATION")
                val address = Geocoder(context, Locale.getDefault())
                    .getFromLocation(reminder.lat, reminder.lng, 1)
                    ?.firstOrNull()
                address?.let { result ->
                    result.featureName?.takeIf { it.isNotBlank() }
                        ?: result.subLocality?.takeIf { it.isNotBlank() }
                        ?: result.locality?.takeIf { it.isNotBlank() }
                        ?: result.subAdminArea?.takeIf { it.isNotBlank() }
                        ?: result.adminArea?.takeIf { it.isNotBlank() }
                        ?: "Saved destination"
                } ?: "Saved destination"
            } catch (_: Exception) {
                "Saved destination"
            }
        }
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = if (reminder.enabled) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = if (reminder.enabled) 2.dp else 0.dp),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = reminder.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = placeLabel,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (!reminder.isArrivalReminder) {
                            Spacer(Modifier.width(8.dp))
                            EtaChip(
                                minutes = reminder.lastEtaMinutes,
                                isEstimate = reminder.lastEtaIsEstimate,
                                updatedAtMillis = reminder.etaUpdatedAtMillis,
                                speedKmh = reminder.lastTravelSpeedKmh,
                                travelMode = reminder.travelMode,
                            )
                        }
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (reminder.enabled) "Alarm on" else "Alarm off",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (reminder.enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Switch(
                        checked = reminder.enabled,
                        onCheckedChange = { onToggleEnabled() },
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AssistChip(
                        onClick = onClick,
                        label = {
                            Text(
                                if (reminder.isArrivalReminder) {
                                    "On Arrival"
                                } else {
                                    "${reminder.leadTimeMinutes} min before"
                                },
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = if (reminder.isArrivalReminder) {
                                    Icons.Default.LocationOn
                                } else {
                                    Icons.Default.Alarm
                                },
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.MusicNote,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = displayNameForSoundUri(reminder.soundUri),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                IconButton(onClick = onDeleteClick) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Delete reminder",
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}

@Composable
private fun EtaChip(minutes: Int?, isEstimate: Boolean, updatedAtMillis: Long?, speedKmh: Double?, travelMode: String) {
    val ageMinutes = updatedAtMillis?.let { ((System.currentTimeMillis() - it).coerceAtLeast(0) / 60_000L).toInt() }
    val freshness = when {
        ageMinutes == null || ageMinutes < 1 -> "now"
        ageMinutes < 60 -> "${ageMinutes}m ago"
        else -> "${ageMinutes / 60}h ago"
    }
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            val shownMode = if (travelMode != "auto") travelMode else when {
                speedKmh == null || speedKmh >= 25.0 -> "car"
                speedKmh >= 7.0 -> "bicycle"
                else -> "pedestrian"
            }
            Icon(
                imageVector = when (shownMode) {
                    "bicycle" -> Icons.AutoMirrored.Filled.DirectionsBike
                    "pedestrian" -> Icons.AutoMirrored.Filled.DirectionsWalk
                    else -> Icons.Default.DirectionsCar
                },
                contentDescription = null,
                modifier = Modifier.size(14.dp),
            )
            Text(
                when {
                    minutes == null -> "ETA unknown"
                    minutes <= 1 -> "Arriving"
                    else -> "${if (isEstimate) "~" else ""}$minutes min"
                },
                style = MaterialTheme.typography.labelMedium,
            )
            if (minutes != null) Text(freshness, style = MaterialTheme.typography.labelSmall)
            speedKmh?.let { speed ->
                Text("· ${speed.toInt()} km/h", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun ReminderListPreview() {
    ETAAlarmTheme {
        ReminderListContent(
            uiState = MainScreenUiState.Success(
                listOf(
                    ReminderEntity(1, "College Campus", 12.9716, 77.5946, 0, "", true),
                    ReminderEntity(2, "Home", 12.9352, 77.6245, 20, "bundled:gentle_chime", false),
                ),
            ),
            onAddClick = {},
            onEditClick = {},
            onToggleEnabled = {},
            onDelete = {},
        )
    }
}
