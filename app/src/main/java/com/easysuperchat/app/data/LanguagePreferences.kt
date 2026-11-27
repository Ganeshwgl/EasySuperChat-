package com.easysuperchat.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class SupportedLanguage(
    val code: String,
    val nativeName: String,
    val englishName: String
)

data class LanguageProfile(
    val incomingLanguageCode: String = "te",
    val outgoingLanguageCode: String = "en",
    val preferredTone: String = "Professional"
)

class LanguagePreferences(context: Context) {

    companion object {
        val SUPPORTED_25_LANGUAGES: List<SupportedLanguage> = listOf(
            SupportedLanguage("te", "తెలుగు", "Telugu"),
            SupportedLanguage("en", "English", "English"),
            SupportedLanguage("hi", "हिन्दी", "Hindi"),
            SupportedLanguage("ta", "தமிழ்", "Tamil"),
            SupportedLanguage("kn", "ಕನ್ನಡ", "Kannada"),
            SupportedLanguage("ml", "മലയാളം", "Malayalam"),
            SupportedLanguage("mr", "मराठी", "Marathi"),
            SupportedLanguage("bn", "বাংলা", "Bengali"),
            SupportedLanguage("gu", "ગુજરાતી", "Gujarati"),
            SupportedLanguage("pa", "ਪੰਜਾਬੀ", "Punjabi"),
            SupportedLanguage("ur", "اردو", "Urdu"),
            SupportedLanguage("or", "ଓଡ଼ିଆ", "Odia"),
            SupportedLanguage("as", "অসমীয়া", "Assamese"),
            SupportedLanguage("ar", "العربية", "Arabic"),
            SupportedLanguage("es", "Español", "Spanish"),
            SupportedLanguage("fr", "Français", "French"),
            SupportedLanguage("de", "Deutsch", "German"),
            SupportedLanguage("pt", "Português", "Portuguese"),
            SupportedLanguage("ru", "Русский", "Russian"),
            SupportedLanguage("ja", "日本語", "Japanese"),
            SupportedLanguage("ko", "한국어", "Korean"),
            SupportedLanguage("zh", "中文", "Chinese"),
            SupportedLanguage("it", "Italiano", "Italian"),
            SupportedLanguage("tr", "Türkçe", "Turkish"),
            SupportedLanguage("id", "Bahasa Indonesia", "Indonesian")
        )

        fun labelFor(code: String): String {
            val found = SUPPORTED_25_LANGUAGES.find { it.code.equals(code, ignoreCase = true) }
            return found?.let { "${it.code.uppercase()} (${it.nativeName})" } ?: code.uppercase()
        }
    }

    private val prefs = context.getSharedPreferences("easysuperchat_prefs", Context.MODE_PRIVATE)

    private val _profile = MutableStateFlow(loadProfile())
    val profile: StateFlow<LanguageProfile> = _profile

    private fun loadProfile(): LanguageProfile {
        return LanguageProfile(
            incomingLanguageCode = prefs.getString("incoming_lang", "te") ?: "te",
            outgoingLanguageCode = prefs.getString("outgoing_lang", "en") ?: "en",
            preferredTone = prefs.getString("preferred_tone", "Professional") ?: "Professional"
        )
    }

    fun updateLanguages(incoming: String, outgoing: String) {
        prefs.edit()
            .putString("incoming_lang", incoming)
            .putString("outgoing_lang", outgoing)
            .apply()
        _profile.value = _profile.value.copy(
            incomingLanguageCode = incoming,
            outgoingLanguageCode = outgoing
        )
    }

    fun updateIncomingLanguage(incoming: String) {
        updateLanguages(incoming, _profile.value.outgoingLanguageCode)
    }

    fun updateOutgoingLanguage(outgoing: String) {
        updateLanguages(_profile.value.incomingLanguageCode, outgoing)
    }

    fun swapLanguages() {
        val current = _profile.value
        updateLanguages(current.outgoingLanguageCode, current.incomingLanguageCode)
    }

    fun updatePreferredTone(tone: String) {
        prefs.edit().putString("preferred_tone", tone).apply()
        _profile.value = _profile.value.copy(preferredTone = tone)
    }

    fun resetProfile() {
        prefs.edit().clear().apply()
        _profile.value = LanguageProfile()
    }
}
