package com.example.dj_ms.model

import kotlinx.serialization.Serializable

@Serializable
enum class PartyPhase {
    DINNER_HOUR,
    PARTY_LIVE,
    WRAPPING_UP
}

@Serializable
data class PartySession(
    val sessionId: String,
    val title: String,
    val hostName: String,
    val hostPhoneNumber: String,
    val startTimeLabel: String,
    val endTimeLabel: String,
    val startTimeMs: Long,
    val endTimeMs: Long,
    val isActive: Boolean = true,
    val phase: PartyPhase = PartyPhase.PARTY_LIVE,
    val dinnerStartTimeLabel: String = "",
    val dinnerEndTimeLabel: String = "",
    val dinnerEndTimeMs: Long? = null,
    val wrapUpTrackTitle: String? = null,
    val currentSongTitle: String? = "No track playing",
    val currentArtist: String? = "Connect Spotify to start",
    val queueCount: Int = 0,
    val shoutOutCount: Int = 0,
    val activeSpeakerName: String? = null,
    val activeSpeakerPhone: String? = null
)
