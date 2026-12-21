package com.example

import android.app.Application
import com.example.data.AppPreferences
import com.example.data.ChatHistoryRepository
import com.example.data.GeminiApiClient
import com.example.data.SecureKeyVault
import com.example.data.db.ShamilaDatabase
import com.example.system.DeviceController
import com.example.system.MessagingAssistant
import com.example.system.PermissionStatusManager

class ShamilaApplication : Application() {
    lateinit var keyVault: SecureKeyVault
        private set
    lateinit var preferences: AppPreferences
        private set
    lateinit var geminiClient: GeminiApiClient
        private set
    lateinit var historyRepository: ChatHistoryRepository
        private set
    lateinit var deviceController: DeviceController
        private set
    lateinit var messagingAssistant: MessagingAssistant
        private set
    lateinit var permissionManager: PermissionStatusManager
        private set

    override fun onCreate() {
        super.onCreate()
        keyVault = SecureKeyVault(this)
        preferences = AppPreferences(this)
        geminiClient = GeminiApiClient()
        historyRepository = ChatHistoryRepository(ShamilaDatabase.getInstance(this).chatHistoryDao())
        deviceController = DeviceController(this)
        messagingAssistant = MessagingAssistant(this)
        permissionManager = PermissionStatusManager(this)
    }

    override fun onTerminate() {
        deviceController.release()
        super.onTerminate()
    }
}
