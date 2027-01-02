package com.example.etaalarm.geofence

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.etaalarm.EtaAlarmApp
import com.example.etaalarm.alarm.AlarmScheduler
import com.example.etaalarm.alarm.AlarmService
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofenceStatusCodes
import com.google.android.gms.location.GeofencingEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Receives geofence transition events from Google Play Services and triggers the AlarmService.
 */
class GeofenceBroadcastReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val event = GeofencingEvent.fromIntent(intent) ?: return
        if (event.hasError()) {
            val errorMessage = GeofenceStatusCodes.getStatusCodeString(event.errorCode)
            Log.e(TAG, "Geofence error: $errorMessage (${event.errorCode})")
            return
        }

        if (event.geofenceTransition != Geofence.GEOFENCE_TRANSITION_ENTER) {
            return
        }

        val triggeredIds = event.triggeringGeofences
            ?.mapNotNull { it.requestId.toLongOrNull() }
            .orEmpty()
        if (triggeredIds.isEmpty()) return

        // goAsync() keeps the receiver alive briefly while we read the reminder from Room.
        val pendingResult = goAsync()
        val app = context.applicationContext as EtaAlarmApp

        CoroutineScope(Dispatchers.IO).launch {
            try {
                for (id in triggeredIds) {
                    val reminder = app.reminderRepository.getReminderById(id) ?: continue
                    if (!reminder.enabled || !reminder.isArrivalReminder) continue
                    val repeatDays = reminder.repeatDays.split(',').mapNotNull(String::toIntOrNull).toSet()
                    if (repeatDays.isNotEmpty() && java.time.LocalDate.now().dayOfWeek.value !in repeatDays) {
                        Log.i(TAG, "Ignoring '${reminder.name}' arrival: not a selected repeat day")
                        continue
                    }

                    Log.i(TAG, "Arrival geofence entered for #${reminder.id} (${reminder.name})")
                    val serviceIntent = Intent(context, AlarmService::class.java).apply {
                        action = AlarmService.ACTION_START_ALARM
                        putExtra(AlarmScheduler.EXTRA_REMINDER_ID, reminder.id)
                        putExtra(AlarmScheduler.EXTRA_TITLE, reminder.name)
                        putExtra(AlarmScheduler.EXTRA_MESSAGE, "You've arrived at ${reminder.name}!")
                        putExtra(AlarmScheduler.EXTRA_SOUND_URI, reminder.soundUri)
                        putExtra(AlarmScheduler.EXTRA_NOTE, reminder.note)
                    }
                    ContextCompat.startForegroundService(context, serviceIntent)
                    // Trigger one alarm at a time if multiple overlap
                    break
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private const val TAG = "GeofenceReceiver"
        const val ACTION_GEOFENCE_EVENT = "com.example.etaalarm.action.GEOFENCE_EVENT"
    }
}
