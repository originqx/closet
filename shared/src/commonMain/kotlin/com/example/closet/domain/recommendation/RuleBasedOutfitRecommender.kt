package com.example.closet.domain.recommendation

import com.example.closet.domain.model.ClothingItem
import com.example.closet.domain.model.ClothingType
import com.example.closet.domain.model.ColorTag
import com.example.closet.domain.model.Occasion
import com.example.closet.domain.model.OutfitRecommendation
import com.example.closet.domain.model.Season
import com.example.closet.domain.model.StyleTag
import kotlin.random.Random

class RuleBasedOutfitRecommender(
    private val random: Random = Random.Default
) {

    fun recommend(
        allItems: List<ClothingItem>,
        season: Season,
        occasion: Occasion,
        nowMillis: Long
    ): OutfitRecommendation? {
        val seasonItems = allItems.filter { it.season == season }
        val tops = seasonItems.filter { it.type == ClothingType.TOP }
        val bottoms = seasonItems.filter { it.type == ClothingType.BOTTOM || it.type == ClothingType.SKIRT }
        val shoes = seasonItems.filter { it.type == ClothingType.SHOES }

        if (tops.isEmpty() || bottoms.isEmpty() || shoes.isEmpty()) return null

        var best: OutfitRecommendation? = null
        var bestScore = Int.MIN_VALUE

        for (top in tops) {
            for (bottom in bottoms) {
                for (shoe in shoes) {
                    val score = colorScore(top.color, bottom.color, shoe.color) +
                        occasionScore(occasion, top, bottom, shoe) +
                        random.nextInt(0, 6)
                    if (score > bestScore) {
                        bestScore = score
                        best = OutfitRecommendation(
                            id = "outfit-${top.id}-${bottom.id}-${shoe.id}-$nowMillis",
                            season = season,
                            occasion = occasion,
                            top = top,
                            bottom = bottom,
                            shoes = shoe,
                            score = score,
                            reason = buildReason(top.color, bottom.color, shoe.color, occasion),
                            createdAtMillis = nowMillis
                        )
                    }
                }
            }
        }

        return best
    }

    private fun colorScore(top: ColorTag, bottom: ColorTag, shoe: ColorTag): Int {
        var score = 60
        val neutralSet = setOf(ColorTag.BLACK, ColorTag.WHITE, ColorTag.GRAY, ColorTag.BROWN)

        if (top == bottom && bottom == shoe) score += 8
        if (top in neutralSet) score += 6
        if (bottom in neutralSet) score += 6
        if (shoe in neutralSet) score += 5

        val contrastPairs = setOf(
            ColorTag.BLACK to ColorTag.WHITE,
            ColorTag.BLUE to ColorTag.ORANGE,
            ColorTag.PURPLE to ColorTag.YELLOW,
            ColorTag.RED to ColorTag.GREEN
        )

        fun pairBonus(a: ColorTag, b: ColorTag): Int {
            return if ((a to b) in contrastPairs || (b to a) in contrastPairs) 6 else 0
        }

        score += pairBonus(top, bottom)
        score += pairBonus(top, shoe)
        score += pairBonus(bottom, shoe)

        return score
    }

    private fun occasionScore(
        occasion: Occasion,
        top: ClothingItem,
        bottom: ClothingItem,
        shoe: ClothingItem
    ): Int {
        val targetStyle = when (occasion) {
            Occasion.WORK -> StyleTag.COMMUTE
            Occasion.DAILY -> StyleTag.CASUAL
            Occasion.SPORT -> StyleTag.SPORT
        }

        var score = 0
        if (targetStyle in top.styles) score += 4
        if (targetStyle in bottom.styles) score += 4
        if (targetStyle in shoe.styles) score += 4
        return score
    }

    private fun buildReason(
        topColor: ColorTag,
        bottomColor: ColorTag,
        shoeColor: ColorTag,
        occasion: Occasion
    ): String {
        return "基于${occasion.name}场景，优先选择${topColor.name}/${bottomColor.name}/${shoeColor.name}组合，保证季节匹配与色彩平衡。"
    }
}
