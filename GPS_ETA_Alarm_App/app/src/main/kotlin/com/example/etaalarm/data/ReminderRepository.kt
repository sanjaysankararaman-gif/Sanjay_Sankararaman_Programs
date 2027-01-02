package com.example.etaalarm.data

import com.example.etaalarm.data.local.ReminderDao
import com.example.etaalarm.data.local.ReminderEntity
import kotlinx.coroutines.flow.Flow

/**
 * Clean boundary between the rest of the app (UI, ViewModels, Workers) and Room.
 * Later, when we save or toggle a reminder, this is where we'll also sync
 * geofences and ETA checks.
 */
class ReminderRepository(private val reminderDao: ReminderDao) {

    fun observeAllReminders(): Flow<List<ReminderEntity>> = reminderDao.observeAllReminders()

    suspend fun getEnabledReminders(): List<ReminderEntity> = reminderDao.getEnabledReminders()

    suspend fun getReminderById(id: Long): ReminderEntity? = reminderDao.getReminderById(id)

    suspend fun saveReminder(reminder: ReminderEntity): Long = reminderDao.upsertReminder(reminder)

    suspend fun setEnabled(id: Long, enabled: Boolean) = reminderDao.setEnabled(id, enabled)

    suspend fun updateEtaSnapshot(id: Long, minutes: Int, updatedAt: Long, isEstimate: Boolean, speedKmh: Double?) =
        reminderDao.updateEtaSnapshot(id, minutes, updatedAt, isEstimate, speedKmh)

    suspend fun updateTravelSpeed(id: Long, speedKmh: Double?) = reminderDao.updateTravelSpeed(id, speedKmh)

    suspend fun deleteReminder(reminder: ReminderEntity) = reminderDao.deleteReminder(reminder)

    suspend fun deleteById(id: Long) = reminderDao.deleteById(id)
}
