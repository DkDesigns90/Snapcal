package com.example.data

import android.content.Context
import android.speech.tts.TextToSpeech
import android.util.Log
import java.util.Locale

/**
 * Lazy TextToSpeech wrapper. Does NOT bind to the system TTS service on app start;
 * initializes only when speech is actually requested so cold start stays fast.
 */
class VoiceReader(context: Context) : TextToSpeech.OnInitListener {
    private val appContext: Context = context.applicationContext
    private var tts: TextToSpeech? = null
    private var initializing = false
    private var ready = false
    private var pendingMessage: String? = null

    private fun ensureInitialized() {
        if (tts != null || initializing) return
        initializing = true
        try {
            tts = TextToSpeech(appContext, this)
        } catch (e: Exception) {
            initializing = false
            Log.w("VoiceReader", "TextToSpeech init failed: ${e.message}")
        }
    }

    override fun onInit(status: Int) {
        initializing = false
        if (status == TextToSpeech.SUCCESS) {
            val langResult = tts?.setLanguage(Locale.getDefault())
            if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts?.setLanguage(Locale.US)
            }
            tts?.setSpeechRate(0.92f)
            ready = true
            pendingMessage?.let {
                pendingMessage = null
                speak(it)
            }
        }
    }

    fun speak(message: String) {
        if (message.isBlank()) return
        if (!ready) {
            pendingMessage = message
            ensureInitialized()
            return
        }
        try {
            tts?.speak(message, TextToSpeech.QUEUE_FLUSH, null, "snapcal_${System.currentTimeMillis()}")
        } catch (e: Exception) {
            Log.w("VoiceReader", "Speak failed: ${e.message}")
        }
    }

    fun stop() {
        if (tts == null) {
            pendingMessage = null
            return
        }
        try {
            pendingMessage = null
            tts?.stop()
        } catch (_: Exception) {}
    }

    fun shutdown() {
        pendingMessage = null
        val engine = tts ?: return
        try {
            engine.stop()
            engine.shutdown()
        } catch (_: Exception) {}
        tts = null
        ready = false
        initializing = false
    }
}
