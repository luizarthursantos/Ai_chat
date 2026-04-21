package com.aiautochat.screens

import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.ItemList
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import com.aiautochat.ai.AiProviderManager
import com.aiautochat.settings.AppPreferences

/**
 * Car-side screen for switching AI provider (read-only for API keys — configure in phone app).
 */
class ProviderSelectScreen(
    carContext: CarContext,
    private val aiManager: AiProviderManager
) : Screen(carContext) {

    private val prefs = AppPreferences(carContext)

    private val providers = listOf(
        AppPreferences.PROVIDER_CLAUDE to "Claude (Anthropic)",
        AppPreferences.PROVIDER_DEEPSEEK to "DeepSeek",
        AppPreferences.PROVIDER_OPENAI to "OpenAI",
        AppPreferences.PROVIDER_CUSTOM to "Custom API"
    )

    override fun onGetTemplate(): Template {
        val items = ItemList.Builder()

        providers.forEach { (id, displayName) ->
            val isSelected = prefs.selectedProvider == id
            val hasKey = prefs.hasApiKeyForProvider(id)
            val subtitle = when {
                isSelected && hasKey -> "Active — API key configured"
                isSelected -> "Active — no API key set (configure in phone app)"
                hasKey -> "API key configured"
                else -> "No API key — configure in phone app"
            }

            items.addItem(
                Row.Builder()
                    .setTitle(if (isSelected) "$displayName ✓" else displayName)
                    .addText(subtitle)
                    .setOnClickListener {
                        prefs.selectedProvider = id
                        screenManager.pop()
                    }
                    .build()
            )
        }

        return ListTemplate.Builder()
            .setTitle("Select AI Provider")
            .setHeaderAction(Action.BACK)
            .setSingleList(items.build())
            .build()
    }
}
