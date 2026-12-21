package com.example.data

import android.content.Context
import com.example.model.AssistantLanguage

class AppPreferences(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var onboardingCompleted: Boolean
        get() = prefs.getBoolean(KEY_ONBOARDING_DONE, false)
        set(value) = prefs.edit().putBoolean(KEY_ONBOARDING_DONE, value).apply()

    var selectedLanguage: AssistantLanguage
        get() {
            val code = prefs.getString(KEY_LANGUAGE, AssistantLanguage.AUTO.name)
            return AssistantLanguage.entries.firstOrNull { it.name == code } ?: AssistantLanguage.AUTO
        }
        set(value) = prefs.edit().putString(KEY_LANGUAGE, value.name).apply()

    var voiceOutputEnabled: Boolean
        get() = prefs.getBoolean(KEY_TTS_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_TTS_ENABLED, value).apply()

    var pushToTalkMode: Boolean
        get() = prefs.getBoolean(KEY_PUSH_TO_TALK, false)
        set(value) = prefs.edit().putBoolean(KEY_PUSH_TO_TALK, value).apply()

    var continuousVoiceMode: Boolean
        get() = prefs.getBoolean(KEY_CONTINUOUS_VOICE, false)
        set(value) = prefs.edit().putBoolean(KEY_CONTINUOUS_VOICE, value).apply()

    var saveHistoryEnabled: Boolean
        get() = prefs.getBoolean(KEY_SAVE_HISTORY, true)
        set(value) = prefs.edit().putBoolean(KEY_SAVE_HISTORY, value).apply()

    var selectedModel: String
        get() = prefs.getString(KEY_MODEL, DEFAULT_MODEL) ?: DEFAULT_MODEL
        set(value) = prefs.edit().putString(KEY_MODEL, value).apply()

    var speechRate: Float
        get() = prefs.getFloat(KEY_SPEECH_RATE, 1.0f).coerceIn(0.75f, 1.35f)
        set(value) = prefs.edit().putFloat(KEY_SPEECH_RATE, value.coerceIn(0.75f, 1.35f)).apply()

    var voicePitch: Float
        get() = prefs.getFloat(KEY_VOICE_PITCH, 1.08f).coerceIn(0.85f, 1.3f)
        set(value) = prefs.edit().putFloat(KEY_VOICE_PITCH, value.coerceIn(0.85f, 1.3f)).apply()

    companion object {
        private const val PREFS_NAME = "shamila_app_prefs"
        private const val KEY_ONBOARDING_DONE = "onboarding_done"
        private const val KEY_LANGUAGE = "assistant_language"
        private const val KEY_TTS_ENABLED = "tts_enabled"
        private const val KEY_PUSH_TO_TALK = "push_to_talk"
        private const val KEY_CONTINUOUS_VOICE = "continuous_voice"
        private const val KEY_SAVE_HISTORY = "save_history"
        private const val KEY_MODEL = "gemini_model"
        private const val KEY_SPEECH_RATE = "speech_rate"
        private const val KEY_VOICE_PITCH = "voice_pitch"

        const val DEFAULT_MODEL = "gemini-2.5-flash"
        val SUPPORTED_MODELS = listOf(
            "gemini-2.5-flash",
            "gemini-2.5-pro",
            "gemini-2.0-flash"
        )
    }
}
