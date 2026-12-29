package com.stardust.mixtracker.ui.settings

import android.Manifest
import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import android.os.Bundle
import android.text.format.DateFormat
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import androidx.preference.ListPreference
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.SwitchPreferenceCompat
import com.stardust.mixtracker.BuildConfig
import com.stardust.mixtracker.ConcreteTrackerApp
import com.stardust.mixtracker.R
import com.stardust.mixtracker.data.AppPreferences
import com.stardust.mixtracker.notification.NotificationHelper
import com.stardust.mixtracker.notification.NotificationScheduler
import com.stardust.mixtracker.ui.about.AboutActivity
import dev.oneuiproject.oneui.ktx.showTimePickerDialog
import dev.oneuiproject.oneui.widget.SemToast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class SettingsFragment : PreferenceFragmentCompat() {

    private lateinit var appPrefs: AppPreferences
    private var notifTimePref: Preference? = null

    // PreferenceFragmentCompat commits the new value after the change listener returns, so
    // rescheduling from that listener read stale preferences. React to committed changes instead.
    private val preferenceChangeListener =
        SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            when (key) {
                AppPreferences.KEY_ENABLE_56_DAY,
                AppPreferences.KEY_NOTIFICATIONS_ENABLED,
                AppPreferences.KEY_NOTIFY_DAY_BEFORE,
                AppPreferences.KEY_NOTIFY_SAME_DAY -> rescheduleNotifications()
            }
        }

    private val requestNotificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            SemToast.makeText(
                requireContext(),
                R.string.notif_permission_denied,
                SemToast.LENGTH_LONG
            ).show()
        } else {
            rescheduleNotifications()
        }
    }

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.preferences, rootKey)
        appPrefs = AppPreferences(requireContext())

        findPreference<SwitchPreferenceCompat>(AppPreferences.KEY_NOTIFICATIONS_ENABLED)?.setOnPreferenceChangeListener { _, newValue ->
            val enabled = newValue as? Boolean ?: false
            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !NotificationHelper.hasNotificationPermission(requireContext())
            ) {
                requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            true
        }

        notifTimePref = findPreference<Preference>("pref_notification_time")?.apply {
            summary = formatNotificationTime()
            setOnPreferenceClickListener {
                openTimePicker()
                true
            }
        }

        findPreference<ListPreference>(AppPreferences.KEY_THEME_MODE)?.setOnPreferenceChangeListener { _, newValue ->
            val mode = newValue as? String ?: AppPreferences.THEME_SYSTEM
            AppPreferences.applyThemeMode(mode)
            true
        }

        findPreference<Preference>("pref_check_update")?.apply {
            summary = getString(R.string.pref_check_update_summary, BuildConfig.VERSION_NAME)
            setOnPreferenceClickListener {
                startActivity(
                    Intent(requireContext(), AboutActivity::class.java).apply {
                        putExtra(AboutActivity.EXTRA_AUTO_CHECK_UPDATE, true)
                    }
                )
                true
            }
        }

        findPreference<Preference>("pref_about_app")?.setOnPreferenceClickListener {
            startActivity(Intent(requireContext(), AboutActivity::class.java))
            true
        }
    }

    override fun onStart() {
        super.onStart()
        preferenceManager.sharedPreferences
            ?.registerOnSharedPreferenceChangeListener(preferenceChangeListener)
    }

    override fun onStop() {
        preferenceManager.sharedPreferences
            ?.unregisterOnSharedPreferenceChangeListener(preferenceChangeListener)
        super.onStop()
    }

    private fun openTimePicker() {
        requireContext().showTimePickerDialog(
            hour = appPrefs.notificationHour,
            minute = appPrefs.notificationMinute
        ) { _, hourOfDay, minute ->
            appPrefs.notificationHour = hourOfDay
            appPrefs.notificationMinute = minute
            notifTimePref?.summary = formatNotificationTime()
            rescheduleNotifications()
        }
    }

    private fun formatNotificationTime(): String {
        val time = LocalTime.of(appPrefs.notificationHour, appPrefs.notificationMinute)
        val pattern = if (DateFormat.is24HourFormat(requireContext())) "HH:mm" else "hh:mm a"
        return time.format(DateTimeFormatter.ofPattern(pattern, Locale.getDefault()))
    }

    private fun rescheduleNotifications() {
        val app = requireContext().applicationContext as? ConcreteTrackerApp
        if (app != null) {
            app.rescheduleAllNotifications()
        } else {
            val appContext = requireContext().applicationContext
            lifecycleScope.launch(Dispatchers.IO) {
                NotificationScheduler.rescheduleAll(appContext)
            }
        }
    }
}
