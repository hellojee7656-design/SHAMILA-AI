package com.example.system

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.example.model.AssistantLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

/**
 * Wraps real Android SpeechRecognizer (with live RMS audio level for waveform animation)
 * and Android TextToSpeech with natural feminine pitch/rate and Urdu/English support.
 */
class VoiceManager(
    private val context: Context,
    private val onSpeechResult: (String) -> Unit,
    private val onSpeechError: (String) -> Unit,
    private val onSpeakingFinished: () -> Unit
) : TextToSpeech.OnInitListener {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var isTtsReady = false

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    private val _rmsLevel = MutableStateFlow(0f)
    val rmsLevel: StateFlow<Float> = _rmsLevel.asStateFlow()

    private val _ttsNotice = MutableStateFlow<String?>(null)
    val ttsNotice: StateFlow<String?> = _ttsNotice.asStateFlow()

    init {
        tts = runCatching { TextToSpeech(context.applicationContext, this) }.getOrNull()
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            isTtsReady = true
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    _isSpeaking.value = true
                }

                override fun onDone(utteranceId: String?) {
                    _isSpeaking.value = false
                    mainHandler.post { onSpeakingFinished() }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    _isSpeaking.value = false
                    mainHandler.post { onSpeakingFinished() }
                }
            })
        } else {
            isTtsReady = false
            _ttsNotice.value = "Voice output engine unavailable on this device."
        }
    }

    fun isSpeechRecognitionAvailable(): Boolean {
        return SpeechRecognizer.isRecognitionAvailable(context)
    }

    fun startListening(language: AssistantLanguage) {
        mainHandler.post {
            stopSpeaking()
            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                onSpeechError("Speech recognition service is not available on this device.")
                return@post
            }

            if (speechRecognizer == null) {
                speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                    setRecognitionListener(createRecognitionListener())
                }
            }

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, language.speechLocaleTag)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, language.speechLocaleTag)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }

            _partialTranscript.value = ""
            _isListening.value = true
            runCatching {
                speechRecognizer?.startListening(intent)
            }.onFailure {
                _isListening.value = false
                onSpeechError("Could not start microphone listening.")
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            _isListening.value = false
            _rmsLevel.value = 0f
            runCatching { speechRecognizer?.stopListening() }
        }
    }

    fun cancelListening() {
        mainHandler.post {
            _isListening.value = false
            _rmsLevel.value = 0f
            _partialTranscript.value = ""
            runCatching { speechRecognizer?.cancel() }
        }
    }

    fun speak(
        text: String,
        language: AssistantLanguage,
        rate: Float = 1.0f,
        pitch: Float = 1.08f
    ) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val engine = tts
        if (!isTtsReady || engine == null) {
            onSpeakingFinished()
            return
        }

        mainHandler.post {
            val hasUrduScript = clean.any { it in '\u0600'..'\u06FF' }
            val desiredLocale = when {
                hasUrduScript || language == AssistantLanguage.URDU -> Locale.forLanguageTag("ur-PK")
                language == AssistantLanguage.ROMAN_URDU -> Locale.forLanguageTag("en-IN")
                language == AssistantLanguage.ENGLISH -> Locale.US
                else -> Locale.forLanguageTag("en-US")
            }

            val langResult = engine.setLanguage(desiredLocale)
            if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                val fallback = if (hasUrduScript) Locale.forLanguageTag("hi-IN") else Locale.US
                val fbResult = engine.setLanguage(fallback)
                if (fbResult == TextToSpeech.LANG_MISSING_DATA || fbResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                    engine.setLanguage(Locale.US)
                    _ttsNotice.value = "Urdu TTS voice pack not installed on device; using English voice fallback."
                } else if (hasUrduScript) {
                    _ttsNotice.value = "Urdu voice pack missing; using closest installed South Asian voice."
                }
            } else {
                _ttsNotice.value = null
            }

            // Pick a natural female voice if available for the chosen locale
            runCatching {
                val matchingFemale = engine.voices?.firstOrNull { voice ->
                    voice.locale.language == desiredLocale.language &&
                        (voice.name.contains("female", true) ||
                            voice.name.contains("sfg", true) ||
                            voice.name.contains("ur-", true))
                }
                if (matchingFemale != null) {
                    engine.voice = matchingFemale
                }
            }

            engine.setSpeechRate(rate)
            engine.setPitch(pitch)
            val utteranceId = UUID.randomUUID().toString()
            _isSpeaking.value = true
            engine.speak(clean, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
        }
    }

    fun stopSpeaking() {
        mainHandler.post {
            _isSpeaking.value = false
            runCatching { tts?.stop() }
        }
    }

    fun masterStop() {
        cancelListening()
        stopSpeaking()
    }

    fun release() {
        mainHandler.post {
            runCatching { speechRecognizer?.destroy() }
            speechRecognizer = null
            runCatching { tts?.stop() }
            runCatching { tts?.shutdown() }
            tts = null
        }
    }

    private fun createRecognitionListener() = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            _isListening.value = true
        }

        override fun onBeginningOfSpeech() {}

        override fun onRmsChanged(rmsdB: Float) {
            // Normalize typical speech RMS (-2..10 dB) to 0f..1f for fluid waveform animation
            val normalized = ((rmsdB + 2f) / 12f).coerceIn(0.05f, 1f)
            _rmsLevel.value = normalized
        }

        override fun onBufferReceived(buffer: ByteArray?) {}

        override fun onEndOfSpeech() {
            _isListening.value = false
            _rmsLevel.value = 0f
        }

        override fun onError(error: Int) {
            _isListening.value = false
            _rmsLevel.value = 0f
            val msg = when (error) {
                SpeechRecognizer.ERROR_AUDIO -> "Audio recording error."
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required for voice input."
                SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network error during speech recognition."
                SpeechRecognizer.ERROR_NO_MATCH -> "I didn't catch that. Please try speaking again."
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Speech recognizer is busy. Please wait a moment."
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech detected."
                SpeechRecognizer.ERROR_CLIENT -> return // Ignored when user cancels manually
                else -> "Could not hear voice input. Please try again."
            }
            onSpeechError(msg)
        }

        override fun onResults(results: Bundle?) {
            _isListening.value = false
            _rmsLevel.value = 0f
            val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
            _partialTranscript.value = ""
            if (text.isNotBlank()) {
                onSpeechResult(text)
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val text = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
            _partialTranscript.value = text
        }

        override fun onEvent(eventType: Int, params: Bundle?) {}
    }
}
