package com.example.system

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.text.TextUtils
import androidx.core.content.ContextCompat
import com.example.model.PermissionItem
import com.example.model.PermissionKind
import com.example.service.ShamilaAccessibilityService
import com.example.service.ShamilaNotificationListenerService

class PermissionStatusManager(private val context: Context) {

    fun loadPermissionItems(): List<PermissionItem> {
        val items = mutableListOf<PermissionItem>()

        items.add(
            PermissionItem(
                kind = PermissionKind.MICROPHONE,
                title = "Microphone",
                explanation = "Required for speech-to-text voice conversations with SHAMILA AI. Never records in the background.",
                androidPermission = Manifest.permission.RECORD_AUDIO,
                isGranted = isRuntimeGranted(Manifest.permission.RECORD_AUDIO)
            )
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            items.add(
                PermissionItem(
                    kind = PermissionKind.NOTIFICATIONS_POST,
                    title = "App Notifications",
                    explanation = "Allows SHAMILA AI to show helpful status alerts when needed on Android 13+.",
                    androidPermission = Manifest.permission.POST_NOTIFICATIONS,
                    isGranted = isRuntimeGranted(Manifest.permission.POST_NOTIFICATIONS)
                )
            )
        }

        items.add(
            PermissionItem(
                kind = PermissionKind.CONTACTS,
                title = "Contacts",
                explanation = "Used only when you ask SHAMILA AI to look up a contact to prepare a WhatsApp message, SMS, or call.",
                androidPermission = Manifest.permission.READ_CONTACTS,
                isGranted = isRuntimeGranted(Manifest.permission.READ_CONTACTS)
            )
        )

        items.add(
            PermissionItem(
                kind = PermissionKind.CAMERA,
                title = "Camera",
                explanation = "Enables camera launch and hardware flashlight/torch control support on supported devices.",
                androidPermission = Manifest.permission.CAMERA,
                isGranted = isRuntimeGranted(Manifest.permission.CAMERA)
            )
        )

        items.add(
            PermissionItem(
                kind = PermissionKind.LOCATION,
                title = "Location (Approximate)",
                explanation = "Optional permission to support location-aware assistance when explicitly requested. Never tracked in background.",
                androidPermission = Manifest.permission.ACCESS_COARSE_LOCATION,
                isGranted = isRuntimeGranted(Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            items.add(
                PermissionItem(
                    kind = PermissionKind.BLUETOOTH,
                    title = "Bluetooth",
                    explanation = "Optional access for interacting with paired audio headsets on Android 12+.",
                    androidPermission = Manifest.permission.BLUETOOTH_CONNECT,
                    isGranted = isRuntimeGranted(Manifest.permission.BLUETOOTH_CONNECT)
                )
            )
        }

        items.add(
            PermissionItem(
                kind = PermissionKind.PHONE,
                title = "Phone State",
                explanation = "Optional telephony state access. Outgoing calls always open the official Android dialer for your confirmation.",
                androidPermission = Manifest.permission.READ_PHONE_STATE,
                isGranted = isRuntimeGranted(Manifest.permission.READ_PHONE_STATE)
            )
        )

        items.add(
            PermissionItem(
                kind = PermissionKind.SMS_POLICY,
                title = "SMS Messaging (Safe Composer)",
                explanation = "SHAMILA AI does not request risky SEND_SMS/READ_SMS permissions. It opens Android's official Messages composer so you always review & send manually.",
                androidPermission = null,
                isGranted = true,
                isPolicyRestricted = true,
                supportNote = "Zero-permission safe intent active"
            )
        )

        items.add(
            PermissionItem(
                kind = PermissionKind.NOTIFICATION_ACCESS_SERVICE,
                title = "Notification Access",
                explanation = "Optional Android system toggle letting SHAMILA AI summarize recent notifications locally only when you ask.",
                isGranted = isNotificationListenerEnabled(),
                isSpecialSystemAccess = true,
                supportNote = "Configured in Android Notification Access settings"
            )
        )

        items.add(
            PermissionItem(
                kind = PermissionKind.ACCESSIBILITY_SERVICE,
                title = "Accessibility Service",
                explanation = "Optional navigation helper (Home, Back, Recents, Quick Settings) only when approved by you. Screen text reading is disabled.",
                isGranted = isAccessibilityServiceEnabled(),
                isSpecialSystemAccess = true,
                supportNote = "Configured in Android Accessibility settings"
            )
        )

        return items
    }

    fun isRuntimeGranted(permission: String): Boolean {
        return ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    }

    fun isNotificationListenerEnabled(): Boolean {
        if (ShamilaNotificationListenerService.isConnected.value) return true
        val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
            ?: return false
        val target = ComponentName(context, ShamilaNotificationListenerService::class.java).flattenToString()
        val shortTarget = ComponentName(context, ShamilaNotificationListenerService::class.java).flattenToShortString()
        return flat.split(":").any { it.equals(target, true) || it.equals(shortTarget, true) }
    }

    fun isAccessibilityServiceEnabled(): Boolean {
        if (ShamilaAccessibilityService.isConnected.value) return true
        val enabled = runCatching {
            Settings.Secure.getInt(context.contentResolver, Settings.Secure.ACCESSIBILITY_ENABLED)
        }.getOrDefault(0)
        if (enabled != 1) return false

        val expected = ComponentName(context, ShamilaAccessibilityService::class.java).flattenToString()
        val settingValue = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false

        val splitter = TextUtils.SimpleStringSplitter(':')
        splitter.setString(settingValue)
        while (splitter.hasNext()) {
            val component = splitter.next()
            if (component.equals(expected, ignoreCase = true)) return true
        }
        return false
    }
}
