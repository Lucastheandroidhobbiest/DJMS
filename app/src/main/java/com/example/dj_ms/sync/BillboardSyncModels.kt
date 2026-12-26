package com.example.dj_ms.sync

import com.example.dj_ms.model.ActiveSpeaker
import com.example.dj_ms.model.EarlySongRequest
import com.example.dj_ms.model.GuestLanguage
import com.example.dj_ms.model.GuestMessage
import com.example.dj_ms.model.HostSettings
import com.example.dj_ms.model.PartyRecap
import com.example.dj_ms.model.PartySession
import com.example.dj_ms.model.PopularBeverageSpotlight
import com.example.dj_ms.model.QueueTrack
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

/**
 * Full real-time state snapshot broadcast from the Host Phone to any connected Tablet Billboard
 * over the local Wi-Fi network.
 */
data class BillboardSnapshot(
    val hostDeviceName: String = "",
    val hostSettings: HostSettings = HostSettings(),
    val activeSession: PartySession? = null,
    val currentTrack: QueueTrack? = null,
    val queue: List<QueueTrack> = emptyList(),
    val earlyRequests: List<EarlySongRequest> = emptyList(),
    val messages: List<GuestMessage> = emptyList(),
    val activeSpeaker: ActiveSpeaker? = null,
    val isDucked: Boolean = false,
    val isSpeaking: Boolean = false,
    val lastSpokenText: String? = null,
    val dinnerRemainingSeconds: Long? = null,
    val wrapUpRemainingSeconds: Long? = null,
    val partyEndsInMinutes: Int? = null,
    val isPartyWrappingUpSoon: Boolean = false,
    val partyRecap: PartyRecap? = null,
    val activeBeverageSpotlight: PopularBeverageSpotlight? = null,
    val appLanguage: GuestLanguage = GuestLanguage.ENGLISH,
    val updatedAtMs: Long = System.currentTimeMillis()
)

data class RemoteGuestWishRequest(
    val senderKey: String,
    val guestName: String,
    val text: String
)

data class RemoteGuestWishResponse(
    val accepted: Boolean,
    val message: String = "OK"
)

data class BillboardPingResponse(
    val ok: Boolean = true,
    val hostDeviceName: String = "",
    val partyTitle: String = ""
)

data class DiscoveredBillboardHost(
    val serviceName: String,
    val hostAddress: String,
    val port: Int
) {
    val addressWithPort: String
        get() = "$hostAddress:$port"
}

data class BillboardHostServerState(
    val isHosting: Boolean = false,
    val hostAddress: String = "",
    val port: Int = BillboardHostServer.DEFAULT_PORT,
    val connectedClients: Int = 0,
    val errorMessage: String? = null
)

sealed interface BillboardClientConnectionState {
    data object Disconnected : BillboardClientConnectionState
    data class Connecting(val hostAddress: String) : BillboardClientConnectionState
    data class Connected(
        val hostAddress: String,
        val hostDeviceName: String,
        val partyTitle: String,
        val lastSyncMs: Long
    ) : BillboardClientConnectionState
    data class Reconnecting(
        val hostAddress: String,
        val errorMessage: String
    ) : BillboardClientConnectionState
}

object BillboardSyncJson {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    val snapshotAdapter = moshi.adapter(BillboardSnapshot::class.java)
    val wishRequestAdapter = moshi.adapter(RemoteGuestWishRequest::class.java)
    val wishResponseAdapter = moshi.adapter(RemoteGuestWishResponse::class.java)
    val pingAdapter = moshi.adapter(BillboardPingResponse::class.java)
}
