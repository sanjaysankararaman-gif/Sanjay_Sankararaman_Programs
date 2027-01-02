package com.example.etaalarm.eta

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager

class EtaCheckAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ACTION_CHECK) return
        WorkManager.getInstance(context).enqueueUniqueWork(
            "eta_check_now",
            ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequestBuilder<EtaCheckWorker>().build(),
        )
    }

    companion object { const val ACTION_CHECK = "com.example.etaalarm.action.ETA_CHECK" }
}
