package com.example.model

enum class AppScreen {
    ONBOARDING_PERMISSIONS,
    HOME,
    CHAT,
    PERMISSIONS,
    API_KEY,
    HISTORY,
    MESSAGING,
    SETTINGS
}

enum class AssistantLanguage(
    val displayName: String,
    val nativeLabel: String,
    val speechLocaleTag: String,
    val ttsLocaleTag: String
) {
    AUTO("Auto", "Smart Mix", "en-PK", "ur-PK"),
    ENGLISH("English", "English", "en-US", "en-US"),
    URDU("Urdu", "اردو", "ur-PK", "ur-PK"),
    ROMAN_URDU("Roman Urdu", "Roman Urdu", "en-PK", "ur-PK")
}

enum class MessageRole {
    USER,
    ASSISTANT,
    SYSTEM
}

data class ChatMessage(
    val id: Long = 0,
    val sessionId: Long = 0,
    val role: MessageRole,
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val languageHint: String = "auto",
    val actionSummary: String? = null
)

data class ConversationSession(
    val id: Long,
    val title: String,
    val lastMessagePreview: String,
    val updatedAt: Long,
    val messageCount: Int
)

enum class VoiceStatus {
    IDLE,
    LISTENING,
    PROCESSING,
    SPEAKING,
    MUTED,
    ERROR
}

sealed interface PendingAction {
    val title: String
    val description: String
    val requiresApproval: Boolean

    data class PrepareWhatsApp(
        val contactName: String,
        val phoneNumber: String,
        val message: String
    ) : PendingAction {
        override val title = "Prepare WhatsApp Message"
        override val description = "Open WhatsApp chat with $contactName ($phoneNumber) and pre-fill the message for your review. SHAMILA AI will never send it silently."
        override val requiresApproval = true
    }

    data class PrepareSms(
        val contactName: String,
        val phoneNumber: String,
        val message: String
    ) : PendingAction {
        override val title = "Compose SMS Message"
        override val description = "Open your Messages app with $contactName ($phoneNumber) and pre-fill the text so you can review and send manually."
        override val requiresApproval = true
    }

    data class DialNumber(
        val contactName: String,
        val phoneNumber: String
    ) : PendingAction {
        override val title = "Open Phone Dialer"
        override val description = "Open Android dialer with $contactName ($phoneNumber) ready to call. You tap Call to place the call."
        override val requiresApproval = true
    }

    data class ToggleFlashlight(val turnOn: Boolean) : PendingAction {
        override val title = if (turnOn) "Turn Flashlight On" else "Turn Flashlight Off"
        override val description = "Using CameraManager torch API"
        override val requiresApproval = false
    }

    data class OpenApp(val query: String) : PendingAction {
        override val title = "Open App: $query"
        override val description = "Launching installed application"
        override val requiresApproval = false
    }

    data class OpenSettings(val section: String) : PendingAction {
        override val title = "Open Settings: $section"
        override val description = "Navigating to Android system screen"
        override val requiresApproval = false
    }

    data object OpenCamera : PendingAction {
        override val title = "Open Camera"
        override val description = "Launching system camera interface"
        override val requiresApproval = false
    }

    data object CheckBattery : PendingAction {
        override val title = "Check Battery Status"
        override val description = "Reading BatteryManager status"
        override val requiresApproval = false
    }

    data object CheckNetwork : PendingAction {
        override val title = "Check Network Status"
        override val description = "Reading ConnectivityManager status"
        override val requiresApproval = false
    }

    data object ReadNotifications : PendingAction {
        override val title = "Read Recent Notifications"
        override val description = "Only works if Notification Access is granted"
        override val requiresApproval = false
    }

    data class AccessibilityGlobalAction(val action: String) : PendingAction {
        override val title = "Accessibility Action: $action"
        override val description = "Execute user-approved global navigation action ($action) via Shamila Accessibility Service."
        override val requiresApproval = true
    }
}

data class DeviceStatus(
    val batteryPercent: Int = -1,
    val isCharging: Boolean = false,
    val batteryTempC: Float = 0f,
    val networkLabel: String = "Checking...",
    val isConnected: Boolean = false,
    val isFlashlightOn: Boolean = false,
    val hasFlashlight: Boolean = false
)

data class ContactMatch(
    val id: String,
    val name: String,
    val phoneNumber: String
)

data class NotificationItem(
    val id: String,
    val appName: String,
    val packageName: String,
    val title: String,
    val text: String,
    val timestamp: Long
)

enum class PermissionKind {
    MICROPHONE,
    NOTIFICATIONS_POST,
    CONTACTS,
    CAMERA,
    LOCATION,
    BLUETOOTH,
    PHONE,
    SMS_POLICY,
    NOTIFICATION_ACCESS_SERVICE,
    ACCESSIBILITY_SERVICE
}

data class PermissionItem(
    val kind: PermissionKind,
    val title: String,
    val explanation: String,
    val androidPermission: String? = null,
    val isGranted: Boolean = false,
    val isSpecialSystemAccess: Boolean = false,
    val isPolicyRestricted: Boolean = false,
    val supportNote: String? = null
)

sealed interface ApiTestState {
    data object Idle : ApiTestState
    data object Testing : ApiTestState
    data class Success(val message: String, val model: String) : ApiTestState
    data class Error(val message: String) : ApiTestState
}

data class GeminiReply(
    val text: String,
    val action: PendingAction? = null
)
