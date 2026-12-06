package com.example.one.settings

import android.content.Context
import android.content.SharedPreferences

object Prefs {
    const val NAME = "one_settings"

    const val KEY_SHOW_SECONDS = "show_seconds"
    const val KEY_NICKNAME = "nickname"
    const val KEY_SIGNATURE = "signature"
    const val KEY_FONT_SCALE = "font_scale"
    const val KEY_LOCK_ENABLED = "lock_enabled"
    const val KEY_LOCK_PIN = "lock_pin"
    const val KEY_REMINDER_ENABLED = "reminder_enabled"
    const val KEY_REMINDER_HOUR = "reminder_hour"
    const val KEY_REMINDER_MINUTE = "reminder_minute"
    const val KEY_DARK_MODE = "dark_mode"
    const val KEY_NOTES_GRID = "notes_grid"
    const val KEY_START_PAGE = "start_page"
    const val KEY_SHOW_HOME_QUOTE = "show_home_quote"

    fun get(context: Context): SharedPreferences =
        context.getSharedPreferences(NAME, Context.MODE_PRIVATE)
}
