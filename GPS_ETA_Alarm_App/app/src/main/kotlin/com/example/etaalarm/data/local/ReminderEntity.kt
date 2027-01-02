package com.example.etaalarm.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room table definition for a saved reminder.
 *
 * SQL equivalent:
 * CREATE TABLE reminders (
 *   id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
 *   name TEXT NOT NULL,
 *   lat REAL NOT NULL,
 *   lng REAL NOT NULL,
 *   leadTimeMinutes INTEGER NOT NULL,
 *   soundUri TEXT NOT NULL,
 *   enabled INTEGER NOT NULL
 * );
 *
 * Convention:
 * - leadTimeMinutes == 0  -> Arrival reminder (ring on entering destination geofence)
 * - leadTimeMinutes > 0   -> ETA reminder (ring when traffic-aware ETA <= leadTimeMinutes)
 */
@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val lat: Double,
    val lng: Double,
    val leadTimeMinutes: Int,
    val soundUri: String = "",
    val enabled: Boolean = true,
    /** Comma-separated ISO weekdays (1=Monday..7=Sunday); empty means every day. */
    val repeatDays: String = "",
    val repeatOnce: Boolean = false,
    val note: String = "",
    val lastEtaMinutes: Int? = null,
    val etaUpdatedAtMillis: Long? = null,
    val lastEtaIsEstimate: Boolean = false,
    /** auto, car, bicycle, or pedestrian. */
    val travelMode: String = "auto",
    val lastTravelSpeedKmh: Double? = null,
    val locationName: String = "",
) {
    val isArrivalReminder: Boolean
        get() = leadTimeMinutes == 0
}
