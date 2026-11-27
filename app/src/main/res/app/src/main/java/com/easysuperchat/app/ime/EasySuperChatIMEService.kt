package com.easysuperchat.app.ime

import android.inputmethodservice.InputMethodService
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import com.easysuperchat.app.data.LanguagePreferences
import com.easysuperchat.app.translation.TranslationManager
import kotlinx.coroutines.*

class EasySuperChatIMEService : InputMethodService() {

    private lateinit var languagePrefs: LanguagePreferences
    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var currentDraft = StringBuilder()
    private var translatedPreviewText = ""

    private lateinit var previewTextView: TextView
    private lateinit var insertButton: Button
    private lateinit var toolbarInfoView: TextView

    override fun onCreate() {
        super.onCreate()
        languagePrefs = LanguagePreferences(this)
    }

    override fun onCreateInputView(): View {
        val rootLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 16, 16, 24)
            setBackgroundColor(0xFF1E1E2E.toInt())
        }

        val toolbar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        toolbarInfoView = TextView(this).apply {
            text = "🌐 TE ➔ EN  |  🎤 Mic  |  😊 Stickers  |  ✉️ MAIL"
            setTextColor(0xFFFFFFFF.toInt())
            textSize = 14f
        }
        toolbar.addView(toolbarInfoView)
        rootLayout.addView(toolbar)

        val previewBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 16, 0, 16)
        }
        previewTextView = TextView(this).apply {
            text = "ఇక్కడ టైప్ చేయండి... అనువాద ప్రివ్యూ ఇక్కడ కనిపిస్తుంది"
            setTextColor(0xFFA6E3A1.toInt())
            textSize = 16f
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        insertButton = Button(this).apply {
            text = "Insert"
            setOnClickListener { insertTranslatedText() }
        }
        previewBar.addView(previewTextView)
        previewBar.addView(insertButton)
        rootLayout.addView(previewBar)

        val sampleRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val samplePhraseBtn = Button(this).apply {
            text = "నమూనా: నేను రేపు వస్తాను"
            setOnClickListener {
                onDraftChanged("నేను రేపు మీ ఇంటికి వస్తాను.")
            }
        }
        val clearBtn = Button(this).apply {
            text = "Clear"
            setOnClickListener {
                currentDraft.clear()
                translatedPreviewText = ""
                previewTextView.text = ""
            }
        }
        sampleRow.addView(samplePhraseBtn)
        sampleRow.addView(clearBtn)
        rootLayout.addView(sampleRow)

        return rootLayout
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        if (TranslationManager.isSensitiveField(info)) {
            previewTextView.text = "🔒 పాస్‌వర్డ్ ఫీల్డ్: భద్రత కోసం అనువాదం ఆపివేయబడింది."
            insertButton.isEnabled = false
        } else {
            insertButton.isEnabled = true
            val profile = languagePrefs.profile.value
            toolbarInfoView.text = "🌐 ${profile.incomingLanguageCode.uppercase()} ➔ ${profile.outgoingLanguageCode.uppercase()} | 🎤 | 😊 | ✉️ MAIL"
        }
    }

    private fun onDraftChanged(newDraft: String) {
        if (TranslationManager.isSensitiveField(currentInputEditorInfo)) return

        currentDraft = StringBuilder(newDraft)
        val profile = languagePrefs.profile.value
        previewTextView.text = "అనువదిస్తోంది..."

        serviceScope.launch {
            val result = TranslationManager.translateText(
                text = newDraft,
                sourceLangCode = profile.incomingLanguageCode,
                targetLangCode = profile.outgoingLanguageCode
            )
            result.onSuccess { translated ->
                translatedPreviewText = translated
                previewTextView.text = "ప్రివ్యూ: $translated"
            }.onFailure {
                previewTextView.text = "అనువాదం లోపం. నేరుగా పంపడానికి Insert నొక్కండి."
                translatedPreviewText = newDraft
            }
        }
    }

    private fun insertTranslatedText() {
        if (translatedPreviewText.isNotBlank()) {
            currentInputConnection?.commitText(translatedPreviewText, 1)
            currentDraft.clear()
            translatedPreviewText = ""
            previewTextView.text = "ఇన్‌సర్ట్ చేయబడింది. ఇప్పుడు యాప్‌లో Send నొక్కండి."
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }
}
