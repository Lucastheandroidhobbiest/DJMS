package com.example.dj_ms.model

import kotlinx.serialization.Serializable

@Serializable
data class BarItem(
    val id: String = java.util.UUID.randomUUID().toString(),
    val name: String = "",
    val price: String = "",
    val stockCount: Int? = null
)

@Serializable
data class GuestProfile(
    val id: String = java.util.UUID.randomUUID().toString(),
    val name: String = "",
    val originalName: String = "",
    val phone: String = ""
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
        BarItem(name = "Sodavand / Cider"),
        BarItem(name = "Fadøl / Flaskeøl"),
        BarItem(name = "Shots (Tequila / Snaps)"),
        BarItem(name = "Drinks / Cocktails")
    ),
    val confirmedGuests: List<String> = emptyList(),
    val confirmedGuestProfiles: List<GuestProfile> = emptyList(),
    val billboardShowNowPlaying: Boolean = true,
    val billboardShowUpNext: Boolean = true,
    val billboardShowMenu: Boolean = true,
    val billboardShowSchedule: Boolean = true,
    val billboardShowHostNumber: Boolean = true,
    val billboardShowShoutout: Boolean = true,
    val billboardShowBar: Boolean = true,
    val billboardShowAttentionSms: Boolean = true,
    val billboardShowDrinkToast: Boolean = true,
    val billboardAllowWalkUpWishes: Boolean = true,
    val useRecordedVoiceOverride: Boolean = true,
    val billboardTheme: String = "NEON_NIGHTS",
    val billboardDarkMode: Boolean = true,
    val isPrePartyPreparationComplete: Boolean = false,
    val venueRulesAndGuidance: String = "🚻 Toiletter: Findes for enden af gangen til højre.\n🚭 Rygning: Kun udendørs på terrassen.\n🍹 Bar & Betjening: Bestil drikkevarer direkte på SMS eller i baren.\n🎉 Pas godt på hinanden & nyd festen!",
    val billboardShowVenueRules: Boolean = true,
    val isBillboardActivated: Boolean = false
)
