package com.notificationmanager.service

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.notificationmanager.NotificationManagerApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class NotificationCaptureService : NotificationListenerService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    @Volatile private var lastProcessedKey: String? = null
    @Volatile private var lastProcessedHash: Int? = null
    @Volatile private var lastProcessedAt: Long = 0L

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val notification = sbn ?: return
        val sourcePackage = notification.packageName ?: return
        if (sourcePackage == applicationContext.packageName) return

        val systemNotification = notification.notification
        val extras = systemNotification.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()

        val messagingStyleMessage = extras.getParcelableArray(Notification.EXTRA_MESSAGES)
            ?.let { Notification.MessagingStyle.Message.getMessagesFromBundleArray(it) }
            ?.maxByOrNull { it.timestamp }
            ?.text
            ?.toString()
            ?.trim()
            .orEmpty()

        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        val summaryText = extras.getCharSequence(Notification.EXTRA_SUMMARY_TEXT)?.toString()?.trim().orEmpty()
        val textLines = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
            ?.map { it.toString().trim() }
            ?.filter { it.isNotBlank() }
            .orEmpty()

        if (
            shouldDropAggregateNotification(
                packageName = sourcePackage,
                notification = systemNotification,
                text = text,
                summaryText = summaryText,
                textLines = textLines
            )
        ) {
            return
        }

        val message = resolveDistinctMessage(
            messagingStyleMessage = messagingStyleMessage,
            bigText = bigText,
            text = text,
            textLines = textLines,
            summaryText = summaryText
        )
        if (title.isBlank() && message.isBlank()) return

        if (isSensitiveContentPlaceholder(message)) return

        val eventTime = if (systemNotification.`when` > 0L) {
            systemNotification.`when`
        } else {
            notification.postTime
        }

        val rapidDuplicate = isRapidDuplicate(
            key = notification.key,
            packageName = sourcePackage,
            title = title,
            message = message,
            eventTime = eventTime
        )
        if (rapidDuplicate) return

        val repository = (application as NotificationManagerApp).repository
        serviceScope.launch {
            repository.captureNotification(
                packageName = sourcePackage,
                title = title.ifBlank { "(No title)" },
                message = message.ifBlank { "(No content)" },
                postedAt = eventTime
            )
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }

    private fun shouldDropAggregateNotification(
        packageName: String,
        notification: Notification,
        text: String,
        summaryText: String,
        textLines: List<String>
    ): Boolean {
        val isGroupSummary = notification.flags and Notification.FLAG_GROUP_SUMMARY != 0
        if (isGroupSummary) return true

        if (isNewMessagesSummary(text) || isNewMessagesSummary(summaryText)) return true

        val isWhatsApp = packageName.contains("whatsapp", ignoreCase = true)
        if (isWhatsApp) {
            if (textLines.any { isNewMessagesSummary(it) }) return true
            if (text.isBlank() && textLines.size > 1) return true
        }

        return false
    }

    private fun resolveDistinctMessage(
        messagingStyleMessage: String,
        bigText: String,
        text: String,
        textLines: List<String>,
        summaryText: String
    ): String {
        if (messagingStyleMessage.isNotBlank() && !isNewMessagesSummary(messagingStyleMessage)) {
            return messagingStyleMessage
        }

        if (bigText.isNotBlank() && !isNewMessagesSummary(bigText)) return bigText

        if (text.isNotBlank() && !isNewMessagesSummary(text)) return text

        val fromLines = textLines.lastOrNull { !isNewMessagesSummary(it) }
        if (!fromLines.isNullOrBlank()) return fromLines

        if (summaryText.isNotBlank() && !isNewMessagesSummary(summaryText)) return summaryText

        return ""
    }

    private fun isNewMessagesSummary(value: String): Boolean {
        return NEW_MESSAGES_REGEX.matches(value.trim())
    }

    private fun isSensitiveContentPlaceholder(value: String): Boolean {
        return value.equals(SENSITIVE_CONTENT_PLACEHOLDER, ignoreCase = true)
    }

    private fun isRapidDuplicate(
        key: String?,
        packageName: String,
        title: String,
        message: String,
        eventTime: Long
    ): Boolean {
        val now = System.currentTimeMillis()
        val normalizedKey = key.orEmpty()
        val candidateHash = "$eventTime|$packageName|$title|$message".hashCode()

        synchronized(this) {
            val withinWindow = now - lastProcessedAt <= DEDUP_WINDOW_MS
            val sameKey = normalizedKey.isNotBlank() && normalizedKey == lastProcessedKey
            val sameHash = candidateHash == lastProcessedHash

            if (withinWindow && (sameKey || sameHash)) {
                return true
            }

            lastProcessedAt = now
            lastProcessedKey = normalizedKey
            lastProcessedHash = candidateHash
            return false
        }
    }

    companion object {
        private val NEW_MESSAGES_REGEX = Regex("^\\d+\\s+new\\s+messages?$", RegexOption.IGNORE_CASE)
        private const val SENSITIVE_CONTENT_PLACEHOLDER = "Sensitive notification content hidden"
        private const val DEDUP_WINDOW_MS = 1500L
    }
}
