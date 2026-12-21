package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Message
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AppScreen
import com.example.model.AssistantLanguage
import com.example.model.NotificationItem
import com.example.ui.components.CosmicBackdrop
import com.example.ui.components.MasterStopButton
import com.example.ui.components.ShamilaTopBar
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.CosmicOutline
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.DeepObsidian
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.NeonAmethyst
import com.example.ui.theme.PlasmaCyan
import com.example.ui.theme.RoseSpark
import com.example.ui.theme.RoyalPlum
import com.example.viewmodel.ShamilaUiState

@Composable
fun SettingsScreen(
    state: ShamilaUiState,
    recentNotifications: List<NotificationItem>,
    isNotificationListenerConnected: Boolean,
    isAccessibilityConnected: Boolean,
    onNavigate: (AppScreen) -> Unit,
    onSetLanguage: (AssistantLanguage) -> Unit,
    onSetVoiceOutput: (Boolean) -> Unit,
    onSetPushToTalk: (Boolean) -> Unit,
    onSetContinuousVoice: (Boolean) -> Unit,
    onSetSaveHistory: (Boolean) -> Unit,
    onSetSpeechRate: (Float) -> Unit,
    onSetVoicePitch: (Float) -> Unit,
    onClearNotifications: () -> Unit,
    onTriggerAccessibilityAction: (String) -> Unit,
    onOpenSettingsSection: (String) -> Unit,
    onOpenApp: (String) -> Unit,
    onMasterStop: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val grantedCount = state.permissions.count { it.isGranted }

    CosmicBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            ShamilaTopBar(
                title = "Settings & Controls",
                subtitle = "SHAMILA AI • Privacy & device hub",
                onBack = onBack,
                actions = {
                    MasterStopButton(onClick = onMasterStop)
                }
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Main navigation rows
                SettingsNavCard(
                    icon = Icons.Rounded.Key,
                    accent = if (state.hasApiKey) EmeraldPulse else AmberWarn,
                    title = "API Key Configuration",
                    subtitle = if (state.hasApiKey) "Saved: ${state.maskedApiKey ?: "Encrypted"}" else "Tap to add your Gemini API key",
                    badge = if (state.isKeyVerified) "VERIFIED" else if (state.hasApiKey) "SAVED" else "SETUP",
                    testTag = "settings_api_key_card",
                    onClick = { onNavigate(AppScreen.API_KEY) }
                )

                SettingsNavCard(
                    icon = Icons.Rounded.Shield,
                    accent = RoseSpark,
                    title = "Permissions Dashboard",
                    subtitle = "$grantedCount of ${state.permissions.size} permissions active",
                    testTag = "settings_permissions_card",
                    onClick = { onNavigate(AppScreen.PERMISSIONS) }
                )

                SettingsNavCard(
                    icon = Icons.Rounded.Message,
                    accent = EmeraldPulse,
                    title = "Messaging Assistant",
                    subtitle = "Find contacts, prepare WhatsApp & SMS drafts",
                    testTag = "settings_messaging_card",
                    onClick = { onNavigate(AppScreen.MESSAGING) }
                )

                SettingsNavCard(
                    icon = Icons.Rounded.History,
                    accent = PlasmaCyan,
                    title = "Conversation History",
                    subtitle = "Manage locally saved chats & privacy toggle",
                    testTag = "settings_history_card",
                    onClick = { onNavigate(AppScreen.HISTORY) }
                )

                // Voice & Language card
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = DeepObsidian,
                    border = BorderStroke(1.dp, CosmicOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, tint = NeonAmethyst)
                            Text("Voice & Language", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                        }

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(AssistantLanguage.entries) { lang ->
                                val selected = state.selectedLanguage == lang
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (selected) ElectricViolet.copy(alpha = 0.25f) else RoyalPlum,
                                    border = BorderStroke(1.dp, if (selected) ElectricViolet else CosmicOutline),
                                    modifier = Modifier.clickable { onSetLanguage(lang) }
                                ) {
                                    Text(
                                        text = "${lang.displayName} (${lang.nativeLabel})",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }

                        state.ttsNotice?.let { notice ->
                            Text(notice, style = MaterialTheme.typography.labelMedium, color = AmberWarn)
                        }

                        ToggleRow("Spoken AI Replies (TTS)", "Read responses aloud naturally", state.voiceOutputEnabled, onSetVoiceOutput)
                        ToggleRow("Push-to-Talk Mode", "Hold the mic button while speaking", state.pushToTalkMode, onSetPushToTalk)
                        ToggleRow("Active Conversation Loop", "Keep listening after Shamila finishes speaking (app open only)", state.continuousVoiceMode, onSetContinuousVoice)
                        ToggleRow("Save Conversation History", "Store chats locally with Room database", state.saveHistoryEnabled, onSetSaveHistory)

                        Column {
                            Text("Voice Speed: ${"%.2f".format(state.speechRate)}x", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Slider(
                                value = state.speechRate,
                                onValueChange = onSetSpeechRate,
                                valueRange = 0.75f..1.35f,
                                colors = SliderDefaults.colors(thumbColor = ElectricViolet, activeTrackColor = ElectricViolet)
                            )
                        }

                        Column {
                            Text("Voice Pitch: ${"%.2f".format(state.voicePitch)}x", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Slider(
                                value = state.voicePitch,
                                onValueChange = onSetVoicePitch,
                                valueRange = 0.85f..1.30f,
                                colors = SliderDefaults.colors(thumbColor = RoseSpark, activeTrackColor = RoseSpark)
                            )
                        }
                    }
                }

                // Notification Reader Panel
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = DeepObsidian,
                    border = BorderStroke(1.dp, CosmicOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = AmberWarn)
                                Text("Recent Notifications", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                            }
                            if (recentNotifications.isNotEmpty()) {
                                IconButton(onClick = onClearNotifications) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Clear buffer", tint = CrimsonAlert)
                                }
                            }
                        }

                        if (!isNotificationListenerConnected) {
                            Text(
                                text = "Notification Access is off. Enable it in Permissions Dashboard if you want SHAMILA AI to read recent notifications locally.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else if (recentNotifications.isEmpty()) {
                            Text(
                                text = "Connected — no recent notifications in the temporary local buffer.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            recentNotifications.take(5).forEach { notif ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = RoyalPlum,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text("${notif.appName} • ${notif.title}", style = MaterialTheme.typography.labelLarge, color = NeonAmethyst, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        if (notif.text.isNotBlank()) {
                                            Text(notif.text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onBackground, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Accessibility Global Controls
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = DeepObsidian,
                    border = BorderStroke(1.dp, CosmicOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.AccessibilityNew, contentDescription = null, tint = PlasmaCyan)
                                Text("Accessibility Controls", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                            }
                            StatusPill(
                                label = if (isAccessibilityConnected) "ACTIVE" else "OFF",
                                dotColor = if (isAccessibilityConnected) EmeraldPulse else AmberWarn
                            )
                        }
                        Text(
                            text = "User-approved global navigation only. Screen text reading is disabled for privacy.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val actions = listOf(
                                "home" to "Home",
                                "back" to "Back",
                                "recents" to "Recents",
                                "notifications" to "Shade",
                                "quick_settings" to "Quick Set.",
                                "lock_screen" to "Lock"
                            )
                            items(actions) { (id, label) ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = RoyalPlum,
                                    border = BorderStroke(1.dp, CosmicOutline),
                                    modifier = Modifier.clickable { onTriggerAccessibilityAction(id) }
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // System Settings Shortcuts
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = DeepObsidian,
                    border = BorderStroke(1.dp, CosmicOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Settings, contentDescription = null, tint = NeonAmethyst)
                            Text("Android System Screens", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                        }
                        val sections = listOf(
                            "wifi" to "Wi-Fi",
                            "bluetooth" to "Bluetooth",
                            "display" to "Display",
                            "sound" to "Sound",
                            "battery" to "Battery",
                            "location" to "Location",
                            "apps" to "Apps"
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(sections) { (key, label) ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = RoyalPlum,
                                    border = BorderStroke(1.dp, CosmicOutline),
                                    modifier = Modifier.clickable { onOpenSettingsSection(key) }
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Installed Apps Quick Launcher
                if (state.installedApps.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = DeepObsidian,
                        border = BorderStroke(1.dp, CosmicOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Apps, contentDescription = null, tint = EmeraldPulse)
                                Text("Installed Apps", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(state.installedApps.take(18), key = { it.second }) { (label, _) ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = RoyalPlum,
                                        border = BorderStroke(1.dp, CosmicOutline),
                                        modifier = Modifier.clickable { onOpenApp(label) }
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onBackground,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun SettingsNavCard(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    badge: String? = null,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = DeepObsidian,
        border = BorderStroke(1.dp, CosmicOutline),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = RoyalPlum,
                modifier = Modifier.size(44.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.padding(10.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (badge != null) {
                StatusPill(label = badge, dotColor = accent)
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onBackground)
            Text(subtitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
