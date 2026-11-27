package com.easysuperchat.app.ime

import android.app.AlertDialog
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import com.easysuperchat.app.data.LanguagePreferences
import com.easysuperchat.app.email.EmailAssistantManager
import com.easysuperchat.app.translation.TranslationManager
import com.easysuperchat.app.voice.VoiceInputManager
import kotlinx.coroutines.*

class EasySuperChatIMEService : InputMethodService() {

    private lateinit var languagePrefs: LanguagePreferences
    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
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
    private lateinit var incomingLangBtn: Button
    private lateinit var outgoingLangBtn: Button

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
            setPadding(6, 6, 6, 10)
            setBackgroundColor(Color.parseColor("#0F1117"))
        }

        // 1. Top Language & Action Bar (25 Languages + Swap + Mic + Stickers + Mail)
        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(2, 2, 2, 6)
        }

        incomingLangBtn = createTopChip("TE") {
            showLanguagePickerDialog(isIncoming = true)
        }

        val swapBtn = createTopChip("⇄") {
            languagePrefs.swapLanguages()
            refreshLanguageChips()
            updateDraftAndTranslate()
        }

        outgoingLangBtn = createTopChip("EN") {
            showLanguagePickerDialog(isIncoming = false)
        }

        val micBtn = createTopChip("🎤") {
            previewTextView.text = "🎤 మాట్లాడండి..."
            val src = "${languagePrefs.profile.value.incomingLanguageCode}-IN"
            voiceInputManager?.startListening(src)
        }

        val stickerBtn = createTopChip("😊") {
            showStickerStrip()
        }

        val mailBtn = createTopChip("✉ Mail") {
            showEmailPanel()
        }

        topBar.addView(incomingLangBtn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.1f))
        topBar.addView(swapBtn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 0.7f))
        topBar.addView(outgoingLangBtn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.1f))
        topBar.addView(micBtn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 0.75f))
        topBar.addView(stickerBtn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 0.75f))
        topBar.addView(mailBtn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f))
        mainContainer.addView(topBar)

        // 2. Draft + Live Translation Preview Strip
        val previewStrip = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(10, 6, 10, 6)
            background = roundedBg("#1A1E29", 14f)
        }

        val textColumn = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        draftTextView = TextView(this).apply {
            text = "టైప్ చేయండి..."
            setTextColor(Color.parseColor("#9AA4B8"))
            textSize = 12f
            maxLines = 1
        }

        previewTextView = TextView(this).apply {
            text = "అనువాదం ఇక్కడ కనిపిస్తుంది"
            setTextColor(Color.parseColor("#81C995"))
            textSize = 14f
            maxLines = 2
        }

        textColumn.addView(draftTextView)
        textColumn.addView(previewTextView)

        insertButton = Button(this).apply {
            text = "Insert"
            isAllCaps = false
            setTextColor(Color.parseColor("#0F1117"))
            background = roundedBg("#8AB4F8", 18f)
            setPadding(20, 4, 20, 4)
            setOnClickListener { insertTranslatedTextOnce() }
        }

        previewStrip.addView(textColumn)
        previewStrip.addView(insertButton)
        mainContainer.addView(previewStrip)

        // 3. Keyboard Body
        keyboardBodyContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 6, 0, 0)
        }
        mainContainer.addView(keyboardBodyContainer)

        buildKeyboardKeys()
        refreshLanguageChips()
        return mainContainer
    }

    private fun showLanguagePickerDialog(isIncoming: Boolean) {
        val languages = LanguagePreferences.SUPPORTED_25_LANGUAGES
        val labels = languages.map { "${it.nativeName} (${it.englishName} • ${it.code.uppercase()})" }.toTypedArray()
        val title = if (isIncoming) "వచ్చే/మూల భాష ఎంచుకోండి (25)" else "అనువాద/పంపే భాష ఎంచుకోండి (25)"

        val dialog = AlertDialog.Builder(this)
            .setTitle(title)
            .setItems(labels) { _, index ->
                val selectedCode = languages[index].code
                if (isIncoming) {
                    languagePrefs.updateIncomingLanguage(selectedCode)
                } else {
                    languagePrefs.updateOutgoingLanguage(selectedCode)
                }
                refreshLanguageChips()
                updateDraftAndTranslate()
            }
            .setNegativeButton("రద్దు చేయండి", null)
            .create()

        dialog.window?.let { win ->
            val token = mainContainer.windowToken
            if (token != null) {
                val lp = win.attributes
                lp.token = token
                lp.type = WindowManager.LayoutParams.TYPE_APPLICATION_ATTACHED_DIALOG
                win.attributes = lp
            }
        }
        dialog.show()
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
                ).apply { setMargins(0, 3, 0, 3) }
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
                    textSize = if (isTeluguLayout) 15f else 17f
                    setTextColor(Color.WHITE)
                    val isSpecial = rawKey == "⌫" || rawKey == "⇧"
                    background = roundedBg(if (isSpecial) "#282E3D" else "#1E2330", 10f)
                    setPadding(0, 12, 0, 12)
                    minWidth = 0
                    minimumWidth = 0
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                        setMargins(2, 0, 2, 0)
                    }
                    setOnClickListener { handleKeyPress(displayKey) }
                }
                rowLayout.addView(keyBtn)
            }
            keyboardBodyContainer.addView(rowLayout)
        }

        val bottomRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 4, 0, 2) }
        }

        val symBtn = createKeyButton(if (isSymbols) "ABC" else "?123", "#282E3D", 1.15f) {
            isSymbols = !isSymbols
            buildKeyboardKeys()
        }

        val scriptBtn = createKeyButton(if (isTeluguLayout) "ABC" else "తెలుగు", "#282E3D", 1.35f) {
            isSymbols = false
            isTeluguLayout = !isTeluguLayout
            buildKeyboardKeys()
        }

        val spaceBtn = createKeyButton("Space", "#1E2330", 3.6f) {
            handleKeyPress(" ")
        }

        val dotBtn = createKeyButton(".", "#1E2330", 0.85f) {
            handleKeyPress(".")
        }

        val enterBtn = createKeyButton("↵", "#1A73E8", 1.25f) {
            if (translatedPreviewText.isNotBlank()) {
                insertTranslatedTextOnce()
            } else {
                sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER)
            }
        }

        bottomRow.addView(symBtn)
        bottomRow.addView(scriptBtn)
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
            previewTextView.text = "అనువాదం ఇక్కడ కనిపిస్తుంది"
            translatedPreviewText = ""
            return
        }

        draftTextView.text = text
        translatedPreviewText = text
        previewTextView.text = "అనువదిస్తోంది..."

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

    private fun insertTranslatedTextOnce() {
        val toCommit = translatedPreviewText.ifBlank { currentDraft.toString() }
        if (toCommit.isNotBlank()) {
            currentInputConnection?.commitText(toCommit, 1)
            currentDraft.clear()
            translatedPreviewText = ""
            draftTextView.text = "టైప్ చేయండి..."
            previewTextView.text = "ఇన్‌సర్ట్ అయింది ✓"
        }
    }

    private fun showStickerStrip() {
        keyboardBodyContainer.removeAllViews()
        val scroll = HorizontalScrollView(this)
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val items = listOf("😊 సంతోషం", "❤️ ప్రేమ", "🙏 ధన్యవాదాలు", "🎂 శుభాకాంక్షలు", "👍 సరే", "🎉 అభినందనలు")
        for (item in items) {
            val b = Button(this).apply {
                text = item
                isAllCaps = false
                setTextColor(Color.WHITE)
                background = roundedBg("#1E2330", 10f)
                setOnClickListener {
                    currentInputConnection?.commitText(item.substringBefore(" "), 1)
                }
            }
            row.addView(b)
        }
        val backBtn = Button(this).apply {
            text = "⌨️ Keys"
            isAllCaps = false
            setTextColor(Color.WHITE)
            background = roundedBg("#1A73E8", 10f)
            setOnClickListener { buildKeyboardKeys() }
        }
        row.addView(backBtn)
        scroll.addView(row)
        keyboardBodyContainer.addView(scroll)
    }

    private fun showEmailPanel() {
        val profile = languagePrefs.profile.value
        val emailManager = EmailAssistantManager { _ ->
            "Subject: Update\n\nHello,\n\nThank you for your message. I will reply shortly.\n\nBest regards."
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

    private fun refreshLanguageChips() {
        val p = languagePrefs.profile.value
        incomingLangBtn.text = p.incomingLanguageCode.uppercase()
        outgoingLangBtn.text = p.outgoingLanguageCode.uppercase()
    }

    private fun createTopChip(label: String, onClick: () -> Unit): Button {
        return Button(this).apply {
            text = label
            isAllCaps = false
            textSize = 11f
            setTextColor(Color.WHITE)
            background = roundedBg("#1A1E29", 10f)
            setPadding(4, 2, 4, 2)
            minWidth = 0
            minimumWidth = 0
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                setMargins(2, 0, 2, 0)
            }
            setOnClickListener { onClick() }
        }
    }

    private fun createKeyButton(label: String, bgHex: String, weight: Float, onClick: () -> Unit): Button {
        return Button(this).apply {
            text = label
            isAllCaps = false
            textSize = 13f
            setTextColor(Color.WHITE)
            background = roundedBg(bgHex, 10f)
            setPadding(2, 12, 2, 12)
            minWidth = 0
            minimumWidth = 0
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, weight).apply {
                setMargins(2, 0, 2, 0)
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
            refreshLanguageChips()
        }
    }

    override fun onDestroy() {
        voiceInputManager?.destroy()
        serviceScope.cancel()
        super.onDestroy()
    }
}
