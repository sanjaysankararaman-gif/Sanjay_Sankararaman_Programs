package com.example.etaalarm.eta

import android.content.Context
import android.util.Log
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.etaalarm.data.local.ReminderEntity
import java.util.concurrent.TimeUnit

/**
 * Starts, stops, or runs immediate ETA checks via WorkManager.
 */
object EtaWorkScheduler {

    private const val TAG = "EtaWorkScheduler"
    private const val PERIODIC_WORK_NAME = "eta_check_periodic"
    private const val ONE_TIME_WORK_NAME = "eta_check_now"

    /**
     * Keeps periodic WorkManager running ONLY when there is at least one enabled ETA reminder.
     * Minimum allowed periodic interval by Android WorkManager is 15 minutes.
     */
    fun syncEtaWork(context: Context, reminders: List<ReminderEntity>) {
        val hasEnabledEtaReminder = reminders.any { it.enabled && !it.isArrivalReminder }
        if (!hasEnabledEtaReminder) {
            cancelPeriodicWork(context)
            return
        }

        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val periodicRequest = PeriodicWorkRequestBuilder<EtaCheckWorker>(15, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .build()

        WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            periodicRequest,
        )
        Log.i(TAG, "Periodic ETA check ensured (every 15 min when connected)")
    }

    /** Runs an immediate one-shot ETA check (great for testing!). */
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
        WorkManager.getInstance(context.applicationContext).cancelUniqueWork(PERIODIC_WORK_NAME)
        Log.i(TAG, "Periodic ETA check cancelled (no active ETA reminders)")
    }
}
