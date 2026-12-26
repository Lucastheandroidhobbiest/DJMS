package com.example.dj_ms.manager

/**
 * =============================================================================
 * 🏢 FILE ARCHITECTURE & PURPOSE: PopularBeverageAnalyzer.kt
 * =============================================================================
 * Role: Stage-2 Popular Beverage Milestone & Limited-Time Spotlight Engine
 *
 * 🏬 APARTMENT COMPLEX VISUAL BREAKDOWN:
 * ├── 👑 PENTHOUSE (analyze): Builds full drink leaderboard + active spotlight snapshot
 * ├── 🏆 3rd FLOOR (Milestone Detector): Spots surging popular drinks & calculates 3–60m window
 * ├── 📡 2nd FLOOR (Prediction Ping Receiver): Accepts HighDemandPredictionModel fridge picks
 * └── ⚓ BASEMENT (Speaker Script Builder): Formats the exact "ATTENTION PARTYPEEPS!" callout
 * =============================================================================
 */

import com.example.dj_ms.model.BarItem
import com.example.dj_ms.model.BarOrderLog
import com.example.dj_ms.model.BeverageIntelligenceSnapshot
import com.example.dj_ms.model.BeverageSpotlightSource
import com.example.dj_ms.model.DrinkPopularityStat
import com.example.dj_ms.model.GuestLanguage
import com.example.dj_ms.model.HighDemandPrediction
import com.example.dj_ms.model.PartyPhase
import com.example.dj_ms.model.PopularBeverageSpotlight
import java.util.UUID

class PopularBeverageAnalyzer(
    private val predictionModel: HighDemandPredictionModel = HighDemandPredictionModel()
) {

    data class SpotlightEvaluation(
        val snapshot: BeverageIntelligenceSnapshot,
        val newlyTriggeredSpotlight: PopularBeverageSpotlight? = null
    )

    /**
     * Evaluates all bar orders ("what everyone has taken") alongside the proactive ping from
     * [HighDemandPredictionModel]. Automatically updates/expires the active spotlight and detects
     * when a new limited-time popularity milestone should be announced on tablet & speakers.
     */
    fun evaluate(
        barItems: List<BarItem>,
        barOrders: List<BarOrderLog>,
        currentSpotlight: PopularBeverageSpotlight?,
        lastMilestoneCountsByItem: Map<String, Int>,
        recentlySpotlightedItemIds: Set<String> = emptySet(),
        partyPhase: PartyPhase? = null,
        allowAutoTrigger: Boolean = true,
        nowMs: Long = System.currentTimeMillis()
    ): SpotlightEvaluation {
        val leaderboard = buildLeaderboard(barItems, barOrders)
        val prediction = predictionModel.predictBestFridgePick(
            barItems = barItems,
            barOrders = barOrders,
            partyPhase = partyPhase,
            recentlySpotlightedItemIds = recentlySpotlightedItemIds,
            nowMs = nowMs
        )

        // Refresh active spotlight stock & expire automatically if timed out or sold out
        val refreshedActive = currentSpotlight?.let { active ->
            val matchingItem = findBarItem(barItems, active.itemId, active.itemName)
            val updatedStock = matchingItem?.stockCount ?: active.remainingStock
            val matchingStat = leaderboard.firstOrNull {
                HighDemandPredictionModel.normalizeDrinkName(it.itemName) ==
                    HighDemandPredictionModel.normalizeDrinkName(active.itemName)
            }
            val updated = active.copy(
                remainingStock = updatedStock,
                totalTaken = matchingStat?.totalTaken ?: active.totalTaken,
                topTakers = matchingStat?.takers?.take(4) ?: active.topTakers
            )
            if (updated.isExpired(nowMs)) null else updated
        }

        // Detect a new organic popularity milestone if no spotlight is currently active
        var newlyTriggered: PopularBeverageSpotlight? = null
        if (allowAutoTrigger && refreshedActive == null) {
            val topLeader = leaderboard.firstOrNull { stat ->
                stat.totalTaken >= 2 && (stat.remainingStock == null || stat.remainingStock > 0)
            }
            if (topLeader != null) {
                val normKey = HighDemandPredictionModel.normalizeDrinkName(topLeader.itemName)
                val lastAnnouncedCount = lastMilestoneCountsByItem[normKey] ?: 0
                val secondBestTaken = leaderboard.getOrNull(1)?.totalTaken ?: 0

                val hitFirstMilestone = lastAnnouncedCount == 0 && (
                    topLeader.totalTaken >= 3 || (topLeader.totalTaken >= 2 && topLeader.totalTaken - secondBestTaken >= 2)
                )
                val hitSurgeMilestone = lastAnnouncedCount > 0 && (topLeader.totalTaken - lastAnnouncedCount >= 3)

                if (hitFirstMilestone || hitSurgeMilestone) {
                    val recentCount = countRecentOrders(barOrders, topLeader.itemName, nowMs)
                    val durationMins = predictionModel.computeDynamicDurationMinutes(
                        remainingStock = topLeader.remainingStock,
                        recentDemandCount = recentCount,
                        totalTaken = topLeader.totalTaken
                    )
                    val limitedAmount = predictionModel.computeLimitedToastAmount(
                        remainingStock = topLeader.remainingStock,
                        totalTaken = topLeader.totalTaken
                    )
                    val cleanName = HighDemandPredictionModel.stripContributorSuffix(topLeader.itemName)
                    newlyTriggered = PopularBeverageSpotlight(
                        milestoneId = "ms_${UUID.randomUUID().toString().take(8)}",
                        itemId = topLeader.itemId.orEmpty(),
                        itemName = cleanName,
                        totalTaken = topLeader.totalTaken,
                        remainingStock = topLeader.remainingStock,
                        source = BeverageSpotlightSource.POPULARITY_MILESTONE.name,
                        contributorName = topLeader.contributorName,
                        topTakers = topLeader.takers.take(4),
                        startedAtMs = nowMs,
                        expiresAtMs = nowMs + durationMins * 60_000L,
                        durationMinutes = durationMins,
                        limitedOfferAmount = limitedAmount,
                        headlineDa = "🥂 I elsker $cleanName — skål med $limitedAmount stk.!",
                        headlineEn = "🥂 You seem to love $cleanName — toast with $limitedAmount!",
                        reasonDa = "${topLeader.totalTaken} stk. hentet indtil nu — begrænset ${durationMins}-min. mulighed!",
                        reasonEn = "${topLeader.totalTaken} grabbed so far — limited ${durationMins}-min fridge spotlight!"
                    )
                }
            }
        }

        val effectiveActive = newlyTriggered ?: refreshedActive
        return SpotlightEvaluation(
            snapshot = BeverageIntelligenceSnapshot(
                leaderboard = leaderboard,
                highDemandPrediction = prediction,
                activeSpotlight = effectiveActive,
                totalDrinksTaken = barOrders.sumOf { it.quantity }
            ),
            newlyTriggeredSpotlight = newlyTriggered
        )
    }

    /**
     * Converts a ping from [HighDemandPredictionModel] (either most abundant host stash or a
     * guest contribution) into a live limited-time [PopularBeverageSpotlight].
     */
    fun createSpotlightFromPrediction(
        prediction: HighDemandPrediction,
        barOrders: List<BarOrderLog>,
        nowMs: Long = System.currentTimeMillis()
    ): PopularBeverageSpotlight {
        val normKey = HighDemandPredictionModel.normalizeDrinkName(prediction.displayTitle)
        val matchingOrders = barOrders.filter {
            HighDemandPredictionModel.normalizeDrinkName(it.itemName) == normKey
        }
        val totalTaken = matchingOrders.sumOf { it.quantity }
        val takers = matchingOrders
            .map { it.guestName.substringBefore("(").trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .take(4)

        val durationMins = prediction.suggestedDurationMinutes.coerceIn(3, 60)
        val isGuest = prediction.source == BeverageSpotlightSource.HIGH_DEMAND_GUEST_CONTRIBUTION

        return PopularBeverageSpotlight(
            milestoneId = "pred_${UUID.randomUUID().toString().take(8)}",
            itemId = prediction.itemId,
            itemName = prediction.displayTitle,
            totalTaken = totalTaken,
            remainingStock = prediction.stockCount,
            source = prediction.source.name,
            contributorName = prediction.contributorName,
            topTakers = takers,
            startedAtMs = nowMs,
            expiresAtMs = nowMs + durationMins * 60_000L,
            durationMinutes = durationMins,
            limitedOfferAmount = prediction.limitedOfferAmount,
            headlineDa = if (isGuest && !prediction.contributorName.isNullOrBlank()) {
                "🎁 AI's Bedste Bud: ${prediction.displayTitle} (fra ${prediction.contributorName})!"
            } else {
                "🧠 AI's Bedste Bud: ${prediction.displayTitle}!"
            },
            headlineEn = if (isGuest && !prediction.contributorName.isNullOrBlank()) {
                "🎁 AI's Best Guess: ${prediction.displayTitle} (by ${prediction.contributorName})!"
            } else {
                "🧠 AI's Best Guess: ${prediction.displayTitle}!"
            },
            reasonDa = prediction.reasonDa,
            reasonEn = prediction.reasonEn
        )
    }

    /**
     * Builds the exact speaker callout combining the AI best-guess toast milestone and
     * the fridge reservation instruction from ROADMAP.md.
     */
    fun buildSpeakerCalloutText(
        spotlight: PopularBeverageSpotlight,
        language: GuestLanguage
    ): String {
        val drink = spotlight.itemName.ifBlank { if (language == GuestLanguage.DANISH) "drikkevaren" else "this drink" }
        val limited = spotlight.limitedOfferAmount.coerceAtLeast(1)
        val limitedEn = if (limited == 1) "1 cold drink" else "$limited cold drinks"
        val limitedDa = if (limited == 1) "1 kold drik" else "$limited stk."

        return if (language == GuestLanguage.DANISH) {
            "Festgæster! I ser ud til at elske $drink — lad os skåle med $limitedDa! OPMÆRKSOMHED FESTGÆSTER! Hent $drink fra køleskabet lige nu. Husk at vælge dit navn på tabletten for at reservere den — det er kun i de næste ${spotlight.durationMinutes} minutter!"
        } else {
            "Partygoers! You seem to love $drink, let there be toasts with $limitedEn! ATTENTION PARTYPEEPS! Pick $drink from the fridge right now. Beware you should pick your name to reserve this from the tablet!"
        }
    }

    fun buildLeaderboard(
        barItems: List<BarItem>,
        barOrders: List<BarOrderLog>
    ): List<DrinkPopularityStat> {
        val itemsByNorm = barItems.associateBy { HighDemandPredictionModel.normalizeDrinkName(it.name) }
        val groupedOrders = barOrders.groupBy { HighDemandPredictionModel.normalizeDrinkName(it.itemName) }

        return groupedOrders.entries.map { (normKey, orders) ->
            val matchedItem = itemsByNorm[normKey]
            val rawName = matchedItem?.name ?: orders.first().itemName
            val contributor = HighDemandPredictionModel.extractContributorName(rawName)
            val takers = orders
                .map { it.guestName.substringBefore("(").trim() }
                .filter { it.isNotBlank() }
                .distinct()

            DrinkPopularityStat(
                itemId = matchedItem?.id,
                itemName = HighDemandPredictionModel.stripContributorSuffix(rawName),
                totalTaken = orders.sumOf { it.quantity },
                remainingStock = matchedItem?.stockCount,
                takers = takers,
                isGuestContribution = contributor != null,
                contributorName = contributor
            )
        }.sortedWith(
            compareByDescending<DrinkPopularityStat> { it.totalTaken }
                .thenBy { it.itemName }
        )
    }

    private fun countRecentOrders(barOrders: List<BarOrderLog>, itemName: String, nowMs: Long): Int {
        val norm = HighDemandPredictionModel.normalizeDrinkName(itemName)
        val cutoff = nowMs - 20 * 60_000L
        return barOrders
            .filter { it.timestampMs >= cutoff && HighDemandPredictionModel.normalizeDrinkName(it.itemName) == norm }
            .sumOf { it.quantity }
    }

    private fun findBarItem(barItems: List<BarItem>, itemId: String, itemName: String): BarItem? {
        if (itemId.isNotBlank()) {
            barItems.firstOrNull { it.id == itemId }?.let { return it }
        }
        val norm = HighDemandPredictionModel.normalizeDrinkName(itemName)
        return barItems.firstOrNull { HighDemandPredictionModel.normalizeDrinkName(it.name) == norm }
    }
}
