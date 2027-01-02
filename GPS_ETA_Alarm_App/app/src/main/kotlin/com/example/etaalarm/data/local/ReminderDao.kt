package com.example.etaalarm.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object (DAO): Room automatically writes the SQLite implementation
 * of these methods at compile time (via KSP).
 */
@Dao
interface ReminderDao {

    /**
     * Streams the full reminder list whenever the table changes.
     * Compose UI collects this Flow so the screen updates automatically.
     */
    @Query("SELECT * FROM reminders ORDER BY id DESC")
    fun observeAllReminders(): Flow<List<ReminderEntity>>

    /** One-shot query for background tasks (geofence registration, ETA worker). */
    @Query("SELECT * FROM reminders WHERE enabled = 1 ORDER BY id DESC")
    suspend fun getEnabledReminders(): List<ReminderEntity>

    @Query("SELECT * FROM reminders WHERE id = :id LIMIT 1")
    suspend fun getReminderById(id: Long): ReminderEntity?

    /** Inserts a new row (when id == 0) or updates the existing row (when id > 0). */
    @Upsert
    suspend fun upsertReminder(reminder: ReminderEntity): Long

    @Query("UPDATE reminders SET enabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: Long, enabled: Boolean)

    @Query("UPDATE reminders SET lastEtaMinutes = :minutes, etaUpdatedAtMillis = :updatedAt, lastEtaIsEstimate = :isEstimate, lastTravelSpeedKmh = :speedKmh WHERE id = :id")
    suspend fun updateEtaSnapshot(id: Long, minutes: Int, updatedAt: Long, isEstimate: Boolean, speedKmh: Double?)

    @Query("UPDATE reminders SET lastTravelSpeedKmh = :speedKmh WHERE id = :id")
    suspend fun updateTravelSpeed(id: Long, speedKmh: Double?)

    @Delete
    suspend fun deleteReminder(reminder: ReminderEntity)

    @Query("DELETE FROM reminders WHERE id = :id")
    suspend fun deleteById(id: Long)
}
