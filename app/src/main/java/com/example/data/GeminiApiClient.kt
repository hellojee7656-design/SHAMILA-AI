package com.example.data

import com.example.model.AssistantLanguage
import com.example.model.ChatMessage
import com.example.model.GeminiReply
import com.example.model.MessageRole
import com.example.model.PendingAction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

/**
 * Connects directly to Google Gemini REST API using the user's own API key.
 * Keys are sent exclusively via the x-goog-api-key HTTPS header (never in URLs or logs).
 */
class GeminiApiClient {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun testConnection(apiKey: String, model: String = AppPreferences.DEFAULT_MODEL): Result<String> =
        withContext(Dispatchers.IO) {
            val cleaned = apiKey.trim()
            if (cleaned.length < 16) {
                return@withContext Result.failure(IllegalArgumentException("API key looks too short. Please paste your full Gemini API key."))
            }

            try {
                val payload = JSONObject().apply {
                    put("contents", JSONArray().apply {
                        put(JSONObject().apply {
                            put("role", "user")
                            put("parts", JSONArray().apply {
                                put(JSONObject().put("text", "Reply with just: Ready"))
                            })
                        })
                    })
                    put("generationConfig", JSONObject().apply {
                        put("maxOutputTokens", 12)
                        put("temperature", 0.1)
                    })
                }

                val url = "$BASE_URL/models/$model:generateContent"
                val request = Request.Builder()
                    .url(url)
                    .addHeader("x-goog-api-key", cleaned)
                    .addHeader("Content-Type", "application/json")
                    .post(payload.toString().toRequestBody(jsonMediaType))
                    .build()

                client.newCall(request).execute().use { response ->
                    val bodyString = response.body?.string().orEmpty()
                    if (response.isSuccessful) {
                        val replyText = extractCandidateText(bodyString)
                        if (replyText.isNotBlank()) {
                            Result.success("Connected to $model successfully.")
                        } else {
                            Result.success("API key accepted by $model.")
                        }
                    } else {
                        Result.failure(Exception(parseHttpError(response.code, bodyString)))
                    }
                }
            } catch (e: UnknownHostException) {
                Result.failure(Exception("No internet connection. Please check Wi-Fi or mobile data."))
            } catch (e: SocketTimeoutException) {
                Result.failure(Exception("Connection timed out. Please try again on a stable network."))
            } catch (e: IOException) {
                Result.failure(Exception("Network error while reaching Gemini API. Check your connection."))
            } catch (e: Exception) {
                Result.failure(Exception(e.message ?: "Unexpected connection error."))
            }
        }

    suspend fun generateReply(
        apiKey: String,
        model: String,
        conversationHistory: List<ChatMessage>,
        language: AssistantLanguage,
        deviceContextSummary: String
    ): Result<GeminiReply> = withContext(Dispatchers.IO) {
        val cleaned = apiKey.trim()
        if (cleaned.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Please add your Gemini API key in Settings first."))
        }

        try {
            val contents = JSONArray()
            val recent = conversationHistory
                .filter { it.role != MessageRole.SYSTEM && it.text.isNotBlank() }
                .takeLast(16)

            for (msg in recent) {
                val role = if (msg.role == MessageRole.ASSISTANT) "model" else "user"
                contents.put(JSONObject().apply {
                    put("role", role)
                    put("parts", JSONArray().apply {
                        put(JSONObject().put("text", msg.text))
                    })
                })
            }

            if (contents.length() == 0) {
                return@withContext Result.failure(IllegalArgumentException("Empty message."))
            }

            val systemText = buildSystemPrompt(language, deviceContextSummary)
            val payload = JSONObject().apply {
                put("systemInstruction", JSONObject().apply {
                    put("parts", JSONArray().apply {
                        put(JSONObject().put("text", systemText))
                    })
                })
                put("contents", contents)
                put("generationConfig", JSONObject().apply {
                    put("temperature", 0.7)
                    put("topP", 0.9)
                    put("maxOutputTokens", 512)
                })
            }

            val url = "$BASE_URL/models/$model:generateContent"
            val request = Request.Builder()
                .url(url)
                .addHeader("x-goog-api-key", cleaned)
                .addHeader("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()

            client.newCall(request).execute().use { response ->
                val bodyString = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext Result.failure(Exception(parseHttpError(response.code, bodyString)))
                }
                val rawText = extractCandidateText(bodyString)
                if (rawText.isBlank()) {
                    return@withContext Result.failure(Exception("Shamila received an empty response. Please try again."))
                }
                Result.success(parseReplyAndAction(rawText))
            }
        } catch (e: UnknownHostException) {
            Result.failure(Exception("Internet unavailable. Please check Wi-Fi or mobile data."))
        } catch (e: SocketTimeoutException) {
            Result.failure(Exception("Response timed out. Please try again."))
        } catch (e: IOException) {
            Result.failure(Exception("Network error. Please check your internet connection."))
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: "Failed to get response from Gemini API."))
        }
    }

    private fun buildSystemPrompt(language: AssistantLanguage, deviceContext: String): String {
        val langRule = when (language) {
            AssistantLanguage.AUTO ->
                "Reply naturally in the exact same language the user uses: Urdu script (اردو), Roman Urdu, or English."
            AssistantLanguage.ENGLISH ->
                "Always reply in warm, clear, natural English."
            AssistantLanguage.URDU ->
                "Always reply in polite, natural Urdu script (اردو)."
            AssistantLanguage.ROMAN_URDU ->
                "Always reply in natural, friendly Roman Urdu (Urdu written in English letters, e.g., 'Ji zaroor, main abhi karti hoon!')."
        }

        return """
            You are SHAMILA AI, a personal voice-controlled Android AI assistant.
            Personality: Friendly, intelligent, warm, calm, respectful, supportive, and naturally feminine.
            Language rule: $langRule
            Keep responses concise (1-4 short sentences) so they sound great when spoken aloud via Text-to-Speech. Never use markdown asterisks or heavy formatting.

            Current live Android device status:
            $deviceContext

            Safety & Honesty Rules:
            - Never claim to secretly send WhatsApp messages, SMS messages, or place calls silently.
            - Always tell the user you are preparing the message/action for their review and confirmation.
            - If a permission is missing or Android restricts a task, politely explain it.

            Optional Device Action Tag:
            If the user clearly requests one of these supported Android actions, append ONE tag at the very end of your reply in this exact format:
            <<<ACTION:{"type":"...","value":"...","name":"...","message":"..."}>>>

            Supported action types:
            - flashlight_on
            - flashlight_off
            - battery_status
            - network_status
            - read_notifications
            - open_camera
            - open_settings (value: wifi | bluetooth | display | sound | battery | apps | location | accessibility | notifications | general)
            - open_app (value: app name like WhatsApp, YouTube, Chrome, Gmail, Maps, Clock, Calculator, Calendar)
            - prepare_whatsapp (name: contact name, value: phone if known, message: message text)
            - prepare_sms (name: contact name, value: phone if known, message: message text)
            - dial_number (name: contact name, value: phone number)
            - global_action (value: home | back | recents | notifications | quick_settings | lock_screen)

            Only include the <<<ACTION:...>>> tag when the user wants to execute an action.
        """.trimIndent()
    }

    private fun extractCandidateText(body: String): String {
        val root = JSONObject(body)
        val candidates = root.optJSONArray("candidates") ?: return ""
        if (candidates.length() == 0) return ""
        val first = candidates.optJSONObject(0) ?: return ""
        val content = first.optJSONObject("content") ?: return ""
        val parts = content.optJSONArray("parts") ?: return ""
        val builder = StringBuilder()
        for (i in 0 until parts.length()) {
            val partText = parts.optJSONObject(i)?.optString("text", "").orEmpty()
            if (partText.isNotEmpty()) {
                if (builder.isNotEmpty()) builder.append("\n")
                builder.append(partText)
            }
        }
        return builder.toString().trim()
    }

    private fun parseHttpError(code: Int, body: String): String {
        val serverMsg = runCatching {
            JSONObject(body).optJSONObject("error")?.optString("message", "").orEmpty()
        }.getOrDefault("")

        return when (code) {
            400 -> if (serverMsg.contains("API key", ignoreCase = true)) {
                "Invalid Gemini API key. Please check your key in API Key Setup."
            } else {
                "Request error (400): ${serverMsg.ifBlank { "Please verify your API key and model." }}"
            }
            401, 403 -> "API key rejected ($code). Please verify your key is active and permitted for Gemini API."
            404 -> "Selected model is unavailable ($code). Try switching to gemini-2.5-flash."
            429 -> "API quota or rate limit reached (429). Please wait a moment or check your Google AI Studio quota."
            in 500..599 -> "Gemini service is temporarily unavailable ($code). Please try again shortly."
            else -> "Error ($code): ${serverMsg.ifBlank { "Unable to complete request." }}"
        }
    }

    private fun parseReplyAndAction(raw: String): GeminiReply {
        val match = ACTION_REGEX.find(raw) ?: return GeminiReply(text = raw.trim())
        val cleanText = raw.removeRange(match.range).trim()
        val jsonStr = match.groupValues.getOrNull(1).orEmpty()
        val action = runCatching {
            val obj = JSONObject(jsonStr)
            when (obj.optString("type").lowercase()) {
                "flashlight_on" -> PendingAction.ToggleFlashlight(true)
                "flashlight_off" -> PendingAction.ToggleFlashlight(false)
                "battery_status" -> PendingAction.CheckBattery
                "network_status" -> PendingAction.CheckNetwork
                "read_notifications" -> PendingAction.ReadNotifications
                "open_camera" -> PendingAction.OpenCamera
                "open_settings" -> PendingAction.OpenSettings(obj.optString("value", "general"))
                "open_app" -> PendingAction.OpenApp(obj.optString("value", ""))
                "prepare_whatsapp" -> PendingAction.PrepareWhatsApp(
                    contactName = obj.optString("name", "Contact"),
                    phoneNumber = obj.optString("value", ""),
                    message = obj.optString("message", "")
                )
                "prepare_sms" -> PendingAction.PrepareSms(
                    contactName = obj.optString("name", "Contact"),
                    phoneNumber = obj.optString("value", ""),
                    message = obj.optString("message", "")
                )
                "dial_number" -> PendingAction.DialNumber(
                    contactName = obj.optString("name", "Contact"),
                    phoneNumber = obj.optString("value", "")
                )
                "global_action" -> PendingAction.AccessibilityGlobalAction(
                    action = obj.optString("value", "home")
                )
                else -> null
            }
        }.getOrNull()
        return GeminiReply(text = cleanText.ifBlank { raw.trim() }, action = action)
    }

    companion object {
        private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta"
        private val ACTION_REGEX = Regex("""<<<ACTION:(\{.*?\})>>>""", RegexOption.DOT_MATCHES_ALL)
    }
}
