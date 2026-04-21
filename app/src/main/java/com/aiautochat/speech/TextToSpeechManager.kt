package com.aiautochat.speech

import android.content.Context
import android.media.AudioAttributes
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.Locale
import kotlin.coroutines.resume

class TextToSpeechManager(context: Context) {

    private var tts: TextToSpeech? = null
    private var initialized = false
    private val pendingCallbacks = mutableListOf<() -> Unit>()

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            initialized = status == TextToSpeech.SUCCESS
            if (initialized) {
                tts?.language = Locale.getDefault()
                // Route audio through car speakers when connected to Android Auto
                val audioAttrs = AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .setUsage(AudioAttributes.USAGE_ASSISTANT)
                    .build()
                tts?.setAudioAttributes(audioAttrs)
            }
            val callbacks = pendingCallbacks.toList()
            pendingCallbacks.clear()
            if (initialized) callbacks.forEach { it() }
        }
    }

    fun setSpeechRate(rate: Float) {
        tts?.setSpeechRate(rate.coerceIn(0.5f, 3.0f))
    }

    /** Speaks text and suspends until done. Safe to cancel. */
    suspend fun speak(text: String): Unit = suspendCancellableCoroutine { cont ->
        val utteranceId = "utt_${System.currentTimeMillis()}"

        fun doSpeak() {
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String?) {}
                override fun onDone(id: String?) {
                    if (cont.isActive) cont.resume(Unit)
                }
                @Deprecated("Deprecated in Java")
                override fun onError(id: String?) {
                    if (cont.isActive) cont.resume(Unit) // don't fail the flow on TTS error
                }
            })
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
        }

        if (initialized) {
            doSpeak()
        } else {
            pendingCallbacks.add { doSpeak() }
        }

        cont.invokeOnCancellation { tts?.stop() }
    }

    fun stop() {
        tts?.stop()
    }

    fun isReady(): Boolean = initialized

    fun destroy() {
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
