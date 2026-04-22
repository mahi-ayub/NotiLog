package com.notificationmanager.util

import android.content.Context
import android.os.Build
import android.provider.Settings

object PermissionUtils {
    fun hasNotificationAccess(context: Context): Boolean {
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners"
        ).orEmpty()
        return enabled.contains(context.packageName)
    }

    fun shouldShowRestrictedSettingsGuide(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return false
        val installer = context.packageManager.getInstallerPackageName(context.packageName)
        return installer.isNullOrBlank() || installer.contains("packageinstaller")
    }
}
