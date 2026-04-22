package com.notificationmanager.ui.model

data class NotificationMessageItem(
    val id: Long,
    val message: String,
    val postedAt: Long
)

data class ContactNotificationGroup(
    val contactOrTitle: String,
    val messages: List<NotificationMessageItem>,
    val latestPostedAt: Long
)

data class NotificationGroup(
    val packageName: String,
    val appName: String,
    val contacts: List<ContactNotificationGroup>,
    val latestPostedAt: Long
)

data class AppSettingItem(
    val packageName: String,
    val appName: String,
    val tracked: Boolean
)
