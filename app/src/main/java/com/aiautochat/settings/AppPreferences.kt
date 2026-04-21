package com.aiautochat.settings

import android.content.Context
import android.content.SharedPreferences

class AppPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var selectedProvider: String
        get() = prefs.getString(KEY_PROVIDER, PROVIDER_CLAUDE) ?: PROVIDER_CLAUDE
        set(value) = prefs.edit().putString(KEY_PROVIDER, value).apply()

    var claudeApiKey: String
        get() = prefs.getString(KEY_CLAUDE_API_KEY, "") ?: ""
        set(value) = prefs.edit().putString(KEY_CLAUDE_API_KEY, value).apply()

    var claudeModel: String
        get() = prefs.getString(KEY_CLAUDE_MODEL, DEFAULT_CLAUDE_MODEL) ?: DEFAULT_CLAUDE_MODEL
        set(value) = prefs.edit().putString(KEY_CLAUDE_MODEL, value).apply()

    var deepseekApiKey: String
        get() = prefs.getString(KEY_DEEPSEEK_API_KEY, "") ?: ""
        set(value) = prefs.edit().putString(KEY_DEEPSEEK_API_KEY, value).apply()

    var deepseekModel: String
        get() = prefs.getString(KEY_DEEPSEEK_MODEL, DEFAULT_DEEPSEEK_MODEL) ?: DEFAULT_DEEPSEEK_MODEL
        set(value) = prefs.edit().putString(KEY_DEEPSEEK_MODEL, value).apply()

    var openaiApiKey: String
        get() = prefs.getString(KEY_OPENAI_API_KEY, "") ?: ""
        set(value) = prefs.edit().putString(KEY_OPENAI_API_KEY, value).apply()

    var openaiModel: String
        get() = prefs.getString(KEY_OPENAI_MODEL, DEFAULT_OPENAI_MODEL) ?: DEFAULT_OPENAI_MODEL
        set(value) = prefs.edit().putString(KEY_OPENAI_MODEL, value).apply()

    var customApiKey: String
        get() = prefs.getString(KEY_CUSTOM_API_KEY, "") ?: ""
        set(value) = prefs.edit().putString(KEY_CUSTOM_API_KEY, value).apply()

    var customApiEndpoint: String
        get() = prefs.getString(KEY_CUSTOM_ENDPOINT, "") ?: ""
        set(value) = prefs.edit().putString(KEY_CUSTOM_ENDPOINT, value).apply()

    var customModel: String
        get() = prefs.getString(KEY_CUSTOM_MODEL, "") ?: ""
        set(value) = prefs.edit().putString(KEY_CUSTOM_MODEL, value).apply()

    var ttsSpeechRate: Float
        get() = prefs.getFloat(KEY_TTS_RATE, 1.0f)
        set(value) = prefs.edit().putFloat(KEY_TTS_RATE, value).apply()

    var systemPrompt: String
        get() = prefs.getString(KEY_SYSTEM_PROMPT, DEFAULT_SYSTEM_PROMPT) ?: DEFAULT_SYSTEM_PROMPT
        set(value) = prefs.edit().putString(KEY_SYSTEM_PROMPT, value).apply()

    fun hasApiKeyForProvider(provider: String): Boolean = when (provider) {
        PROVIDER_CLAUDE -> claudeApiKey.isNotEmpty()
        PROVIDER_DEEPSEEK -> deepseekApiKey.isNotEmpty()
        PROVIDER_OPENAI -> openaiApiKey.isNotEmpty()
        PROVIDER_CUSTOM -> customApiKey.isNotEmpty() && customApiEndpoint.isNotEmpty()
        else -> false
    }

    fun hasCurrentApiKey(): Boolean = hasApiKeyForProvider(selectedProvider)

    companion object {
        private const val PREFS_NAME = "ai_auto_chat_prefs"

        const val PROVIDER_CLAUDE = "claude"
        const val PROVIDER_DEEPSEEK = "deepseek"
        const val PROVIDER_OPENAI = "openai"
        const val PROVIDER_CUSTOM = "custom"

        private const val KEY_PROVIDER = "provider"
        private const val KEY_CLAUDE_API_KEY = "claude_api_key"
        private const val KEY_CLAUDE_MODEL = "claude_model"
        private const val KEY_DEEPSEEK_API_KEY = "deepseek_api_key"
        private const val KEY_DEEPSEEK_MODEL = "deepseek_model"
        private const val KEY_OPENAI_API_KEY = "openai_api_key"
        private const val KEY_OPENAI_MODEL = "openai_model"
        private const val KEY_CUSTOM_API_KEY = "custom_api_key"
        private const val KEY_CUSTOM_ENDPOINT = "custom_endpoint"
        private const val KEY_CUSTOM_MODEL = "custom_model"
        private const val KEY_TTS_RATE = "tts_rate"
        private const val KEY_SYSTEM_PROMPT = "system_prompt"

        const val DEFAULT_CLAUDE_MODEL = "claude-sonnet-4-6"
        const val DEFAULT_DEEPSEEK_MODEL = "deepseek-chat"
        const val DEFAULT_OPENAI_MODEL = "gpt-4o"
        const val DEFAULT_SYSTEM_PROMPT =
            "You are a helpful voice assistant in a car. Keep responses concise and spoken-word friendly. Avoid bullet points, markdown, or lengthy lists — answer in 1-3 clear sentences unless more detail is truly needed."
    }
}
