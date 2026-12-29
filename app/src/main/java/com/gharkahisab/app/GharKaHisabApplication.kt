package com.gharkahisab.app

import android.app.Application
import com.gharkahisab.app.automation.ReminderScheduler
import com.gharkahisab.app.data.db.GharKaHisabDatabase
import com.gharkahisab.app.data.prefs.PreferencesManager

class GharKaHisabApplication : Application() {
    val database: GharKaHisabDatabase by lazy { GharKaHisabDatabase.get(this) }
    val preferences: PreferencesManager by lazy { PreferencesManager(this) }

    override fun onCreate() {
        super.onCreate()
        ReminderScheduler.ensureChannel(this)
    }
}
