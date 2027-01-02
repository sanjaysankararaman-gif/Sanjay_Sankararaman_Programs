package com.example.etaalarm.geofence

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.example.etaalarm.data.local.ReminderEntity
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingClient
import com.google.android.gms.location.GeofencingRequest
import com.google.android.gms.location.LocationServices

/**
 * Registers and removes Google Play Services geofences for Arrival reminders.
 */
object GeofenceHelper {

    private const val TAG = "GeofenceHelper"
    const val DEFAULT_RADIUS_METERS = 100f

    private fun client(context: Context): GeofencingClient =
        LocationServices.getGeofencingClient(context.applicationContext)

    private fun geofencePendingIntent(context: Context): PendingIntent {
        val intent = Intent(context.applicationContext, GeofenceBroadcastReceiver::class.java).apply {
            action = GeofenceBroadcastReceiver.ACTION_GEOFENCE_EVENT
        }
        // FLAG_MUTABLE is REQUIRED on Android 12+ so Play Services can attach event extras.
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        return PendingIntent.getBroadcast(
            context.applicationContext,
            0,
            intent,
            flags,
        )
    }

    /**
     * Adds or updates the geofence for a single reminder.
     * Only enabled Arrival reminders (leadTimeMinutes == 0) register a geofence.
     */
    @SuppressLint("MissingPermission")
    fun syncReminder(context: Context, reminder: ReminderEntity) {
        if (!reminder.enabled || !reminder.isArrivalReminder) {
            removeReminder(context, reminder.id)
            return
        }
        if (!PermissionHelper.hasFineLocation(context)) {
            Log.w(TAG, "Skipping geofence for #${reminder.id}: fine location permission not granted")
            return
        }

        val geofence = Geofence.Builder()
            .setRequestId(reminder.id.toString())
            .setCircularRegion(reminder.lat, reminder.lng, DEFAULT_RADIUS_METERS)
            .setExpirationDuration(Geofence.NEVER_EXPIRE)
            .setTransitionTypes(Geofence.GEOFENCE_TRANSITION_ENTER)
            .setNotificationResponsiveness(10_000)
            .build()

        val request = GeofencingRequest.Builder()
            .setInitialTrigger(GeofencingRequest.INITIAL_TRIGGER_ENTER)
            .addGeofence(geofence)
            .build()

        client(context).addGeofences(request, geofencePendingIntent(context))
            .addOnSuccessListener {
                Log.i(TAG, "Geofence registered for #${reminder.id} (${reminder.name})")
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Failed to register geofence for #${reminder.id}: ${e.message}", e)
            }
    }

    fun removeReminder(context: Context, reminderId: Long) {
        client(context).removeGeofences(listOf(reminderId.toString()))
            .addOnSuccessListener {
                Log.i(TAG, "Geofence removed for #$reminderId")
            }
            .addOnFailureListener { e ->
                Log.w(TAG, "Failed to remove geofence for #$reminderId: ${e.message}")
            }
    }

    /** Re-registers all enabled arrival reminders (used after permission grant or phone boot). */
    fun syncAll(context: Context, reminders: List<ReminderEntity>) {
        reminders.forEach { reminder ->
            if (reminder.enabled && reminder.isArrivalReminder) {
                syncReminder(context, reminder)
            }
        }
    }
}
