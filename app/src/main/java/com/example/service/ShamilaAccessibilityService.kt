package com.example.service

import android.accessibilityservice.AccessibilityService
import android.os.Build
import android.view.accessibility.AccessibilityEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Privacy-first AccessibilityService.
 * Only executes explicit user-approved global navigation actions
 * (Home, Back, Recents, Notifications, Quick Settings, Lock Screen).
 * Never reads or captures screen text/content (canRetrieveWindowContent = false).
 */
class ShamilaAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        _isConnected.value = true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Intentionally no passive screen monitoring or data collection.
    }

    override fun onInterrupt() {
        // No continuous feedback stream to interrupt.
    }

    override fun onDestroy() {
        if (instance === this) {
            instance = null
        }
        _isConnected.value = false
        super.onDestroy()
    }

    fun performApprovedAction(actionName: String): Result<String> {
        val (globalId, label) = when (actionName.lowercase().trim()) {
            "home" -> GLOBAL_ACTION_HOME to "Home Screen"
            "back" -> GLOBAL_ACTION_BACK to "Back"
            "recents" -> GLOBAL_ACTION_RECENTS to "Recent Apps"
            "notifications" -> GLOBAL_ACTION_NOTIFICATIONS to "Notification Shade"
            "quick_settings" -> GLOBAL_ACTION_QUICK_SETTINGS to "Quick Settings"
            "lock_screen", "lock" -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    GLOBAL_ACTION_LOCK_SCREEN to "Lock Screen"
                } else {
                    return Result.failure(UnsupportedOperationException("Lock screen action requires Android 9 or newer."))
                }
            }
            else -> return Result.failure(IllegalArgumentException("Unsupported accessibility action: $actionName"))
        }

        val ok = performGlobalAction(globalId)
        return if (ok) {
            Result.success("Executed $label.")
        } else {
            Result.failure(IllegalStateException("Android declined the $label action."))
        }
    }

    companion object {
        @Volatile
        private var instance: ShamilaAccessibilityService? = null

        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

        fun executeAction(actionName: String): Result<String> {
            val service = instance
                ?: return Result.failure(IllegalStateException("Shamila Accessibility Service is not enabled. Enable it in Permissions Dashboard."))
            return service.performApprovedAction(actionName)
        }
    }
}
