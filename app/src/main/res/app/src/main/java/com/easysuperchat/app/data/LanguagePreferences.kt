package com.easysuperchat.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class LanguageProfile(
    val incomingLanguageCode: String = "te",
    val outgoingLanguageCode: String = "en",
    val preferredTone: String = "Professional"
)

class LanguagePreferences(context: Context) {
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

    fun updatePreferredTone(tone: String) {
        prefs.edit().putString("preferred_tone", tone).apply()
        _profile.value = _profile.value.copy(preferredTone = tone)
    }

    fun resetProfile() {
        prefs.edit().clear().apply()
        _profile.value = LanguageProfile()
    }
}
