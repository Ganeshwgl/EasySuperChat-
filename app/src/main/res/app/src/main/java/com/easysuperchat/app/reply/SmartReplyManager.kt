package com.easysuperchat.app.reply

class SmartReplyManager {
    fun generateSmartReplies(incomingMessage: String, tone: String = "Polite"): List<String> {
        return listOf(
            "సరే, నేను వస్తున్నాను.",
            "తప్పకుండా, కొద్దిసేపట్లో కలుద్దాం.",
            "క్షమించండి, ఇప్పుడు కుదరదు."
        )
    }
}
