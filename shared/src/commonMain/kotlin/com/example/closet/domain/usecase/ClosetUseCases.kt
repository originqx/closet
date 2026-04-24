package com.example.closet.domain.usecase

import com.example.closet.nowMillis
import com.example.closet.domain.model.ClothingItem
import com.example.closet.domain.model.FeedbackType
import com.example.closet.domain.model.Occasion
import com.example.closet.domain.model.OutfitFeedback
import com.example.closet.domain.model.OutfitRecommendation
import com.example.closet.domain.model.Season
import com.example.closet.domain.recommendation.RuleBasedOutfitRecommender
import com.example.closet.domain.repository.WardrobeRepository

class AddClothingUseCase(
    private val repository: WardrobeRepository
) {
    operator fun invoke(item: ClothingItem) = repository.upsertClothing(item)
}

class GetClosetItemsUseCase(
    private val repository: WardrobeRepository
) {
    operator fun invoke(): List<ClothingItem> = repository.getAllClothing()
}

class DeleteClosetItemsUseCase(
    private val repository: WardrobeRepository
) {
    operator fun invoke(ids: Set<String>) = repository.deleteClothing(ids)
}

class RecommendOutfitUseCase(
    private val repository: WardrobeRepository,
    private val recommender: RuleBasedOutfitRecommender
) {
    operator fun invoke(season: Season, occasion: Occasion): OutfitRecommendation? {
        val result = recommender.recommend(
            allItems = repository.getAllClothing(),
            season = season,
            occasion = occasion,
            nowMillis = nowMillis()
        )
        if (result != null) {
            repository.saveOutfit(result)
        }
        return result
    }
}

class GetOutfitHistoryUseCase(
    private val repository: WardrobeRepository
) {
    operator fun invoke(limit: Int = 20): List<OutfitRecommendation> = repository.getOutfitHistory(limit)
}

class ToggleOutfitFavoriteUseCase(
    private val repository: WardrobeRepository
) {
    operator fun invoke(outfitId: String, favorite: Boolean) {
        repository.setOutfitFavorite(outfitId, favorite)
    }
}

class SubmitOutfitFeedbackUseCase(
    private val repository: WardrobeRepository
) {
    operator fun invoke(outfitId: String, type: FeedbackType, nowMillis: Long = nowMillis()) {
        repository.saveFeedback(
            OutfitFeedback(
                outfitId = outfitId,
                feedbackType = type,
                timestampMillis = nowMillis
            )
        )
    }
}
