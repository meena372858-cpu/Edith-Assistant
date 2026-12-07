package com.example.data.remote

import com.example.data.model.ChatMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

class GeminiApiException(
    val statusCode: Int,
    val isBadKey: Boolean,
    override val message: String
) : Exception(message)

class GeminiApiClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun testApiKey(apiKey: String): Result<String> = withContext(Dispatchers.IO) {
        val trimmed = apiKey.trim()
        if (trimmed.isBlank()) {
            return@withContext Result.failure(
                GeminiApiException(400, true, "Please enter a Gemini API key first.")
            )
        }

        val request = Request.Builder()
            .url("https://generativelanguage.googleapis.com/v1beta/models?pageSize=5")
            .addHeader("x-goog-api-key", trimmed)
            .get()
            .build()

        try {
            client.newCall(request).execute().use { response ->
                val bodyString = response.body?.string().orEmpty()
                if (response.isSuccessful) {
                    val models = runCatching {
                        JSONObject(bodyString).optJSONArray("models")?.length() ?: 0
                    }.getOrDefault(0)
                    Result.success("Gemini API key verified ($models models reachable).")
                } else {
                    val errorMsg = parseErrorMessage(bodyString, response.code)
                    val badKey = response.code in listOf(400, 401, 403) ||
                        errorMsg.contains("API key", ignoreCase = true)
                    Result.failure(GeminiApiException(response.code, badKey, errorMsg))
                }
            }
        } catch (e: IOException) {
            Result.failure(
                GeminiApiException(0, false, "Network error while verifying key: ${e.localizedMessage ?: "No internet"}")
            )
        }
    }

    suspend fun generateReply(
        apiKey: String,
        systemPrompt: String,
        history: List<ChatMessage>,
        userPrompt: String,
        imageBase64: String? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        val trimmedKey = apiKey.trim()
        if (trimmedKey.isBlank()) {
            return@withContext Result.failure(
                GeminiApiException(401, true, "Gemini API key is missing. Add it in Settings.")
            )
        }

        val contentsArray = JSONArray()
        // Include up to last 12 messages for conversational continuity
        history.takeLast(12).forEach { msg ->
            val role = if (msg.role == "model") "model" else "user"
            contentsArray.put(
                JSONObject().apply {
                    put("role", role)
                    put(
                        "parts",
                        JSONArray().put(
                            JSONObject().put("text", msg.content)
                        )
                    )
                }
            )
        }

        val currentParts = JSONArray()
        if (!imageBase64.isNullOrBlank()) {
            currentParts.put(
                JSONObject().apply {
                    put(
                        "inline_data",
                        JSONObject().apply {
                            put("mime_type", "image/jpeg")
                            put("data", imageBase64)
                        }
                    )
                }
            )
        }
        currentParts.put(JSONObject().put("text", userPrompt))

        contentsArray.put(
            JSONObject().apply {
                put("role", "user")
                put("parts", currentParts)
            }
        )

        val payload = JSONObject().apply {
            put(
                "system_instruction",
                JSONObject().put(
                    "parts",
                    JSONArray().put(JSONObject().put("text", systemPrompt))
                )
            )
            put("contents", contentsArray)
            put(
                "generationConfig",
                JSONObject().apply {
                    put("temperature", 0.7)
                    put("maxOutputTokens", 350)
                }
            )
        }

        val request = Request.Builder()
            .url("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent")
            .addHeader("x-goog-api-key", trimmedKey)
            .addHeader("Content-Type", "application/json")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()

        try {
            client.newCall(request).execute().use { response ->
                val bodyString = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val errorMsg = parseErrorMessage(bodyString, response.code)
                    val badKey = response.code in listOf(400, 401, 403) ||
                        errorMsg.contains("API key", ignoreCase = true)
                    return@withContext Result.failure(
                        GeminiApiException(response.code, badKey, errorMsg)
                    )
                }

                val root = JSONObject(bodyString)
                val candidates = root.optJSONArray("candidates")
                if (candidates == null || candidates.length() == 0) {
                    return@withContext Result.failure(
                        GeminiApiException(200, false, "Edith didn't receive a response from Gemini.")
                    )
                }

                val parts = candidates.getJSONObject(0)
                    .optJSONObject("content")
                    ?.optJSONArray("parts")

                val sb = StringBuilder()
                if (parts != null) {
                    for (i in 0 until parts.length()) {
                        val t = parts.getJSONObject(i).optString("text")
                        if (t.isNotBlank()) {
                            if (sb.isNotEmpty()) sb.append(' ')
                            sb.append(t.trim())
                        }
                    }
                }

                val reply = sb.toString().trim()
                if (reply.isBlank()) {
                    Result.failure(GeminiApiException(200, false, "Gemini returned an empty reply."))
                } else {
                    Result.success(reply)
                }
            }
        } catch (e: IOException) {
            Result.failure(
                GeminiApiException(0, false, "Connection failed: ${e.localizedMessage ?: "Check internet"}")
            )
        } catch (e: Exception) {
            Result.failure(
                GeminiApiException(0, false, e.localizedMessage ?: "Unexpected Gemini error.")
            )
        }
    }

    private fun parseErrorMessage(body: String, code: Int): String {
        val apiMessage = runCatching {
            JSONObject(body).optJSONObject("error")?.optString("message")
        }.getOrNull()

        return when {
            !apiMessage.isNullOrBlank() -> apiMessage
            code == 400 || code == 401 || code == 403 ->
                "Invalid or unauthorized Gemini API key (HTTP $code)."
            code == 429 -> "Gemini API rate limit reached. Please wait a moment and try again."
            else -> "Gemini request failed (HTTP $code)."
        }
    }
}
