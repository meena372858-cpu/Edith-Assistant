package com.example.audio

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import com.example.data.model.SpeechLanguageMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class RecognitionMode {
    STOPPED,
    WAKE_WORD,
    COMMAND
}

interface SpeechListenerCallbacks {
    fun onPartialTranscript(text: String)
    fun onCommandRecognized(text: String)
    fun onWakeWordDetected(inlineCommand: String?)
    fun onCommandSilenceTimeout()
    fun onSpeechError(message: String, isFatal: Boolean)
}

class SpeechRecognitionController(
    private val context: Context,
    private val callbacks: SpeechListenerCallbacks
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var speechRecognizer: SpeechRecognizer? = null

    private var currentMode: RecognitionMode = RecognitionMode.STOPPED
    private var wakeWordPhrase: String = "Hello Edith"
    private var languageMode: SpeechLanguageMode = SpeechLanguageMode.AUTO
    private var wakeWordEnabled: Boolean = true
    private var hasMicPermission: Boolean = false
    private var echoGuardMuted: Boolean = false
    private var autoToggleIndex: Int = 0
    private var isCurrentlyListening: Boolean = false
    private var restartRunnable: Runnable? = null

    private val _rmsLevel = MutableStateFlow(0f)
    val rmsLevel: StateFlow<Float> = _rmsLevel.asStateFlow()

    private val _isRecognizerAvailable = MutableStateFlow(
        SpeechRecognizer.isRecognitionAvailable(context)
    )
    val isRecognizerAvailable: StateFlow<Boolean> = _isRecognizerAvailable.asStateFlow()

    fun updateConfig(
        wakeWord: String,
        languageMode: SpeechLanguageMode,
        wakeWordEnabled: Boolean,
        hasMicPermission: Boolean
    ) {
        this.wakeWordPhrase = wakeWord.ifBlank { "Hello Edith" }
        this.languageMode = languageMode
        this.wakeWordEnabled = wakeWordEnabled
        this.hasMicPermission = hasMicPermission
    }

    fun setEchoGuardMuted(muted: Boolean) {
        mainHandler.post {
            echoGuardMuted = muted
            if (muted) {
                if (currentMode == RecognitionMode.WAKE_WORD) {
                    stopInternal(keepModeAsStopped = true)
                }
            } else {
                if (wakeWordEnabled && hasMicPermission && currentMode == RecognitionMode.STOPPED) {
                    startWakeWordLoop()
                }
            }
        }
    }

    fun startWakeWordLoop() {
        mainHandler.post {
            if (!wakeWordEnabled || !hasMicPermission || echoGuardMuted) {
                return@post
            }
            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                _isRecognizerAvailable.value = false
                return@post
            }
            _isRecognizerAvailable.value = true
            cancelScheduledRestart()
            currentMode = RecognitionMode.WAKE_WORD
            startListeningSession(isWakeMode = true)
        }
    }

    fun startCommandListening() {
        mainHandler.post {
            if (!hasMicPermission) {
                callbacks.onSpeechError("Microphone permission is required for voice input.", isFatal = true)
                return@post
            }
            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                _isRecognizerAvailable.value = false
                callbacks.onSpeechError(
                    "Speech recognition is unavailable on this device. You can type below.",
                    isFatal = true
                )
                return@post
            }
            _isRecognizerAvailable.value = true
            cancelScheduledRestart()
            currentMode = RecognitionMode.COMMAND
            startListeningSession(isWakeMode = false)
        }
    }

    fun stopAll() {
        mainHandler.post {
            cancelScheduledRestart()
            stopInternal(keepModeAsStopped = true)
        }
    }

    fun destroy() {
        mainHandler.post {
            cancelScheduledRestart()
            isCurrentlyListening = false
            currentMode = RecognitionMode.STOPPED
            _rmsLevel.value = 0f
            runCatching { speechRecognizer?.destroy() }
            speechRecognizer = null
        }
    }

    private fun stopInternal(keepModeAsStopped: Boolean) {
        cancelScheduledRestart()
        isCurrentlyListening = false
        _rmsLevel.value = 0f
        if (keepModeAsStopped) {
            currentMode = RecognitionMode.STOPPED
        }
        runCatching {
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        }
        speechRecognizer = null
    }

    private fun cancelScheduledRestart() {
        restartRunnable?.let { mainHandler.removeCallbacks(it) }
        restartRunnable = null
    }

    private fun scheduleWakeRestart(delayMs: Long) {
        cancelScheduledRestart()
        if (!wakeWordEnabled || !hasMicPermission || echoGuardMuted) return
        if (currentMode != RecognitionMode.WAKE_WORD) return

        val runnable = Runnable {
            if (wakeWordEnabled && hasMicPermission && !echoGuardMuted && currentMode == RecognitionMode.WAKE_WORD) {
                startListeningSession(isWakeMode = true)
            }
        }
        restartRunnable = runnable
        mainHandler.postDelayed(runnable, delayMs)
    }

    private fun startListeningSession(isWakeMode: Boolean) {
        runCatching {
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        }
        speechRecognizer = null
        isCurrentlyListening = false

        val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
        speechRecognizer = recognizer
        recognizer.setRecognitionListener(createListener(isWakeMode))

        val locale = when (languageMode) {
            SpeechLanguageMode.HINDI -> "hi-IN"
            SpeechLanguageMode.ENGLISH -> "en-IN"
            SpeechLanguageMode.AUTO -> {
                val chosen = if (autoToggleIndex % 2 == 0) "en-IN" else "hi-IN"
                autoToggleIndex++
                chosen
            }
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, locale)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, locale)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            if (isWakeMode) {
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1500L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1200L)
            } else {
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2200L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1800L)
            }
        }

        runCatching {
            isCurrentlyListening = true
            recognizer.startListening(intent)
        }.onFailure { err ->
            isCurrentlyListening = false
            _rmsLevel.value = 0f
            if (isWakeMode) {
                scheduleWakeRestart(1000L)
            } else {
                currentMode = RecognitionMode.STOPPED
                callbacks.onSpeechError(
                    err.localizedMessage ?: "Could not start speech recognition.",
                    isFatal = false
                )
            }
        }
    }

    private fun createListener(isWakeMode: Boolean): RecognitionListener {
        return object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {
                // Typical SpeechRecognizer rmsdB ranges from -2f to ~10f
                val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                _rmsLevel.value = if (isWakeMode) normalized * 0.45f else normalized
            }

            override fun onBufferReceived(buffer: ByteArray?) {}

            override fun onEndOfSpeech() {
                isCurrentlyListening = false
                _rmsLevel.value = 0f
            }

            override fun onError(error: Int) {
                isCurrentlyListening = false
                _rmsLevel.value = 0f

                if (isWakeMode) {
                    if (currentMode != RecognitionMode.WAKE_WORD) return
                    val delay = when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH,
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> 350L
                        SpeechRecognizer.ERROR_RECOGNIZER_BUSY,
                        SpeechRecognizer.ERROR_CLIENT -> 800L
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                            currentMode = RecognitionMode.STOPPED
                            callbacks.onSpeechError("Microphone permission denied.", isFatal = true)
                            return
                        }
                        else -> 1200L
                    }
                    scheduleWakeRestart(delay)
                } else {
                    if (currentMode != RecognitionMode.COMMAND) return
                    currentMode = RecognitionMode.STOPPED
                    when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH,
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> {
                            callbacks.onCommandSilenceTimeout()
                        }
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                            callbacks.onSpeechError("Microphone permission is required.", isFatal = true)
                        }
                        SpeechRecognizer.ERROR_NETWORK,
                        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> {
                            callbacks.onSpeechError("Speech recognition needs a network connection.", isFatal = false)
                        }
                        SpeechRecognizer.ERROR_CLIENT -> {
                            // Cancelled intentionally or busy
                            callbacks.onCommandSilenceTimeout()
                        }
                        else -> {
                            callbacks.onSpeechError("Couldn't hear clearly (error $error). Try again.", isFatal = false)
                        }
                    }
                }
            }

            override fun onResults(results: Bundle?) {
                isCurrentlyListening = false
                _rmsLevel.value = 0f
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                val best = matches.firstOrNull()?.trim().orEmpty()

                if (isWakeMode) {
                    if (currentMode != RecognitionMode.WAKE_WORD) return
                    val matchResult = matches.firstNotNullOfOrNull { extractWakeCommand(it) }
                    if (matchResult != null) {
                        currentMode = RecognitionMode.STOPPED
                        callbacks.onWakeWordDetected(matchResult.ifBlank { null })
                    } else {
                        scheduleWakeRestart(300L)
                    }
                } else {
                    if (currentMode != RecognitionMode.COMMAND) return
                    currentMode = RecognitionMode.STOPPED
                    if (best.isNotBlank()) {
                        callbacks.onCommandRecognized(best)
                    } else {
                        callbacks.onCommandSilenceTimeout()
                    }
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                val partial = matches.firstOrNull()?.trim().orEmpty()
                if (partial.isBlank()) return

                if (isWakeMode) {
                    if (currentMode != RecognitionMode.WAKE_WORD) return
                    val inlineCmd = matches.firstNotNullOfOrNull { extractWakeCommand(it) }
                    if (inlineCmd != null && inlineCmd.isBlank()) {
                        // Wake word heard cleanly by itself — switch immediately!
                        stopInternal(keepModeAsStopped = true)
                        callbacks.onWakeWordDetected(null)
                    }
                } else {
                    if (currentMode == RecognitionMode.COMMAND) {
                        callbacks.onPartialTranscript(partial)
                    }
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        }
    }

    /**
     * Returns null if wake word is NOT present, empty string if ONLY wake word is present,
     * or the trailing command if user spoke a command immediately after the wake word.
     */
    private fun extractWakeCommand(transcript: String): String? {
        val cleaned = transcript.lowercase()
            .replace(Regex("[,.!?।]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (cleaned.isBlank()) return null

        val configured = wakeWordPhrase.lowercase()
            .replace(Regex("[,.!?।]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

        val candidates = buildList {
            if (configured.isNotBlank()) add(configured)
            if (configured == "hello edith" || configured.contains("edith")) {
                add("hello edith")
                add("hello edit")
                add("hello adith")
                add("hey edith")
                add("ok edith")
                add("हेलो एडिथ")
                add("हेलो एडिट")
                add("हे एडिथ")
            }
        }.distinct()

        for (wake in candidates) {
            val idx = cleaned.indexOf(wake)
            if (idx >= 0) {
                val after = cleaned.substring(idx + wake.length).trim()
                return after
            }
        }
        return null
    }
}
