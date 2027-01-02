package com.example.etaalarm.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.widget.Toast
import androidx.core.app.NotificationCompat
import com.example.etaalarm.R
import com.example.etaalarm.EtaAlarmApp
import com.example.etaalarm.eta.EtaWorkScheduler
import com.example.etaalarm.geofence.GeofenceHelper
import com.example.etaalarm.AppPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Foreground Service that keeps the alarm ringing reliably with MediaPlayer
 * (AudioAttributes.USAGE_ALARM) + vibration + a full-screen intent notification.
 */
class AlarmService : Service() {

    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val reminderId = intent?.getLongExtra(AlarmScheduler.EXTRA_REMINDER_ID, 0L) ?: 0L
        val title = intent?.getStringExtra(AlarmScheduler.EXTRA_TITLE) ?: "Location Reminder"
        val message = intent?.getStringExtra(AlarmScheduler.EXTRA_MESSAGE) ?: "Your alarm is ringing"
        val soundUri = intent?.getStringExtra(AlarmScheduler.EXTRA_SOUND_URI) ?: ""
        val note = intent?.getStringExtra(AlarmScheduler.EXTRA_NOTE).orEmpty()

        when (intent?.action) {
            ACTION_START_ALARM -> {
                ensureNotificationChannel()
                val notification = buildAlarmNotification(reminderId, title, message, soundUri, note)
                startForeground(NOTIFICATION_ID, notification)
                startRinging(soundUri)
                startVibrating()
            }

            ACTION_SNOOZE_ALARM -> {
                stopRingingAndVibration()
                val snoozeAt = System.currentTimeMillis() + SNOOZE_DURATION_MILLIS
                AlarmScheduler.scheduleExactAlarm(
                    context = this,
                    reminderId = reminderId,
                    triggerAtMillis = snoozeAt,
                    title = title,
                    message = "Snoozed • $message",
                    soundUri = soundUri,
                    note = note,
                )
                Toast.makeText(this, "Alarm snoozed for 5 minutes", Toast.LENGTH_SHORT).show()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }

            ACTION_STOP_ALARM -> {
                stopRingingAndVibration()
                disableOnceReminderIfNeeded(reminderId)
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }

        return START_NOT_STICKY
    }

    private fun disableOnceReminderIfNeeded(reminderId: Long) {
        if (reminderId <= 0L) return
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            val app = applicationContext as EtaAlarmApp
            val reminder = app.reminderRepository.getReminderById(reminderId) ?: return@launch
            if (!reminder.repeatOnce) return@launch
            app.reminderRepository.setEnabled(reminderId, false)
            GeofenceHelper.removeReminder(this@AlarmService, reminderId)
            EtaWorkScheduler.syncEtaWork(this@AlarmService, app.reminderRepository.getEnabledReminders())
        }
    }

    private fun startRinging(soundUri: String) {
        stopMediaPlayer()
        val alarmAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val candidateUri = AlarmSoundResolver.resolveUri(this, soundUri)
        val fallbackUri = AlarmSoundResolver.defaultAlarmUri()

        try {
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(alarmAttributes)
                setDataSource(this@AlarmService, candidateUri)
                isLooping = true
                val volume = AppPreferences.getVolume(this@AlarmService) / 100f
                setVolume(volume, volume)
                prepare()
                start()
            }
        } catch (_: Exception) {
            stopMediaPlayer()
            try {
                mediaPlayer = MediaPlayer().apply {
                    setAudioAttributes(alarmAttributes)
                    setDataSource(this@AlarmService, fallbackUri)
                    isLooping = true
                    val volume = AppPreferences.getVolume(this@AlarmService) / 100f
                    setVolume(volume, volume)
                    prepare()
                    start()
                }
            } catch (_: Exception) {
                // Keep foreground notification + vibration active if device has no alarm ringtone
            }
        }
    }

    private fun startVibrating() {
        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            manager.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        val pattern = longArrayOf(0, 600, 400, 600, 1000)
        vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
    }

    private fun stopRingingAndVibration() {
        stopMediaPlayer()
        vibrator?.cancel()
        vibrator = null
    }

    private fun stopMediaPlayer() {
        mediaPlayer?.run {
            try {
                if (isPlaying) stop()
            } catch (_: Exception) {
            }
            release()
        }
        mediaPlayer = null
    }

    private fun ensureNotificationChannel() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Location Alarms",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "High-priority ringing alarms for your location reminders"
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            // MediaPlayer handles the alarm audio with USAGE_ALARM
            setSound(null, null)
            enableVibration(false)
        }
        manager.createNotificationChannel(channel)
    }

    private fun buildAlarmNotification(
        reminderId: Long,
        title: String,
        message: String,
        soundUri: String,
        note: String = "",
    ): Notification {
        val fullScreenIntent = Intent(this, AlarmActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(AlarmScheduler.EXTRA_REMINDER_ID, reminderId)
            putExtra(AlarmScheduler.EXTRA_TITLE, title)
            putExtra(AlarmScheduler.EXTRA_MESSAGE, message)
            putExtra(AlarmScheduler.EXTRA_SOUND_URI, soundUri)
            putExtra(AlarmScheduler.EXTRA_NOTE, note)
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            this,
            reminderId.toInt(),
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val dismissIntent = Intent(this, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_DISMISS_ALARM
            putExtra(AlarmScheduler.EXTRA_REMINDER_ID, reminderId)
        }
        val dismissPendingIntent = PendingIntent.getBroadcast(
            this,
            10_000 + reminderId.toInt(),
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val snoozeIntent = Intent(this, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_SNOOZE_ALARM
            putExtra(AlarmScheduler.EXTRA_REMINDER_ID, reminderId)
            putExtra(AlarmScheduler.EXTRA_TITLE, title)
            putExtra(AlarmScheduler.EXTRA_MESSAGE, message)
            putExtra(AlarmScheduler.EXTRA_SOUND_URI, soundUri)
            putExtra(AlarmScheduler.EXTRA_NOTE, note)
        }
        val snoozePendingIntent = PendingIntent.getBroadcast(
            this,
            20_000 + reminderId.toInt(),
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(fullScreenPendingIntent)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .addAction(0, "Snooze 5m", snoozePendingIntent)
            .addAction(0, "Dismiss", dismissPendingIntent)
            .build()
    }

    override fun onDestroy() {
        stopRingingAndVibration()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START_ALARM = "com.example.etaalarm.service.START_ALARM"
        const val ACTION_STOP_ALARM = "com.example.etaalarm.service.STOP_ALARM"
        const val ACTION_SNOOZE_ALARM = "com.example.etaalarm.service.SNOOZE_ALARM"
        const val CHANNEL_ID = "eta_alarm_ringing_channel"
        const val NOTIFICATION_ID = 4001
        const val SNOOZE_DURATION_MILLIS = 5 * 60 * 1000L
    }
}
