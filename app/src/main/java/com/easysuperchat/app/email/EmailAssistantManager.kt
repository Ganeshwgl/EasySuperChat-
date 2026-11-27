package com.easysuperchat.app.email

enum class EmailModeOption(val labelTelugu: String, val promptInstruction: String) {
    PROFESSIONAL("ప్రొఫెషనల్ (Professional)", "Write a polite, clear, and formal professional email."),
    FRIENDLY("స్నేహపూర్వకం (Friendly)", "Write a warm, polite, and friendly email."),
    SHORT("సంక్షిప్తంగా (Short)", "Keep the email brief, direct, and to the point."),
    DETAILED("వివరంగా (Detailed)", "Write a well-structured, detailed email covering all points."),
    POLITE("వినయంగా (Polite)", "Use highly respectful and courteous phrasing."),
    GRAMMAR_FIX("వ్యాకరణ దిద్దుబాటు (Grammar)", "Correct grammar, spelling, and punctuation while keeping the original meaning."),
    TRANSLATE_EMAIL("అనువాదం (Translate)", "Translate the email accurately into the target language."),
    NEW_EMAIL("కొత్త ఈమెయిల్ (New Email)", "Draft a complete new email with a clear Subject line and Body."),
    EMAIL_SUMMARY("సారాంశం (Summary)", "Summarize key points, requests, deadlines, and questions strictly from the provided text without inventing facts.")
}

data class EmailDraftResult(
    val subject: String,
    val body: String,
    val isSummary: Boolean = false
)

class EmailAssistantManager(
    private val aiProvider: suspend (prompt: String) -> String
) {
    suspend fun generateEmailDraft(
        userInstruction: String,
        incomingEmailContext: String?,
        mode: EmailModeOption,
        outgoingLangCode: String
    ): Result<EmailDraftResult> {
        return try {
            val prompt = buildString {
                appendLine("Task: ${mode.promptInstruction}")
                appendLine("Target Output Language: $outgoingLangCode")
                appendLine("Rule: Do not invent missing facts. Return Subject on first line starting with 'Subject:', followed by Body.")
                if (!incomingEmailContext.isNullOrBlank()) {
                    appendLine("\nIncoming Email Provided by User:\n$incomingEmailContext")
                }
                appendLine("\nUser Intent / Draft:\n$userInstruction")
            }

            val rawResponse = aiProvider(prompt)
            val parsed = parseSubjectAndBody(rawResponse)
            Result.success(parsed)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun summarizeIncomingEmail(
        incomingEmailText: String,
        userPreferredLangCode: String
    ): Result<EmailDraftResult> {
        if (incomingEmailText.isBlank()) {
            return Result.failure(IllegalArgumentException("ఈమెయిల్ టెక్స్ట్ ఖాళీగా ఉంది."))
        }
        return try {
            val prompt = """
                Summarize the following email in language: $userPreferredLangCode.
                Strictly list ONLY facts present in the text under these headings:
                - Key Points (ముఖ్యాంశాలు)
                - Requests / Questions (అడిగిన ప్రశ్నలు / అభ్యర్థనలు)
                - Deadlines / Dates (గడువు తేదీలు)
                Do NOT infer or invent any missing information.
                
                Email Content:
                $incomingEmailText
            """.trimIndent()

            val summaryText = aiProvider(prompt)
            Result.success(EmailDraftResult(subject = "Email Summary", body = summaryText, isSummary = true))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun parseSubjectAndBody(raw: String): EmailDraftResult {
        val lines = raw.trim().lines()
        val firstLine = lines.firstOrNull() ?: ""
        return if (firstLine.startsWith("Subject:", ignoreCase = true)) {
            val subject = firstLine.substringAfter(":").trim()
            val body = lines.drop(1).joinToString("\n").trim()
            EmailDraftResult(subject = subject, body = body)
        } else {
            EmailDraftResult(subject = "", body = raw.trim())
        }
    }
}
