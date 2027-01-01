package com.example.etaalarm.geofence

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

/**
 * Helper checks for the runtime permissions needed by arrival geofences and alarms.
 *
 * On Android 11+ (API 30+), you MUST request permissions in two separate steps:
 *   Step 1: ACCESS_FINE_LOCATION (while using the app)
 *   Step 2: ACCESS_BACKGROUND_LOCATION (allow all the time)
 */
object PermissionHelper {

    fun hasFineLocation(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun hasBackgroundLocation(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_BACKGROUND_LOCATION,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            // Android 8.0–9 (API 26–28) grants background access together with fine location.
            hasFineLocation(context)
        }
    }

    fun hasNotifications(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun hasAllCorePermissions(context: Context): Boolean {
        return hasFineLocation(context) &&
            hasBackgroundLocation(context) &&
            hasNotifications(context)
    }
}
