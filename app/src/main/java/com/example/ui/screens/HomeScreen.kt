package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Message
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AppScreen
import com.example.model.AssistantLanguage
import com.example.model.VoiceStatus
import com.example.ui.components.CosmicBackdrop
import com.example.ui.components.GlowingMicButton
import com.example.ui.components.MasterStopButton
import com.example.ui.components.ShamilaAnimatedAvatar
import com.example.ui.components.StatusPill
import com.example.ui.components.VoiceWaveformVisualizer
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

private data class DeviceShortcut(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val accent: Color,
    val active: Boolean = false
)

@Composable
fun HomeScreen(
    state: ShamilaUiState,
    onSelectLanguage: (AssistantLanguage) -> Unit,
    onMicTap: () -> Unit,
    onMicPressStart: () -> Unit,
    onMicPressEnd: () -> Unit,
    onToggleMute: () -> Unit,
    onMasterStop: () -> Unit,
    onSendText: (String) -> Unit,
    onToggleFlashlight: () -> Unit,
    onOpenCamera: () -> Unit,
    onOpenAndroidSettings: () -> Unit,
    onCheckBattery: () -> Unit,
    onCheckNetwork: () -> Unit,
    onNavigate: (AppScreen) -> Unit
) {
    var textDraft by remember { mutableStateOf("") }

    val statusLabel = when {
        !state.hasApiKey -> "API KEY REQUIRED"
        state.voiceStatus == VoiceStatus.LISTENING -> "LISTENING..."
        state.voiceStatus == VoiceStatus.PROCESSING -> "THINKING..."
        state.voiceStatus == VoiceStatus.SPEAKING -> "SPEAKING"
        state.isMicMuted -> "MIC MUTED"
        state.voiceStatus == VoiceStatus.ERROR -> "VOICE PAUSED"
        else -> "READY"
    }
    val statusDot = when {
        !state.hasApiKey -> AmberWarn
        state.voiceStatus == VoiceStatus.LISTENING -> PlasmaCyan
        state.voiceStatus == VoiceStatus.SPEAKING -> RoseSpark
        state.voiceStatus == VoiceStatus.PROCESSING -> NeonAmethyst
        state.isMicMuted -> Color(0xFF64748B)
        state.voiceStatus == VoiceStatus.ERROR -> CrimsonAlert
        else -> EmeraldPulse
    }

    val shortcuts = remember(state.deviceStatus) {
        val dev = state.deviceStatus
        listOf(
            DeviceShortcut(
                id = "flashlight",
                label = if (dev.isFlashlightOn) "Torch On" else "Flashlight",
                icon = if (dev.isFlashlightOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                accent = if (dev.isFlashlightOn) AmberWarn else NeonAmethyst,
                active = dev.isFlashlightOn
            ),
            DeviceShortcut(
                id = "camera",
                label = "Camera",
                icon = Icons.Rounded.CameraAlt,
                accent = PlasmaCyan
            ),
            DeviceShortcut(
                id = "messaging",
                label = "WhatsApp",
                icon = Icons.Rounded.Message,
                accent = EmeraldPulse
            ),
            DeviceShortcut(
                id = "battery",
                label = if (dev.batteryPercent >= 0) "${dev.batteryPercent}%" else "Battery",
                icon = if (dev.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                accent = if (dev.isCharging) EmeraldPulse else NeonAmethyst
            ),
            DeviceShortcut(
                id = "network",
                label = if (dev.isConnected) "Online" else "Offline",
                icon = if (dev.isConnected) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                accent = if (dev.isConnected) PlasmaCyan else CrimsonAlert
            ),
            DeviceShortcut(
                id = "permissions",
                label = "Permissions",
                icon = Icons.Rounded.Shield,
                accent = RoseSpark
            ),
            DeviceShortcut(
                id = "notifications",
                label = "Alerts",
                icon = Icons.Rounded.NotificationsActive,
                accent = AmberWarn
            ),
            DeviceShortcut(
                id = "android_settings",
                label = "Phone Set.",
                icon = Icons.Rounded.Settings,
                accent = NeonAmethyst
            )
        )
    }

    CosmicBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            // Top bar: identity, live status pill, Master Stop, Settings icon
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "SHAMILA AI",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    StatusPill(
                        label = statusLabel,
                        dotColor = statusDot,
                        onClick = {
                            if (!state.hasApiKey) onNavigate(AppScreen.API_KEY)
                            else onNavigate(AppScreen.SETTINGS)
                        }
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    MasterStopButton(onClick = onMasterStop)
                    IconButton(
                        onClick = { onNavigate(AppScreen.SETTINGS) },
                        modifier = Modifier.testTag("home_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Settings",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }

            // Main scrollable body
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Missing API key call-to-action banner
                AnimatedVisibility(visible = !state.hasApiKey) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = RoyalPlum,
                        border = BorderStroke(1.dp, AmberWarn.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                            .clickable { onNavigate(AppScreen.API_KEY) }
                            .testTag("setup_api_key_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.Key, contentDescription = null, tint = AmberWarn)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Configure Gemini API Key",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = "Tap to securely save your own API key and activate SHAMILA AI.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Animated AI Avatar
                ShamilaAnimatedAvatar(
                    voiceStatus = state.voiceStatus,
                    rmsLevel = state.rmsLevel,
                    size = 196.dp
                )

                // Live listening / transcript indicator
                Text(
                    text = when {
                        state.partialTranscript.isNotBlank() -> state.partialTranscript
                        state.voiceStatus == VoiceStatus.LISTENING -> "Listening... speak in Urdu, Roman Urdu, or English"
                        state.voiceStatus == VoiceStatus.PROCESSING -> "Thinking about your request..."
                        state.voiceStatus == VoiceStatus.SPEAKING -> "SHAMILA AI is speaking..."
                        state.isMicMuted -> "Microphone is muted"
                        state.pushToTalkMode -> "Hold the mic button to speak (Push-to-Talk)"
                        else -> "Tap the mic or type below"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = when (state.voiceStatus) {
                        VoiceStatus.LISTENING -> PlasmaCyan
                        VoiceStatus.SPEAKING -> RoseSpark
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )

                // Voice waveform animation
                VoiceWaveformVisualizer(
                    voiceStatus = state.voiceStatus,
                    rmsLevel = state.rmsLevel,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp)
                )

                Spacer(modifier = Modifier.height(6.dp))

                // Language switcher pills
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                ) {
                    AssistantLanguage.entries.forEach { lang ->
                        val selected = state.selectedLanguage == lang
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) ElectricViolet.copy(alpha = 0.25f) else DeepObsidian,
                            border = BorderStroke(
                                1.dp,
                                if (selected) ElectricViolet else CosmicOutline
                            ),
                            modifier = Modifier
                                .clickable { onSelectLanguage(lang) }
                                .testTag("lang_chip_${lang.name.lowercase()}")
                        ) {
                            Text(
                                text = lang.nativeLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Assistant response area card
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = DeepObsidian.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, CosmicOutline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigate(AppScreen.CHAT) }
                        .testTag("assistant_response_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "SHAMILA RESPONSE",
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonAmethyst
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.Chat,
                                    contentDescription = null,
                                    tint = PlasmaCyan,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Full Chat",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = PlasmaCyan
                                )
                            }
                        }
                        Text(
                            text = state.lastAssistantText.ifBlank {
                                if (state.hasApiKey) {
                                    "Assalam-o-Alaikum! Main SHAMILA AI hoon. Aap mujhse Urdu, Roman Urdu ya English mein baat kar sakte hain."
                                } else {
                                    "Add your Gemini API key in setup to start voice and text conversations with SHAMILA AI."
                                }
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Device control shortcuts
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "DEVICE SHORTCUTS",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "History",
                        style = MaterialTheme.typography.labelMedium,
                        color = NeonAmethyst,
                        modifier = Modifier
                            .clickable { onNavigate(AppScreen.HISTORY) }
                            .padding(vertical = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(end = 4.dp)
                ) {
                    items(shortcuts, key = { it.id }) { shortcut ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (shortcut.active) shortcut.accent.copy(alpha = 0.2f) else RoyalPlum,
                            border = BorderStroke(
                                1.dp,
                                if (shortcut.active) shortcut.accent else CosmicOutline
                            ),
                            modifier = Modifier
                                .width(84.dp)
                                .clickable {
                                    when (shortcut.id) {
                                        "flashlight" -> onToggleFlashlight()
                                        "camera" -> onOpenCamera()
                                        "messaging" -> onNavigate(AppScreen.MESSAGING)
                                        "battery" -> onCheckBattery()
                                        "network" -> onCheckNetwork()
                                        "permissions" -> onNavigate(AppScreen.PERMISSIONS)
                                        "notifications" -> onNavigate(AppScreen.SETTINGS)
                                        "android_settings" -> onOpenAndroidSettings()
                                    }
                                }
                                .testTag("shortcut_${shortcut.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = shortcut.icon,
                                    contentDescription = shortcut.label,
                                    tint = shortcut.accent,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = shortcut.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
            }

            // Bottom Voice + Text Command Dock
            Surface(
                color = DeepObsidian.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, CosmicOutline.copy(alpha = 0.7f)),
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Glowing Mic + Mute + Chat + History row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        IconButton(
                            onClick = onToggleMute,
                            modifier = Modifier.testTag("home_mute_button")
                        ) {
                            Icon(
                                imageVector = if (state.isMicMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                                contentDescription = if (state.isMicMuted) "Unmute microphone" else "Mute microphone",
                                tint = if (state.isMicMuted) CrimsonAlert else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        GlowingMicButton(
                            voiceStatus = state.voiceStatus,
                            isMuted = state.isMicMuted,
                            pushToTalkMode = state.pushToTalkMode,
                            onTap = onMicTap,
                            onPressStart = onMicPressStart,
                            onPressEnd = onMicPressEnd
                        )

                        IconButton(
                            onClick = { onNavigate(AppScreen.HISTORY) },
                            modifier = Modifier.testTag("home_history_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = "Conversation History",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Text input row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = textDraft,
                            onValueChange = { textDraft = it },
                            placeholder = {
                                Text(
                                    "Ask SHAMILA in Urdu, Roman Urdu, or English...",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(999.dp),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = {
                                if (textDraft.isNotBlank()) {
                                    onSendText(textDraft)
                                    textDraft = ""
                                }
                            }),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ElectricViolet,
                                unfocusedBorderColor = CosmicOutline,
                                focusedContainerColor = RoyalPlum,
                                unfocusedContainerColor = RoyalPlum,
                                focusedTextColor = MaterialTheme.colorScheme.onBackground,
                                unfocusedTextColor = MaterialTheme.colorScheme.onBackground
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_text_input")
                        )

                        Surface(
                            shape = CircleShape,
                            color = ElectricViolet,
                            modifier = Modifier
                                .size(50.dp)
                                .clickable {
                                    if (textDraft.isNotBlank()) {
                                        onSendText(textDraft)
                                        textDraft = ""
                                    }
                                }
                                .testTag("home_send_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = "Send message",
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
