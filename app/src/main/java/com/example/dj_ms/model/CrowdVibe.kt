package com.example.dj_ms.model

/**
 * =============================================================================
 * 🏢 FILE ARCHITECTURE & PURPOSE: CrowdVibe.kt
 * =============================================================================
 * Role: Immutable State Models for AI-Driven Crowd Vibe Matching
 *
 * 🏬 APARTMENT COMPLEX VISUAL BREAKDOWN:
 * ├── 👑 PENTHOUSE (CrowdMood & VibeTrend): High-level party mood & energy trajectory
 * ├── 🎵 2nd FLOOR (VibeTrackRecommendation): Single DJ transition track suggestion
 * └── ⚓ BASEMENT (CrowdVibeSnapshot): Aggregated real-time crowd vibe telemetry
 * =============================================================================
 */

enum class CrowdMood(
    val labelDa: String,
    val labelEn: String,
    val emoji: String,
    val targetEnergy: Int,
    val targetBpm: Int
) {
    DINNER_LOUNGE(
        labelDa = "Middags-Lounge & Akustisk",
        labelEn = "Dinner Lounge & Acoustic",
        emoji = "🍽️",
        targetEnergy = 34,
        targetBpm = 94
    ),
    WARM_UP_GROOVE(
        labelDa = "Feel-Good Pop & Disco Groove",
        labelEn = "Feel-Good Pop & Disco Groove",
        emoji = "🪩",
        targetEnergy = 66,
        targetBpm = 116
    ),
    SING_ALONG_CLASSIC(
        labelDa = "Fællessang & Klassikere",
        labelEn = "Sing-Along & Classics",
        emoji = "🎤",
        targetEnergy = 74,
        targetBpm = 118
    ),
    HIP_HOP_RNB(
        labelDa = "Hip-Hop, R&B & Bounce",
        labelEn = "Hip-Hop, R&B & Bounce",
        emoji = "🔥",
        targetEnergy = 80,
        targetBpm = 102
    ),
    DANCEFLOOR_PEAK(
        labelDa = "Dansegulv & Club Peak",
        labelEn = "Dancefloor & Club Peak",
        emoji = "⚡",
        targetEnergy = 92,
        targetBpm = 126
    ),
    COOL_DOWN_OUTRO(
        labelDa = "Afrunding & Natstemning",
        labelEn = "Late-Night Cool-Down",
        emoji = "🌙",
        targetEnergy = 42,
        targetBpm = 98
    )
}

enum class VibeTrend(val labelDa: String, val labelEn: String) {
    RISING(labelDa = "Stigende energi ↗", labelEn = "Energy rising ↗"),
    STEADY(labelDa = "Stabilt flow →", labelEn = "Steady groove →"),
    COOLING(labelDa = "Rolig afrunding ↘", labelEn = "Winding down ↘")
}

data class VibeTrackRecommendation(
    val id: String,
    val title: String,
    val artist: String,
    val mood: CrowdMood,
    val bpmEstimate: Int,
    val energyPercent: Int,
    val matchScore: Int,
    val transitionHintDa: String,
    val transitionHintEn: String,
    val isDanishFavorite: Boolean = false
) {
    val searchQuery: String
        get() = "$title $artist"
}

data class CrowdVibeSnapshot(
    val dominantMood: CrowdMood = CrowdMood.WARM_UP_GROOVE,
    val energyPercent: Int = 62,
    val energyTrend: VibeTrend = VibeTrend.STEADY,
    val headlineDa: String = "Klar til at læse dansegulvet",
    val headlineEn: String = "Ready to read the room",
    val summaryDa: String = "Gæsternes ønsker og gentagne stemmer former løbende forslag til næste nummer.",
    val summaryEn: String = "Guest wishes and repeat votes continuously shape seamless next-track picks.",
    val topArtists: List<String> = emptyList(),
    val repeatWishCount: Int = 0,
    val totalAnalyzedWishes: Int = 0,
    val recommendations: List<VibeTrackRecommendation> = emptyList()
)
