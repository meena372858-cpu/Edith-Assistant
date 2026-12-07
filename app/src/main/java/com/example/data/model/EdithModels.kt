package com.example.data.model

enum class AssistantState {
    IDLE,
    LISTENING,
    THINKING,
    SPEAKING
}

enum class SpeechLanguageMode(val label: String, val localeTag: String) {
    AUTO("Auto (HI / EN)", "en-IN"),
    HINDI("Hindi (हिन्दी)", "hi-IN"),
    ENGLISH("English (India)", "en-IN")
}

data class ElevenLabsVoice(
    val voiceId: String,
    val name: String,
    val category: String = "",
    val previewUrl: String? = null
)

data class UserSettings(
    val userName: String = "",
    val assistantName: String = "Edith",
    val wakeWord: String = "Hello Edith",
    val geminiApiKey: String = "",
    val elevenLabsApiKey: String = "",
    val selectedVoiceId: String = "",
    val selectedVoiceName: String = "",
    val manualVoiceId: String = "",
    val cachedVoices: List<ElevenLabsVoice> = emptyList(),
    val activationChimeEnabled: Boolean = true,
    val echoGuardEnabled: Boolean = true,
    val cameraEnabled: Boolean = true,
    val speechLanguageMode: SpeechLanguageMode = SpeechLanguageMode.AUTO,
    val wakeWordEnabled: Boolean = true
) {
    val effectiveVoiceId: String
        get() = manualVoiceId.trim().ifBlank { selectedVoiceId.trim() }
}
