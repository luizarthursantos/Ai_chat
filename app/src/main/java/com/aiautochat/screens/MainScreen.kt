package com.aiautochat.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.car.app.CarContext
import androidx.car.app.CarToast
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.ActionStrip
import androidx.car.app.model.MessageTemplate
import androidx.car.app.model.Template
import com.aiautochat.ai.AiProviderManager
import com.aiautochat.settings.AppPreferences
import com.aiautochat.speech.SpeechRecognitionManager
import com.aiautochat.speech.TextToSpeechManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class MainScreen(carContext: CarContext) : Screen(carContext) {

    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private val prefs = AppPreferences(carContext)
    private val aiManager = AiProviderManager(carContext)
    private val speech = SpeechRecognitionManager(carContext)
    private val tts = TextToSpeechManager(carContext).also {
        it.setSpeechRate(prefs.ttsSpeechRate)
    }

    private var activeJob: Job? = null

    private enum class State { IDLE, LISTENING, PROCESSING, SPEAKING }

    private var state = State.IDLE
    private var displayText = "Press Talk to start a conversation with AI."
    private var lastUserText = ""

    override fun onGetTemplate(): Template {
        val talkAction = Action.Builder()
            .setTitle(
                when (state) {
                    State.IDLE -> "Talk"
                    State.LISTENING -> "Cancel"
                    State.PROCESSING -> "Processing..."
                    State.SPEAKING -> "Stop"
                }
            )
            .setOnClickListener { handleTalkButton() }
            .build()

        val actionStrip = ActionStrip.Builder()
            .addAction(
                Action.Builder()
                    .setTitle("Clear")
                    .setOnClickListener { clearConversation() }
                    .build()
            )
            .addAction(
                Action.Builder()
                    .setTitle("Provider")
                    .setOnClickListener {
                        screenManager.push(ProviderSelectScreen(carContext, aiManager))
                    }
                    .build()
            )
            .build()

        return MessageTemplate.Builder(displayText)
            .setTitle("AI Chat — ${prefs.selectedProvider.replaceFirstChar { it.uppercaseChar() }}")
            .setHeaderAction(Action.APP_ICON)
            .setActionStrip(actionStrip)
            .addAction(talkAction)
            .build()
    }

    private fun handleTalkButton() {
        when (state) {
            State.IDLE -> startVoiceInteraction()
            State.LISTENING -> cancelActive()
            State.PROCESSING -> { /* cannot interrupt API call */ }
            State.SPEAKING -> {
                tts.stop()
                transitionTo(State.IDLE, "Stopped. Press Talk to ask again.")
            }
        }
    }

    private fun startVoiceInteraction() {
        if (!hasMicPermission()) {
            showToast("Microphone permission is required. Please grant it in the phone app.")
            return
        }
        if (!aiManager.hasApiKey()) {
            showToast("No API key set. Open the AI Auto Chat phone app to configure one.")
            screenManager.push(ProviderSelectScreen(carContext, aiManager))
            return
        }

        activeJob = scope.launch {
            try {
                transitionTo(State.LISTENING, "Listening... speak now.")
                val userText = speech.recognize()
                lastUserText = userText

                transitionTo(State.PROCESSING, "You: \"$userText\"\n\nThinking...")
                val response = aiManager.chat(userText)

                transitionTo(State.SPEAKING, "You: \"$userText\"\n\n${aiManager.getProviderName()}: $response")
                tts.setSpeechRate(prefs.ttsSpeechRate)
                tts.speak(response)

                transitionTo(State.IDLE, "You: \"$userText\"\n\n${aiManager.getProviderName()}: $response\n\nPress Talk to continue.")
            } catch (_: CancellationException) {
                transitionTo(State.IDLE, "Cancelled. Press Talk to try again.")
            } catch (e: Exception) {
                val msg = e.message ?: "Unknown error"
                showToast(msg)
                transitionTo(State.IDLE, "Error: $msg\n\nPress Talk to try again.")
            }
        }
    }

    private fun cancelActive() {
        activeJob?.cancel()
        speech.stopListening()
        tts.stop()
        transitionTo(State.IDLE, "Cancelled. Press Talk to start.")
    }

    private fun clearConversation() {
        cancelActive()
        aiManager.clearHistory()
        lastUserText = ""
        transitionTo(State.IDLE, "Conversation cleared. Press Talk to start.")
    }

    private fun transitionTo(newState: State, message: String) {
        state = newState
        displayText = message
        invalidate()
    }

    private fun showToast(message: String) {
        CarToast.makeText(carContext, message, CarToast.LENGTH_LONG).show()
    }

    private fun hasMicPermission(): Boolean =
        carContext.checkSelfPermission(Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED

    override fun onStop() {
        super.onStop()
        activeJob?.cancel()
        tts.destroy()
        speech.destroy()
        scope.cancel()
    }
}
