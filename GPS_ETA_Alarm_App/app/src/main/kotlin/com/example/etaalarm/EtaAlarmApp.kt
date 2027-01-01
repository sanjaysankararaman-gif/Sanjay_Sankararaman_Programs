package com.example.etaalarm

import android.app.Application
import com.example.etaalarm.data.ReminderRepository
import com.example.etaalarm.data.local.AppDatabase

/**
 * Custom Application class: created once when the app process starts,
 * before any Activity, Service, or BroadcastReceiver.
 *
 * Holding lazy references here gives the whole app one shared database
 * without needing a heavy dependency-injection library yet.
 */
class EtaAlarmApp : Application() {

    val database: AppDatabase by lazy { AppDatabase.getDatabase(this) }
    val reminderRepository: ReminderRepository by lazy { ReminderRepository(database.reminderDao()) }
}
