package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.ElevenLabsVoice
import com.example.data.model.SpeechLanguageMode
import com.example.data.model.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.edithDataStore: DataStore<Preferences> by preferencesDataStore(name = "edith_settings")

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val USER_NAME = stringPreferencesKey("user_name")
        val ASSISTANT_NAME = stringPreferencesKey("assistant_name")
        val WAKE_WORD = stringPreferencesKey("wake_word")
        val GEMINI_API_KEY = stringPreferencesKey("gemini_api_key")
        val ELEVENLABS_API_KEY = stringPreferencesKey("elevenlabs_api_key")
        val SELECTED_VOICE_ID = stringPreferencesKey("selected_voice_id")
        val SELECTED_VOICE_NAME = stringPreferencesKey("selected_voice_name")
        val MANUAL_VOICE_ID = stringPreferencesKey("manual_voice_id")
        val CACHED_VOICES_JSON = stringPreferencesKey("cached_voices_json")
        val ACTIVATION_CHIME = booleanPreferencesKey("activation_chime")
        val ECHO_GUARD = booleanPreferencesKey("echo_guard")
        val CAMERA_ENABLED = booleanPreferencesKey("camera_enabled")
        val SPEECH_LANGUAGE_MODE = stringPreferencesKey("speech_language_mode")
        val WAKE_WORD_ENABLED = booleanPreferencesKey("wake_word_enabled")
    }

    val settingsFlow: Flow<UserSettings> = context.edithDataStore.data.map { prefs ->
        val langName = prefs[Keys.SPEECH_LANGUAGE_MODE] ?: SpeechLanguageMode.AUTO.name
        val langMode = runCatching { SpeechLanguageMode.valueOf(langName) }
            .getOrDefault(SpeechLanguageMode.AUTO)

        UserSettings(
            userName = prefs[Keys.USER_NAME] ?: "",
            assistantName = prefs[Keys.ASSISTANT_NAME]?.ifBlank { "Edith" } ?: "Edith",
            wakeWord = prefs[Keys.WAKE_WORD]?.ifBlank { "Hello Edith" } ?: "Hello Edith",
            geminiApiKey = prefs[Keys.GEMINI_API_KEY] ?: "",
            elevenLabsApiKey = prefs[Keys.ELEVENLABS_API_KEY] ?: "",
            selectedVoiceId = prefs[Keys.SELECTED_VOICE_ID] ?: "",
            selectedVoiceName = prefs[Keys.SELECTED_VOICE_NAME] ?: "",
            manualVoiceId = prefs[Keys.MANUAL_VOICE_ID] ?: "",
            cachedVoices = decodeVoices(prefs[Keys.CACHED_VOICES_JSON]),
            activationChimeEnabled = prefs[Keys.ACTIVATION_CHIME] ?: true,
            echoGuardEnabled = prefs[Keys.ECHO_GUARD] ?: true,
            cameraEnabled = prefs[Keys.CAMERA_ENABLED] ?: true,
            speechLanguageMode = langMode,
            wakeWordEnabled = prefs[Keys.WAKE_WORD_ENABLED] ?: true
        )
    }

    suspend fun updateIdentity(userName: String, assistantName: String, wakeWord: String) {
        context.edithDataStore.edit { prefs ->
            prefs[Keys.USER_NAME] = userName.trim()
            prefs[Keys.ASSISTANT_NAME] = assistantName.trim().ifBlank { "Edith" }
            prefs[Keys.WAKE_WORD] = wakeWord.trim().ifBlank { "Hello Edith" }
        }
    }

    suspend fun saveGeminiApiKey(key: String) {
        context.edithDataStore.edit { prefs ->
            prefs[Keys.GEMINI_API_KEY] = key.trim()
        }
    }

    suspend fun saveElevenLabsApiKey(key: String) {
        context.edithDataStore.edit { prefs ->
            prefs[Keys.ELEVENLABS_API_KEY] = key.trim()
        }
    }

    suspend fun saveSelectedVoice(voiceId: String, voiceName: String) {
        context.edithDataStore.edit { prefs ->
            prefs[Keys.SELECTED_VOICE_ID] = voiceId.trim()
            prefs[Keys.SELECTED_VOICE_NAME] = voiceName.trim()
        }
    }

    suspend fun saveManualVoiceId(voiceId: String) {
        context.edithDataStore.edit { prefs ->
            prefs[Keys.MANUAL_VOICE_ID] = voiceId.trim()
        }
    }

    suspend fun saveCachedVoices(voices: List<ElevenLabsVoice>) {
        context.edithDataStore.edit { prefs ->
            prefs[Keys.CACHED_VOICES_JSON] = encodeVoices(voices)
        }
    }

    suspend fun setActivationChime(enabled: Boolean) {
        context.edithDataStore.edit { it[Keys.ACTIVATION_CHIME] = enabled }
    }

    suspend fun setEchoGuard(enabled: Boolean) {
        context.edithDataStore.edit { it[Keys.ECHO_GUARD] = enabled }
    }

    suspend fun setCameraEnabled(enabled: Boolean) {
        context.edithDataStore.edit { it[Keys.CAMERA_ENABLED] = enabled }
    }

    suspend fun setWakeWordEnabled(enabled: Boolean) {
        context.edithDataStore.edit { it[Keys.WAKE_WORD_ENABLED] = enabled }
    }

    suspend fun setSpeechLanguageMode(mode: SpeechLanguageMode) {
        context.edithDataStore.edit { it[Keys.SPEECH_LANGUAGE_MODE] = mode.name }
    }

    suspend fun clearAll() {
        context.edithDataStore.edit { it.clear() }
    }

    private fun encodeVoices(voices: List<ElevenLabsVoice>): String {
        val arr = JSONArray()
        voices.forEach { v ->
            arr.put(
                JSONObject().apply {
                    put("voiceId", v.voiceId)
                    put("name", v.name)
                    put("category", v.category)
                    put("previewUrl", v.previewUrl ?: "")
                }
            )
        }
        return arr.toString()
    }

    private fun decodeVoices(json: String?): List<ElevenLabsVoice> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        ElevenLabsVoice(
                            voiceId = obj.optString("voiceId"),
                            name = obj.optString("name"),
                            category = obj.optString("category"),
                            previewUrl = obj.optString("previewUrl").ifBlank { null }
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
