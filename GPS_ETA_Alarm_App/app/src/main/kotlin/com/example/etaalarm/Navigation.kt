package com.example.etaalarm

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.example.etaalarm.ui.edit.ReminderEditScreen
import com.example.etaalarm.ui.list.ReminderListScreen

@Composable
fun MainNavigation() {
    val backStack = rememberNavBackStack(ReminderListRoute)

    NavDisplay(
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            // Gives each screen its own ViewModel lifecycle so it resets when closed
            rememberViewModelStoreNavEntryDecorator(),
        ),
        entryProvider = entryProvider {
            entry<ReminderListRoute> {
                ReminderListScreen(
                    onAddClick = { backStack.add(ReminderEditRoute(reminderId = null)) },
                    onEditClick = { id -> backStack.add(ReminderEditRoute(reminderId = id)) },
                )
            }
            entry<ReminderEditRoute> { route ->
                ReminderEditScreen(
                    reminderId = route.reminderId,
                    onBack = { backStack.removeLastOrNull() },
                )
            }
        },
    )
}
