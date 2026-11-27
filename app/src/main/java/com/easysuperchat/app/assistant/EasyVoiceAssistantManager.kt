package com.easysuperchat.app.assistant

class EasyVoiceAssistantManager(
    private val onConfirmAction: (actionType: String, recipient: String, preparedContent: String) -> Unit
) {
    fun processVoiceCommand(spokenText: String) {
        val lowerText = spokenText.lowercase()
        when {
            lowerText.contains("మెసేజ్ పంపు") || lowerText.contains("message") -> {
                onConfirmAction("PREPARE_MESSAGE", "Selected Contact", spokenText)
            }
            lowerText.contains("చదివి వినిపించు") || lowerText.contains("read") -> {
                onConfirmAction("READ_MESSAGE", "", "")
            }
            lowerText.contains("ఫోటో") || lowerText.contains("photo") -> {
                onConfirmAction("PREPARE_PHOTO_SHARE", "Selected Contact", spokenText)
            }
            else -> {
                onConfirmAction("UNKNOWN", "", spokenText)
            }
        }
    }
}
