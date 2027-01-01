package com.example.etaalarm.geofence

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.etaalarm.EtaAlarmApp
import com.example.etaalarm.eta.EtaWorkScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Android clears all registered geofences whenever the phone restarts.
 * This receiver re-registers enabled Arrival reminders and ETA checks automatically on boot.
 */
class BootCompletedReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return

        val pendingResult = goAsync()
        val app = context.applicationContext as EtaAlarmApp

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val enabled = app.reminderRepository.getEnabledReminders()
                GeofenceHelper.syncAll(context, enabled)
                EtaWorkScheduler.syncEtaWork(context, enabled)
                Log.i("BootCompletedReceiver", "Re-synced ${enabled.size} reminders after reboot")
            } finally {
                pendingResult.finish()
            }
        }
    }
}
