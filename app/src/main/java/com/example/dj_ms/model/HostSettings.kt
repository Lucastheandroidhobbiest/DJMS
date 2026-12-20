package com.example.dj_ms.model

import kotlinx.serialization.Serializable

@Serializable
enum class BarPaymentMethod(val labelDk: String, val labelEn: String) {
    MOBILEPAY("MobilePay", "MobilePay"),
    CASH("Kontant / Fysiske", "Cash / Physical"),
    BOTH("MobilePay & Kontant", "MobilePay & Cash")
}

@Serializable
data class BarItem(
    val id: String = java.util.UUID.randomUUID().toString(),
    val name: String = "",
    val price: String = "",
    val paymentMethod: BarPaymentMethod = BarPaymentMethod.BOTH
)

@Serializable
data class HostSettings(
    val partyTitle: String = "Saturday Night Vibes",
    val hostName: String = "",
    val hostPhoneNumber: String = "",
    val startTime: String = "21:00",
    val endTime: String = "02:00",
    val spotifyClientId: String = "801aec1e148f429fbce6e87d255ccebb",
    val liveSmsEnabled: Boolean = false,
    val useContactsLookup: Boolean = false,
    val allowGuestDjDeck: Boolean = true,
    val dinnerEnabled: Boolean = false,
    val dinnerStartTime: String = "18:30",
    val dinnerEndTime: String = "20:30",
    val dinnerTrackQuery: String = "",
    val dinnerDurationMinutes: Int = 0,
    val welcomeTrackQuery: String = "",
    val wrapUpTrackQuery: String = "",
    val tonightMenu: String = "",
    val scheduledSpeeches: String = "",
    val hostIntroduction: String = "",
    val barName: String = "DJ-MS Kioskvogn & Bar",
    val barItems: List<BarItem> = listOf(
        BarItem(name = "Sodavand / Cider", price = "15 kr", paymentMethod = BarPaymentMethod.BOTH),
        BarItem(name = "Fadøl / Flaskeøl", price = "25 kr", paymentMethod = BarPaymentMethod.BOTH),
        BarItem(name = "Shots (Tequila / Snaps)", price = "20 kr", paymentMethod = BarPaymentMethod.MOBILEPAY),
        BarItem(name = "Drinks / Cocktails", price = "40 kr", paymentMethod = BarPaymentMethod.BOTH)
    ),
    val confirmedGuests: List<String> = emptyList(),
    val billboardShowNowPlaying: Boolean = true,
    val billboardShowUpNext: Boolean = true,
    val billboardShowMenu: Boolean = true,
    val billboardShowSchedule: Boolean = true,
    val billboardShowHostNumber: Boolean = true,
    val billboardShowShoutout: Boolean = true,
    val billboardShowBar: Boolean = true,
    val billboardAllowWalkUpWishes: Boolean = true,
    val billboardShowAttentionSms: Boolean = true,
    val billboardShowDrinkToast: Boolean = true,
    val autoAcceptQueue: Boolean = true,
    val maxQueuePerGuest: Int = 3,
    val useRecordedVoiceOverride: Boolean = true
)
