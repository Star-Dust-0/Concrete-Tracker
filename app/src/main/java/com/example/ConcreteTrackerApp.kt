package com.example

import android.app.Application
import com.example.data.AppPreferences
import com.example.notification.NotificationHelper
import com.example.notification.NotificationScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class ConcreteTrackerApp : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        val prefs = AppPreferences(this)
        AppPreferences.applyThemeMode(prefs.themeMode)
        NotificationHelper.ensureChannel(this)
        appScope.launch {
            NotificationScheduler.rescheduleAll(this@ConcreteTrackerApp)
        }
    }
}
