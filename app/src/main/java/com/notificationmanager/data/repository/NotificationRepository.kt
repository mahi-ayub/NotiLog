package com.notificationmanager.data.repository

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import com.notificationmanager.data.AppDatabase
import com.notificationmanager.data.entity.AppPreferenceEntity
import com.notificationmanager.data.entity.NotificationEntity
import com.notificationmanager.data.model.InstalledApp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class NotificationRepository(
    private val context: Context,
    private val database: AppDatabase
) {
    private val notificationDao = database.notificationDao()
    private val appPreferenceDao = database.appPreferenceDao()

    fun observeNotifications(): Flow<List<NotificationEntity>> = notificationDao.observeAll()

    fun observeAppPreferences(): Flow<List<AppPreferenceEntity>> = appPreferenceDao.observeAll()

    suspend fun captureNotification(
        packageName: String,
        title: String,
        message: String,
        postedAt: Long
    ) {
        val tracked = isPackageTracked(packageName)
        if (!tracked) return

        notificationDao.insert(
            NotificationEntity(
                packageName = packageName,
                title = title,
                message = message,
                postedAt = postedAt
            )
        )
    }

    suspend fun setTracked(packageName: String, tracked: Boolean) {
        appPreferenceDao.upsert(AppPreferenceEntity(packageName = packageName, tracked = tracked))
    }

    suspend fun setTrackedForAllInstalledApps(tracked: Boolean) {
        val packageManager = context.packageManager
        packageManager
            .getInstalledApplications(PackageManager.GET_META_DATA)
            .asSequence()
            .filter { appInfo ->
                val isSystem = appInfo.flags and ApplicationInfo.FLAG_SYSTEM != 0
                val hasLauncherIntent = packageManager.getLaunchIntentForPackage(appInfo.packageName) != null
                !isSystem && hasLauncherIntent
            }
            .forEach { appInfo ->
                appPreferenceDao.upsert(
                    AppPreferenceEntity(packageName = appInfo.packageName, tracked = tracked)
                )
            }
    }

    suspend fun deleteAllNotifications() {
        notificationDao.clearAll()
    }

    suspend fun deleteNotificationsByApp(packageName: String) {
        notificationDao.deleteNotificationsByApp(packageName)
    }

    suspend fun deleteNotificationsByContact(packageName: String, title: String) {
        notificationDao.deleteNotificationsByContact(packageName, title)
    }

    suspend fun getInstalledUserApps(): List<InstalledApp> {
        val packageManager = context.packageManager
        val prefs = appPreferenceDao.observeAll().first().associateBy { it.packageName }

        return packageManager
            .getInstalledApplications(PackageManager.GET_META_DATA)
            .asSequence()
            .filter { appInfo ->
                val isSystem = appInfo.flags and ApplicationInfo.FLAG_SYSTEM != 0
                val hasLauncherIntent = packageManager.getLaunchIntentForPackage(appInfo.packageName) != null
                !isSystem && hasLauncherIntent
            }
            .map { appInfo ->
                val label = packageManager.getApplicationLabel(appInfo).toString()
                val tracked = prefs[appInfo.packageName]?.tracked ?: true
                InstalledApp(
                    packageName = appInfo.packageName,
                    appName = label,
                    tracked = tracked
                )
            }
            .sortedBy { it.appName.lowercase() }
            .toList()
    }

    fun getAppName(packageName: String): String {
        return try {
            val appInfo = context.packageManager.getApplicationInfo(packageName, 0)
            context.packageManager.getApplicationLabel(appInfo).toString()
        } catch (_: Exception) {
            packageName
        }
    }

    private suspend fun isPackageTracked(packageName: String): Boolean {
        val tracked = appPreferenceDao.isTracked(packageName)
        if (tracked == null) {
            appPreferenceDao.upsert(AppPreferenceEntity(packageName = packageName, tracked = true))
            return true
        }
        return tracked
    }
}
