package com.aiautochat.ai

data class ChatMessage(val role: String, val content: String)

interface AiProvider {
    val name: String
    suspend fun sendMessage(messages: List<ChatMessage>, systemPrompt: String): String
}
