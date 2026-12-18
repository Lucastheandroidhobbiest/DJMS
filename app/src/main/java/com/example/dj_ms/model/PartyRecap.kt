package com.example.dj_ms.model

data class RecapTrack(
    val title: String,
    val artist: String,
    val requestedBy: String,
    val senderDisplay: String
)

data class RecapShoutout(
    val guestName: String,
    val message: String
)

data class PartyRecap(
    val partyTitle: String,
    val hostName: String,
    val startTimeLabel: String,
    val endTimeLabel: String,
    val dinnerSoundtrack: String? = null,
    val welcomeSoundtrack: String?,
    val wrapUpSoundtrack: String?,
    val requestedTracks: List<RecapTrack>,
    val shoutouts: List<RecapShoutout>,
    val micSpeakers: List<String>,
    val totalWishesCount: Int,
    val uniqueGuestsCount: Int,
    val topRequesterName: String?,
    val topRequesterCount: Int
)

data class SpotifyDeviceInfo(
    val id: String,
    val name: String,
    val type: String,
    val isActive: Boolean,
    val volumePercent: Int?,
    val supportsVolume: Boolean
)

enum class LocalOutputType {
    BLUETOOTH,
    USB,
    WIRED_HEADSET,
    PHONE_SPEAKER
}

data class LocalAudioOutputInfo(
    val type: LocalOutputType,
    val name: String
)
