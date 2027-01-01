package com.example.etaalarm.ui.main

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavKey
import com.example.etaalarm.EtaAlarmApp
import com.example.etaalarm.R
import com.example.etaalarm.data.local.ReminderEntity
import com.example.etaalarm.ui.theme.ETAAlarmTheme

@Composable
fun MainScreen(
    onItemClick: (NavKey) -> Unit,
    modifier: Modifier = Modifier,
) {
    val app = LocalContext.current.applicationContext as EtaAlarmApp
    val viewModel: MainScreenViewModel = viewModel(
        factory = MainScreenViewModel.factory(app.reminderRepository),
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    when (val state = uiState) {
        MainScreenUiState.Loading -> {
            Box(
                modifier = modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
        }
        is MainScreenUiState.Error -> {
            Box(
                modifier = modifier.fillMaxSize().padding(16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("Database error: ${state.throwable.message}")
            }
        }
        is MainScreenUiState.Success -> {
            MainScreenContent(
                reminders = state.reminders,
                onAddArrival = viewModel::addSampleArrivalReminder,
                onAddEta = viewModel::addSampleEtaReminder,
                onToggleEnabled = viewModel::toggleEnabled,
                onDelete = viewModel::deleteReminder,
                modifier = modifier,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MainScreenContent(
    reminders: List<ReminderEntity>,
    onAddArrival: () -> Unit,
    onAddEta: () -> Unit,
    onToggleEnabled: (ReminderEntity) -> Unit,
    onDelete: (ReminderEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.primary,
                ),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Room DB Test (${reminders.size} saved)",
                style = MaterialTheme.typography.titleMedium,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(onClick = onAddArrival, modifier = Modifier.weight(1f)) {
                    Text("+ Arrival")
                }
                OutlinedButton(onClick = onAddEta, modifier = Modifier.weight(1f)) {
                    Text("+ 20m ETA")
                }
            }
            if (reminders.isEmpty()) {
                Text(
                    text = "No reminders yet. Tap a button above to insert a row into SQLite.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(reminders, key = { it.id }) { reminder ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "#${reminder.id} ${reminder.name}",
                                        style = MaterialTheme.typography.titleSmall,
                                    )
                                    val mode = if (reminder.isArrivalReminder) {
                                        "Arrival (on enter)"
                                    } else {
                                        "ETA (${reminder.leadTimeMinutes} min before)"
                                    }
                                    Text(
                                        text = "$mode • (${reminder.lat}, ${reminder.lng})",
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Switch(
                                        checked = reminder.enabled,
                                        onCheckedChange = { onToggleEnabled(reminder) },
                                    )
                                    TextButton(onClick = { onDelete(reminder) }) {
                                        Text("Delete")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun MainScreenPreview() {
    ETAAlarmTheme {
        MainScreenContent(
            reminders = listOf(
                ReminderEntity(1, "Sample Campus Arrival", 12.9716, 77.5946, 0, "", true),
                ReminderEntity(2, "Sample Home (20m ETA)", 12.9352, 77.6245, 20, "", false),
            ),
            onAddArrival = {},
            onAddEta = {},
            onToggleEnabled = {},
            onDelete = {},
        )
    }
}
