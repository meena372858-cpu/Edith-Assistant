package com.example.data.remote

import com.example.data.model.ElevenLabsVoice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

class ElevenLabsException(
    val statusCode: Int,
    val shouldFallback: Boolean,
    override val message: String
) : Exception(message)

class ElevenLabsApiClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun fetchVoices(apiKey: String): Result<List<ElevenLabsVoice>> = withContext(Dispatchers.IO) {
        val trimmed = apiKey.trim()
        if (trimmed.isBlank()) {
            return@withContext Result.failure(
                ElevenLabsException(400, true, "Enter your ElevenLabs API key first.")
            )
        }

        val request = Request.Builder()
            .url("https://api.elevenlabs.io/v1/voices")
            .addHeader("xi-api-key", trimmed)
            .get()
            .build()

        try {
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val detail = parseDetail(body, response.code)
                    return@withContext Result.failure(
                        ElevenLabsException(response.code, true, detail)
                    )
                }

                val voicesJson = JSONObject(body).optJSONArray("voices")
                val voices = buildList {
                    if (voicesJson != null) {
                        for (i in 0 until voicesJson.length()) {
                            val obj = voicesJson.getJSONObject(i)
                            val id = obj.optString("voice_id")
                            val name = obj.optString("name")
                            if (id.isNotBlank() && name.isNotBlank()) {
                                add(
                                    ElevenLabsVoice(
                                        voiceId = id,
                                        name = name,
                                        category = obj.optString("category"),
                                        previewUrl = obj.optString("preview_url").ifBlank { null }
                                    )
                                )
                            }
                        }
                    }
                }
                Result.success(voices)
            }
        } catch (e: IOException) {
            Result.failure(
                ElevenLabsException(0, true, "Network error fetching voices: ${e.localizedMessage ?: "No internet"}")
            )
        } catch (e: Exception) {
            Result.failure(
                ElevenLabsException(0, true, e.localizedMessage ?: "Failed to parse ElevenLabs voices.")
            )
        }
    }

    suspend fun synthesizeSpeech(
        apiKey: String,
        voiceId: String,
        text: String
    ): Result<ByteArray> = withContext(Dispatchers.IO) {
        val trimmedKey = apiKey.trim()
        val effectiveVoiceId = voiceId.trim().ifBlank { DEFAULT_VOICE_ID }
        if (trimmedKey.isBlank()) {
            return@withContext Result.failure(
                ElevenLabsException(401, true, "ElevenLabs API key not set.")
            )
        }

        val payload = JSONObject().apply {
            put("text", text)
            put("model_id", MODEL_ID)
            put(
                "voice_settings",
                JSONObject().apply {
                    put("stability", 0.5)
                    put("similarity_boost", 0.75)
                }
            )
        }

        val request = Request.Builder()
            .url("https://api.elevenlabs.io/v1/text-to-speech/$effectiveVoiceId")
            .addHeader("xi-api-key", trimmedKey)
            .addHeader("Accept", "audio/mpeg")
            .addHeader("Content-Type", "application/json")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()

        try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val errBody = response.body?.string().orEmpty()
                    val detail = parseDetail(errBody, response.code)
                    return@withContext Result.failure(
                        ElevenLabsException(response.code, true, detail)
                    )
                }

                val bytes = response.body?.bytes()
                if (bytes == null || bytes.isEmpty()) {
                    Result.failure(
                        ElevenLabsException(200, true, "ElevenLabs returned empty audio.")
                    )
                } else {
                    Result.success(bytes)
                }
            }
        } catch (e: IOException) {
            Result.failure(
                ElevenLabsException(0, true, "ElevenLabs network error: ${e.localizedMessage ?: "No internet"}")
            )
        } catch (e: Exception) {
            Result.failure(
                ElevenLabsException(0, true, e.localizedMessage ?: "ElevenLabs synthesis failed.")
            )
        }
    }

    private fun parseDetail(body: String, code: Int): String {
        val msg = runCatching {
            val obj = JSONObject(body)
            val detail = obj.opt("detail")
            when (detail) {
                is JSONObject -> detail.optString("message")
                is String -> detail
                else -> obj.optString("message")
            }
        }.getOrNull()

        return when {
            !msg.isNullOrBlank() -> msg
            code == 401 -> "Invalid ElevenLabs API key."
            code == 402 || code == 429 -> "ElevenLabs quota reached or rate limited."
            else -> "ElevenLabs error (HTTP $code)."
        }
    }

    companion object {
        const val MODEL_ID = "eleven_multilingual_v2"
        // Default public multilingual-capable voice (Rachel) when user only enters key
        const val DEFAULT_VOICE_ID = "21m00Tcm4TlvDq8ikWAM"
    }
}
