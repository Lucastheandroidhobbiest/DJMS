package com.example.dj_ms

import com.example.dj_ms.manager.CrowdVibeMatcher
import com.example.dj_ms.model.CrowdMood
import com.example.dj_ms.model.GuestCommand
import com.example.dj_ms.model.GuestCommandType
import com.example.dj_ms.model.GuestLanguage
import com.example.dj_ms.model.GuestMessage
import com.example.dj_ms.model.HostSettings
import com.example.dj_ms.model.PartyPhase
import com.example.dj_ms.model.QueueTrack
import com.example.dj_ms.model.VibeTrend
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CrowdVibeMatcherTest {

    private val matcher = CrowdVibeMatcher()

    private fun songMsg(phone: String, guest: String, song: String) = GuestMessage(
        id = "msg_${phone}_${song.hashCode()}",
        senderPhone = phone,
        guestName = guest,
        rawText = "SPIL $song",
        command = GuestCommand(
            type = GuestCommandType.SONG_REQUEST,
            payload = song,
            language = GuestLanguage.DANISH
        ),
        timestamp = System.currentTimeMillis()
    )

    @Test
    fun dinnerPhaseRecommendsRelaxedDinnerLoungeTracks() {
        val snapshot = matcher.analyzeCrowdVibe(
            currentTrack = QueueTrack("1", "Come Away With Me", "Norah Jones", null, "Host"),
            queue = emptyList(),
            messages = emptyList(),
            partyPhase = PartyPhase.DINNER_HOUR
        )

        assertEquals(CrowdMood.DINNER_LOUNGE, snapshot.dominantMood)
        assertTrue("Expected recommendations during dinner", snapshot.recommendations.isNotEmpty())
        assertTrue(
            "Top recommendation should fit dinner lounge",
            snapshot.recommendations.first().mood == CrowdMood.DINNER_LOUNGE
        )
        assertFalse(
            "Should not recommend the already-playing track",
            snapshot.recommendations.any { it.title.equals("Come Away With Me", ignoreCase = true) }
        )
    }

    @Test
    fun danishSingAlongAndRepeatWishesBoostMoodAndEnergy() {
        val messages = listOf(
            songMsg("+4511111111", "Sofie", "Papirsklip Kim Larsen"),
            songMsg("+4522222222", "Emil", "Papirsklip Kim Larsen"),
            songMsg("+4533333333", "Maja", "Malaga Thomas Helmig")
        )
        val snapshot = matcher.analyzeCrowdVibe(
            currentTrack = QueueTrack("1", "Papirsklip", "Kim Larsen", null, "Sofie"),
            queue = listOf(QueueTrack("2", "Malaga", "Thomas Helmig", null, "Maja")),
            messages = messages,
            partyPhase = PartyPhase.PARTY_LIVE
        )

        assertEquals(CrowdMood.SING_ALONG_CLASSIC, snapshot.dominantMood)
        assertEquals(1, snapshot.repeatWishCount)
        assertEquals(3, snapshot.totalAnalyzedWishes)
        assertTrue("Should boost Danish favorites", snapshot.recommendations.any { it.isDanishFavorite })
        assertFalse(
            "Should exclude already queued tracks",
            snapshot.recommendations.any { it.title.equals("Malaga", ignoreCase = true) }
        )
    }

    @Test
    fun dancefloorRequestsProduceHighEnergyPeakRecommendations() {
        val messages = listOf(
            songMsg("+4510000001", "Lucas", "Levels Avicii"),
            songMsg("+4510000002", "Anna", "Titanium David Guetta"),
            songMsg("+4510000003", "Jonas", "One More Time Daft Punk")
        )
        val snapshot = matcher.analyzeCrowdVibe(
            currentTrack = QueueTrack("1", "Levels", "Avicii", null, "Lucas"),
            queue = emptyList(),
            messages = messages,
            partyPhase = PartyPhase.PARTY_LIVE
        )

        assertEquals(CrowdMood.DANCEFLOOR_PEAK, snapshot.dominantMood)
        assertTrue("Energy should be high (>=80)", snapshot.energyPercent >= 80)
        assertEquals(3, snapshot.recommendations.size)
        assertTrue(snapshot.recommendations.first().matchScore >= 75)
    }

    @Test
    fun wrappingUpPhaseSuggestsCoolingTrendAndOutroTracks() {
        val snapshot = matcher.analyzeCrowdVibe(
            currentTrack = QueueTrack("1", "Blinding Lights", "The Weeknd", null, "Guest"),
            queue = emptyList(),
            messages = emptyList(),
            partyPhase = PartyPhase.WRAPPING_UP
        )

        assertEquals(VibeTrend.COOLING, snapshot.energyTrend)
        assertEquals(CrowdMood.COOL_DOWN_OUTRO, snapshot.recommendations.first().mood)
    }

    @Test
    fun hostSettingsSyncsGuestProfilesWithoutDroppingEntries() {
        val initial = HostSettings(
            confirmedGuests = listOf("Sofie (+4512345678)", "Emil", "Sofie (+4512345678)"),
            confirmedGuestProfiles = emptyList()
        )
        val synced = initial.withSyncedGuestProfiles()

        assertEquals(2, synced.confirmedGuests.size)
        assertEquals(2, synced.confirmedGuestProfiles.size)
        assertEquals("Sofie", synced.confirmedGuestProfiles[0].name)
        assertEquals("+4512345678", synced.confirmedGuestProfiles[0].phone)
        assertEquals("Emil", synced.confirmedGuestProfiles[1].name)

        // Rename preserves originalName and profile ID
        val renamed = synced.copy(
            confirmedGuests = listOf("DJ Sofie (+4512345678)", "Emil")
        ).withSyncedGuestProfiles()

        assertEquals("DJ Sofie", renamed.confirmedGuestProfiles[0].name)
        assertEquals("Sofie", renamed.confirmedGuestProfiles[0].originalName)
        assertEquals(synced.confirmedGuestProfiles[0].id, renamed.confirmedGuestProfiles[0].id)
    }
}
