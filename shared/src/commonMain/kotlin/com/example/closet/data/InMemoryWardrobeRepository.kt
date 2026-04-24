package com.example.closet.data

import com.example.closet.domain.model.ClothingItem
import com.example.closet.domain.model.OutfitFeedback
import com.example.closet.domain.model.OutfitRecommendation
import com.example.closet.domain.repository.WardrobeRepository

class InMemoryWardrobeRepository : WardrobeRepository {

    private val clothes = mutableListOf<ClothingItem>()
    private val outfits = mutableListOf<OutfitRecommendation>()
    private val feedbacks = mutableListOf<OutfitFeedback>()

    override fun upsertClothing(item: ClothingItem) {
        val index = clothes.indexOfFirst { it.id == item.id }
        if (index >= 0) clothes[index] = item else clothes.add(item)
    }

    override fun getAllClothing(): List<ClothingItem> = clothes.sortedByDescending { it.createdAtMillis }

    override fun deleteClothing(ids: Set<String>) {
        if (ids.isEmpty()) return
        clothes.removeAll { it.id in ids }
    }

    override fun saveOutfit(outfit: OutfitRecommendation) {
        outfits.removeAll { it.id == outfit.id }
        outfits.add(0, outfit)
        if (outfits.size > 100) outfits.removeLast()
    }

    override fun getOutfitHistory(limit: Int): List<OutfitRecommendation> = outfits.take(limit)

    override fun setOutfitFavorite(outfitId: String, favorite: Boolean) {
        val index = outfits.indexOfFirst { it.id == outfitId }
        if (index < 0) return
        outfits[index] = outfits[index].copy(favorite = favorite)
    }

    override fun getFavoriteOutfits(): List<OutfitRecommendation> = outfits.filter { it.favorite }

    override fun saveFeedback(feedback: OutfitFeedback) {
        feedbacks.add(feedback)
    }
}
