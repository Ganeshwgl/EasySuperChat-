package com.easysuperchat.app.stickers

data class StickerItem(
    val id: String,
    val category: String,
    val resId: Int,
    val tags: List<String>,
    val isFavorite: Boolean = false
)

class StickerManager {
    private val stickers = mutableListOf(
        StickerItem("1", "Happy", 101, listOf("happy", "smile", "సంతోషం")),
        StickerItem("2", "Love", 102, listOf("love", "heart", "ప్రేమ")),
        StickerItem("3", "Thanks", 103, listOf("thanks", "thank you", "ధన్యవాదాలు")),
        StickerItem("4", "Greetings", 104, listOf("birthday", "happy birthday", "శుభాకాంక్షలు"))
    )

    fun searchStickers(query: String): List<StickerItem> {
        val lower = query.lowercase()
        return stickers.filter { sticker ->
            sticker.category.lowercase().contains(lower) || sticker.tags.any { it.contains(lower) }
        }
    }

    fun toggleFavorite(stickerId: String) {
        val index = stickers.indexOfFirst { it.id == stickerId }
        if (index != -1) {
            val item = stickers[index]
            stickers[index] = item.copy(isFavorite = !item.isFavorite)
        }
    }

    fun getFavorites(): List<StickerItem> = stickers.filter { it.isFavorite }
}
