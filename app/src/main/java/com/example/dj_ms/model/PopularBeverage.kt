package com.example.dj_ms.model

/**
 * =============================================================================
 * 🏢 FILE ARCHITECTURE & PURPOSE: PopularBeverage.kt
 * =============================================================================
 * Role: Data Models for High-Demand Prediction & Popular Beverage AI Spotlight
 *
 * 🏬 APARTMENT COMPLEX VISUAL BREAKDOWN:
 * ├── 👑 PENTHOUSE (BeverageSpotlightSource): Milestone vs Host Stash vs Guest Contribution
 * ├── 🧠 3rd FLOOR (HighDemandPrediction): Proactive fridge abundance & contribution pick
 * ├── 📊 2nd FLOOR (DrinkPopularityStat): What everyone has taken & remaining stash
 * └── ⚓ BASEMENT (PopularBeverageSpotlight): Wi-Fi-synced limited-time tablet & speaker event
 * =============================================================================
 */

import kotlinx.serialization.Serializable

enum class BeverageSpotlightSource {
    POPULARITY_MILESTONE,
    HIGH_DEMAND_HOST_STASH,
    HIGH_DEMAND_GUEST_CONTRIBUTION
}

data class HighDemandPrediction(
    val itemId: String,
    val itemName: String,
    val displayTitle: String,
    val stockCount: Int?,
    val source: BeverageSpotlightSource,
    val contributorName: String? = null,
    val confidenceScore: Int,
    val suggestedDurationMinutes: Int,
    val limitedOfferAmount: Int = 5,
    val reasonDa: String,
    val reasonEn: String
)

data class DrinkPopularityStat(
    val itemId: String?,
    val itemName: String,
    val totalTaken: Int,
    val remainingStock: Int?,
    val takers: List<String>,
    val isGuestContribution: Boolean = false,
    val contributorName: String? = null
)

@Serializable
data class PopularBeverageSpotlight(
    val milestoneId: String = "",
    val itemId: String = "",
    val itemName: String = "",
    val totalTaken: Int = 0,
    val remainingStock: Int? = null,
    val source: String = BeverageSpotlightSource.POPULARITY_MILESTONE.name,
    val contributorName: String? = null,
    val topTakers: List<String> = emptyList(),
    val startedAtMs: Long = 0L,
    val expiresAtMs: Long = 0L,
    val durationMinutes: Int = 10,
    val limitedOfferAmount: Int = 5,
    val headlineDa: String = "",
    val headlineEn: String = "",
    val reasonDa: String = "",
    val reasonEn: String = ""
) {
    fun isExpired(nowMs: Long = System.currentTimeMillis()): Boolean =
        nowMs >= expiresAtMs || (remainingStock != null && remainingStock <= 0)

    fun remainingSeconds(nowMs: Long = System.currentTimeMillis()): Long =
        ((expiresAtMs - nowMs) / 1000L).coerceAtLeast(0L)
}

data class BeverageIntelligenceSnapshot(
    val leaderboard: List<DrinkPopularityStat> = emptyList(),
    val highDemandPrediction: HighDemandPrediction? = null,
    val activeSpotlight: PopularBeverageSpotlight? = null,
    val totalDrinksTaken: Int = 0
)
