package com.example.etaalarm.alarm

import android.content.Context
import android.media.RingtoneManager
import android.net.Uri
import com.example.etaalarm.R

/**
 * Converts a stored Reminder.soundUri string into a playable Android Uri.
 */
object AlarmSoundResolver {

    fun resolveUri(context: Context, soundUri: String): Uri {
        val rawResId = when (soundUri) {
            "bundled:gentle_chime" -> R.raw.gentle_chime
            "bundled:classic_beep" -> R.raw.classic_beep
            "bundled:digital_pulse" -> R.raw.digital_pulse
            else -> null
        }
        if (rawResId != null) {
            return Uri.parse("android.resource://${context.packageName}/$rawResId")
        }
        if (soundUri.startsWith("content://")) {
            return Uri.parse(soundUri)
        }
        return defaultAlarmUri()
    }

    fun defaultAlarmUri(): Uri {
        return RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
    }
}
