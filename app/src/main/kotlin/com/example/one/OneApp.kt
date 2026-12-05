package com.example.one

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import com.example.one.reminder.ReminderScheduler
import com.example.one.settings.Prefs

class OneApp : Application() {
    override fun onCreate() {
        super.onCreate()
        val prefs = Prefs.get(this)
        AppCompatDelegate.setDefaultNightMode(
            prefs.getInt(Prefs.KEY_DARK_MODE, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
        )
        if (prefs.getBoolean(Prefs.KEY_REMINDER_ENABLED, false)) {
            ReminderScheduler.schedule(this)
        }
    }
}
