package com.example.closet.domain.repository

import com.example.closet.domain.model.ClothingItem
import com.example.closet.domain.model.OutfitFeedback
import com.example.closet.domain.model.OutfitRecommendation

interface WardrobeRepository {
    fun upsertClothing(item: ClothingItem)
    fun getAllClothing(): List<ClothingItem>
    fun deleteClothing(ids: Set<String>)

    fun saveOutfit(outfit: OutfitRecommendation)
    fun getOutfitHistory(limit: Int = 20): List<OutfitRecommendation>
    fun setOutfitFavorite(outfitId: String, favorite: Boolean)
    fun getFavoriteOutfits(): List<OutfitRecommendation>

    fun saveFeedback(feedback: OutfitFeedback)
}
