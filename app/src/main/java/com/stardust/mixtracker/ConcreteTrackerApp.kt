package com.stardust.mixtracker

import android.app.Application
import com.stardust.mixtracker.data.AppPreferences
import com.stardust.mixtracker.notification.NotificationHelper
import com.stardust.mixtracker.notification.NotificationScheduler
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
        rescheduleAllNotifications()
    }

    fun rescheduleAllNotifications() {
        appScope.launch {
            NotificationScheduler.rescheduleAll(this@ConcreteTrackerApp)
        }
    }
}
