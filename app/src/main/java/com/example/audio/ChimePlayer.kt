package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

object ChimePlayer {

    suspend fun playActivationChime() = withContext(Dispatchers.IO) {
        runCatching {
            val sampleRate = 44100
            val totalDurationSec = 0.28
            val totalSamples = (sampleRate * totalDurationSec).toInt()
            val pcm = ShortArray(totalSamples)

            val note1End = (sampleRate * 0.11).toInt()
            val freq1 = 587.33 // D5
            val freq2 = 880.00 // A5

            for (i in 0 until totalSamples) {
                val t = i.toDouble() / sampleRate
                val sample = if (i < note1End) {
                    val localT = i.toDouble() / sampleRate
                    val env = exp(-localT * 18.0) * (1.0 - exp(-localT * 220.0))
                    sin(2.0 * PI * freq1 * t) * env
                } else {
                    val localT = (i - note1End).toDouble() / sampleRate
                    val env = exp(-localT * 14.0) * (1.0 - exp(-localT * 220.0))
                    sin(2.0 * PI * freq2 * t) * env
                }
                pcm[i] = (sample * Short.MAX_VALUE * 0.35).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    .toShort()
            }

            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANT)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(pcm.size * 2)
                .build()

            track.write(pcm, 0, pcm.size)
            track.play()
            kotlinx.coroutines.delay(300)
            track.stop()
            track.release()
        }
    }
}
