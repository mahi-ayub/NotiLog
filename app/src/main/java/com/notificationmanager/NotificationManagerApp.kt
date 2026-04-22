package com.notificationmanager

import android.app.Application
import com.notificationmanager.data.AppDatabase
import com.notificationmanager.data.repository.NotificationRepository

class NotificationManagerApp : Application() {
    val database: AppDatabase by lazy { AppDatabase.create(this) }
    val repository: NotificationRepository by lazy { NotificationRepository(this, database) }
}
