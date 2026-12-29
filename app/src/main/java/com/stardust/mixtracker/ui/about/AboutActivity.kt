package com.stardust.mixtracker.ui.about

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.net.toUri
import androidx.lifecycle.lifecycleScope
import com.stardust.mixtracker.R
import com.stardust.mixtracker.databinding.ActivityAboutBinding
import com.stardust.mixtracker.update.AppUpdateManager
import com.stardust.mixtracker.update.ReleaseInfo
import com.stardust.mixtracker.update.UpdateCheckResult
import dev.oneuiproject.oneui.dialog.ProgressDialog
import dev.oneuiproject.oneui.layout.AppInfoLayout.Status
import dev.oneuiproject.oneui.widget.SemToast
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.io.File

class AboutActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAboutBinding
    private var latestRelease: ReleaseInfo? = null
    private var progressDialog: ProgressDialog? = null
    private var pendingApk: File? = null
    private var checkUpdateJob: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAboutBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.appInfoLayout.apply {
            setMainButtonClickListener {
                when (updateStatus) {
                    Status.UpdateAvailable -> {
                        val release = latestRelease
                        if (release != null) {
                            showReleaseDialog(release)
                        } else {
                            checkForUpdates()
                        }
                    }
                    else -> checkForUpdates()
                }
            }
        }

        binding.btnGithub.setOnClickListener {
            openUrl(AppUpdateManager.REPO_URL)
        }

        checkForUpdates()
    }

    private fun checkForUpdates() {
        checkUpdateJob?.cancel()
        binding.appInfoLayout.updateStatus = Status.Loading
        checkUpdateJob = lifecycleScope.launch {
            val result = AppUpdateManager.checkForUpdate(this@AboutActivity)
            if (isFinishing || isDestroyed) return@launch
            when (result) {
                is UpdateCheckResult.UpdateAvailable -> {
                    latestRelease = result.release
                    binding.appInfoLayout.updateStatus = Status.UpdateAvailable
                    if (intent.getBooleanExtra(EXTRA_AUTO_CHECK_UPDATE, false)) {
                        intent.removeExtra(EXTRA_AUTO_CHECK_UPDATE)
                        showReleaseDialog(result.release)
                    }
                }
                UpdateCheckResult.UpToDate -> {
                    latestRelease = null
                    binding.appInfoLayout.updateStatus = Status.NoUpdate
                }
                UpdateCheckResult.NoConnection -> {
                    binding.appInfoLayout.updateStatus = Status.NoConnection
                }
                is UpdateCheckResult.Error -> {
                    binding.appInfoLayout.updateStatus = Status.Failed(result.message)
                }
            }
        }
    }

    private fun showReleaseDialog(release: ReleaseInfo) {
        val notes = release.releaseNotes.ifBlank {
            getString(R.string.update_available_note, release.versionName)
        }
        val builder = AlertDialog.Builder(this)
            .setTitle(getString(R.string.update_release_notes_title, release.versionName))
            .setMessage(notes)
            .setNegativeButton(R.string.action_cancel, null)

        if (release.apkDownloadUrl != null) {
            builder.setPositiveButton(R.string.update_install_now) { _, _ ->
                startApkDownload(release)
            }
        } else {
            builder.setPositiveButton(R.string.update_open_browser) { _, _ ->
                openUrl(release.htmlUrl)
            }
        }
        builder.show()
    }

    private fun startApkDownload(release: ReleaseInfo) {
        if (progressDialog != null) return

        val dialog = ProgressDialog(this).apply {
            setCancelable(false)
            setProgressStyle(ProgressDialog.ProgressStyle.HORIZONTAL)
            setMessage(getString(R.string.update_starting_download))
            max = 100
            show()
        }
        progressDialog = dialog

        lifecycleScope.launch {
            val downloadResult = AppUpdateManager.downloadApk(
                context = this@AboutActivity,
                release = release,
                onProgress = { percent ->
                    if (!isFinishing && !isDestroyed) {
                        dialog.progress = percent
                        dialog.setMessage(getString(R.string.update_downloading, percent))
                    }
                }
            )
            dismissProgressDialog()
            if (isFinishing || isDestroyed) return@launch

            downloadResult.onSuccess { apkFile ->
                if (!canInstallPackages()) {
                    pendingApk = apkFile
                    requestInstallPermission()
                    return@onSuccess
                }
                try {
                    AppUpdateManager.launchApkInstaller(this@AboutActivity, apkFile)
                } catch (_: Exception) {
                    SemToast.makeText(
                        this@AboutActivity,
                        R.string.update_download_failed,
                        SemToast.LENGTH_LONG
                    ).show()
                    openUrl(release.htmlUrl)
                }
            }.onFailure {
                SemToast.makeText(
                    this@AboutActivity,
                    R.string.update_download_failed,
                    SemToast.LENGTH_LONG
                ).show()
                openUrl(release.htmlUrl)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Coming back from the "install unknown apps" screen: continue with the file that is
        // already downloaded instead of making the user start over.
        val apkFile = pendingApk ?: return
        if (!canInstallPackages()) return
        pendingApk = null
        try {
            AppUpdateManager.launchApkInstaller(this, apkFile)
        } catch (_: Exception) {
            SemToast.makeText(
                this,
                R.string.update_download_failed,
                SemToast.LENGTH_LONG
            ).show()
        }
    }

    override fun onDestroy() {
        progressDialog?.dismiss()
        progressDialog = null
        super.onDestroy()
    }

    private fun dismissProgressDialog() {
        if (!isFinishing && !isDestroyed) {
            progressDialog?.dismiss()
        }
        progressDialog = null
    }

    private fun canInstallPackages(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
            packageManager.canRequestPackageInstalls()

    private fun requestInstallPermission() {
        SemToast.makeText(
            this,
            R.string.update_install_permission,
            SemToast.LENGTH_LONG
        ).show()
        try {
            startActivity(
                Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    "package:$packageName".toUri()
                )
            )
        } catch (_: ActivityNotFoundException) {
            startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES))
        }
    }

    private fun openUrl(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
        } catch (_: ActivityNotFoundException) {
            SemToast.makeText(this, url, SemToast.LENGTH_SHORT).show()
        }
    }

    companion object {
        const val EXTRA_AUTO_CHECK_UPDATE = "extra_auto_check_update"
    }
}
