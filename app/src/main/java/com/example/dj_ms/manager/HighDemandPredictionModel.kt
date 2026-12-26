package com.example.dj_ms.manager

/**
 * =============================================================================
 * 🏢 FILE ARCHITECTURE & PURPOSE: HighDemandPredictionModel.kt
 * =============================================================================
 * Role: Stage-1 Proactive AI Fridge Predictor (Host Abundance + Guest Contributions)
 *
 * 🏬 APARTMENT COMPLEX VISUAL BREAKDOWN:
 * ├── 👑 PENTHOUSE (predictBestFridgePick): Evaluates fridge stash & pings PopularBeverageAnalyzer
 * ├── 🧊 3rd FLOOR (Abundance Scorer): Ranks what there is most of in the fridge right now
 * ├── 🎁 2nd FLOOR (Contribution Detector): Spots guest-contributed drinks (e.g. "(fra Emil)")
 * └── ⚓ BASEMENT (Phase & Velocity Fit): Aligns picks with dinner, peak party & wrap-up mood
 * =============================================================================
 */

import com.example.dj_ms.model.BarItem
import com.example.dj_ms.model.BarOrderLog
import com.example.dj_ms.model.BeverageSpotlightSource
import com.example.dj_ms.model.HighDemandPrediction
import com.example.dj_ms.model.PartyPhase
import java.util.Locale
import kotlin.math.roundToInt

class HighDemandPredictionModel {

    /**
     * Scans all available drinks currently in the fridge ([barItems]), weighing fridge abundance
     * (most offered by the host or contributed by a guest), party phase fit, and early demand,
     * and returns the best candidate to ping the [PopularBeverageAnalyzer].
     */
    fun predictBestFridgePick(
        barItems: List<BarItem>,
        barOrders: List<BarOrderLog>,
        partyPhase: PartyPhase? = null,
        recentlySpotlightedItemIds: Set<String> = emptySet(),
        nowMs: Long = System.currentTimeMillis()
    ): HighDemandPrediction? {
        val availableItems = barItems.filter { item ->
            item.name.isNotBlank() && (item.stockCount == null || item.stockCount > 0)
        }
        if (availableItems.isEmpty()) return null

        val maxFiniteStock = availableItems.mapNotNull { it.stockCount }.maxOrNull()?.coerceAtLeast(1) ?: 12
        val recentCutoffMs = nowMs - 20 * 60_000L

        val ordersByItemName = barOrders.groupBy { normalizeDrinkName(it.itemName) }

        val scored = availableItems.map { item ->
            val cleanTitle = stripContributorSuffix(item.name)
            val contributor = extractContributorName(item.name)
            val isGuestContrib = contributor != null

            val normKey = normalizeDrinkName(item.name)
            val cleanKey = normalizeDrinkName(cleanTitle)
            val matchingOrders = (ordersByItemName[normKey].orEmpty() + ordersByItemName[cleanKey].orEmpty())
                .distinctBy { it.id }

            val totalTaken = matchingOrders.sumOf { it.quantity }
            val recentTaken = matchingOrders.filter { it.timestampMs >= recentCutoffMs }.sumOf { it.quantity }

            // 1. Abundance score (0..45): prioritizes what there is most of in the fridge
            val abundanceScore = when (val stock = item.stockCount) {
                null -> 28.0 // Open/unlimited bar item
                else -> (45.0 * (stock.toDouble() / maxFiniteStock.toDouble())).coerceIn(8.0, 45.0)
            }

            // 2. Guest contribution excitement bonus (0..22): spotlights drinks brought by guests
            val contributionBonus = when {
                isGuestContrib && (item.stockCount == null || item.stockCount >= 4) -> 22.0
                isGuestContrib -> 14.0
                else -> 0.0
            }

            // 3. Party phase fit (0..18)
            val phaseFit = computePhaseFitScore(cleanTitle, partyPhase)

            // 4. Demand traction (0..15): rewards drinks guests are already starting to grab
            val demandTraction = ((totalTaken * 3.0) + (recentTaken * 4.0)).coerceAtMost(15.0)

            // 5. Variety nudge: gently deprioritize items that were just spotlighted so others get a turn
            val repeatPenalty = if (item.id in recentlySpotlightedItemIds) -16.0 else 0.0

            val totalScore = (abundanceScore + contributionBonus + phaseFit + demandTraction + repeatPenalty)
                .roundToInt()
                .coerceIn(52, 99)

            val suggestedMinutes = computeDynamicDurationMinutes(
                remainingStock = item.stockCount,
                recentDemandCount = recentTaken,
                totalTaken = totalTaken
            )
            val limitedAmount = computeLimitedToastAmount(
                remainingStock = item.stockCount,
                totalTaken = totalTaken
            )

            val source = if (isGuestContrib) {
                BeverageSpotlightSource.HIGH_DEMAND_GUEST_CONTRIBUTION
            } else {
                BeverageSpotlightSource.HIGH_DEMAND_HOST_STASH
            }

            val (reasonDa, reasonEn) = buildReason(
                cleanTitle = cleanTitle,
                stock = item.stockCount,
                contributor = contributor,
                totalTaken = totalTaken,
                suggestedMinutes = suggestedMinutes,
                limitedAmount = limitedAmount
            )

            HighDemandPrediction(
                itemId = item.id,
                itemName = item.name,
                displayTitle = cleanTitle,
                stockCount = item.stockCount,
                source = source,
                contributorName = contributor,
                confidenceScore = totalScore,
                suggestedDurationMinutes = suggestedMinutes,
                limitedOfferAmount = limitedAmount,
                reasonDa = reasonDa,
                reasonEn = reasonEn
            )
        }

        return scored.maxWithOrNull(
            compareBy<HighDemandPrediction> { it.confidenceScore }
                .thenBy { it.stockCount ?: Int.MAX_VALUE }
        )
    }

    /**
     * Computes a limited-time spotlight window between 3 minutes and 60 minutes depending on
     * remaining stash in the fridge and current demand velocity.
     */
    fun computeDynamicDurationMinutes(
        remainingStock: Int?,
        recentDemandCount: Int,
        totalTaken: Int
    ): Int {
        val baseMinutes = when {
            remainingStock == null -> 45
            remainingStock <= 2 -> 5
            remainingStock <= 4 -> 10
            remainingStock <= 8 -> 20
            remainingStock <= 14 -> 35
            else -> 55
        }
        val demandCompression = when {
            recentDemandCount >= 5 -> -15
            recentDemandCount >= 3 -> -8
            totalTaken >= 6 -> -5
            else -> 0
        }
        return (baseMinutes + demandCompression).coerceIn(3, 60)
    }

    /**
     * Guesses an exciting, limited toast batch size from the available fridge stash so guests feel
     * urgency without immediately draining the entire fridge.
     */
    fun computeLimitedToastAmount(
        remainingStock: Int?,
        totalTaken: Int
    ): Int {
        if (remainingStock == null) {
            return if (totalTaken >= 3) 6 else 5
        }
        return when {
            remainingStock <= 4 -> remainingStock.coerceAtLeast(1)
            remainingStock <= 10 -> (remainingStock / 2).coerceIn(3, 5)
            remainingStock <= 20 -> (remainingStock / 3).coerceIn(5, 7)
            else -> (remainingStock / 3).coerceIn(6, 10)
        }
    }

    private fun computePhaseFitScore(cleanTitle: String, partyPhase: PartyPhase?): Double {
        val lower = cleanTitle.lowercase(Locale.ROOT)
        val isAlcoholicParty = PARTY_DRINK_KEYWORDS.any { lower.contains(it) }
        val isSoftOrDinner = SOFT_OR_DINNER_KEYWORDS.any { lower.contains(it) }

        return when (partyPhase) {
            PartyPhase.DINNER_HOUR -> if (isSoftOrDinner) 18.0 else 10.0
            PartyPhase.WRAPPING_UP -> if (isSoftOrDinner) 18.0 else 6.0
            PartyPhase.PARTY_LIVE -> if (isAlcoholicParty) 18.0 else 13.0
            null -> 12.0
        }
    }

    private fun buildReason(
        cleanTitle: String,
        stock: Int?,
        contributor: String?,
        totalTaken: Int,
        suggestedMinutes: Int,
        limitedAmount: Int
    ): Pair<String, String> {
        val stashDa = stock?.let { "$it stk. på køl" } ?: "fri adgang i køleskabet"
        val stashEn = stock?.let { "$it left in the fridge" } ?: "open fridge stash"
        return when {
            contributor != null ->
                "AI's bedste bud (gæstebidrag fra $contributor, $stashDa) — begrænset skål med $limitedAmount stk. i $suggestedMinutes min.!" to
                    "AI's best guess (guest pick by $contributor, $stashEn) — limited toast with $limitedAmount drinks for $suggestedMinutes min!"
            totalTaken >= 2 ->
                "Gæsterne elsker $cleanTitle ($totalTaken hentet, $stashDa) — skål-runde med $limitedAmount stk.!" to
                    "Guests love $cleanTitle ($totalTaken taken, $stashEn) — limited toast batch of $limitedAmount!"
            else ->
                "AI's bedste bud fra værtens lager ($stashDa) — begrænset skål med $limitedAmount stk. i $suggestedMinutes min.!" to
                    "AI's best guess from host stash ($stashEn) — limited toast with $limitedAmount drinks for $suggestedMinutes min!"
        }
    }

    companion object {
        private val CONTRIBUTOR_REGEX = Regex("\\((?:fra|by|medbragt af|from)\\s+([^)]+)\\)", RegexOption.IGNORE_CASE)

        fun extractContributorName(rawItemName: String): String? =
            CONTRIBUTOR_REGEX.find(rawItemName)?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotBlank() }

        fun stripContributorSuffix(rawItemName: String): String =
            rawItemName.replace(CONTRIBUTOR_REGEX, "").trim().ifBlank { rawItemName.trim() }

        fun normalizeDrinkName(raw: String): String =
            stripContributorSuffix(raw).lowercase(Locale.ROOT).replace(Regex("[^a-z0-9æøå]"), "")

        private val PARTY_DRINK_KEYWORDS = listOf(
            "øl", "beer", "tuborg", "carlsberg", "pilsner", "ipa", "cider", "somersby",
            "shot", "tequila", "drinks", "cocktail", "gin", "rom", "vodka", "breezer", "smirnoff"
        )

        private val SOFT_OR_DINNER_KEYWORDS = listOf(
            "cola", "pepsi", "fanta", "sprite", "soda", "sodavand", "vand", "water",
            "vin", "wine", "rødvin", "hvidvin", "rosé", "alkoholfri", "zero", "max", "juice", "danskvand"
        )
    }
}
