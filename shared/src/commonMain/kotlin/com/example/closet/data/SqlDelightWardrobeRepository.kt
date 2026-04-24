package com.example.closet.data

import app.cash.sqldelight.db.SqlDriver
import com.example.closet.db.ClosetDatabase
import com.example.closet.domain.model.ClothingItem
import com.example.closet.domain.model.ClothingType
import com.example.closet.domain.model.ColorTag
import com.example.closet.domain.model.FeedbackType
import com.example.closet.domain.model.Occasion
import com.example.closet.domain.model.OutfitFeedback
import com.example.closet.domain.model.OutfitRecommendation
import com.example.closet.domain.model.Season
import com.example.closet.domain.model.StyleTag
import com.example.closet.domain.repository.WardrobeRepository

class SqlDelightWardrobeRepository(
    sqlDriver: SqlDriver
) : WardrobeRepository {

    private val db = ClosetDatabase(sqlDriver)
    private val queries = db.closetDatabaseQueries

    override fun upsertClothing(item: ClothingItem) {
        queries.upsertClothing(
            id = item.id,
            name = item.name,
            type = item.type.name,
            season = item.season.name,
            color = item.color.name,
            styles = item.styles.encodeStyles(),
            created_at_millis = item.createdAtMillis
        )
    }

    override fun getAllClothing(): List<ClothingItem> {
        return queries.selectAllClothing()
            .executeAsList()
            .map { row ->
                ClothingItem(
                    id = row.id,
                    name = row.name,
                    type = row.type.toEnum<ClothingType>(),
                    season = row.season.toEnum<Season>(),
                    color = row.color.toEnum<ColorTag>(),
                    styles = row.styles.decodeStyles(),
                    createdAtMillis = row.created_at_millis
                )
            }
    }

    override fun deleteClothing(ids: Set<String>) {
        if (ids.isEmpty()) return
        queries.deleteClothingByIds(ids.toList())
    }

    override fun saveOutfit(outfit: OutfitRecommendation) {
        queries.upsertOutfit(
            id = outfit.id,
            season = outfit.season.name,
            occasion = outfit.occasion.name,
            top_id = outfit.top.id,
            top_name = outfit.top.name,
            top_type = outfit.top.type.name,
            top_season = outfit.top.season.name,
            top_color = outfit.top.color.name,
            top_styles = outfit.top.styles.encodeStyles(),
            bottom_id = outfit.bottom.id,
            bottom_name = outfit.bottom.name,
            bottom_type = outfit.bottom.type.name,
            bottom_season = outfit.bottom.season.name,
            bottom_color = outfit.bottom.color.name,
            bottom_styles = outfit.bottom.styles.encodeStyles(),
            shoes_id = outfit.shoes.id,
            shoes_name = outfit.shoes.name,
            shoes_type = outfit.shoes.type.name,
            shoes_season = outfit.shoes.season.name,
            shoes_color = outfit.shoes.color.name,
            shoes_styles = outfit.shoes.styles.encodeStyles(),
            score = outfit.score.toLong(),
            reason = outfit.reason,
            created_at_millis = outfit.createdAtMillis,
            favorite = if (outfit.favorite) 1 else 0
        )
        queries.pruneOutfitHistory(100)
    }

    override fun getOutfitHistory(limit: Int): List<OutfitRecommendation> {
        return queries.selectOutfitHistory(limit.toLong())
            .executeAsList()
            .map { row ->
                row.toOutfitRecommendation()
            }
    }

    override fun setOutfitFavorite(outfitId: String, favorite: Boolean) {
        queries.updateOutfitFavorite(
            favorite = if (favorite) 1 else 0,
            id = outfitId
        )
    }

    override fun getFavoriteOutfits(): List<OutfitRecommendation> {
        return queries.selectFavoriteOutfits()
            .executeAsList()
            .map { row -> row.toOutfitRecommendation() }
    }

    override fun saveFeedback(feedback: OutfitFeedback) {
        queries.insertFeedback(
            outfit_id = feedback.outfitId,
            feedback_type = feedback.feedbackType.name,
            timestamp_millis = feedback.timestampMillis
        )
    }

    private fun com.example.closet.db.Outfit_recommendation.toOutfitRecommendation(): OutfitRecommendation {
        return OutfitRecommendation(
            id = id,
            season = season.toEnum<Season>(),
            occasion = occasion.toEnum<Occasion>(),
            top = ClothingItem(
                id = top_id,
                name = top_name,
                type = top_type.toEnum<ClothingType>(),
                season = top_season.toEnum<Season>(),
                color = top_color.toEnum<ColorTag>(),
                styles = top_styles.decodeStyles(),
                createdAtMillis = created_at_millis
            ),
            bottom = ClothingItem(
                id = bottom_id,
                name = bottom_name,
                type = bottom_type.toEnum<ClothingType>(),
                season = bottom_season.toEnum<Season>(),
                color = bottom_color.toEnum<ColorTag>(),
                styles = bottom_styles.decodeStyles(),
                createdAtMillis = created_at_millis
            ),
            shoes = ClothingItem(
                id = shoes_id,
                name = shoes_name,
                type = shoes_type.toEnum<ClothingType>(),
                season = shoes_season.toEnum<Season>(),
                color = shoes_color.toEnum<ColorTag>(),
                styles = shoes_styles.decodeStyles(),
                createdAtMillis = created_at_millis
            ),
            score = score.toInt(),
            reason = reason,
            createdAtMillis = created_at_millis,
            favorite = favorite == 1L
        )
    }

    private fun Set<StyleTag>.encodeStyles(): String =
        this.joinToString(separator = ",") { it.name }

    private fun String.decodeStyles(): Set<StyleTag> {
        if (isBlank()) return emptySet()
        return split(",")
            .mapNotNull { token -> StyleTag.entries.firstOrNull { it.name == token } }
            .toSet()
    }

    private inline fun <reified T : Enum<T>> String.toEnum(): T = enumValueOf(this)
}
