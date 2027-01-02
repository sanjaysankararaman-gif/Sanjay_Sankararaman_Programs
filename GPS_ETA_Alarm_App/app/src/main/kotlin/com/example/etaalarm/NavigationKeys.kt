package com.example.etaalarm

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** Home screen showing all saved location reminders. */
@Serializable
data object ReminderListRoute : NavKey

/**
 * Create/Edit screen.
 * Pass reminderId = null to create a new reminder, or an existing ID to edit it.
 */
@Serializable
data class ReminderEditRoute(val reminderId: Long? = null) : NavKey

@Serializable
data object SettingsRoute : NavKey
