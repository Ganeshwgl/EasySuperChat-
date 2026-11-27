package com.easysuperchat.app.ime

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import com.easysuperchat.app.data.LanguagePreferences
import com.easysuperchat.app.email.EmailAssistantManager
import com.easysuperchat.app.stickers.StickerManager
import com.easysuperchat.app.translation.TranslationManager
import com.easysuperchat.app.voice.VoiceInputManager
import kotlinx.coroutines.*

class EasySuperChatIMEService : InputMethodService() {

    private lateinit var languagePrefs: LanguagePreferences
    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private val stickerManager = StickerManager()
    private var voiceInputManager: VoiceInputManager? = null

    private var currentDraft = StringBuilder()
    private var translatedPreviewText = ""
    private var translateJob: Job? = null

    private var isTeluguLayout = false
    private var isCaps = false
    private var isSymbols = false

    private lateinit var mainContainer: LinearLayout
    private lateinit var keyboardBodyContainer: LinearLayout
    private lateinit var draftTextView: TextView
    private lateinit var previewTextView: TextView
    private lateinit var insertButton: Button
    private lateinit var langToggleBtn: Button

    private val enRows = listOf(
        listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
        listOf("a", "s", "d", "f", "g", "h", "j", "k", "l"),
        listOf("⇧", "z", "x", "c", "v", "b", "n", "m", "⌫")
    )

    private val teRows = listOf(
        listOf("అ", "ఆ", "ఇ", "ఈ", "ఉ", "ఊ", "ఎ", "ఏ", "ఐ", "ఒ", "ఓ"),
        listOf("క", "ఖ", "గ", "ఘ", "చ", "ఛ", "జ", "ఝ", "ట", "ఠ", "డ"),
        listOf("త", "థ", "ద", "ధ", "న", "ప", "ఫ", "బ", "భ", "మ", "⌫"),
        listOf("య", "ర", "ల", "వ", "శ", "ష", "స", "హ", "ా", "ి", "ు", "ె", "ో", "్")
    )

    private val symRows = listOf(
        listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"),
        listOf("@", "#", "₹", "_", "&", "-", "+", "(", ")", "/"),
        listOf("*", "\"", "'", ":", ";", "!", "?", ",", ".", "⌫")
    )

    override fun onCreate() {
        super.onCreate()
        languagePrefs = LanguagePreferences(this)
        voiceInputManager = VoiceInputManager(
            context = this,
            onResult = { spoken ->
                currentDraft.append(if (currentDraft.isEmpty()) spoken else " $spoken")
                updateDraftAndTranslate()
            },
            onError = { err ->
                previewTextView.text = err
            }
        )
    }

    override fun onCreateInputView(): View {
        mainContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(8, 8, 8, 12)
            setBackgroundColor(Color.parseColor("#111318"))
        }

        // 1. Top Action Toolbar
        val toolbar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(4, 2, 4, 6)
        }

        langToggleBtn = createToolbarButton("🌐 TE ➔ EN") {
            val p = languagePrefs.profile.value
            if (p.outgoingLanguageCode == "en") {
                languagePrefs.updateLanguages("te", "hi")
            } else {
                languagePrefs.updateLanguages("te", "en")
            }
            refreshLangLabel()
            updateDraftAndTranslate()
        }

        val micBtn = createToolbarButton("🎤 Mic") {
            previewTextView.text = "🎤 మాట్లాడండి..."
            val src = if (languagePrefs.profile.value.incomingLanguageCode == "te") "te-IN" else "en-IN"
            voiceInputManager?.startListening(src)
        }

        val stickerBtn = createToolbarButton("😊 Stickers") {
            showStickerStrip()
        }

        val mailBtn = createToolbarButton("✉️ MAIL") {
            showEmailPanel()
        }

        toolbar.addView(langToggleBtn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.3f))
        toolbar.addView(micBtn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 0.9f))
        toolbar.addView(stickerBtn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.1f))
        toolbar.addView(mailBtn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 0.9f))
        mainContainer.addView(toolbar)

        // 2. Draft + Live Translation Preview Bar
        val previewBox = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(12, 8, 12, 8)
            background = roundedBg("#1E222B", 16f)
        }

        val textStack = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        draftTextView = TextView(this).apply {
            text = "టైప్ చేయండి..."
            setTextColor(Color.parseColor("#B0B7C3"))
            textSize = 13f
            maxLines = 2
        }

        previewTextView = TextView(this).apply {
            text = "అనువాద ప్రివ్యూ ఇక్కడ కనిపిస్తుంది"
            setTextColor(Color.parseColor("#81C995"))
            textSize = 15f
            maxLines = 2
        }

        textStack.addView(draftTextView)
        textStack.addView(previewTextView)

        insertButton = Button(this).apply {
            text = "Insert"
            setTextColor(Color.parseColor("#111318"))
            background = roundedBg("#8AB4F8", 20f)
            setPadding(24, 8, 24, 8)
            setOnClickListener { insertTranslatedText() }
        }

        previewBox.addView(textStack)
        previewBox.addView(insertButton)
        mainContainer.addView(previewBox)

        // 3. Keyboard Keys Container
        keyboardBodyContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 8, 0, 0)
        }
        mainContainer.addView(keyboardBodyContainer)

        buildKeyboardKeys()
        refreshLangLabel()
        return mainContainer
    }

    private fun buildKeyboardKeys() {
        keyboardBodyContainer.removeAllViews()

        val activeRows = when {
            isSymbols -> symRows
            isTeluguLayout -> teRows
            else -> enRows
        }

        for (rowKeys in activeRows) {
            val rowLayout = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(0, 4, 0, 4) }
            }

            for (rawKey in rowKeys) {
                val displayKey = if (!isSymbols && !isTeluguLayout && isCaps && rawKey.length == 1 && rawKey[0].isLetter()) {
                    rawKey.uppercase()
                } else {
                    rawKey
                }

                val keyBtn = Button(this).apply {
                    text = displayKey
                    isAllCaps = false
                    textSize = if (isTeluguLayout) 16f else 18f
                    setTextColor(Color.WHITE)
                    val isSpecial = rawKey == "⌫" || rawKey == "⇧"
                    background = roundedBg(if (isSpecial) "#2C313D" else "#222630", 12f)
                    setPadding(0, 14, 0, 14)
                    minWidth = 0
                    minimumWidth = 0
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                        setMargins(3, 0, 3, 0)
                    }
                    setOnClickListener { handleKeyPress(displayKey) }
                }
                rowLayout.addView(keyBtn)
            }
            keyboardBodyContainer.addView(rowLayout)
        }

        // Bottom Control Row: ?123 | అ/ABC | Space | . | Enter
        val bottomRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 6, 0, 2) }
        }

        val symBtn = createKeyButton(if (isSymbols) "ABC" else "?123", "#2C313D", 1.2f) {
            isSymbols = !isSymbols
            buildKeyboardKeys()
        }

        val scriptToggleBtn = createKeyButton(if (isTeluguLayout) "ABC" else "తెలుగు", "#2C313D", 1.4f) {
            isSymbols = false
            isTeluguLayout = !isTeluguLayout
            buildKeyboardKeys()
        }

        val spaceBtn = createKeyButton("Space", "#222630", 3.5f) {
            handleKeyPress(" ")
        }

        val dotBtn = createKeyButton(".", "#222630", 0.9f) {
            handleKeyPress(".")
        }

        val enterBtn = createKeyButton("↵", "#3B5998", 1.3f) {
            if (translatedPreviewText.isNotBlank()) {
                insertTranslatedText()
            } else {
                sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER)
            }
        }

        bottomRow.addView(symBtn)
        bottomRow.addView(scriptToggleBtn)
        bottomRow.addView(spaceBtn)
        bottomRow.addView(dotBtn)
        bottomRow.addView(enterBtn)
        keyboardBodyContainer.addView(bottomRow)
    }

    private fun handleKeyPress(key: String) {
        when (key) {
            "⇧" -> {
                isCaps = !isCaps
                buildKeyboardKeys()
            }
            "⌫" -> {
                if (currentDraft.isNotEmpty()) {
                    currentDraft.deleteCharAt(currentDraft.length - 1)
                    updateDraftAndTranslate()
                } else {
                    currentInputConnection?.deleteSurroundingText(1, 0)
                }
            }
            else -> {
                if (TranslationManager.isSensitiveField(currentInputEditorInfo)) {
                    currentInputConnection?.commitText(key, 1)
                    return
                }
                currentDraft.append(key)
                if (isCaps) {
                    isCaps = false
                    buildKeyboardKeys()
                }
                updateDraftAndTranslate()
            }
        }
    }

    private fun updateDraftAndTranslate() {
        val text = currentDraft.toString()
        if (text.isBlank()) {
            draftTextView.text = "టైప్ చేయండి..."
            previewTextView.text = "అనువాద ప్రివ్యూ ఇక్కడ కనిపిస్తుంది"
            translatedPreviewText = ""
            return
        }

        draftTextView.text = text
        translatedPreviewText = text
        previewTextView.text = "అనువదిస్తోంది: $text"

        val profile = languagePrefs.profile.value
        translateJob?.cancel()
        translateJob = serviceScope.launch {
            delay(250)
            val result = TranslationManager.translateText(
                text = text,
                sourceLangCode = profile.incomingLanguageCode,
                targetLangCode = profile.outgoingLanguageCode
            )
            result.onSuccess { translated ->
                translatedPreviewText = translated
                previewTextView.text = translated
            }.onFailure {
                translatedPreviewText = text
                previewTextView.text = text
            }
        }
    }

    private fun insertTranslatedText() {
        val toCommit = translatedPreviewText.ifBlank { currentDraft.toString() }
        if (toCommit.isNotBlank()) {
            currentInputConnection?.commitText(toCommit, 1)
            currentDraft.clear()
            translatedPreviewText = ""
            draftTextView.text = "టైప్ చేయండి..."
            previewTextView.text = "ఇన్‌సర్ట్ చేయబడింది ✓"
        }
    }

    private fun showStickerStrip() {
        keyboardBodyContainer.removeAllViews()
        val scroll = HorizontalScrollView(this)
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val emojis = listOf("😊 సంతోషం", "❤️ ప్రేమ", "🙏 ధన్యవాదాలు", "🎂 శుభాకాంక్షలు", "👍 సరే", "🎉 అభినందనలు")
        for (item in emojis) {
            val b = Button(this).apply {
                text = item
                setTextColor(Color.WHITE)
                background = roundedBg("#222630", 12f)
                setOnClickListener {
                    currentInputConnection?.commitText(item.substringBefore(" "), 1)
                }
            }
            row.addView(b)
        }
        val backBtn = Button(this).apply {
            text = "⌨️ Keyboard"
            setTextColor(Color.WHITE)
            background = roundedBg("#3B5998", 12f)
            setOnClickListener { buildKeyboardKeys() }
        }
        row.addView(backBtn)
        scroll.addView(row)
        keyboardBodyContainer.addView(scroll)
    }

    private fun showEmailPanel() {
        val profile = languagePrefs.profile.value
        val emailManager = EmailAssistantManager { prompt ->
            "Subject: Update regarding your message\n\nHello,\n\nThank you for your message. I will get back to you shortly.\n\nBest regards."
        }
        val panel = EmailKeyboardPanel(
            context = this,
            scope = serviceScope,
            emailManager = emailManager,
            onInsertToHostApp = { draft ->
                currentInputConnection?.commitText(draft, 1)
                buildKeyboardKeys()
            },
            onExitEmailMode = { buildKeyboardKeys() }
        )
        keyboardBodyContainer.removeAllViews()
        keyboardBodyContainer.addView(
            panel.createView("", profile.incomingLanguageCode, profile.outgoingLanguageCode)
        )
    }

    private fun refreshLangLabel() {
        val p = languagePrefs.profile.value
        langToggleBtn.text = "🌐 ${p.incomingLanguageCode.uppercase()} ➔ ${p.outgoingLanguageCode.uppercase()}"
    }

    private fun createToolbarButton(label: String, onClick: () -> Unit): Button {
        return Button(this).apply {
            text = label
            isAllCaps = false
            textSize = 11f
            setTextColor(Color.WHITE)
            background = roundedBg("#1E222B", 12f)
            setPadding(6, 4, 6, 4)
            minWidth = 0
            minimumWidth = 0
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                setMargins(3, 0, 3, 0)
            }
            setOnClickListener { onClick() }
        }
    }

    private fun createKeyButton(label: String, bgHex: String, weight: Float, onClick: () -> Unit): Button {
        return Button(this).apply {
            text = label
            isAllCaps = false
            textSize = 14f
            setTextColor(Color.WHITE)
            background = roundedBg(bgHex, 12f)
            setPadding(4, 14, 4, 14)
            minWidth = 0
            minimumWidth = 0
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, weight).apply {
                setMargins(3, 0, 3, 0)
            }
            setOnClickListener { onClick() }
        }
    }

    private fun roundedBg(hexColor: String, radius: Float): GradientDrawable {
        return GradientDrawable().apply {
            setColor(Color.parseColor(hexColor))
            cornerRadius = radius
        }
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        if (TranslationManager.isSensitiveField(info)) {
            draftTextView.text = "🔒 పాస్‌వర్డ్ ఫీల్డ్"
            previewTextView.text = "భద్రత కోసం అనువాదం ఆపివేయబడింది."
            insertButton.isEnabled = false
        } else {
            insertButton.isEnabled = true
            refreshLangLabel()
        }
    }

    override fun onDestroy() {
        voiceInputManager?.destroy()
        serviceScope.cancel()
        super.onDestroy()
    }
}
