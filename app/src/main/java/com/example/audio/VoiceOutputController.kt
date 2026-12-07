package com.example.audio

import android.content.Context
import android.media.MediaPlayer
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.UUID

class VoiceOutputController(
    private val context: Context
) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var mediaPlayer: MediaPlayer? = null
    private var onCompleteCallback: (() -> Unit)? = null

    init {
        tts = TextToSpeech(context.applicationContext, this)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            ttsReady = true
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {}
                override fun onDone(utteranceId: String?) {
                    onCompleteCallback?.invoke()
                    onCompleteCallback = null
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    onCompleteCallback?.invoke()
                    onCompleteCallback = null
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    onCompleteCallback?.invoke()
                    onCompleteCallback = null
                }
            })
        }
    }

    suspend fun playAudioBytes(
        audioBytes: ByteArray,
        onStarted: () -> Unit,
        onFinished: () -> Unit
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(context.cacheDir, "edith_voice_${System.currentTimeMillis()}.mp3")
            file.writeBytes(audioBytes)

            withContext(Dispatchers.Main) {
                stopPlaybackOnly()
                val player = MediaPlayer()
                mediaPlayer = player
                player.setDataSource(file.absolutePath)
                player.setOnPreparedListener { mp ->
                    onStarted()
                    mp.start()
                }
                player.setOnCompletionListener { mp ->
                    runCatching { mp.release() }
                    if (mediaPlayer === mp) mediaPlayer = null
                    runCatching { file.delete() }
                    onFinished()
                }
                player.setOnErrorListener { mp, _, _ ->
                    runCatching { mp.release() }
                    if (mediaPlayer === mp) mediaPlayer = null
                    runCatching { file.delete() }
                    onFinished()
                    true
                }
                player.prepareAsync()
            }
        }
    }

    fun speakWithSystemTts(
        text: String,
        onStarted: () -> Unit,
        onFinished: () -> Unit
    ) {
        stopPlaybackOnly()
        val engine = tts
        if (!ttsReady || engine == null) {
            onFinished()
            return
        }

        val targetLocale = selectLocaleForText(text)
        val availability = engine.isLanguageAvailable(targetLocale)
        if (availability >= TextToSpeech.LANG_AVAILABLE) {
            engine.language = targetLocale
        } else {
            val fallbackIn = Locale("en", "IN")
            if (engine.isLanguageAvailable(fallbackIn) >= TextToSpeech.LANG_AVAILABLE) {
                engine.language = fallbackIn
            } else {
                engine.language = Locale.US
            }
        }

        onCompleteCallback = onFinished
        onStarted()
        val utteranceId = UUID.randomUUID().toString()
        val params = Bundle()
        val result = engine.speak(text, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
        if (result == TextToSpeech.ERROR) {
            onCompleteCallback = null
            onFinished()
        }
    }

    fun stop() {
        stopPlaybackOnly()
        onCompleteCallback = null
    }

    fun destroy() {
        stop()
        runCatching { tts?.shutdown() }
        tts = null
    }

    private fun stopPlaybackOnly() {
        runCatching {
            mediaPlayer?.let { mp ->
                if (mp.isPlaying) mp.stop()
                mp.release()
            }
        }
        mediaPlayer = null
        runCatching { tts?.stop() }
    }

    private fun selectLocaleForText(text: String): Locale {
        val hasDevanagari = text.any { ch -> ch in '\u0900'..'\u097F' }
        return if (hasDevanagari) {
            Locale("hi", "IN")
        } else {
            Locale("en", "IN")
        }
    }
}
