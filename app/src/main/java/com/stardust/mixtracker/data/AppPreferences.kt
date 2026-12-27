package com.stardust.mixtracker.data

import android.content.Context
import android.content.SharedPreferences
import androidx.appcompat.app.AppCompatDelegate
import androidx.preference.PreferenceManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AppPreferences(context: Context) {

    val prefs: SharedPreferences = PreferenceManager.getDefaultSharedPreferences(context.applicationContext)

    private val _enable56Day = MutableStateFlow(is56DayEnabled)
    val enable56DayFlow: StateFlow<Boolean> = _enable56Day.asStateFlow()

    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == KEY_ENABLE_56_DAY) {
            _enable56Day.value = is56DayEnabled
        }
    }

    init {
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    var is56DayEnabled: Boolean
        get() = prefs.getBoolean(KEY_ENABLE_56_DAY, false)
        set(value) {
            prefs.edit().putBoolean(KEY_ENABLE_56_DAY, value).apply()
            _enable56Day.value = value
        }

    var areNotificationsEnabled: Boolean
        get() = prefs.getBoolean(KEY_NOTIFICATIONS_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_NOTIFICATIONS_ENABLED, value).apply()

    var isNotifyDayBeforeEnabled: Boolean
        get() = prefs.getBoolean(KEY_NOTIFY_DAY_BEFORE, true)
        set(value) = prefs.edit().putBoolean(KEY_NOTIFY_DAY_BEFORE, value).apply()

    var isNotifySameDayEnabled: Boolean
        get() = prefs.getBoolean(KEY_NOTIFY_SAME_DAY, true)
        set(value) = prefs.edit().putBoolean(KEY_NOTIFY_SAME_DAY, value).apply()

    var notificationHour: Int
        get() = prefs.getInt(KEY_NOTIFICATION_HOUR, DEFAULT_NOTIFICATION_HOUR)
        set(value) = prefs.edit().putInt(KEY_NOTIFICATION_HOUR, value.coerceIn(0, 23)).apply()

    var notificationMinute: Int
        get() = prefs.getInt(KEY_NOTIFICATION_MINUTE, DEFAULT_NOTIFICATION_MINUTE)
        set(value) = prefs.edit().putInt(KEY_NOTIFICATION_MINUTE, value.coerceIn(0, 59)).apply()

    var defaultConcreteGrade: String
        get() = prefs.getString(KEY_DEFAULT_GRADE, "C30") ?: "C30"
        set(value) = prefs.edit().putString(KEY_DEFAULT_GRADE, value).apply()

    var themeMode: String
        get() = prefs.getString(KEY_THEME_MODE, THEME_SYSTEM) ?: THEME_SYSTEM
        set(value) {
            prefs.edit().putString(KEY_THEME_MODE, value).apply()
            applyThemeMode(value)
        }

    companion object {
        const val KEY_ENABLE_56_DAY = "pref_enable_56_day"
        const val KEY_NOTIFICATIONS_ENABLED = "pref_notifications_enabled"
        const val KEY_NOTIFY_DAY_BEFORE = "pref_notify_day_before"
        const val KEY_NOTIFY_SAME_DAY = "pref_notify_same_day"
        const val KEY_NOTIFICATION_HOUR = "pref_notification_hour"
        const val KEY_NOTIFICATION_MINUTE = "pref_notification_minute"
        const val KEY_DEFAULT_GRADE = "pref_default_grade"
        const val KEY_THEME_MODE = "pref_theme_mode"

        const val DEFAULT_NOTIFICATION_HOUR = 8
        const val DEFAULT_NOTIFICATION_MINUTE = 0

        const val THEME_SYSTEM = "system"
        const val THEME_LIGHT = "light"
        const val THEME_DARK = "dark"

        fun applyThemeMode(mode: String) {
            val nightMode = when (mode) {
                THEME_LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
                THEME_DARK -> AppCompatDelegate.MODE_NIGHT_YES
                else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
            }
            AppCompatDelegate.setDefaultNightMode(nightMode)
        }
    }
}
