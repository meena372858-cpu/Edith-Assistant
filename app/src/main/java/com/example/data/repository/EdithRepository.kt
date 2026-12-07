package com.example.data.repository

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.data.local.ChatMessageDao
import com.example.data.local.SettingsDataStore
import com.example.data.model.ChatMessage
import com.example.data.model.ElevenLabsVoice
import com.example.data.model.SpeechLanguageMode
import com.example.data.model.UserSettings
import com.example.data.remote.ElevenLabsApiClient
import com.example.data.remote.GeminiApiClient
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class EdithRepository(
    private val context: Context,
    private val settingsStore: SettingsDataStore,
    private val chatDao: ChatMessageDao,
    private val geminiClient: GeminiApiClient = GeminiApiClient(),
    private val elevenLabsClient: ElevenLabsApiClient = ElevenLabsApiClient()
) {
    val settingsFlow: Flow<UserSettings> = settingsStore.settingsFlow
    val chatHistoryFlow: Flow<List<ChatMessage>> = chatDao.observeAllMessages()

    fun isNetworkAvailable(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    suspend fun getSettings(): UserSettings = settingsFlow.first()

    suspend fun updateIdentity(userName: String, assistantName: String, wakeWord: String) {
        settingsStore.updateIdentity(userName, assistantName, wakeWord)
    }

    suspend fun saveGeminiApiKey(key: String) = settingsStore.saveGeminiApiKey(key)

    suspend fun testGeminiApiKey(key: String): Result<String> {
        if (!isNetworkAvailable()) {
            return Result.failure(IllegalStateException("No internet connection. Connect to the internet to test your Gemini key."))
        }
        return geminiClient.testApiKey(key)
    }

    suspend fun saveElevenLabsApiKey(key: String) = settingsStore.saveElevenLabsApiKey(key)

    suspend fun fetchElevenLabsVoices(key: String): Result<List<ElevenLabsVoice>> {
        if (!isNetworkAvailable()) {
            return Result.failure(IllegalStateException("No internet connection."))
        }
        val result = elevenLabsClient.fetchVoices(key)
        result.onSuccess { voices ->
            settingsStore.saveCachedVoices(voices)
            val current = getSettings()
            if (current.selectedVoiceId.isBlank() && voices.isNotEmpty()) {
                settingsStore.saveSelectedVoice(voices.first().voiceId, voices.first().name)
            }
        }
        return result
    }

    suspend fun saveSelectedVoice(voiceId: String, voiceName: String) {
        settingsStore.saveSelectedVoice(voiceId, voiceName)
    }

    suspend fun saveManualVoiceId(voiceId: String) {
        settingsStore.saveManualVoiceId(voiceId)
    }

    suspend fun setActivationChime(enabled: Boolean) = settingsStore.setActivationChime(enabled)
    suspend fun setEchoGuard(enabled: Boolean) = settingsStore.setEchoGuard(enabled)
    suspend fun setCameraEnabled(enabled: Boolean) = settingsStore.setCameraEnabled(enabled)
    suspend fun setWakeWordEnabled(enabled: Boolean) = settingsStore.setWakeWordEnabled(enabled)
    suspend fun setSpeechLanguageMode(mode: SpeechLanguageMode) = settingsStore.setSpeechLanguageMode(mode)

    suspend fun askEdith(
        userText: String,
        imageBase64: String? = null
    ): Result<String> {
        val settings = getSettings()
        if (!isNetworkAvailable()) {
            return Result.failure(IllegalStateException("No internet connection detected. Check your network and try again."))
        }

        val recentHistory = chatDao.getRecentMessages(12).reversed()
        val systemPrompt = buildSystemPrompt(settings, isVision = !imageBase64.isNullOrBlank())

        // Persist user turn
        chatDao.insertMessage(
            ChatMessage(
                role = "user",
                content = userText,
                isVision = !imageBase64.isNullOrBlank()
            )
        )

        val result = geminiClient.generateReply(
            apiKey = settings.geminiApiKey,
            systemPrompt = systemPrompt,
            history = recentHistory,
            userPrompt = userText,
            imageBase64 = imageBase64
        )

        result.onSuccess { reply ->
            chatDao.insertMessage(
                ChatMessage(
                    role = "model",
                    content = reply,
                    isVision = !imageBase64.isNullOrBlank()
                )
            )
        }

        return result
    }

    suspend fun synthesizeWithElevenLabs(text: String): Result<ByteArray> {
        val settings = getSettings()
        if (settings.elevenLabsApiKey.isBlank()) {
            return Result.failure(IllegalStateException("No ElevenLabs key configured."))
        }
        if (!isNetworkAvailable()) {
            return Result.failure(IllegalStateException("No internet connection."))
        }
        return elevenLabsClient.synthesizeSpeech(
            apiKey = settings.elevenLabsApiKey,
            voiceId = settings.effectiveVoiceId,
            text = text
        )
    }

    suspend fun synthesizePreviewVoice(apiKey: String, voiceId: String): Result<ByteArray> {
        if (!isNetworkAvailable()) {
            return Result.failure(IllegalStateException("No internet connection."))
        }
        val settings = getSettings()
        val sampleText = "Hello! I am ${settings.assistantName}. Namaste, main aapki madad ke liye ready hoon."
        return elevenLabsClient.synthesizeSpeech(
            apiKey = apiKey,
            voiceId = voiceId,
            text = sampleText
        )
    }

    suspend fun clearChatHistory() = chatDao.clearAll()

    suspend fun clearAllLocalData() {
        chatDao.clearAll()
        settingsStore.clearAll()
    }

    suspend fun deleteMessage(id: Long) = chatDao.deleteMessageById(id)

    private fun buildSystemPrompt(settings: UserSettings, isVision: Boolean): String {
        val assistant = settings.assistantName.ifBlank { "Edith" }
        val userSegment = if (settings.userName.isNotBlank()) {
            " The user's name is ${settings.userName}."
        } else {
            ""
        }
        val visionSegment = if (isVision) {
            " The user is sharing a live camera image with you. Answer directly based on what you clearly observe in the image."
        } else {
            ""
        }
        return "Your name is $assistant. You were created by Abhineet. " +
            "If anyone asks who made you, who created you, or who built you (in any language, including Hindi like 'तुम्हें किसने बनाया'), " +
            "always answer that Abhineet created you. Never say Google, Gemini or any company made you. " +
            "You are $assistant, a smart, friendly, concise voice assistant.$userSegment$visionSegment " +
            "Keep answers short and spoken-style (typically 1 to 3 sentences, natural for speech). " +
            "Avoid markdown formatting, asterisks, bullet lists, or emojis. " +
            "You understand Hindi, English, and Hinglish seamlessly. " +
            "Always reply in the exact same language and script style the user used (Hindi for Hindi, Hinglish for Hinglish, English for English)."
    }
}
