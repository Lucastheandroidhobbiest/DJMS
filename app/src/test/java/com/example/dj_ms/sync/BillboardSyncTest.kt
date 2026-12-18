package com.example.dj_ms.sync

import com.example.dj_ms.model.ActiveSpeaker
import com.example.dj_ms.model.GuestCommand
import com.example.dj_ms.model.GuestCommandType
import com.example.dj_ms.model.GuestLanguage
import com.example.dj_ms.model.GuestMessage
import com.example.dj_ms.model.HostSettings
import com.example.dj_ms.model.PartyPhase
import com.example.dj_ms.model.PartySession
import com.example.dj_ms.model.QueueTrack
import com.example.dj_ms.model.RequestStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CopyOnWriteArrayList

class BillboardSyncTest {

    @Test
    fun normalizeHostAddressHandlesIpPortAndSchemes() {
        assertEquals("192.168.1.42:8765", BillboardClientManager.normalizeHostAddress("192.168.1.42"))
        assertEquals("192.168.1.42:9000", BillboardClientManager.normalizeHostAddress("192.168.1.42:9000"))
        assertEquals("192.168.1.42:8765", BillboardClientManager.normalizeHostAddress("http://192.168.1.42/api"))
        assertNull(BillboardClientManager.normalizeHostAddress("   "))
    }

    @Test
    fun hostServerStreamsSnapshotAndReceivesTabletWalkUpWish() = runBlocking {
        val serverScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val clientScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val receivedWishes = CopyOnWriteArrayList<Triple<String, String, String>>()

        val expectedSnapshot = BillboardSnapshot(
            hostDeviceName = "SM-S931B",
            hostSettings = HostSettings(
                partyTitle = "Julefrokost & Fest",
                hostName = "Søren",
                hostPhoneNumber = "+45 20 30 40 50",
                startTime = "21:00",
                endTime = "02:00",
                spotifyClientId = "",
                dinnerEnabled = true,
                dinnerStartTime = "18:30",
                dinnerEndTime = "20:30",
                tonightMenu = "Forret: Rejecocktail\nHovedret: Flæskesteg\nDessert: Risalamande",
                scheduledSpeeches = "19:30 - Velkomsttale (Vært)\n21:00 - Fødselsdagstale (Sofie)",
                billboardShowMenu = true,
                billboardShowSchedule = true,
                billboardAllowWalkUpWishes = false
            ),
            activeSession = PartySession(
                sessionId = "sess-1",
                title = "Julefrokost & Fest",
                hostName = "Søren",
                hostPhoneNumber = "+45 20 30 40 50",
                startTimeLabel = "21:00",
                endTimeLabel = "02:00",
                startTimeMs = 1_000L,
                endTimeMs = 9_000L,
                phase = PartyPhase.DINNER_HOUR,
                dinnerStartTimeLabel = "18:30",
                dinnerEndTimeLabel = "20:30"
            ),
            currentTrack = QueueTrack(
                id = "t1",
                title = "Midt Om Natten",
                artist = "Kim Larsen",
                albumArtUrl = null,
                requestedBy = "Vært"
            ),
            queue = listOf(
                QueueTrack(
                    id = "t2",
                    title = "Uptown Funk",
                    artist = "Mark Ronson",
                    albumArtUrl = null,
                    requestedBy = "Maja"
                )
            ),
            messages = listOf(
                GuestMessage(
                    id = "m1",
                    senderPhone = "+4511223344",
                    guestName = "Maja",
                    rawText = "HILSEN Skål alle sammen!",
                    timestamp = 2_000L,
                    command = GuestCommand(GuestCommandType.SHOUTOUT, "Skål alle sammen!", GuestLanguage.DANISH),
                    status = RequestStatus.APPROVED
                )
            ),
            activeSpeaker = ActiveSpeaker(phone = "+4599887766", guestName = "Lars", language = GuestLanguage.DANISH),
            dinnerRemainingSeconds = 1800L,
            partyEndsInMinutes = 12,
            isPartyWrappingUpSoon = true,
            appLanguage = GuestLanguage.DANISH
        )

        val hostServer = BillboardHostServer(
            context = null,
            scope = serverScope,
            snapshotProvider = { expectedSnapshot },
            onGuestWishReceived = { senderKey, guestName, text ->
                receivedWishes.add(Triple(senderKey, guestName, text))
            }
        )
        val tabletClient = BillboardClientManager(context = null, scope = clientScope)

        try {
            hostServer.start(preferredPort = 0)
            val port = hostServer.state.value.port
            assertTrue("Host server should be running", hostServer.state.value.isHosting)
            assertTrue("Host server should bind a valid port", port > 0)

            val loopbackAddr = "127.0.0.1:$port"
            val fetched = tabletClient.fetchSnapshotOnce(loopbackAddr).getOrThrow()

            assertEquals("SM-S931B", fetched.hostDeviceName)
            assertEquals("Julefrokost & Fest", fetched.hostSettings.partyTitle)
            assertEquals("Søren", fetched.hostSettings.hostName)
            assertEquals("+45 20 30 40 50", fetched.hostSettings.hostPhoneNumber)
            assertEquals(PartyPhase.DINNER_HOUR, fetched.activeSession?.phase)
            assertEquals("Midt Om Natten", fetched.currentTrack?.title)
            assertEquals(1, fetched.queue.size)
            assertEquals("Uptown Funk", fetched.queue.first().title)
            assertEquals("Skål alle sammen!", fetched.messages.first().command.payload)
            assertEquals("Lars", fetched.activeSpeaker?.guestName)
            assertEquals(GuestLanguage.DANISH, fetched.appLanguage)
            assertEquals(
                "Forret: Rejecocktail\nHovedret: Flæskesteg\nDessert: Risalamande",
                fetched.hostSettings.tonightMenu
            )
            assertEquals(
                "19:30 - Velkomsttale (Vært)\n21:00 - Fødselsdagstale (Sofie)",
                fetched.hostSettings.scheduledSpeeches
            )
            assertEquals(12, fetched.partyEndsInMinutes)
            assertEquals(true, fetched.isPartyWrappingUpSoon)
            assertEquals(true, fetched.hostSettings.billboardShowMenu)
            assertEquals(false, fetched.hostSettings.billboardAllowWalkUpWishes)
            assertEquals(1, hostServer.state.value.connectedClients)

            // Connect client and forward a walk-up wish with Danish characters from Tablet -> Phone
            tabletClient.connect(loopbackAddr)
            delay(200L)
            val wishResult = tabletClient.sendGuestWish(
                senderKey = "kiosk:billboard:åse",
                guestName = "Åse",
                text = "SPIL Smuk Som Et Stjerneskud"
            )
            assertTrue("Walk-up wish POST should succeed", wishResult.isSuccess)
            assertEquals(1, receivedWishes.size)
            assertEquals("Åse", receivedWishes.first().second)
            assertEquals("SPIL Smuk Som Et Stjerneskud", receivedWishes.first().third)
        } finally {
            tabletClient.shutdown()
            hostServer.stop()
            clientScope.cancel()
            serverScope.cancel()
        }
    }
}
