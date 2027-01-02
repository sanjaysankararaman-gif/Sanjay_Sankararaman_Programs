package com.example.etaalarm

import android.content.Context

object AppPreferences {
    private const val FILE = "alarm_on_arrive_settings"
    const val KEY_DARK_THEME = "dark_theme"
    const val KEY_ALARM_VOLUME = "alarm_volume"

    fun get(context: Context, key: String, default: Boolean) = context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean(key, default)
    fun set(context: Context, key: String, value: Boolean) = context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean(key, value).apply()
    fun getVolume(context: Context) = context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getInt(KEY_ALARM_VOLUME, 100)
    fun setVolume(context: Context, value: Int) = context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putInt(KEY_ALARM_VOLUME, value.coerceIn(0, 100)).apply()
}
