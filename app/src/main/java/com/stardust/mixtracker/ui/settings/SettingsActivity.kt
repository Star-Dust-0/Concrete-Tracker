package com.stardust.mixtracker.ui.settings

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.stardust.mixtracker.R
import com.stardust.mixtracker.databinding.ActivitySettingsBinding

class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbarLayout.setTitle(getString(R.string.settings_title))
        binding.toolbarLayout.showNavigationButtonAsBack = true

        if (savedInstanceState == null) {
            supportFragmentManager
                .beginTransaction()
                .replace(binding.settingsContainer.id, SettingsFragment())
                .commitNow()
        }
    }
}
