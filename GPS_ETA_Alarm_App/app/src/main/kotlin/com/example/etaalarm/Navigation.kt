package com.example.etaalarm

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.example.etaalarm.ui.edit.ReminderEditScreen
import com.example.etaalarm.ui.list.ReminderListScreen
import com.example.etaalarm.ui.SettingsScreen

@Composable
fun MainNavigation(darkTheme: Boolean, onDarkThemeChange: (Boolean) -> Unit) {
    val backStack = rememberNavBackStack(ReminderListRoute)
    val navigateBack: () -> Unit = {
        // Keep the root destination on the stack; NavDisplay requires a non-empty back stack.
        if (backStack.size > 1) backStack.removeLastOrNull()
    }

    NavDisplay(
        backStack = backStack,
        onBack = navigateBack,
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
                    onSettingsClick = { backStack.add(SettingsRoute) },
                )
            }
            entry<ReminderEditRoute> { route ->
                ReminderEditScreen(
                    reminderId = route.reminderId,
                    onBack = navigateBack,
                )
            }
            entry<SettingsRoute> {
                SettingsScreen(darkTheme = darkTheme, onDarkThemeChange = onDarkThemeChange, onBack = navigateBack)
            }
        },
    )
}
