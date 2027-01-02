package com.example.etaalarm.eta

import android.content.Context
import android.util.Log
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.etaalarm.data.local.ReminderEntity

/**
 * Starts, stops, or runs immediate ETA checks via WorkManager.
 */
object EtaWorkScheduler {

    private const val TAG = "EtaWorkScheduler"
    private const val ONE_TIME_WORK_NAME = "eta_check_now"
    private const val NEXT_CHECK_REQUEST = 73001

    fun syncEtaWork(context: Context, reminders: List<ReminderEntity>) {
        val hasEnabledEtaReminder = reminders.any { it.enabled && !it.isArrivalReminder }
        if (!hasEnabledEtaReminder) {
            cancelPeriodicWork(context)
            return
        }
        triggerOneTimeCheckNow(context)
    }

    /** Runs an immediate ETA check after a reminder is saved or the user requests one. */
    fun triggerOneTimeCheckNow(context: Context) {
        val request = OneTimeWorkRequestBuilder<EtaCheckWorker>().build()
        WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
            ONE_TIME_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request,
        )
        Log.i(TAG, "Immediate one-time ETA check enqueued")
    }

    fun cancelPeriodicWork(context: Context) {
        val intent = Intent(context, EtaCheckAlarmReceiver::class.java).setAction(EtaCheckAlarmReceiver.ACTION_CHECK)
        val pending = PendingIntent.getBroadcast(context, NEXT_CHECK_REQUEST, intent, PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)
        if (pending != null) {
            (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pending)
            pending.cancel()
        }
        Log.i(TAG, "Adaptive ETA check cancelled (no active ETA reminders)")
    }

    fun scheduleNextCheck(context: Context, delayMillis: Long) {
        val intent = Intent(context, EtaCheckAlarmReceiver::class.java).setAction(EtaCheckAlarmReceiver.ACTION_CHECK)
        val pending = PendingIntent.getBroadcast(context, NEXT_CHECK_REQUEST, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val at = System.currentTimeMillis() + delayMillis.coerceAtLeast(60_000L)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && alarmManager.canScheduleExactAlarms()) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
        } else {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
        }
        Log.i(TAG, "Next adaptive ETA check scheduled in ${delayMillis / 60_000} minute(s)")
    }
}
