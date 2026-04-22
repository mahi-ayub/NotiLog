package com.notificationmanager.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.notificationmanager.data.dao.AppPreferenceDao
import com.notificationmanager.data.dao.NotificationDao
import com.notificationmanager.data.entity.AppPreferenceEntity
import com.notificationmanager.data.entity.NotificationEntity

@Database(
    entities = [NotificationEntity::class, AppPreferenceEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun notificationDao(): NotificationDao
    abstract fun appPreferenceDao(): AppPreferenceDao

    companion object {
        fun create(context: Context): AppDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "notification_manager.db"
            ).build()
        }
    }
}
