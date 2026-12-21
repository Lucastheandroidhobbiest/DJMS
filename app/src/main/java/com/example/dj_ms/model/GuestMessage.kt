package com.example.dj_ms.model

import kotlinx.serialization.Serializable

@Serializable
enum class GuestLanguage {
    ENGLISH,
    DANISH
}

@Serializable
enum class GuestCommandType {
    SONG_REQUEST,
    SPEAK,
    DONE_SPEAKING,
    SHOUTOUT,
    QUEUE_STATUS,
    HELP,
    YES,
    NO,
    PERSONAL_MESSAGE,
    UNCLEAR
}

@Serializable
data class GuestCommand(
    val type: GuestCommandType,
    val payload: String,
    val language: GuestLanguage = GuestLanguage.ENGLISH,
    val isLanguageExplicit: Boolean = false
)

@Serializable
enum class RequestStatus {
    PENDING,
    CLARIFYING,
    QUEUED,
    SPEAKING,
    APPROVED,
    REJECTED,
    COMPLETED,
    HOST_REPLY_NEEDED
}

@Serializable
data class GuestMessage(
    val id: String,
    val senderPhone: String,
    val guestName: String,
    val rawText: String,
    val timestamp: Long,
    val command: GuestCommand,
    val status: RequestStatus = RequestStatus.PENDING,
    val replyLog: String? = null
)

@Serializable
data class QueueTrack(
    val id: String,
    val title: String,
    val artist: String,
    val albumArtUrl: String?,
    val requestedBy: String,
    val spotifyUri: String? = null,
    val durationMs: Long = 210000L,
    val isLocalFallback: Boolean = false
)

@Serializable
data class ActiveSpeaker(
    val phone: String,
    val guestName: String,
    val language: GuestLanguage = GuestLanguage.ENGLISH,
    val startedAtMs: Long = System.currentTimeMillis()
)

@Serializable
data class HostReplyAdvisory(
    val id: String,
    val senderPhone: String,
    val guestName: String,
    val messageText: String,
    val language: GuestLanguage = GuestLanguage.ENGLISH,
    val timestamp: Long = System.currentTimeMillis()
)

@Serializable
data class EarlySongRequest(
    val track: QueueTrack,
    val senderPhone: String,
    val guestName: String
)
