package com.example.etaalarm.eta

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.etaalarm.BuildConfig
import com.example.etaalarm.EtaAlarmApp
import com.example.etaalarm.alarm.AlarmScheduler
import com.example.etaalarm.geofence.PermissionHelper
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.math.roundToInt

/**
 * Background worker that checks enabled ETA reminders (leadTimeMinutes > 0).
 *
 * Route refreshes use a fresh high-accuracy location, current GPS speed, and the
 * selected travel mode. Once ETA is within leadTimeMinutes + 20 min, the worker
 * hands off to an exact alarm
 *    (AlarmManager.setAlarmClock) instead of continuing to poll!
 * If TOMTOM_API_KEY is blank, falls back to a speed-based estimate so you can
 *    still test the WorkManager -> AlarmManager handoff before adding a TomTom key.
 */
class EtaCheckWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        if (!PermissionHelper.hasFineLocation(applicationContext)) {
            Log.w(TAG, "Skipping ETA check: location permission not granted")
            return Result.success()
        }

        val app = applicationContext as EtaAlarmApp
        val allEtaReminders = app.reminderRepository.getEnabledReminders()
            .filter { !it.isArrivalReminder }
        if (allEtaReminders.isEmpty()) {
            EtaWorkScheduler.cancelPeriodicWork(applicationContext)
            return Result.success()
        }
        val etaReminders = allEtaReminders
            .filter { reminder ->
                val days = reminder.repeatDays.split(',').mapNotNull(String::toIntOrNull).toSet()
                days.isEmpty() || java.time.LocalDate.now().dayOfWeek.value in days
            }

        if (etaReminders.isEmpty()) {
            Log.i(TAG, "No ETA reminders scheduled for today; checking again in 15 minutes")
            EtaWorkScheduler.scheduleNextCheck(applicationContext, 15 * 60_000L)
            return Result.success()
        }

        val currentLocation = getBestLocation(applicationContext)
        if (currentLocation == null) {
            Log.w(TAG, "Could not obtain current location; will retry later")
            return Result.retry()
        }

        Log.i(
            TAG,
            "Checking ${etaReminders.size} ETA reminder(s) from " +
                "(${currentLocation.latitude}, ${currentLocation.longitude}), " +
                "speed=${currentLocation.speedKmhOrNull()?.let { "${it.roundToInt()} km/h" } ?: "unavailable"}",
        )
        val speedKmh = currentLocation.speedKmhOrNull()
        val moving = speedKmh != null && speedKmh >= 5.0

        val now = System.currentTimeMillis()
        var nextCheckDelayMillis = 15 * 60_000L
        for (reminder in etaReminders) {
            app.reminderRepository.updateTravelSpeed(reminder.id, speedKmh)
            val travelMode = resolveTravelMode(reminder.travelMode, speedKmh)
            // Recalculate any pending handoff alarm from the latest ETA result.
            AlarmScheduler.cancelAlarm(applicationContext, reminder.id)
            val distanceMeters = FloatArray(1)
            Location.distanceBetween(
                currentLocation.latitude,
                currentLocation.longitude,
                reminder.lat,
                reminder.lng,
                distanceMeters,
            )
            val distKm = distanceMeters[0] / 1000.0

            // TomTom recalculates the fastest route with traffic from this fresh origin.
            val etaMinutes = if (BuildConfig.TOMTOM_API_KEY.isNotBlank()) {
                TomTomApiClient.fetchTrafficAwareEtaMinutes(
                    originLat = currentLocation.latitude,
                    originLng = currentLocation.longitude,
                    destLat = reminder.lat,
                    destLng = reminder.lng,
                    travelMode = travelMode,
                )
            } else {
                val fallbackSpeedKmh = speedKmh?.takeIf { it >= 3.0 } ?: when (travelMode) {
                    "pedestrian" -> 4.5
                    "bicycle" -> 15.0
                    else -> 30.0
                }
                val est = (distKm / fallbackSpeedKmh * 60.0).roundToInt().coerceAtLeast(1)
                Log.w(
                    TAG,
                    "No TOMTOM_API_KEY set — using a speed-based estimate for '${reminder.name}': " +
                        "$est min (${"%.2f".format(distKm)} km @ ${fallbackSpeedKmh.roundToInt()} km/h)",
                )
                est
            } ?: continue

            app.reminderRepository.updateEtaSnapshot(
                id = reminder.id,
                minutes = etaMinutes,
                updatedAt = System.currentTimeMillis(),
                isEstimate = !BuildConfig.TOMTOM_API_KEY.isNotBlank(),
                speedKmh = speedKmh,
            )

            when {
                etaMinutes <= reminder.leadTimeMinutes -> {
                    // Already at or below the lead time — ring now!
                    Log.i(
                        TAG,
                        "ETA reached for '${reminder.name}' ($etaMinutes min <= ${reminder.leadTimeMinutes} min) — ringing!",
                    )
                    AlarmScheduler.scheduleExactAlarm(
                        context = applicationContext,
                        reminderId = reminder.id,
                        triggerAtMillis = now + 1_000L,
                        title = reminder.name,
                        message = "You're about $etaMinutes min from ${reminder.name}!",
                        soundUri = reminder.soundUri,
                        note = reminder.note,
                    )
                    nextCheckDelayMillis = minOf(nextCheckDelayMillis, 60_000L)
                }

                etaMinutes <= reminder.leadTimeMinutes + HANDOFF_WINDOW_MINUTES -> {
                    // Getting close! Hand off to AlarmManager.setAlarmClock to save API calls & battery.
                    val waitMinutes = etaMinutes - reminder.leadTimeMinutes
                    val triggerAt = now + waitMinutes * 60_000L
                    Log.i(
                        TAG,
                        "Close enough for '${reminder.name}' (ETA $etaMinutes min) — " +
                            "scheduling exact alarm in $waitMinutes min (no more polling needed).",
                    )
                    AlarmScheduler.scheduleExactAlarm(
                        context = applicationContext,
                        reminderId = reminder.id,
                        triggerAtMillis = triggerAt,
                        title = reminder.name,
                        message = "About ${reminder.leadTimeMinutes} min from ${reminder.name}!",
                        soundUri = reminder.soundUri,
                        note = reminder.note,
                    )
                    // Recheck just before the predicted ring time so traffic changes can adjust it.
                    nextCheckDelayMillis = minOf(
                        nextCheckDelayMillis,
                        ((waitMinutes - 1).coerceAtLeast(1) * 60_000L),
                    )
                }

                else -> {
                    Log.i(
                        TAG,
                        "'${reminder.name}' ETA is $etaMinutes min (target ${reminder.leadTimeMinutes} min). Will check again later.",
                    )
                    val delay = when {
                        etaMinutes > 60 -> if (moving) 5 * 60_000L else 10 * 60_000L
                        etaMinutes >= 20 -> if (moving) 2 * 60_000L else 5 * 60_000L
                        else -> ((etaMinutes - reminder.leadTimeMinutes).coerceAtLeast(1) * 60_000L)
                    }
                    nextCheckDelayMillis = minOf(nextCheckDelayMillis, delay)
                }
            }
        }

        EtaWorkScheduler.scheduleNextCheck(applicationContext, nextCheckDelayMillis)
        return Result.success()
    }

    @SuppressLint("MissingPermission")
    private suspend fun getBestLocation(context: Context): Location? {
        val client = LocationServices.getFusedLocationProviderClient(context)

        val cached = suspendCancellableCoroutine<Location?> { cont ->
            client.lastLocation
                .addOnSuccessListener { cont.resume(it) }
                .addOnFailureListener { cont.resume(null) }
        }
        // Prefer a current high-accuracy fix so route origin and GPS speed stay current.
        val tokenSource = CancellationTokenSource()
        val fresh = suspendCancellableCoroutine<Location?> { cont ->
            cont.invokeOnCancellation { tokenSource.cancel() }
            client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, tokenSource.token)
                .addOnSuccessListener { loc -> cont.resume(loc) }
                .addOnFailureListener { cont.resume(null) }
        }
        val now = System.currentTimeMillis()
        return fresh?.takeIf { now - it.time in 0..120_000L }
            ?: cached?.takeIf { now - it.time in 0..120_000L }
    }

    private fun Location.speedKmhOrNull(): Double? {
        if (!hasSpeed() || !accuracy.isFinite() || accuracy > 50f) return null
        val ageMillis = System.currentTimeMillis() - time
        if (ageMillis !in 0..120_000L) return null
        return (speed * 3.6).takeIf { it.isFinite() && it >= 0.0 }
    }

    private fun resolveTravelMode(preference: String, speedKmh: Double?): String = when (preference) {
        "car", "bicycle", "pedestrian" -> preference
        else -> when {
            speedKmh == null -> "car"
            speedKmh < 7.0 -> "pedestrian"
            speedKmh < 25.0 -> "bicycle"
            else -> "car"
        }
    }

    companion object {
        private const val TAG = "EtaCheckWorker"
        private const val HANDOFF_WINDOW_MINUTES = 20
    }
}
