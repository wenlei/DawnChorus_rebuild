package com.dawnchorus.update

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build

/**
 * Receives callbacks from [PackageInstaller.Session.commit] during in-app APK self-updates.
 * Using [PackageInstaller.Session] avoids FileProvider URI permission drops across Samsung One UI's
 * multi-activity PackageInstaller trampolines (`InstallStart` -> `InstallStaging` / Knox / Auto Blocker).
 */
class UpdateInstallReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != UpdateManager.ACTION_INSTALL_STATUS) return

        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        val message = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE).orEmpty()

        when (status) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val confirmIntent: Intent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_INTENT)
                }
                if (confirmIntent != null) {
                    confirmIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    runCatching {
                        context.startActivity(confirmIntent)
                    }.onFailure { err ->
                        UpdateManager.onSessionInstallFailed(
                            context = context,
                            status = PackageInstaller.STATUS_FAILURE,
                            detail = err.message ?: message
                        )
                    }
                } else {
                    UpdateManager.onSessionInstallFailed(context, status, message)
                }
            }

            PackageInstaller.STATUS_SUCCESS -> {
                UpdateManager.clearPendingUpdatePrefs(context)
            }

            PackageInstaller.STATUS_FAILURE_ABORTED -> {
                // User tapped Cancel on the system installer sheet; no error dialog needed.
            }

            else -> {
                UpdateManager.onSessionInstallFailed(context, status, message)
            }
        }
    }
}
