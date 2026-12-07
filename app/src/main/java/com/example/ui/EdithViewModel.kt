package com.example.ui

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.ChimePlayer
import com.example.audio.SpeechListenerCallbacks
import com.example.audio.SpeechRecognitionController
import com.example.audio.VoiceOutputController
import com.example.data.local.EdithDatabase
import com.example.data.local.SettingsDataStore
import com.example.data.model.AssistantState
import com.example.data.model.ChatMessage
import com.example.data.model.SpeechLanguageMode
import com.example.data.model.UserSettings
import com.example.data.remote.GeminiApiException
import com.example.data.repository.EdithRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed class ActionStatus {
    data object Idle : ActionStatus()
    data object Loading : ActionStatus()
    data class Success(val message: String) : ActionStatus()
    data class Error(val message: String) : ActionStatus()
}

data class EdithUiState(
    val assistantState: AssistantState = AssistantState.IDLE,
    val liveTranscript: String = "",
    val lastReply: String = "",
    val errorBanner: String? = null,
    val statusNotice: String? = null,
    val hasMicPermission: Boolean = false,
    val hasCameraPermission: Boolean = false,
    val isCameraVisionActive: Boolean = false,
    val testKeyStatus: ActionStatus = ActionStatus.Idle,
    val fetchVoicesStatus: ActionStatus = ActionStatus.Idle,
    val previewVoiceStatus: ActionStatus = ActionStatus.Idle,
    val settingsSavedNotice: String? = null
)

class EdithViewModel(application: Application) : AndroidViewModel(application), SpeechListenerCallbacks {

    private val repository = EdithRepository(
        context = application,
        settingsStore = SettingsDataStore(application),
        chatDao = EdithDatabase.getInstance(application).chatMessageDao()
    )

    private val speechController = SpeechRecognitionController(application, this)
    private val voiceOutput = VoiceOutputController(application)

    private val _uiState = MutableStateFlow(
        EdithUiState(
            hasMicPermission = checkPermission(Manifest.permission.RECORD_AUDIO),
            hasCameraPermission = checkPermission(Manifest.permission.CAMERA)
        )
    )
    val uiState: StateFlow<EdithUiState> = _uiState.asStateFlow()

    val settings: StateFlow<UserSettings> = repository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSettings())

    val chatHistory: StateFlow<List<ChatMessage>> = repository.chatHistoryFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val rmsLevel: StateFlow<Float> = speechController.rmsLevel
    val isRecognizerAvailable: StateFlow<Boolean> = speechController.isRecognizerAvailable

    private var frameCaptureProvider: (() -> String?)? = null
    private var isForeground: Boolean = true

    init {
        viewModelScope.launch {
            combine(
                settings,
                _uiState
            ) { currentSettings, ui ->
                currentSettings to ui
            }.collect { (currentSettings, ui) ->
                speechController.updateConfig(
                    wakeWord = currentSettings.wakeWord,
                    languageMode = currentSettings.speechLanguageMode,
                    wakeWordEnabled = currentSettings.wakeWordEnabled,
                    hasMicPermission = ui.hasMicPermission
                )
            }
        }
    }

    private fun checkPermission(permission: String): Boolean {
        return ContextCompat.checkSelfPermission(
            getApplication(),
            permission
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun onPermissionsUpdated() {
        val mic = checkPermission(Manifest.permission.RECORD_AUDIO)
        val cam = checkPermission(Manifest.permission.CAMERA)
        _uiState.update { it.copy(hasMicPermission = mic, hasCameraPermission = cam) }
        if (mic && isForeground && _uiState.value.assistantState == AssistantState.IDLE) {
            speechController.updateConfig(
                wakeWord = settings.value.wakeWord,
                languageMode = settings.value.speechLanguageMode,
                wakeWordEnabled = settings.value.wakeWordEnabled,
                hasMicPermission = true
            )
            if (settings.value.wakeWordEnabled) {
                speechController.startWakeWordLoop()
            }
        }
    }

    fun onAppForegroundChanged(inForeground: Boolean) {
        isForeground = inForeground
        if (!inForeground) {
            speechController.stopAll()
            if (_uiState.value.assistantState == AssistantState.LISTENING) {
                _uiState.update { it.copy(assistantState = AssistantState.IDLE) }
            }
        } else {
            onPermissionsUpdated()
        }
    }

    fun setCameraVisionActive(active: Boolean, captureProvider: (() -> String?)? = null) {
        frameCaptureProvider = if (active) captureProvider else null
        _uiState.update { it.copy(isCameraVisionActive = active) }
    }

    fun dismissError() {
        _uiState.update { it.copy(errorBanner = null) }
    }

    fun dismissNotice() {
        _uiState.update { it.copy(statusNotice = null, settingsSavedNotice = null) }
    }

    fun onOrbOrMicTapped() {
        when (_uiState.value.assistantState) {
            AssistantState.IDLE -> startActiveListening()
            AssistantState.LISTENING -> stopListeningAndReturnIdle()
            AssistantState.SPEAKING -> stopSpeaking()
            AssistantState.THINKING -> Unit
        }
    }

    fun startActiveListening() {
        if (!_uiState.value.hasMicPermission) {
            _uiState.update {
                it.copy(errorBanner = "Microphone permission is required for voice input.")
            }
            return
        }
        voiceOutput.stop()
        speechController.setEchoGuardMuted(false)
        _uiState.update {
            it.copy(
                assistantState = AssistantState.LISTENING,
                liveTranscript = "",
                errorBanner = null
            )
        }
        speechController.startCommandListening()
    }

    fun stopListeningAndReturnIdle() {
        speechController.stopAll()
        _uiState.update {
            it.copy(assistantState = AssistantState.IDLE, liveTranscript = "")
        }
        resumeWakeWordIfAppropriate()
    }

    fun stopSpeaking() {
        voiceOutput.stop()
        speechController.setEchoGuardMuted(false)
        _uiState.update { it.copy(assistantState = AssistantState.IDLE) }
        resumeWakeWordIfAppropriate()
    }

    fun submitTextPrompt(prompt: String, forceVisionFrame: Boolean = false) {
        val clean = prompt.trim()
        if (clean.isBlank()) return
        if (_uiState.value.assistantState == AssistantState.THINKING) return

        voiceOutput.stop()
        speechController.stopAll()
        val capturedFrame = if (forceVisionFrame || _uiState.value.isCameraVisionActive) {
            frameCaptureProvider?.invoke()
        } else {
            null
        }
        processUserQuery(clean, capturedFrame)
    }

    // --- SpeechListenerCallbacks ---

    override fun onPartialTranscript(text: String) {
        _uiState.update { it.copy(liveTranscript = text) }
    }

    override fun onCommandRecognized(text: String) {
        val capturedFrame = if (_uiState.value.isCameraVisionActive) {
            frameCaptureProvider?.invoke()
        } else {
            null
        }
        processUserQuery(text, capturedFrame)
    }

    override fun onWakeWordDetected(inlineCommand: String?) {
        viewModelScope.launch {
            if (settings.value.activationChimeEnabled) {
                ChimePlayer.playActivationChime()
            }
            if (!inlineCommand.isNullOrBlank()) {
                val frame = if (_uiState.value.isCameraVisionActive) {
                    frameCaptureProvider?.invoke()
                } else {
                    null
                }
                processUserQuery(inlineCommand, frame)
            } else {
                _uiState.update {
                    it.copy(
                        assistantState = AssistantState.LISTENING,
                        liveTranscript = "",
                        errorBanner = null
                    )
                }
                speechController.startCommandListening()
            }
        }
    }

    override fun onCommandSilenceTimeout() {
        _uiState.update {
            it.copy(
                assistantState = AssistantState.IDLE,
                liveTranscript = ""
            )
        }
        resumeWakeWordIfAppropriate()
    }

    override fun onSpeechError(message: String, isFatal: Boolean) {
        _uiState.update {
            it.copy(
                assistantState = AssistantState.IDLE,
                liveTranscript = "",
                errorBanner = message
            )
        }
        if (!isFatal) {
            resumeWakeWordIfAppropriate()
        }
    }

    private fun processUserQuery(query: String, imageBase64: String?) {
        val currentSettings = settings.value
        if (currentSettings.geminiApiKey.isBlank()) {
            _uiState.update {
                it.copy(
                    assistantState = AssistantState.IDLE,
                    liveTranscript = query,
                    errorBanner = "Add your Gemini API key in Settings to start chatting."
                )
            }
            resumeWakeWordIfAppropriate()
            return
        }

        _uiState.update {
            it.copy(
                assistantState = AssistantState.THINKING,
                liveTranscript = query,
                errorBanner = null,
                statusNotice = null
            )
        }

        viewModelScope.launch {
            val result = repository.askEdith(userText = query, imageBase64 = imageBase64)
            result.onSuccess { reply ->
                _uiState.update { it.copy(lastReply = reply) }
                speakReply(reply)
            }.onFailure { err ->
                val errorText = when (err) {
                    is GeminiApiException -> if (err.isBadKey) {
                        "Invalid Gemini API key: ${err.message}"
                    } else {
                        err.message
                    }
                    else -> err.localizedMessage ?: "Failed to reach Gemini."
                }
                _uiState.update {
                    it.copy(
                        assistantState = AssistantState.IDLE,
                        errorBanner = errorText
                    )
                }
                resumeWakeWordIfAppropriate()
            }
        }
    }

    private suspend fun speakReply(text: String) {
        val currentSettings = settings.value
        if (currentSettings.echoGuardEnabled) {
            speechController.setEchoGuardMuted(true)
        }

        val onSpeakStart = {
            _uiState.update { it.copy(assistantState = AssistantState.SPEAKING) }
        }
        val onSpeakEnd = {
            speechController.setEchoGuardMuted(false)
            _uiState.update { it.copy(assistantState = AssistantState.IDLE) }
            resumeWakeWordIfAppropriate()
        }

        if (currentSettings.elevenLabsApiKey.isNotBlank()) {
            val audioResult = repository.synthesizeWithElevenLabs(text)
            audioResult.onSuccess { bytes ->
                val playResult = voiceOutput.playAudioBytes(
                    audioBytes = bytes,
                    onStarted = onSpeakStart,
                    onFinished = onSpeakEnd
                )
                if (playResult.isSuccess) return
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        statusNotice = "ElevenLabs unavailable (${err.message ?: "quota/error"}). Using device voice."
                    )
                }
            }
        }

        voiceOutput.speakWithSystemTts(
            text = text,
            onStarted = onSpeakStart,
            onFinished = onSpeakEnd
        )
    }

    private fun resumeWakeWordIfAppropriate() {
        val s = settings.value
        if (isForeground && s.wakeWordEnabled && _uiState.value.hasMicPermission) {
            speechController.startWakeWordLoop()
        }
    }

    // --- Settings & History Actions ---

    fun updateIdentity(userName: String, assistantName: String, wakeWord: String) {
        viewModelScope.launch {
            repository.updateIdentity(userName, assistantName, wakeWord)
            _uiState.update { it.copy(settingsSavedNotice = "Identity & wake word saved.") }
        }
    }

    fun saveGeminiKey(key: String) {
        viewModelScope.launch {
            repository.saveGeminiApiKey(key)
            _uiState.update {
                it.copy(
                    testKeyStatus = ActionStatus.Idle,
                    settingsSavedNotice = "Gemini API key saved locally."
                )
            }
        }
    }

    fun testGeminiKey(key: String) {
        viewModelScope.launch {
            repository.saveGeminiApiKey(key)
            _uiState.update { it.copy(testKeyStatus = ActionStatus.Loading) }
            val result = repository.testGeminiApiKey(key)
            _uiState.update {
                it.copy(
                    testKeyStatus = result.fold(
                        onSuccess = { msg -> ActionStatus.Success(msg) },
                        onFailure = { err -> ActionStatus.Error(err.message ?: "Key test failed.") }
                    )
                )
            }
        }
    }

    fun saveElevenLabsKey(key: String) {
        viewModelScope.launch {
            repository.saveElevenLabsApiKey(key)
            _uiState.update { it.copy(settingsSavedNotice = "ElevenLabs key saved locally.") }
        }
    }

    fun fetchElevenLabsVoices(key: String) {
        viewModelScope.launch {
            repository.saveElevenLabsApiKey(key)
            _uiState.update { it.copy(fetchVoicesStatus = ActionStatus.Loading) }
            val result = repository.fetchElevenLabsVoices(key)
            _uiState.update {
                it.copy(
                    fetchVoicesStatus = result.fold(
                        onSuccess = { list -> ActionStatus.Success("Loaded ${list.size} voices.") },
                        onFailure = { err -> ActionStatus.Error(err.message ?: "Failed to fetch voices.") }
                    )
                )
            }
        }
    }

    fun selectElevenLabsVoice(voiceId: String, voiceName: String) {
        viewModelScope.launch {
            repository.saveSelectedVoice(voiceId, voiceName)
        }
    }

    fun saveManualVoiceId(voiceId: String) {
        viewModelScope.launch {
            repository.saveManualVoiceId(voiceId)
            _uiState.update { it.copy(settingsSavedNotice = "Voice ID saved.") }
        }
    }

    fun previewSelectedVoice(apiKey: String, voiceId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(previewVoiceStatus = ActionStatus.Loading) }
            val result = repository.synthesizePreviewVoice(apiKey, voiceId)
            result.onSuccess { bytes ->
                voiceOutput.playAudioBytes(
                    audioBytes = bytes,
                    onStarted = {
                        _uiState.update { it.copy(previewVoiceStatus = ActionStatus.Success("Playing preview…")) }
                    },
                    onFinished = {
                        _uiState.update { it.copy(previewVoiceStatus = ActionStatus.Idle) }
                    }
                )
            }.onFailure { err ->
                _uiState.update {
                    it.copy(previewVoiceStatus = ActionStatus.Error(err.message ?: "Preview failed."))
                }
            }
        }
    }

    fun setActivationChime(enabled: Boolean) {
        viewModelScope.launch { repository.setActivationChime(enabled) }
    }

    fun setEchoGuard(enabled: Boolean) {
        viewModelScope.launch { repository.setEchoGuard(enabled) }
    }

    fun setCameraEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setCameraEnabled(enabled) }
    }

    fun setWakeWordEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setWakeWordEnabled(enabled)
            if (enabled) {
                if (_uiState.value.hasMicPermission && isForeground) {
                    speechController.updateConfig(
                        wakeWord = settings.value.wakeWord,
                        languageMode = settings.value.speechLanguageMode,
                        wakeWordEnabled = true,
                        hasMicPermission = true
                    )
                    speechController.startWakeWordLoop()
                }
            } else {
                if (_uiState.value.assistantState == AssistantState.IDLE) {
                    speechController.stopAll()
                }
            }
        }
    }

    fun setSpeechLanguageMode(mode: SpeechLanguageMode) {
        viewModelScope.launch {
            repository.setSpeechLanguageMode(mode)
            if (settings.value.wakeWordEnabled && _uiState.value.assistantState == AssistantState.IDLE) {
                speechController.updateConfig(
                    wakeWord = settings.value.wakeWord,
                    languageMode = mode,
                    wakeWordEnabled = true,
                    hasMicPermission = _uiState.value.hasMicPermission
                )
                speechController.startWakeWordLoop()
            }
        }
    }

    fun clearHistory() {
        viewModelScope.launch { repository.clearChatHistory() }
    }

    fun clearAllLocalData() {
        viewModelScope.launch {
            repository.clearAllLocalData()
            _uiState.update {
                it.copy(
                    liveTranscript = "",
                    lastReply = "",
                    settingsSavedNotice = "All local settings and chat history cleared."
                )
            }
        }
    }

    fun deleteMessage(id: Long) {
        viewModelScope.launch { repository.deleteMessage(id) }
    }

    override fun onCleared() {
        super.onCleared()
        speechController.destroy()
        voiceOutput.destroy()
    }
}
