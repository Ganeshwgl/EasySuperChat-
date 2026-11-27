package com.easysuperchat.app.ime

import android.content.Context
import android.view.View
import android.widget.*
import com.easysuperchat.app.email.EmailAssistantManager
import com.easysuperchat.app.email.EmailDraftResult
import com.easysuperchat.app.email.EmailModeOption
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

class EmailKeyboardPanel(
    private val context: Context,
    private val scope: CoroutineScope,
    private val emailManager: EmailAssistantManager,
    private val onInsertToHostApp: (String) -> Unit,
    private val onExitEmailMode: () -> Unit
) {
    private var selectedMode = EmailModeOption.PROFESSIONAL
    private var currentDraftResult: EmailDraftResult? = null

    fun createView(
        clipboardOrSelectedText: String,
        incomingLang: String,
        outgoingLang: String
    ): View {
        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 12, 16, 16)
            setBackgroundColor(0xFF181825.toInt())
        }

        val headerRow = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
        val titleTv = TextView(context).apply {
            text = "✉️ EasySuperChat Email Assistant"
            setTextColor(0xFFFFFFFF.toInt())
            textSize = 15f
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val closeBtn = Button(context).apply {
            text = "✕ Close"
            setOnClickListener { onExitEmailMode() }
        }
        headerRow.addView(titleTv)
        headerRow.addView(closeBtn)
        container.addView(headerRow)

        val modeScroll = HorizontalScrollView(context)
        val modeRow = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
        EmailModeOption.values().forEach { mode ->
            val btn = Button(context).apply {
                text = mode.labelTelugu
                textSize = 12f
                setOnClickListener { selectedMode = mode }
            }
            modeRow.addView(btn)
        }
        modeScroll.addView(modeRow)
        container.addView(modeScroll)

        val userPromptInput = EditText(context).apply {
            hint = "ఉదా: రేపు మీటింగ్‌కు వస్తాను అని రిప్లై రాయి..."
            setTextColor(0xFFFFFFFF.toInt())
            setHintTextColor(0xFFAAAAAA.toInt())
        }
        container.addView(userPromptInput)

        val previewEditBox = EditText(context).apply {
            hint = "తయారైన ఈమెయిల్ డ్రాఫ్ట్ లేదా సారాంశం ఇక్కడ కనిపిస్తుంది..."
            setTextColor(0xFFA6E3A1.toInt())
            minLines = 3
        }
        container.addView(previewEditBox)

        val actionRow = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }

        val generateBtn = Button(context).apply {
            text = "డ్రాఫ్ట్ తయారు చేయి"
            setOnClickListener {
                val instruction = userPromptInput.text.toString()
                previewEditBox.setText("ఈమెయిల్ సిద్ధమవుతోంది...")
                scope.launch {
                    if (selectedMode == EmailModeOption.EMAIL_SUMMARY) {
                        val sourceMail = clipboardOrSelectedText.ifBlank { instruction }
                        emailManager.summarizeIncomingEmail(sourceMail, incomingLang)
                            .onSuccess { res ->
                                currentDraftResult = res
                                previewEditBox.setText(res.body)
                            }
                            .onFailure { previewEditBox.setText("సారాంశం లోపం: ${it.message}") }
                    } else {
                        emailManager.generateEmailDraft(
                            userInstruction = instruction,
                            incomingEmailContext = clipboardOrSelectedText,
                            mode = selectedMode,
                            outgoingLangCode = outgoingLang
                        ).onSuccess { res ->
                            currentDraftResult = res
                            val formatted = if (res.subject.isNotBlank()) {
                                "Subject: ${res.subject}\n\n${res.body}"
                            } else {
                                res.body
                            }
                            previewEditBox.setText(formatted)
                        }.onFailure { previewEditBox.setText("డ్రాఫ్ట్ లోపం: ${it.message}") }
                    }
                }
            }
        }

        val insertBtn = Button(context).apply {
            text = "Insert into email"
            setOnClickListener {
                val finalEditedText = previewEditBox.text.toString()
                if (finalEditedText.isNotBlank()) {
                    onInsertToHostApp(finalEditedText)
                }
            }
        }

        actionRow.addView(generateBtn)
        actionRow.addView(insertBtn)
        container.addView(actionRow)

        return container
    }
}
