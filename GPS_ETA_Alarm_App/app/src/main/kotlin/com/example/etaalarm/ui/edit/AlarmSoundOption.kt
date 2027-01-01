package com.example.etaalarm.ui.edit

/**
 * Sound choices shown in the sound picker.
 *
 * Empty string ("") means "use the phone's default alarm sound".
 * The "bundled:*" values map to audio files we'll add in res/raw/ in Stage 4.
 * Any other value is a content:// URI returned by the Android system ringtone picker.
 */
data class AlarmSoundOption(
    val uri: String,
    val label: String,
)

val BundledSoundOptions: List<AlarmSoundOption> = listOf(
    AlarmSoundOption(uri = "", label = "Default Alarm"),
    AlarmSoundOption(uri = "bundled:gentle_chime", label = "Gentle Chime"),
    AlarmSoundOption(uri = "bundled:classic_beep", label = "Classic Beep"),
    AlarmSoundOption(uri = "bundled:digital_pulse", label = "Digital Pulse"),
)

fun displayNameForSoundUri(uri: String): String {
    BundledSoundOptions.firstOrNull { it.uri == uri }?.let { return it.label }
    return if (uri.startsWith("content://")) "Custom Ringtone" else "Default Alarm"
}
