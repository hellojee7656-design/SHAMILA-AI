package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.AppScreen
import com.example.model.PermissionItem
import com.example.model.PermissionKind
import com.example.model.VoiceStatus
import com.example.ui.components.ApprovalActionDialog
import com.example.ui.screens.ApiKeySetupScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MessagingScreen
import com.example.ui.screens.OnboardingPermissionsScreen
import com.example.ui.screens.PermissionsDashboardScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.DeepObsidian
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.ShamilaTheme
import com.example.viewmodel.ShamilaViewModel
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    private val viewModel: ShamilaViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ShamilaTheme {
                ShamilaAppRoot(viewModel = viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onAppResumed()
    }

    override fun onPause() {
        super.onPause()
        viewModel.onAppPaused()
    }
}

@Composable
private fun ShamilaAppRoot(viewModel: ShamilaViewModel) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val sessions by viewModel.sessions.collectAsStateWithLifecycle()
    val notifications by viewModel.recentNotifications.collectAsStateWithLifecycle()
    val isNotifConnected by viewModel.isNotificationListenerConnected.collectAsStateWithLifecycle()
    val isAccessibilityConnected by viewModel.isAccessibilityConnected.collectAsStateWithLifecycle()

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshSystemState()
    }

    val micForVoiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.refreshSystemState()
        if (granted) {
            viewModel.startVoiceListening()
        }
    }

    val requestPermissionItem: (PermissionItem) -> Unit = { item ->
        when {
            item.kind == PermissionKind.NOTIFICATION_ACCESS_SERVICE -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1) {
                    runCatching {
                        context.startActivity(
                            Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                } else {
                    viewModel.openSettingsScreen("general")
                }
            }
            item.kind == PermissionKind.ACCESSIBILITY_SERVICE -> {
                viewModel.openSettingsScreen("accessibility")
            }
            !item.androidPermission.isNullOrBlank() -> {
                permissionLauncher.launch(item.androidPermission)
            }
        }
    }

    val handleMicTap: () -> Unit = {
        when (state.voiceStatus) {
            VoiceStatus.LISTENING -> viewModel.stopVoiceListening()
            VoiceStatus.SPEAKING -> viewModel.stopSpeaking()
            else -> {
                val hasMic = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                if (hasMic) {
                    viewModel.startVoiceListening()
                } else {
                    micForVoiceLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            }
        }
    }

    LaunchedEffect(state.toastMessage) {
        if (state.toastMessage != null) {
            delay(3200)
            viewModel.dismissToast()
        }
    }

    LaunchedEffect(state.lastError) {
        if (state.lastError != null) {
            delay(5000)
            viewModel.dismissError()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (state.currentScreen) {
            AppScreen.ONBOARDING_PERMISSIONS -> {
                OnboardingPermissionsScreen(
                    permissions = state.permissions,
                    onRequestPermission = requestPermissionItem,
                    onContinue = viewModel::completeOnboarding
                )
            }
            AppScreen.HOME -> {
                HomeScreen(
                    state = state,
                    onSelectLanguage = viewModel::setLanguage,
                    onMicTap = handleMicTap,
                    onMicPressStart = {
                        val hasMic = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasMic) viewModel.startVoiceListening()
                        else micForVoiceLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    },
                    onMicPressEnd = { viewModel.stopVoiceListening() },
                    onToggleMute = viewModel::toggleMicMute,
                    onMasterStop = viewModel::masterStop,
                    onSendText = { text -> viewModel.sendMessage(text, fromVoice = false) },
                    onToggleFlashlight = viewModel::toggleFlashlight,
                    onOpenCamera = viewModel::openCamera,
                    onOpenAndroidSettings = { viewModel.openSettingsScreen("general") },
                    onCheckBattery = {
                        viewModel.refreshSystemState()
                        if (state.hasApiKey) {
                            viewModel.sendMessage("Check my battery status", fromVoice = false)
                        } else {
                            viewModel.openSettingsScreen("battery")
                        }
                    },
                    onCheckNetwork = {
                        viewModel.refreshSystemState()
                        if (state.hasApiKey) {
                            viewModel.sendMessage("Check my network connectivity", fromVoice = false)
                        } else {
                            viewModel.openSettingsScreen("wifi")
                        }
                    },
                    onNavigate = viewModel::navigateTo
                )
            }
            AppScreen.CHAT -> {
                ChatScreen(
                    state = state,
                    onSendMessage = { viewModel.sendMessage(it, fromVoice = false) },
                    onMicTap = handleMicTap,
                    onToggleMute = viewModel::toggleMicMute,
                    onMasterStop = viewModel::masterStop,
                    onNewChat = viewModel::startNewConversation,
                    onBack = viewModel::navigateBack
                )
            }
            AppScreen.PERMISSIONS -> {
                PermissionsDashboardScreen(
                    permissions = state.permissions,
                    onRequestPermission = requestPermissionItem,
                    onOpenAppSettings = { viewModel.openSettingsScreen("app_details") },
                    onRefresh = viewModel::refreshSystemState,
                    onBack = viewModel::navigateBack
                )
            }
            AppScreen.API_KEY -> {
                ApiKeySetupScreen(
                    state = state,
                    onSaveKey = viewModel::saveApiKey,
                    onTestKey = viewModel::testApiKey,
                    onDeleteKey = viewModel::deleteApiKey,
                    onSelectModel = viewModel::selectModel,
                    onContinueToHome = { viewModel.navigateTo(AppScreen.HOME) },
                    onBack = viewModel::navigateBack
                )
            }
            AppScreen.HISTORY -> {
                HistoryScreen(
                    sessions = sessions,
                    saveHistoryEnabled = state.saveHistoryEnabled,
                    onToggleSaveHistory = viewModel::setSaveHistoryEnabled,
                    onOpenSession = { id ->
                        viewModel.selectSession(id)
                        viewModel.navigateTo(AppScreen.CHAT)
                    },
                    onDeleteSession = viewModel::deleteSession,
                    onClearAll = viewModel::clearAllHistory,
                    onBack = viewModel::navigateBack
                )
            }
            AppScreen.MESSAGING -> {
                val hasContacts = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.READ_CONTACTS
                ) == PackageManager.PERMISSION_GRANTED
                MessagingScreen(
                    state = state,
                    hasContactsPermission = hasContacts,
                    onRequestContactsPermission = {
                        permissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                    },
                    onSearchContacts = viewModel::searchContacts,
                    onPrepareWhatsApp = viewModel::requestWhatsAppDraft,
                    onPrepareSms = viewModel::requestSmsDraft,
                    onDial = viewModel::requestDialer,
                    onBack = viewModel::navigateBack
                )
            }
            AppScreen.SETTINGS -> {
                SettingsScreen(
                    state = state,
                    recentNotifications = notifications,
                    isNotificationListenerConnected = isNotifConnected,
                    isAccessibilityConnected = isAccessibilityConnected,
                    onNavigate = viewModel::navigateTo,
                    onSetLanguage = viewModel::setLanguage,
                    onSetVoiceOutput = viewModel::setVoiceOutputEnabled,
                    onSetPushToTalk = viewModel::setPushToTalkMode,
                    onSetContinuousVoice = viewModel::setContinuousVoiceMode,
                    onSetSaveHistory = viewModel::setSaveHistoryEnabled,
                    onSetSpeechRate = viewModel::setSpeechRate,
                    onSetVoicePitch = viewModel::setVoicePitch,
                    onClearNotifications = viewModel::clearNotificationsBuffer,
                    onTriggerAccessibilityAction = viewModel::requestAccessibilityAction,
                    onOpenSettingsSection = viewModel::openSettingsScreen,
                    onOpenApp = viewModel::openAppByQuery,
                    onMasterStop = viewModel::masterStop,
                    onBack = viewModel::navigateBack
                )
            }
        }

        // Floating toast / error feedback banner
        val activeError = state.lastError
        val activeToast = state.toastMessage
        AnimatedVisibility(
            visible = activeError != null || activeToast != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 62.dp)
        ) {
            val isErr = activeError != null
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isErr) CrimsonContainer else DeepObsidian,
                border = BorderStroke(1.dp, if (isErr) CrimsonAlert else ElectricViolet),
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (isErr) Icons.Rounded.ErrorOutline else Icons.Rounded.Info,
                        contentDescription = null,
                        tint = if (isErr) CrimsonAlert else ElectricViolet
                    )
                    Text(
                        text = activeError ?: activeToast.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            if (isErr) viewModel.dismissError() else viewModel.dismissToast()
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Dismiss",
                            tint = Color.White
                        )
                    }
                }
            }
        }

        // Explicit user approval dialog for WhatsApp, SMS, Dialer, Accessibility actions
        state.pendingApprovalAction?.let { action ->
            ApprovalActionDialog(
                action = action,
                onApprove = viewModel::approvePendingAction,
                onCancel = viewModel::dismissPendingAction
            )
        }
    }
}
