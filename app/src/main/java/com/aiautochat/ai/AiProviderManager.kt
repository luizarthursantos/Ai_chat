package com.aiautochat.ai

import android.content.Context
import com.aiautochat.settings.AppPreferences

class AiProviderManager(private val context: Context) {

    private val prefs = AppPreferences(context)
    private val conversationHistory = mutableListOf<ChatMessage>()

    fun getCurrentProvider(): AiProvider = when (prefs.selectedProvider) {
        AppPreferences.PROVIDER_CLAUDE ->
            ClaudeProvider(prefs.claudeApiKey, prefs.claudeModel)

        AppPreferences.PROVIDER_DEEPSEEK ->
            OpenAiCompatibleProvider(
                name = "DeepSeek",
                apiKey = prefs.deepseekApiKey,
                model = prefs.deepseekModel,
                baseUrl = "https://api.deepseek.com"
            )

        AppPreferences.PROVIDER_OPENAI ->
            OpenAiCompatibleProvider(
                name = "OpenAI",
                apiKey = prefs.openaiApiKey,
                model = prefs.openaiModel,
                baseUrl = "https://api.openai.com/v1"
            )

        AppPreferences.PROVIDER_CUSTOM ->
            OpenAiCompatibleProvider(
                name = "Custom",
                apiKey = prefs.customApiKey,
                model = prefs.customModel,
                baseUrl = prefs.customApiEndpoint
            )

        else -> ClaudeProvider(prefs.claudeApiKey, prefs.claudeModel)
    }

    suspend fun chat(userMessage: String): String {
        conversationHistory.add(ChatMessage("user", userMessage))

        val provider = getCurrentProvider()
        val response = provider.sendMessage(
            messages = conversationHistory.takeLast(20),
            systemPrompt = prefs.systemPrompt
        )

        conversationHistory.add(ChatMessage("assistant", response))
        return response
    }

    fun clearHistory() {
        conversationHistory.clear()
    }

    fun getHistory(): List<ChatMessage> = conversationHistory.toList()

    fun hasApiKey(): Boolean = prefs.hasCurrentApiKey()

    fun getProviderName(): String = getCurrentProvider().name
}
