package com.aiautochat.ai

import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

class ClaudeProvider(
    private val apiKey: String,
    private val model: String = "claude-sonnet-4-6"
) : AiProvider {

    override val name = "Claude ($model)"

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val gson = Gson()

    override suspend fun sendMessage(messages: List<ChatMessage>, systemPrompt: String): String =
        withContext(Dispatchers.IO) {
            if (apiKey.isBlank()) throw IllegalStateException("Anthropic API key is not set")

            val requestMessages = messages.map {
                mapOf("role" to it.role, "content" to it.content)
            }

            val requestBody = mapOf(
                "model" to model,
                "max_tokens" to 1024,
                "system" to systemPrompt,
                "messages" to requestMessages
            )

            val json = gson.toJson(requestBody)
            val body = json.toRequestBody("application/json".toMediaType())

            val request = Request.Builder()
                .url("https://api.anthropic.com/v1/messages")
                .addHeader("x-api-key", apiKey)
                .addHeader("anthropic-version", "2023-06-01")
                .addHeader("content-type", "application/json")
                .post(body)
                .build()

            val response = client.newCall(request).execute()
            val responseBody = response.body?.string() ?: throw Exception("Empty response from Claude")

            if (!response.isSuccessful) {
                val errorMsg = try {
                    val err = gson.fromJson(responseBody, Map::class.java)
                    (err["error"] as? Map<*, *>)?.get("message") as? String ?: responseBody
                } catch (_: Exception) { responseBody }
                throw Exception("Claude API error ${response.code}: $errorMsg")
            }

            // Anthropic response format: {"content": [{"type": "text", "text": "..."}]}
            @Suppress("UNCHECKED_CAST")
            val jsonObj = gson.fromJson(responseBody, Map::class.java)
            val content = jsonObj["content"] as? List<*>
                ?: throw Exception("Unexpected Claude response format")
            val firstBlock = content.firstOrNull() as? Map<*, *>
                ?: throw Exception("Empty content in Claude response")
            firstBlock["text"] as? String
                ?: throw Exception("No text block in Claude response")
        }
}
