package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ShamilaApplication
import com.example.data.AppPreferences
import com.example.model.ApiTestState
import com.example.model.AppScreen
import com.example.model.AssistantLanguage
import com.example.model.ChatMessage
import com.example.model.ContactMatch
import com.example.model.ConversationSession
import com.example.model.DeviceStatus
import com.example.model.MessageRole
import com.example.model.NotificationItem
import com.example.model.PendingAction
import com.example.model.PermissionItem
import com.example.model.VoiceStatus
import com.example.service.ShamilaAccessibilityService
import com.example.service.ShamilaNotificationListenerService
import com.example.system.VoiceManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ShamilaUiState(
    val currentScreen: AppScreen = AppScreen.HOME,
    val backStack: List<AppScreen> = emptyList(),
    val onboardingCompleted: Boolean = false,
    val hasApiKey: Boolean = false,
    val maskedApiKey: String? = null,
    val isKeyVerified: Boolean = false,
    val keyUpdatedAt: Long = 0L,
    val apiTestState: ApiTestState = ApiTestState.Idle,
    val selectedModel: String = AppPreferences.DEFAULT_MODEL,
    val selectedLanguage: AssistantLanguage = AssistantLanguage.AUTO,
    val voiceOutputEnabled: Boolean = true,
    val pushToTalkMode: Boolean = false,
    val continuousVoiceMode: Boolean = false,
    val saveHistoryEnabled: Boolean = true,
    val speechRate: Float = 1.0f,
    val voicePitch: Float = 1.08f,
    val isMicMuted: Boolean = false,
    val voiceStatus: VoiceStatus = VoiceStatus.IDLE,
    val isProcessingRequest: Boolean = false,
    val partialTranscript: String = "",
    val rmsLevel: Float = 0f,
    val activeSessionId: Long? = null,
    val messages: List<ChatMessage> = emptyList(),
    val lastAssistantText: String = "",
    val lastError: String? = null,
    val toastMessage: String? = null,
    val deviceStatus: DeviceStatus = DeviceStatus(),
    val permissions: List<PermissionItem> = emptyList(),
    val pendingApprovalAction: PendingAction? = null,
    val contactSearchQuery: String = "",
    val contactResults: List<ContactMatch> = emptyList(),
    val contactError: String? = null,
    val installedApps: List<Pair<String, String>> = emptyList(),
    val ttsNotice: String? = null
)

class ShamilaViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as ShamilaApplication
    private val keyVault = app.keyVault
    private val prefs = app.preferences
    private val gemini = app.geminiClient
    private val historyRepo = app.historyRepository
    private val deviceController = app.deviceController
    private val messagingAssistant = app.messagingAssistant
    private val permissionManager = app.permissionManager

    private val _uiState = MutableStateFlow(
        ShamilaUiState(
            currentScreen = if (prefs.onboardingCompleted) AppScreen.HOME else AppScreen.ONBOARDING_PERMISSIONS,
            onboardingCompleted = prefs.onboardingCompleted,
            hasApiKey = keyVault.hasApiKey(),
            maskedApiKey = keyVault.getMaskedKey(),
            isKeyVerified = keyVault.isConnectionVerified(),
            keyUpdatedAt = keyVault.getUpdatedAt(),
            selectedModel = prefs.selectedModel,
            selectedLanguage = prefs.selectedLanguage,
            voiceOutputEnabled = prefs.voiceOutputEnabled,
            pushToTalkMode = prefs.pushToTalkMode,
            continuousVoiceMode = prefs.continuousVoiceMode,
            saveHistoryEnabled = prefs.saveHistoryEnabled,
            speechRate = prefs.speechRate,
            voicePitch = prefs.voicePitch,
            deviceStatus = deviceController.getDeviceStatus(),
            permissions = permissionManager.loadPermissionItems()
        )
    )
    val uiState: StateFlow<ShamilaUiState> = _uiState.asStateFlow()

    val sessions: StateFlow<List<ConversationSession>> = historyRepo.sessions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentNotifications: StateFlow<List<NotificationItem>> =
        ShamilaNotificationListenerService.notifications

    val isNotificationListenerConnected: StateFlow<Boolean> =
        ShamilaNotificationListenerService.isConnected

    val isAccessibilityConnected: StateFlow<Boolean> =
        ShamilaAccessibilityService.isConnected

    private var activeAiJob: Job? = null
    private var messageObserverJob: Job? = null
    private var isAppActive = true

    private val voiceManager = VoiceManager(
        context = app,
        onSpeechResult = { transcript ->
            _uiState.update { it.copy(partialTranscript = "", voiceStatus = VoiceStatus.IDLE) }
            sendMessage(transcript, fromVoice = true)
        },
        onSpeechError = { error ->
            _uiState.update {
                it.copy(
                    voiceStatus = if (it.isMicMuted) VoiceStatus.MUTED else VoiceStatus.ERROR,
                    lastError = error,
                    partialTranscript = ""
                )
            }
        },
        onSpeakingFinished = {
            _uiState.update {
                it.copy(
                    voiceStatus = when {
                        it.isMicMuted -> VoiceStatus.MUTED
                        it.isProcessingRequest -> VoiceStatus.PROCESSING
                        else -> VoiceStatus.IDLE
                    }
                )
            }
            val state = _uiState.value
            if (isAppActive && state.continuousVoiceMode && !state.pushToTalkMode && !state.isMicMuted && state.hasApiKey) {
                startVoiceListening()
            }
        }
    )

    init {
        observeVoiceFlows()
        observeTorchState()
        refreshInstalledApps()
        loadInitialSession()
    }

    private fun observeVoiceFlows() {
        viewModelScope.launch {
            voiceManager.isListening.collect { listening ->
                _uiState.update { current ->
                    val nextStatus = when {
                        listening -> VoiceStatus.LISTENING
                        current.isProcessingRequest -> VoiceStatus.PROCESSING
                        voiceManager.isSpeaking.value -> VoiceStatus.SPEAKING
                        current.isMicMuted -> VoiceStatus.MUTED
                        else -> VoiceStatus.IDLE
                    }
                    current.copy(voiceStatus = nextStatus)
                }
            }
        }
        viewModelScope.launch {
            voiceManager.isSpeaking.collect { speaking ->
                _uiState.update { current ->
                    val nextStatus = when {
                        speaking -> VoiceStatus.SPEAKING
                        voiceManager.isListening.value -> VoiceStatus.LISTENING
                        current.isProcessingRequest -> VoiceStatus.PROCESSING
                        current.isMicMuted -> VoiceStatus.MUTED
                        else -> VoiceStatus.IDLE
                    }
                    current.copy(voiceStatus = nextStatus)
                }
            }
        }
        viewModelScope.launch {
            voiceManager.partialTranscript.collect { partial ->
                _uiState.update { it.copy(partialTranscript = partial) }
            }
        }
        viewModelScope.launch {
            voiceManager.rmsLevel.collect { rms ->
                _uiState.update { it.copy(rmsLevel = rms) }
            }
        }
        viewModelScope.launch {
            voiceManager.ttsNotice.collect { notice ->
                _uiState.update { it.copy(ttsNotice = notice) }
            }
        }
    }

    private fun observeTorchState() {
        viewModelScope.launch {
            deviceController.isFlashlightOn.collect { on ->
                _uiState.update {
                    it.copy(deviceStatus = it.deviceStatus.copy(isFlashlightOn = on))
                }
            }
        }
    }

    private fun loadInitialSession() {
        viewModelScope.launch {
            historyRepo.sessions.collect { existing ->
                if (_uiState.value.activeSessionId == null && existing.isNotEmpty() && prefs.saveHistoryEnabled) {
                    selectSession(existing.first().id)
                }
            }
        }
    }

    fun onAppResumed() {
        isAppActive = true
        refreshSystemState()
    }

    fun onAppPaused() {
        isAppActive = false
        if (voiceManager.isListening.value) {
            voiceManager.cancelListening()
        }
    }

    fun refreshSystemState() {
        _uiState.update {
            it.copy(
                deviceStatus = deviceController.getDeviceStatus(),
                permissions = permissionManager.loadPermissionItems()
            )
        }
    }

    fun refreshInstalledApps() {
        viewModelScope.launch {
            val apps = deviceController.getInstalledLauncherApps()
            _uiState.update { it.copy(installedApps = apps) }
        }
    }

    // --- Navigation ---
    fun navigateTo(screen: AppScreen) {
        val current = _uiState.value.currentScreen
        if (current == screen) return
        _uiState.update {
            val nextStack = if (screen == AppScreen.HOME) emptyList() else it.backStack + current
            it.copy(currentScreen = screen, backStack = nextStack, lastError = null)
        }
        if (screen == AppScreen.PERMISSIONS || screen == AppScreen.HOME || screen == AppScreen.SETTINGS) {
            refreshSystemState()
        }
    }

    fun navigateBack() {
        _uiState.update { state ->
            val previous = state.backStack.lastOrNull() ?: AppScreen.HOME
            val remaining = if (state.backStack.isNotEmpty()) state.backStack.dropLast(1) else emptyList()
            state.copy(currentScreen = previous, backStack = remaining)
        }
    }

    fun completeOnboarding() {
        prefs.onboardingCompleted = true
        _uiState.update {
            it.copy(
                onboardingCompleted = true,
                currentScreen = if (it.hasApiKey) AppScreen.HOME else AppScreen.API_KEY,
                backStack = emptyList()
            )
        }
    }

    // --- API Key Vault & Testing ---
    fun saveApiKey(rawKey: String) {
        val result = keyVault.saveApiKey(rawKey)
        result.onSuccess { masked ->
            keyVault.setConnectionVerified(false)
            _uiState.update {
                it.copy(
                    hasApiKey = true,
                    maskedApiKey = masked,
                    isKeyVerified = false,
                    keyUpdatedAt = keyVault.getUpdatedAt(),
                    apiTestState = ApiTestState.Idle,
                    toastMessage = "API key encrypted & saved locally.",
                    lastError = null
                )
            }
        }.onFailure { err ->
            _uiState.update {
                it.copy(apiTestState = ApiTestState.Error(err.message ?: "Invalid API key."))
            }
        }
    }

    fun testApiKey(candidateKey: String? = null) {
        val keyToTest = candidateKey?.takeIf { it.isNotBlank() } ?: keyVault.getApiKeyOrNull()
        if (keyToTest.isNullOrBlank()) {
            _uiState.update {
                it.copy(apiTestState = ApiTestState.Error("Please enter or save a Gemini API key first."))
            }
            return
        }
        val model = _uiState.value.selectedModel
        _uiState.update { it.copy(apiTestState = ApiTestState.Testing) }
        viewModelScope.launch {
            val result = gemini.testConnection(keyToTest, model)
            result.onSuccess { msg ->
                val isSavedKeyMatch = candidateKey.isNullOrBlank() || candidateKey.trim() == keyVault.getApiKeyOrNull()
                if (isSavedKeyMatch && keyVault.hasApiKey()) {
                    keyVault.setConnectionVerified(true)
                }
                _uiState.update {
                    it.copy(
                        isKeyVerified = if (isSavedKeyMatch) true else it.isKeyVerified,
                        apiTestState = ApiTestState.Success(msg, model),
                        toastMessage = "Gemini connection verified!"
                    )
                }
            }.onFailure { err ->
                if (candidateKey.isNullOrBlank()) {
                    keyVault.setConnectionVerified(false)
                }
                _uiState.update {
                    it.copy(
                        isKeyVerified = if (candidateKey.isNullOrBlank()) false else it.isKeyVerified,
                        apiTestState = ApiTestState.Error(err.message ?: "Connection failed.")
                    )
                }
            }
        }
    }

    fun deleteApiKey() {
        masterStop()
        keyVault.deleteApiKey()
        _uiState.update {
            it.copy(
                hasApiKey = false,
                maskedApiKey = null,
                isKeyVerified = false,
                keyUpdatedAt = 0L,
                apiTestState = ApiTestState.Idle,
                toastMessage = "API key deleted from device."
            )
        }
    }

    fun selectModel(model: String) {
        prefs.selectedModel = model
        _uiState.update {
            it.copy(selectedModel = model, apiTestState = ApiTestState.Idle)
        }
    }

    // --- Preferences ---
    fun setLanguage(language: AssistantLanguage) {
        prefs.selectedLanguage = language
        _uiState.update { it.copy(selectedLanguage = language) }
    }

    fun setVoiceOutputEnabled(enabled: Boolean) {
        prefs.voiceOutputEnabled = enabled
        if (!enabled) voiceManager.stopSpeaking()
        _uiState.update { it.copy(voiceOutputEnabled = enabled) }
    }

    fun setPushToTalkMode(enabled: Boolean) {
        prefs.pushToTalkMode = enabled
        if (enabled) {
            prefs.continuousVoiceMode = false
        }
        _uiState.update {
            it.copy(
                pushToTalkMode = enabled,
                continuousVoiceMode = if (enabled) false else it.continuousVoiceMode
            )
        }
    }

    fun setContinuousVoiceMode(enabled: Boolean) {
        prefs.continuousVoiceMode = enabled
        if (enabled) {
            prefs.pushToTalkMode = false
        }
        _uiState.update {
            it.copy(
                continuousVoiceMode = enabled,
                pushToTalkMode = if (enabled) false else it.pushToTalkMode
            )
        }
    }

    fun setSaveHistoryEnabled(enabled: Boolean) {
        prefs.saveHistoryEnabled = enabled
        _uiState.update { it.copy(saveHistoryEnabled = enabled) }
    }

    fun setSpeechRate(rate: Float) {
        prefs.speechRate = rate
        _uiState.update { it.copy(speechRate = rate) }
    }

    fun setVoicePitch(pitch: Float) {
        prefs.voicePitch = pitch
        _uiState.update { it.copy(voicePitch = pitch) }
    }

    // --- Voice Control ---
    fun toggleMicMute() {
        val nextMuted = !_uiState.value.isMicMuted
        if (nextMuted) {
            voiceManager.cancelListening()
        }
        _uiState.update {
            it.copy(
                isMicMuted = nextMuted,
                voiceStatus = if (nextMuted) VoiceStatus.MUTED else VoiceStatus.IDLE
            )
        }
    }

    fun startVoiceListening() {
        val state = _uiState.value
        if (!state.hasApiKey) {
            _uiState.update {
                it.copy(
                    lastError = "Configure your Gemini API key first to activate SHAMILA AI.",
                    currentScreen = AppScreen.API_KEY,
                    backStack = it.backStack + it.currentScreen
                )
            }
            return
        }
        if (state.isMicMuted) {
            _uiState.update { it.copy(lastError = "Microphone is muted. Unmute to talk.") }
            return
        }
        if (!permissionManager.isRuntimeGranted(android.Manifest.permission.RECORD_AUDIO)) {
            _uiState.update {
                it.copy(lastError = "Microphone permission is required for voice input.")
            }
            return
        }
        _uiState.update { it.copy(lastError = null) }
        voiceManager.startListening(state.selectedLanguage)
    }

    fun stopVoiceListening() {
        voiceManager.stopListening()
    }

    fun stopSpeaking() {
        voiceManager.stopSpeaking()
    }

    fun masterStop() {
        activeAiJob?.cancel()
        activeAiJob = null
        voiceManager.masterStop()
        _uiState.update {
            it.copy(
                isProcessingRequest = false,
                partialTranscript = "",
                rmsLevel = 0f,
                pendingApprovalAction = null,
                voiceStatus = if (it.isMicMuted) VoiceStatus.MUTED else VoiceStatus.IDLE,
                toastMessage = "Master Stop activated. All voice & AI activity halted."
            )
        }
    }

    // --- Chat & AI Generation ---
    fun startNewConversation() {
        messageObserverJob?.cancel()
        _uiState.update {
            it.copy(
                activeSessionId = null,
                messages = emptyList(),
                lastAssistantText = "",
                lastError = null
            )
        }
    }

    fun selectSession(sessionId: Long) {
        messageObserverJob?.cancel()
        _uiState.update { it.copy(activeSessionId = sessionId, lastError = null) }
        messageObserverJob = viewModelScope.launch {
            historyRepo.observeMessages(sessionId).collect { list ->
                val lastAi = list.lastOrNull { it.role == MessageRole.ASSISTANT }?.text.orEmpty()
                _uiState.update { it.copy(messages = list, lastAssistantText = lastAi) }
            }
        }
    }

    fun deleteSession(sessionId: Long) {
        viewModelScope.launch {
            historyRepo.deleteSession(sessionId)
            if (_uiState.value.activeSessionId == sessionId) {
                startNewConversation()
            }
            _uiState.update { it.copy(toastMessage = "Conversation deleted.") }
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            historyRepo.deleteAllSessions()
            startNewConversation()
            _uiState.update { it.copy(toastMessage = "All conversation history cleared.") }
        }
    }

    fun sendMessage(rawText: String, fromVoice: Boolean = false) {
        val text = rawText.trim()
        if (text.isBlank()) return

        val state = _uiState.value
        val apiKey = keyVault.getApiKeyOrNull()
        if (apiKey.isNullOrBlank()) {
            _uiState.update {
                it.copy(
                    lastError = "Please add your Google Gemini API key first to activate SHAMILA AI.",
                    currentScreen = AppScreen.API_KEY,
                    backStack = it.backStack + it.currentScreen
                )
            }
            return
        }

        activeAiJob?.cancel()
        activeAiJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isProcessingRequest = true,
                    voiceStatus = VoiceStatus.PROCESSING,
                    lastError = null
                )
            }

            val lang = state.selectedLanguage
            val userMsg = ChatMessage(
                role = MessageRole.USER,
                text = text,
                languageHint = lang.name.lowercase()
            )

            // Save or append in-memory
            val sessionId = if (state.saveHistoryEnabled) {
                val sid = state.activeSessionId ?: historyRepo.createSession(text.take(40)).also { newId ->
                    selectSession(newId)
                }
                historyRepo.addMessage(sid, MessageRole.USER, text, lang.name.lowercase())
                sid
            } else {
                _uiState.update { it.copy(messages = it.messages + userMsg) }
                null
            }

            val historySnapshot = _uiState.value.messages.ifEmpty { listOf(userMsg) }
                .let { if (it.lastOrNull()?.text == text && it.lastOrNull()?.role == MessageRole.USER) it else it + userMsg }

            val status = deviceController.getDeviceStatus()
            val notifStatus = if (permissionManager.isNotificationListenerEnabled()) {
                "enabled (${recentNotifications.value.size} buffered)"
            } else {
                "not granted"
            }
            val accStatus = if (permissionManager.isAccessibilityServiceEnabled()) "enabled" else "not granted"
            val deviceContext = """
                Battery: ${if (status.batteryPercent >= 0) "${status.batteryPercent}%" else "unknown"} (${if (status.isCharging) "charging" else "not charging"})
                Network: ${status.networkLabel}
                Flashlight: ${if (status.isFlashlightOn) "ON" else "OFF"} (available: ${status.hasFlashlight})
                Contacts permission: ${permissionManager.isRuntimeGranted(android.Manifest.permission.READ_CONTACTS)}
                Notification access: $notifStatus
                Accessibility service: $accStatus
            """.trimIndent()

            val result = gemini.generateReply(
                apiKey = apiKey,
                model = state.selectedModel,
                conversationHistory = historySnapshot,
                language = lang,
                deviceContextSummary = deviceContext
            )

            result.onSuccess { reply ->
                var actionSummary: String? = null
                reply.action?.let { action ->
                    actionSummary = handleProposedAction(action)
                }

                if (sessionId != null && _uiState.value.saveHistoryEnabled) {
                    historyRepo.addMessage(
                        sessionId = sessionId,
                        role = MessageRole.ASSISTANT,
                        text = reply.text,
                        languageHint = lang.name.lowercase(),
                        actionSummary = actionSummary
                    )
                } else {
                    val aiMsg = ChatMessage(
                        role = MessageRole.ASSISTANT,
                        text = reply.text,
                        languageHint = lang.name.lowercase(),
                        actionSummary = actionSummary
                    )
                    _uiState.update { it.copy(messages = it.messages + aiMsg) }
                }

                _uiState.update {
                    it.copy(
                        isProcessingRequest = false,
                        lastAssistantText = reply.text,
                        voiceStatus = if (it.isMicMuted) VoiceStatus.MUTED else VoiceStatus.IDLE
                    )
                }

                if (state.voiceOutputEnabled || fromVoice) {
                    voiceManager.speak(
                        text = reply.text,
                        language = lang,
                        rate = state.speechRate,
                        pitch = state.voicePitch
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isProcessingRequest = false,
                        voiceStatus = if (it.isMicMuted) VoiceStatus.MUTED else VoiceStatus.ERROR,
                        lastError = err.message ?: "Unable to connect to Gemini API."
                    )
                }
            }
        }
    }

    // --- Device Actions & Approval Gate ---
    private fun handleProposedAction(action: PendingAction): String {
        if (action.requiresApproval) {
            val resolvedAction = when (action) {
                is PendingAction.PrepareWhatsApp -> {
                    if (action.phoneNumber.isBlank() && messagingAssistant.hasContactsPermission()) {
                        val found = messagingAssistant.searchContacts(action.contactName).getOrNull()?.firstOrNull()
                        if (found != null) action.copy(contactName = found.name, phoneNumber = found.phoneNumber) else action
                    } else action
                }
                is PendingAction.PrepareSms -> {
                    if (action.phoneNumber.isBlank() && messagingAssistant.hasContactsPermission()) {
                        val found = messagingAssistant.searchContacts(action.contactName).getOrNull()?.firstOrNull()
                        if (found != null) action.copy(contactName = found.name, phoneNumber = found.phoneNumber) else action
                    } else action
                }
                else -> action
            }
            _uiState.update { it.copy(pendingApprovalAction = resolvedAction) }
            return "Awaiting your approval: ${resolvedAction.title}"
        }
        return executeImmediateAction(action)
    }

    fun approvePendingAction() {
        val action = _uiState.value.pendingApprovalAction ?: return
        _uiState.update { it.copy(pendingApprovalAction = null) }
        val resultMsg = when (action) {
            is PendingAction.PrepareWhatsApp ->
                messagingAssistant.openWhatsAppDraft(action.phoneNumber, action.message)
                    .getOrElse { it.message ?: "Could not open WhatsApp." }
            is PendingAction.PrepareSms ->
                messagingAssistant.openSmsComposer(action.phoneNumber, action.message)
                    .getOrElse { it.message ?: "Could not open SMS composer." }
            is PendingAction.DialNumber ->
                deviceController.openDialer(action.phoneNumber)
                    .getOrElse { it.message ?: "Could not open dialer." }
            is PendingAction.AccessibilityGlobalAction ->
                ShamilaAccessibilityService.executeAction(action.action)
                    .getOrElse { it.message ?: "Accessibility action failed." }
            else -> executeImmediateAction(action)
        }
        _uiState.update { it.copy(toastMessage = resultMsg) }
    }

    fun dismissPendingAction() {
        _uiState.update {
            it.copy(pendingApprovalAction = null, toastMessage = "Action cancelled.")
        }
    }

    private fun executeImmediateAction(action: PendingAction): String {
        val msg = when (action) {
            is PendingAction.ToggleFlashlight ->
                deviceController.setFlashlight(action.turnOn).getOrElse { it.message ?: "Flashlight unavailable." }
            is PendingAction.CheckBattery -> {
                val s = deviceController.getDeviceStatus()
                _uiState.update { it.copy(deviceStatus = s) }
                if (s.batteryPercent >= 0) {
                    "Battery is ${s.batteryPercent}%${if (s.isCharging) " (Charging)" else ""} at ${s.batteryTempC}°C."
                } else "Battery info unavailable."
            }
            is PendingAction.CheckNetwork -> {
                val s = deviceController.getDeviceStatus()
                _uiState.update { it.copy(deviceStatus = s) }
                "Network: ${s.networkLabel}."
            }
            is PendingAction.OpenCamera ->
                deviceController.openCamera().getOrElse { it.message ?: "Camera unavailable." }
            is PendingAction.OpenSettings ->
                deviceController.openSettings(action.section).getOrElse { it.message ?: "Could not open settings." }
            is PendingAction.OpenApp ->
                deviceController.openInstalledApp(action.query).getOrElse { it.message ?: "Could not open app." }
            is PendingAction.ReadNotifications -> {
                if (!permissionManager.isNotificationListenerEnabled()) {
                    "Notification Access is not enabled yet. Enable it in Permissions Dashboard."
                } else {
                    val count = recentNotifications.value.size
                    if (count == 0) "No recent notifications found."
                    else "$count recent notification(s) available locally."
                }
            }
            else -> "Action prepared."
        }
        _uiState.update { it.copy(toastMessage = msg) }
        return msg
    }

    // --- Direct Quick Device Controls ---
    fun toggleFlashlight() {
        val res = deviceController.toggleFlashlight()
        res.onSuccess { msg ->
            _uiState.update { it.copy(toastMessage = msg, deviceStatus = deviceController.getDeviceStatus()) }
        }.onFailure { err ->
            _uiState.update { it.copy(lastError = err.message ?: "Flashlight unavailable.") }
        }
    }

    fun openCamera() {
        val res = deviceController.openCamera()
        res.onFailure { err -> _uiState.update { it.copy(lastError = err.message) } }
    }

    fun openSettingsScreen(section: String) {
        val res = deviceController.openSettings(section)
        res.onFailure { err -> _uiState.update { it.copy(lastError = err.message) } }
    }

    fun openAppByQuery(query: String) {
        val res = deviceController.openInstalledApp(query)
        res.onSuccess { msg ->
            _uiState.update { it.copy(toastMessage = msg) }
        }.onFailure { err ->
            _uiState.update { it.copy(lastError = err.message) }
        }
    }

    fun requestAccessibilityAction(actionName: String) {
        if (!permissionManager.isAccessibilityServiceEnabled()) {
            _uiState.update {
                it.copy(lastError = "Enable Shamila Accessibility Service in Permissions Dashboard first.")
            }
            return
        }
        _uiState.update {
            it.copy(pendingApprovalAction = PendingAction.AccessibilityGlobalAction(actionName))
        }
    }

    fun clearNotificationsBuffer() {
        ShamilaNotificationListenerService.clearBuffer()
        _uiState.update { it.copy(toastMessage = "Local notification buffer cleared.") }
    }

    // --- Contacts & Safe Messaging ---
    fun searchContacts(query: String) {
        _uiState.update { it.copy(contactSearchQuery = query, contactError = null) }
        val result = messagingAssistant.searchContacts(query)
        result.onSuccess { list ->
            _uiState.update { it.copy(contactResults = list, contactError = null) }
        }.onFailure { err ->
            _uiState.update { it.copy(contactResults = emptyList(), contactError = err.message) }
        }
    }

    fun requestWhatsAppDraft(name: String, phone: String, message: String) {
        if (message.isBlank()) {
            _uiState.update { it.copy(lastError = "Please write a message first.") }
            return
        }
        _uiState.update {
            it.copy(
                pendingApprovalAction = PendingAction.PrepareWhatsApp(
                    contactName = name.ifBlank { "Contact" },
                    phoneNumber = phone.trim(),
                    message = message.trim()
                )
            )
        }
    }

    fun requestSmsDraft(name: String, phone: String, message: String) {
        if (message.isBlank()) {
            _uiState.update { it.copy(lastError = "Please write a message first.") }
            return
        }
        _uiState.update {
            it.copy(
                pendingApprovalAction = PendingAction.PrepareSms(
                    contactName = name.ifBlank { "Contact" },
                    phoneNumber = phone.trim(),
                    message = message.trim()
                )
            )
        }
    }

    fun requestDialer(name: String, phone: String) {
        if (phone.isBlank()) {
            _uiState.update { it.copy(lastError = "Please enter or select a phone number first.") }
            return
        }
        _uiState.update {
            it.copy(
                pendingApprovalAction = PendingAction.DialNumber(
                    contactName = name.ifBlank { "Contact" },
                    phoneNumber = phone.trim()
                )
            )
        }
    }

    fun dismissToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    fun dismissError() {
        _uiState.update { it.copy(lastError = null) }
    }

    override fun onCleared() {
        activeAiJob?.cancel()
        voiceManager.release()
        super.onCleared()
    }
}
