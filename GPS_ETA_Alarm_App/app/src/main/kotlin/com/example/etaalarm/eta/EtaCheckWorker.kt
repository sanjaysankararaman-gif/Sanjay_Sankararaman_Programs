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
 * Battery & API-cost optimizations:
 * 1. Reuses last known location first before requesting a fresh fix.
 * 2. Skips calling Google Routes API if straight-line distance is still far away
 *    (too far even at ~90 km/h highway speed).
 * 3. Once ETA is within leadTimeMinutes + 20 min, hands off to an exact alarm
 *    (AlarmManager.setAlarmClock) instead of continuing to poll!
 * 4. If TOMTOM_API_KEY is blank, falls back to a rough 30 km/h estimate so you can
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
        val etaReminders = app.reminderRepository.getEnabledReminders()
            .filter { !it.isArrivalReminder }

        if (etaReminders.isEmpty()) {
            Log.i(TAG, "No enabled ETA reminders — cancelling periodic work")
            EtaWorkScheduler.cancelPeriodicWork(applicationContext)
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
                "(${currentLocation.latitude}, ${currentLocation.longitude})",
        )

        val now = System.currentTimeMillis()
        for (reminder in etaReminders) {
            val distanceMeters = FloatArray(1)
            Location.distanceBetween(
                currentLocation.latitude,
                currentLocation.longitude,
                reminder.lat,
                reminder.lng,
                distanceMeters,
            )
            val distKm = distanceMeters[0] / 1000.0

            // Optimization 1: Even at 90 km/h (1.5 km/min), if straight-line travel time
            // is more than leadTime + 15 min, skip the TomTom API call!
            val optimisticMinutes = distKm / 1.5
            if (optimisticMinutes > reminder.leadTimeMinutes + 15) {
                Log.i(
                    TAG,
                    "Skipping API call for '${reminder.name}': ${"%.1f".format(distKm)} km away " +
                        "(optimistic ~${optimisticMinutes.roundToInt()} min > ${reminder.leadTimeMinutes + 15} min)",
                )
                continue
            }

            // Use live traffic-aware TomTom Routing API when key is set; fallback estimate otherwise
            val etaMinutes = if (BuildConfig.TOMTOM_API_KEY.isNotBlank()) {
                TomTomApiClient.fetchTrafficAwareEtaMinutes(
                    originLat = currentLocation.latitude,
                    originLng = currentLocation.longitude,
                    destLat = reminder.lat,
                    destLng = reminder.lng,
                )
            } else {
                val est = (distKm / 0.5).roundToInt().coerceAtLeast(1) // ~30 km/h city estimate
                Log.w(
                    TAG,
                    "No TOMTOM_API_KEY set — using rough fallback ETA for '${reminder.name}': " +
                        "$est min (${"%.2f".format(distKm)} km @ 30 km/h)",
                )
                est
            } ?: continue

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
                    )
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
                    )
                }

                else -> {
                    Log.i(
                        TAG,
                        "'${reminder.name}' ETA is $etaMinutes min (target ${reminder.leadTimeMinutes} min). Will check again later.",
                    )
                }
            }
        }

        return Result.success()
    }

    @SuppressLint("MissingPermission")
    private suspend fun getBestLocation(context: Context): Location? {
        val client = LocationServices.getFusedLocationProviderClient(context)

        // Try cached lastLocation first (zero GPS battery cost!)
        val cached = suspendCancellableCoroutine<Location?> { cont ->
            client.lastLocation
                .addOnSuccessListener { cont.resume(it) }
                .addOnFailureListener { cont.resume(null) }
        }
        val isFresh = cached != null && (System.currentTimeMillis() - cached.time) < 5 * 60_000L
        if (isFresh) return cached

        // Otherwise request a single balanced-power current location fix
        val tokenSource = CancellationTokenSource()
        return suspendCancellableCoroutine { cont ->
            cont.invokeOnCancellation { tokenSource.cancel() }
            client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, tokenSource.token)
                .addOnSuccessListener { loc -> cont.resume(loc ?: cached) }
                .addOnFailureListener { cont.resume(cached) }
        }
    }

    companion object {
        private const val TAG = "EtaCheckWorker"
        private const val HANDOFF_WINDOW_MINUTES = 20
    }
}
