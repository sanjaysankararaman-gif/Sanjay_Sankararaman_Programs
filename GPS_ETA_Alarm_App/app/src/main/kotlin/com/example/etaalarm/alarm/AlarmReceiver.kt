package com.example.etaalarm.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat

/**
 * BroadcastReceiver woken up by AlarmManager (or notification action buttons).
 * It immediately hands off audio/vibration/UI work to AlarmService.
 */
class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val reminderId = intent.getLongExtra(AlarmScheduler.EXTRA_REMINDER_ID, 0L)
        val title = intent.getStringExtra(AlarmScheduler.EXTRA_TITLE) ?: "Location Reminder"
        val message = intent.getStringExtra(AlarmScheduler.EXTRA_MESSAGE) ?: "Your alarm is ringing"
        val soundUri = intent.getStringExtra(AlarmScheduler.EXTRA_SOUND_URI) ?: ""
        val note = intent.getStringExtra(AlarmScheduler.EXTRA_NOTE).orEmpty()

        when (intent.action) {
            ACTION_TRIGGER_ALARM -> {
                val serviceIntent = Intent(context, AlarmService::class.java).apply {
                    action = AlarmService.ACTION_START_ALARM
                    putExtra(AlarmScheduler.EXTRA_REMINDER_ID, reminderId)
                    putExtra(AlarmScheduler.EXTRA_TITLE, title)
                    putExtra(AlarmScheduler.EXTRA_MESSAGE, message)
                    putExtra(AlarmScheduler.EXTRA_SOUND_URI, soundUri)
                    putExtra(AlarmScheduler.EXTRA_NOTE, note)
                }
                ContextCompat.startForegroundService(context, serviceIntent)
            }

            ACTION_DISMISS_ALARM -> {
                val serviceIntent = Intent(context, AlarmService::class.java).apply {
                    action = AlarmService.ACTION_STOP_ALARM
                    putExtra(AlarmScheduler.EXTRA_REMINDER_ID, reminderId)
                }
                context.startService(serviceIntent)
            }

            ACTION_SNOOZE_ALARM -> {
                val serviceIntent = Intent(context, AlarmService::class.java).apply {
                    action = AlarmService.ACTION_SNOOZE_ALARM
                    putExtra(AlarmScheduler.EXTRA_REMINDER_ID, reminderId)
                    putExtra(AlarmScheduler.EXTRA_TITLE, title)
                    putExtra(AlarmScheduler.EXTRA_MESSAGE, message)
                    putExtra(AlarmScheduler.EXTRA_SOUND_URI, soundUri)
                    putExtra(AlarmScheduler.EXTRA_NOTE, note)
                }
                context.startService(serviceIntent)
            }
        }
    }

    companion object {
        const val ACTION_TRIGGER_ALARM = "com.example.etaalarm.action.TRIGGER_ALARM"
        const val ACTION_DISMISS_ALARM = "com.example.etaalarm.action.DISMISS_ALARM"
        const val ACTION_SNOOZE_ALARM = "com.example.etaalarm.action.SNOOZE_ALARM"
    }
}
