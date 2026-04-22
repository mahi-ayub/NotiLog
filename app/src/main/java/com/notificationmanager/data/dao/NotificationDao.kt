package com.notificationmanager.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.notificationmanager.data.entity.NotificationEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface NotificationDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(notification: NotificationEntity)

    @Query("SELECT * FROM notifications ORDER BY postedAt DESC")
    fun observeAll(): Flow<List<NotificationEntity>>

    @Query("DELETE FROM notifications WHERE packageName = :packageName")
    suspend fun deleteNotificationsByApp(packageName: String)

    @Query("DELETE FROM notifications WHERE packageName = :packageName AND title = :title")
    suspend fun deleteNotificationsByContact(packageName: String, title: String)

    @Query("DELETE FROM notifications")
    suspend fun clearAll()
}
