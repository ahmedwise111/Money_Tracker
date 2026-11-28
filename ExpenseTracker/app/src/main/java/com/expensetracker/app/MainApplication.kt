package com.expensetracker.app

import android.app.Application
import com.expensetracker.app.worker.WorkScheduler

class MainApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        val prefs = getSharedPreferences("expense_prefs", MODE_PRIVATE)
        if (prefs.getInt("schema", 1) < 2) {            // DB rebuilt in v1.2 -> re-read the whole inbox
            prefs.edit().putLong("last_sync_millis", 0L).putInt("schema", 2).apply()
        }
        WorkScheduler.scheduleAll(this)
    }
}
