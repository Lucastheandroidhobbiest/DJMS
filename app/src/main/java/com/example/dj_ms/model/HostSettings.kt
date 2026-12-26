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
    val barName: String = "I Trust You Bar 🍺",
    val barItems: List<BarItem> = listOf(
        BarItem(name = "Soda / Soft Drinks"),
        BarItem(name = "Draft Beer / Bottled Beer"),
        BarItem(name = "Shots (Tequila / Spirits)"),
        BarItem(name = "Drinks & Cocktails")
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
    val venueRulesAndGuidance: String = "",
    val billboardShowVenueRules: Boolean = true,
    val isBillboardActivated: Boolean = false
) {
    /**
     * Keeps [confirmedGuests] and [confirmedGuestProfiles] strictly synchronized so guest profiles
     * added via GuestListScreen, SMS check-in, or Tablet Kiosk always appear immediately in the
     * "I Trust You Bar" corner and dinner/music flows while preserving profile IDs & original names.
     */
    fun withSyncedGuestProfiles(): HostSettings {
        val existingByPhone = confirmedGuestProfiles
            .filter { it.phone.filter(Char::isDigit).length >= 6 }
            .associateBy { it.phone.filter(Char::isDigit).takeLast(8) }
        val existingByName = confirmedGuestProfiles
            .filter { it.name.isNotBlank() }
            .associateBy { it.name.lowercase(java.util.Locale.ROOT) }

        val reconciledProfiles = confirmedGuests
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .map { guestEntry ->
                val cleanName = guestEntry.substringBefore("(").trim().ifBlank { guestEntry }
                val phoneMatch = Regex("\\((.*?)\\)").find(guestEntry)?.groupValues?.get(1)?.trim().orEmpty()
                val phoneDigits = phoneMatch.filter(Char::isDigit)
                val existing = (if (phoneDigits.length >= 6) existingByPhone[phoneDigits.takeLast(8)] else null)
                    ?: existingByName[cleanName.lowercase(java.util.Locale.ROOT)]

                if (existing != null) {
                    existing.copy(
                        name = cleanName,
                        phone = phoneMatch.ifBlank { existing.phone }
                    )
                } else {
                    GuestProfile(
                        id = if (phoneDigits.length >= 6) phoneDigits else "guest_${cleanName.lowercase(java.util.Locale.ROOT)}",
                        name = cleanName,
                        originalName = cleanName,
                        phone = phoneMatch
                    )
                }
            }

        val normalizedStrings = reconciledProfiles.map { profile ->
            if (profile.phone.isNotBlank()) "${profile.name} (${profile.phone})" else profile.name
        }

        return copy(
            confirmedGuests = normalizedStrings,
            confirmedGuestProfiles = reconciledProfiles
        )
    }
}
