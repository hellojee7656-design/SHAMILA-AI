package com.example.service

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.model.NotificationItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * User-approved NotificationListenerService.
 * Stores recent notification summaries strictly in memory only while the user
 * grants Notification Access, never persists or uploads them automatically.
 */
class ShamilaNotificationListenerService : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        _isConnected.value = true
        refreshActiveNotifications()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        _isConnected.value = false
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return
        if (sbn.packageName == packageName) return
        val item = toNotificationItem(sbn) ?: return
        val updated = (listOf(item) + _notifications.value.filterNot { it.id == item.id }).take(MAX_ITEMS)
        _notifications.value = updated
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        sbn ?: return
        _notifications.value = _notifications.value.filterNot { it.id == sbn.key }
    }

    private fun refreshActiveNotifications() {
        val active = runCatching { activeNotifications }.getOrNull() ?: return
        _notifications.value = active
            .filter { it.packageName != packageName }
            .mapNotNull { toNotificationItem(it) }
            .sortedByDescending { it.timestamp }
            .take(MAX_ITEMS)
    }

    private fun toNotificationItem(sbn: StatusBarNotification): NotificationItem? {
        val extras = sbn.notification.extras ?: return null
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        if (title.isBlank() && text.isBlank()) return null

        val appLabel = runCatching {
            val info = packageManager.getApplicationInfo(sbn.packageName, 0)
            packageManager.getApplicationLabel(info).toString()
        }.getOrDefault(sbn.packageName.substringAfterLast('.'))

        return NotificationItem(
            id = sbn.key,
            appName = appLabel,
            packageName = sbn.packageName,
            title = title.ifBlank { appLabel },
            text = text,
            timestamp = sbn.postTime
        )
    }

    companion object {
        private const val MAX_ITEMS = 15

        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

        private val _notifications = MutableStateFlow<List<NotificationItem>>(emptyList())
        val notifications: StateFlow<List<NotificationItem>> = _notifications.asStateFlow()

        fun clearBuffer() {
            _notifications.value = emptyList()
        }
    }
}
