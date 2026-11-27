package com.easysuperchat.app.voice

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

class VoiceReader(context: Context) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = TextToSpeech(context, this)
    private var isInitialized = false

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = tts?.setLanguage(Locale("te", "IN"))
            isInitialized = (result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED)
        }
    }

    fun speak(text: String, languageCode: String = "te", speechRate: Float = 1.0f) {
        if (!isInitialized || text.isBlank()) return
        val locale = when (languageCode) {
            "en" -> Locale.ENGLISH
            "hi" -> Locale("hi", "IN")
            else -> Locale("te", "IN")
        }
        tts?.language = locale
        tts?.setSpeechRate(speechRate)
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, null)
    }

    fun stop() {
        tts?.stop()
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
    }
}
