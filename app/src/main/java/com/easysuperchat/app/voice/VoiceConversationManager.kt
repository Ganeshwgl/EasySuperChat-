package com.easysuperchat.app.voice

import com.easysuperchat.app.translation.TranslationManager

data class ConversationTurn(
    val speakerLabel: String,
    val originalText: String,
    val translatedText: String,
    val targetLangCode: String
)

class VoiceConversationManager(
    private val voiceReader: VoiceReader
) {
    private val _transcript = mutableListOf<ConversationTurn>()
    val transcript: List<ConversationTurn> get() = _transcript.toList()

    suspend fun processTurn(
        speakerLabel: String,
        spokenText: String,
        sourceLang: String,
        targetLang: String
    ): Result<ConversationTurn> {
        val translationResult = TranslationManager.translateText(spokenText, sourceLang, targetLang)
        return translationResult.map { translated ->
            val turn = ConversationTurn(speakerLabel, spokenText, translated, targetLang)
            _transcript.add(turn)
            voiceReader.speak(translated, targetLang)
            turn
        }
    }

    fun replayLastTurn() {
        _transcript.lastOrNull()?.let {
            voiceReader.speak(it.translatedText, it.targetLangCode)
        }
    }

    fun stopPlayback() {
        voiceReader.stop()
    }
}
