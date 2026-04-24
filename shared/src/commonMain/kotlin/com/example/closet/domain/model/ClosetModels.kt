package com.example.closet.domain.model

enum class ClothingType {
    TOP,
    BOTTOM,
    SKIRT,
    SHOES,
    OUTER
}

enum class Season {
    SPRING,
    SUMMER,
    AUTUMN,
    WINTER
}

enum class ColorTag {
    BLACK,
    WHITE,
    GRAY,
    BLUE,
    GREEN,
    RED,
    ORANGE,
    PURPLE,
    BROWN,
    YELLOW
}

enum class StyleTag {
    CASUAL,
    COMMUTE,
    SPORT,
    STREET
}

enum class Occasion {
    WORK,
    DAILY,
    SPORT
}

enum class FeedbackType {
    LIKE,
    DISLIKE
}

data class ClothingItem(
    val id: String,
    val name: String,
    val type: ClothingType,
    val season: Season,
    val color: ColorTag,
    val styles: Set<StyleTag>,
    val createdAtMillis: Long
)

data class OutfitRecommendation(
    val id: String,
    val season: Season,
    val occasion: Occasion,
    val top: ClothingItem,
    val bottom: ClothingItem,
    val shoes: ClothingItem,
    val score: Int,
    val reason: String,
    val createdAtMillis: Long,
    val favorite: Boolean = false
)

data class OutfitFeedback(
    val outfitId: String,
    val feedbackType: FeedbackType,
    val timestampMillis: Long
)
