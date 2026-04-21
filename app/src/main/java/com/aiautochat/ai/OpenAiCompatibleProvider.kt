package com.aiautochat.ai

import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

/**
 * Works with any OpenAI-compatible API: DeepSeek, OpenAI, Groq, Mistral, Ollama, etc.
 */
class OpenAiCompatibleProvider(
    override val name: String,
    private val apiKey: String,
    private val model: String,
    private val baseUrl: String
) : AiProvider {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val gson = Gson()

    override suspend fun sendMessage(messages: List<ChatMessage>, systemPrompt: String): String =
        withContext(Dispatchers.IO) {
            if (apiKey.isBlank()) throw IllegalStateException("API key is not set for $name")
            if (baseUrl.isBlank()) throw IllegalStateException("API endpoint is not set for $name")

            val allMessages: List<Map<String, String>> =
                listOf(mapOf("role" to "system", "content" to systemPrompt)) +
                        messages.map { mapOf("role" to it.role, "content" to it.content) }

            val requestBody = mapOf(
                "model" to model,
                "messages" to allMessages,
                "max_tokens" to 1024
            )

            val json = gson.toJson(requestBody)
            val body = json.toRequestBody("application/json".toMediaType())

            val url = "${baseUrl.trimEnd('/')}/chat/completions"
            val request = Request.Builder()
                .url(url)
                .addHeader("Authorization", "Bearer $apiKey")
                .addHeader("Content-Type", "application/json")
                .post(body)
                .build()

            val response = client.newCall(request).execute()
            val responseBody = response.body?.string() ?: throw Exception("Empty response from $name")

            if (!response.isSuccessful) {
                val errorMsg = try {
                    val err = gson.fromJson(responseBody, Map::class.java)
                    (err["error"] as? Map<*, *>)?.get("message") as? String ?: responseBody
                } catch (_: Exception) { responseBody }
                throw Exception("$name API error ${response.code}: $errorMsg")
            }

            // OpenAI-compatible response: {"choices": [{"message": {"content": "..."}}]}
            @Suppress("UNCHECKED_CAST")
            val jsonObj = gson.fromJson(responseBody, Map::class.java)
            val choices = jsonObj["choices"] as? List<*>
                ?: throw Exception("Unexpected $name response format")
            val firstChoice = choices.firstOrNull() as? Map<*, *>
                ?: throw Exception("No choices in $name response")
            val message = firstChoice["message"] as? Map<*, *>
                ?: throw Exception("No message in $name choice")
            message["content"] as? String
                ?: throw Exception("No content in $name message")
        }
}
