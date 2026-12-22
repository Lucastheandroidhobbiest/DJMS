package com.example.dj_ms.ui.preview

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.example.dj_ms.model.EarlySongRequest
import com.example.dj_ms.model.GuestCommand
import com.example.dj_ms.model.GuestCommandType
import com.example.dj_ms.model.GuestLanguage
import com.example.dj_ms.model.GuestMessage
import com.example.dj_ms.model.HostReplyAdvisory
import com.example.dj_ms.model.HostSettings
import com.example.dj_ms.model.LocalAudioOutputInfo
import com.example.dj_ms.model.LocalOutputType
import com.example.dj_ms.model.PartyPhase
import com.example.dj_ms.model.PartyRecap
import com.example.dj_ms.model.PartySession
import com.example.dj_ms.model.QueueTrack
import com.example.dj_ms.model.RecapShoutout
import com.example.dj_ms.model.RecapTrack
import com.example.dj_ms.model.RequestStatus
import com.example.dj_ms.model.SpotifyDeviceInfo
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.dj_ms.sync.BillboardClientConnectionState
import com.example.dj_ms.sync.BillboardHostServerState
import com.example.dj_ms.sync.DiscoveredBillboardHost
import com.example.dj_ms.ui.components.BillboardLinkDialogCard
import com.example.dj_ms.ui.components.HostSetupGuideCard
import com.example.dj_ms.ui.components.LanguageSelectionScreen
import com.example.dj_ms.ui.components.SpeakerOutputDialogCard
import com.example.dj_ms.ui.screen.BillboardScreen
import com.example.dj_ms.ui.screen.DeviceSetupWizardScreen
import com.example.dj_ms.ui.screen.DjMixDeckScreen
import com.example.dj_ms.ui.screen.HomeScreen
import com.example.dj_ms.ui.screen.HostDashboardScreen
import com.example.dj_ms.ui.screen.PartyRecapScreen
import com.example.dj_ms.ui.screen.PracticalPrePartyNotesScreen
import com.example.dj_ms.ui.screen.PrePartyPlannerScreen
import com.example.dj_ms.ui.screen.WizardStep
import com.example.dj_ms.ui.theme.Dj_MSTheme
import com.example.dj_ms.viewmodel.SpotifyConnectionState

// =============================================================================
// Shared realistic preview sample data (Danish UI)
// Open this file in Android Studio "Split" or "Design" view to inspect every
// screen side-by-side!
// =============================================================================

private val sampleSettings = HostSettings(
    partyTitle = "Lørdagsfest hos Mads",
    hostName = "Mads",
    hostPhoneNumber = "+45 20 30 40 50",
    startTime = "21:00",
    endTime = "02:00",
    liveSmsEnabled = true,
    useContactsLookup = true,
    allowGuestDjDeck = true,
    dinnerEnabled = true,
    dinnerStartTime = "18:30",
    dinnerEndTime = "20:30",
    dinnerTrackQuery = "Norah Jones - Come Away With Me",
    welcomeTrackQuery = "Daft Punk - One More Time",
    wrapUpTrackQuery = "Semisonic - Closing Time",
    tonightMenu = "Forret: Rejecocktail med frisk dild\nHovedret: Langtidsstegt oksefilet & flødekartofler\nDessert: Hjemmelavet chokolademousse\nBar: Fadøl, cocktails & sodavand"
)

private val sampleCurrentTrack = QueueTrack(
    id = "now-1",
    title = "Uptown Funk",
    artist = "Mark Ronson ft. Bruno Mars",
    albumArtUrl = null,
    requestedBy = "Sofie"
)

private val sampleQueue = listOf(
    QueueTrack("q1", "Blinding Lights", "The Weeknd", null, "Kasper"),
    QueueTrack("q2", "Midt Om Natten", "Kim Larsen", null, "Emilie"),
    QueueTrack("q3", "Boogie Woogie", "Shu-Bi-Dua", null, "Mikkel")
)

private val sampleEarlyRequests = listOf(
    EarlySongRequest(sampleQueue[0], "+4511223344", "Kasper"),
    EarlySongRequest(sampleQueue[1], "+4555667788", "Emilie")
)

private val sampleMessages = listOf(
    GuestMessage(
        id = "m1",
        senderPhone = "+4511223344",
        guestName = "Sofie",
        rawText = "HILSEN Skål og tillykke alle sammen!",
        timestamp = 1_700_000_000_000L,
        command = GuestCommand(GuestCommandType.SHOUTOUT, "Skål og tillykke alle sammen!", GuestLanguage.DANISH),
        status = RequestStatus.APPROVED,
        replyLog = "Annonceret live over højtaleren!"
    ),
    GuestMessage(
        id = "m2",
        senderPhone = "+4555667788",
        guestName = "Kasper",
        rawText = "SPIL Blinding Lights",
        timestamp = 1_699_999_900_000L,
        command = GuestCommand(GuestCommandType.SONG_REQUEST, "Blinding Lights", GuestLanguage.DANISH),
        status = RequestStatus.QUEUED,
        replyLog = "Blinding Lights er sat i kø!"
    )
)

private val sampleAdvisories = listOf(
    HostReplyAdvisory(
        id = "adv-1",
        senderPhone = "+4599887766",
        guestName = "Jonas",
        messageText = "Undskyld jeg er 15 min forsinket, sidder i toget!",
        language = GuestLanguage.DANISH
    )
)

private fun sampleSession(phase: PartyPhase) = PartySession(
    sessionId = "preview-session",
    title = sampleSettings.partyTitle,
    hostName = sampleSettings.hostName,
    hostPhoneNumber = sampleSettings.hostPhoneNumber,
    startTimeLabel = sampleSettings.startTime,
    endTimeLabel = sampleSettings.endTime,
    startTimeMs = 1_000L,
    endTimeMs = 9_000L,
    phase = phase,
    dinnerStartTimeLabel = sampleSettings.dinnerStartTime,
    dinnerEndTimeLabel = sampleSettings.dinnerEndTime,
    wrapUpTrackTitle = if (phase == PartyPhase.WRAPPING_UP) "Closing Time — Semisonic" else null
)

// 1. Language Picker
@Preview(name = "01 • Language Selection", showBackground = true, widthDp = 412, heightDp = 892)
@Composable
fun Preview01_LanguageSelection() {
    Dj_MSTheme {
        LanguageSelectionScreen(
            isPreparingNewParty = false,
            onSelectLanguage = {}
        )
    }
}

// 2. Home Screen — Standby (Before Party Starts)
@Preview(name = "02 • Home (Standby)", showBackground = true, widthDp = 412, heightDp = 1150)
@Composable
fun Preview02_HomeStandby() {
    Dj_MSTheme {
        HomeScreen(
            hostSettings = sampleSettings,
            spotifyState = SpotifyConnectionState.Connected("Mads", isDemoMode = false),
            activeSession = null,
            isWithinScheduledWindow = true,
            currentTrack = null,
            queue = emptyList(),
            messages = emptyList(),
            activeSpeaker = null,
            isDucked = false,
            isSpeaking = false,
            isEndingParty = false,
            lastSpokenText = null,
            statusBanner = null,
            onOpenSetup = {},
            onStartParty = {},
            onEndParty = {},
            onDismissBanner = {},
            onSubmitGuestWish = { _, _, _ -> },
            onResumeMusic = {},
            appLanguage = GuestLanguage.DANISH,
            hostReplyAdvisories = sampleAdvisories,
            earlyRequests = sampleEarlyRequests,
            billboardHostState = BillboardHostServerState(
                isHosting = true,
                hostAddress = "192.168.1.42:8765",
                connectedClients = 1
            )
        )
    }
}

// 3. Home Screen — Dinner Hour Live
@Preview(name = "03 • Home (Dinner Hour)", showBackground = true, widthDp = 412, heightDp = 1450)
@Composable
fun Preview03_HomeDinnerHour() {
    Dj_MSTheme {
        HomeScreen(
            hostSettings = sampleSettings,
            spotifyState = SpotifyConnectionState.Connected("Mads", isDemoMode = false),
            activeSession = sampleSession(PartyPhase.DINNER_HOUR),
            isWithinScheduledWindow = true,
            currentTrack = QueueTrack("d1", "Come Away With Me", "Norah Jones", null, "Middagsmusik"),
            queue = emptyList(),
            messages = sampleMessages,
            activeSpeaker = null,
            isDucked = false,
            isSpeaking = false,
            isEndingParty = false,
            lastSpokenText = null,
            statusBanner = null,
            onOpenSetup = {},
            onStartParty = {},
            onEndParty = {},
            onDismissBanner = {},
            onSubmitGuestWish = { _, _, _ -> },
            onResumeMusic = {},
            appLanguage = GuestLanguage.DANISH,
            dinnerRemainingSeconds = 2740L,
            earlyRequests = sampleEarlyRequests,
            billboardHostState = BillboardHostServerState(
                isHosting = true,
                hostAddress = "192.168.1.42:8765",
                connectedClients = 1
            )
        )
    }
}

// 4. Home Screen — Party Live (All live buttons visible)
@Preview(name = "04 • Home (Party Live)", showBackground = true, widthDp = 412, heightDp = 1450)
@Composable
fun Preview04_HomePartyLive() {
    Dj_MSTheme {
        HomeScreen(
            hostSettings = sampleSettings,
            spotifyState = SpotifyConnectionState.Connected("Mads", isDemoMode = false),
            activeSession = sampleSession(PartyPhase.PARTY_LIVE),
            isWithinScheduledWindow = true,
            currentTrack = sampleCurrentTrack,
            queue = sampleQueue,
            messages = sampleMessages,
            activeSpeaker = null,
            isDucked = false,
            isSpeaking = false,
            isEndingParty = false,
            lastSpokenText = null,
            statusBanner = null,
            onOpenSetup = {},
            onStartParty = {},
            onEndParty = {},
            onDismissBanner = {},
            onSubmitGuestWish = { _, _, _ -> },
            onResumeMusic = {},
            appLanguage = GuestLanguage.DANISH,
            billboardHostState = BillboardHostServerState(
                isHosting = true,
                hostAddress = "192.168.1.42:8765",
                connectedClients = 1
            )
        )
    }
}

// 5. Home Screen — Final Song / Wrapping Up
@Preview(name = "05 • Home (Final Song Wrap-Up)", showBackground = true, widthDp = 412, heightDp = 1300)
@Composable
fun Preview05_HomeWrappingUp() {
    Dj_MSTheme {
        HomeScreen(
            hostSettings = sampleSettings,
            spotifyState = SpotifyConnectionState.Connected("Mads", isDemoMode = false),
            activeSession = sampleSession(PartyPhase.WRAPPING_UP),
            isWithinScheduledWindow = true,
            currentTrack = QueueTrack("w1", "Closing Time", "Semisonic", null, "Afslutning"),
            queue = emptyList(),
            messages = sampleMessages,
            activeSpeaker = null,
            isDucked = false,
            isSpeaking = false,
            isEndingParty = false,
            lastSpokenText = null,
            statusBanner = null,
            onOpenSetup = {},
            onStartParty = {},
            onEndParty = {},
            onDismissBanner = {},
            onSubmitGuestWish = { _, _, _ -> },
            onResumeMusic = {},
            appLanguage = GuestLanguage.DANISH,
            wrapUpRemainingSeconds = 148L
        )
    }
}

// 6. Host Setup & Schedule Screen (Tall so every card is visible)
@Preview(name = "06 • Host Setup & Schedule", showBackground = true, widthDp = 412, heightDp = 2200)
@Composable
fun Preview06_HostSetupDashboard() {
    Dj_MSTheme {
        HostDashboardScreen(
            hostSettings = sampleSettings,
            spotifyState = SpotifyConnectionState.Connected("Mads", isDemoMode = false),
            activeSession = null,
            currentTrack = null,
            activeSpeaker = null,
            isDucked = false,
            isSpeaking = false,
            lastSpokenText = null,
            statusBanner = null,
            queueCount = sampleQueue.size,
            shoutoutCount = sampleMessages.size,
            onUpdateSettings = {},
            onConnectSpotifyOAuth = {},
            onConnectSpotifyDemo = {},
            onDisconnectSpotify = {},
            onToggleLiveSms = {},
            onStartParty = {},
            onEndParty = {},
            onPreviewIntro = {},
            onAnnounceCommands = {},
            onResumeMusic = {},
            onPlayNextOrSync = {},
            onDismissBanner = {},
            onBackToHome = {},
            appLanguage = GuestLanguage.DANISH
        )
    }
}

// 7. Live Guest DJ Mix Deck Screen
@Preview(name = "07 • Guest DJ Mix Deck", showBackground = true, widthDp = 412, heightDp = 960)
@Composable
fun Preview07_GuestDjMixDeck() {
    Dj_MSTheme {
        DjMixDeckScreen(
            currentTrack = sampleCurrentTrack,
            queue = sampleQueue,
            isCrowdMuted = false,
            isPlaybackPaused = false,
            volumeFraction = 0.78f,
            onRefreshVolume = {},
            onCrowdMuteChanged = {},
            onVolumeFractionChanged = { _, _ -> },
            onRewind10s = {},
            onTogglePlayPause = {},
            onSkipNext = {},
            onMoveTrack = { _, _ -> },
            onPlayTrackNow = {},
            onBack = {},
            appLanguage = GuestLanguage.DANISH
        )
    }
}

// 9. Tablet Companion Event Billboard (Landscape)
@Preview(name = "09 • Tablet Billboard (Synced)", showBackground = true, widthDp = 1180, heightDp = 740)
@Composable
fun Preview09_TabletBillboardSynced() {
    Dj_MSTheme {
        BillboardScreen(
            hostSettings = sampleSettings,
            activeSession = sampleSession(PartyPhase.PARTY_LIVE),
            currentTrack = sampleCurrentTrack,
            queue = sampleQueue,
            earlyRequests = emptyList(),
            messages = sampleMessages,
            activeSpeaker = null,
            isDucked = false,
            isSpeaking = false,
            lastSpokenText = null,
            dinnerRemainingSeconds = null,
            wrapUpRemainingSeconds = null,
            appLanguage = GuestLanguage.DANISH,
            remoteSyncLabel = "Synkroniseret • SM-S931B",
            onSubmitGuestWish = { _, _, _ -> },
            onExitBillboard = {}
        )
    }
}

// 10. Post-Party Event Recap Screen
@Preview(name = "10 • Party Recap", showBackground = true, widthDp = 412, heightDp = 1200)
@Composable
fun Preview10_PartyRecap() {
    Dj_MSTheme {
        PartyRecapScreen(
            recap = PartyRecap(
                partyTitle = sampleSettings.partyTitle,
                hostName = sampleSettings.hostName,
                startTimeLabel = "21:00",
                endTimeLabel = "02:00",
                dinnerSoundtrack = "Norah Jones - Come Away With Me",
                welcomeSoundtrack = "Daft Punk - One More Time",
                wrapUpSoundtrack = "Semisonic - Closing Time",
                requestedTracks = listOf(
                    RecapTrack("Uptown Funk", "Mark Ronson", "Sofie", "+45 11 22 33 44"),
                    RecapTrack("Blinding Lights", "The Weeknd", "Kasper", "+45 55 66 77 88"),
                    RecapTrack("Midt Om Natten", "Kim Larsen", "Emilie", "Tablet Billboard")
                ),
                shoutouts = listOf(
                    RecapShoutout("Sofie", "Skål og tillykke alle sammen!")
                ),
                micSpeakers = listOf("Mads", "Sofie"),
                totalWishesCount = 14,
                uniqueGuestsCount = 7,
                topRequesterName = "Sofie",
                topRequesterCount = 4
            ),
            appLanguage = GuestLanguage.DANISH,
            onPrepareNextParty = {}
        )
    }
}

// 11. Billboard Link Dialog (Phone <-> Tablet Wi-Fi Sync)
@Preview(name = "11 • Dialog: Billboard Link", showBackground = true, widthDp = 412, heightDp = 820)
@Composable
fun Preview11_BillboardLinkDialog() {
    Dj_MSTheme {
        Box(modifier = Modifier.padding(16.dp)) {
            BillboardLinkDialogCard(
                hostServerState = BillboardHostServerState(
                    isHosting = true,
                    hostAddress = "192.168.1.42:8765",
                    connectedClients = 1
                ),
                discoveredHosts = listOf(
                    DiscoveredBillboardHost("DJ-MS (SM-S931B)", "192.168.1.42", 8765)
                ),
                isDiscovering = false,
                lastHostAddress = "192.168.1.42:8765",
                appLanguage = GuestLanguage.DANISH,
                onToggleHostBroadcast = {},
                onRefreshDiscovery = {},
                onConnectToHost = {},
                onOpenLocalBillboard = {},
                onDismiss = {}
            )
        }
    }
}

// 12. Speaker Output Dialog
@Preview(name = "12 • Dialog: Speakers & Output", showBackground = true, widthDp = 412, heightDp = 700)
@Composable
fun Preview12_SpeakerOutputDialog() {
    Dj_MSTheme {
        Box(modifier = Modifier.padding(16.dp)) {
            SpeakerOutputDialogCard(
                localOutput = LocalAudioOutputInfo(LocalOutputType.BLUETOOTH, "JBL PartyBox 310"),
                spotifyDevices = listOf(
                    SpotifyDeviceInfo("d1", "JBL PartyBox 310", "Speaker", true, 80, true),
                    SpotifyDeviceInfo("d2", "Stue Sonos", "Speaker", false, 60, true)
                ),
                isLoadingDevices = false,
                appLanguage = GuestLanguage.DANISH,
                onRefresh = {},
                onSelectSpotifyDevice = {},
                onOpenBluetoothSettings = {},
                onDismiss = {}
            )
        }
    }
}

// 13. Host Setup & Connection Guide Dialog
@Preview(name = "13 • Dialog: Connection Guide", showBackground = true, widthDp = 412, heightDp = 1200)
@Composable
fun Preview13_HostSetupGuideDialog() {
    Dj_MSTheme {
        Box(modifier = Modifier.padding(16.dp)) {
            HostSetupGuideCard(
                isSpotifyConnected = true,
                localOutputName = "JBL PartyBox 310",
                isPartyDetailsReady = true,
                isBillboardHosting = true,
                billboardAddress = "192.168.1.42:8765",
                appLanguage = GuestLanguage.DANISH,
                onOpenSetup = {},
                onOpenSpeakers = {},
                onOpenBillboardLink = {},
                onDismiss = {}
            )
        }
    }
}

// 14. Device Setup Wizard — Step 1 (Choose Role on Tablet)
@Preview(name = "14 • Setup Wizard: Choose Role (Tablet)", showBackground = true, widthDp = 1024, heightDp = 700)
@Composable
fun Preview14_WizardChooseRoleTablet() {
    Dj_MSTheme {
        DeviceSetupWizardScreen(
            hostServerState = BillboardHostServerState(),
            clientConnectionState = BillboardClientConnectionState.Disconnected,
            discoveredHosts = emptyList(),
            isDiscovering = false,
            lastHostAddress = "",
            spotifyState = SpotifyConnectionState.Disconnected,
            spotifyClientId = "801aec1e148f429fbce6e87d255ccebb",
            localAudioOutput = LocalAudioOutputInfo(LocalOutputType.PHONE_SPEAKER, "Device Speaker"),
            spotifyDevices = emptyList(),
            isWifiConnected = true,
            wifiLocalIp = "192.168.1.50",
            appLanguage = GuestLanguage.DANISH,
            onRefreshAudioOutputs = {},
            onRefreshNetworkStatus = {},
            onOpenBluetoothSettings = {},
            onOpenWifiSettings = {},
            onOpenSpeakersDialog = {},
            onConnectSpotifyOAuth = {},
            onConnectSpotifyDemo = {},
            onToggleHostBroadcast = {},
            onStartDiscovery = {},
            onStopDiscovery = {},
            onConnectToHost = {},
            onLaunchBillboard = {},
            onOpenLocalBillboard = {},
            onOpenHostSetup = {},
            onFinish = {},
            initialStep = WizardStep.CHOOSE_ROLE
        )
    }
}

// 15. Device Setup Wizard — Speaker Connected (Big Green Tick!)
@Preview(name = "15 • Setup Wizard: Speaker Connected", showBackground = true, widthDp = 412, heightDp = 820)
@Composable
fun Preview15_WizardSpeakerConnected() {
    Dj_MSTheme {
        DeviceSetupWizardScreen(
            hostServerState = BillboardHostServerState(),
            clientConnectionState = BillboardClientConnectionState.Disconnected,
            discoveredHosts = emptyList(),
            isDiscovering = false,
            lastHostAddress = "",
            spotifyState = SpotifyConnectionState.Connected("Mads", isDemoMode = false),
            spotifyClientId = "801aec1e148f429fbce6e87d255ccebb",
            localAudioOutput = LocalAudioOutputInfo(LocalOutputType.BLUETOOTH, "JBL PartyBox 310"),
            spotifyDevices = emptyList(),
            isWifiConnected = true,
            wifiLocalIp = "192.168.1.42",
            appLanguage = GuestLanguage.ENGLISH,
            onRefreshAudioOutputs = {},
            onRefreshNetworkStatus = {},
            onOpenBluetoothSettings = {},
            onOpenWifiSettings = {},
            onOpenSpeakersDialog = {},
            onConnectSpotifyOAuth = {},
            onConnectSpotifyDemo = {},
            onToggleHostBroadcast = {},
            onStartDiscovery = {},
            onStopDiscovery = {},
            onConnectToHost = {},
            onLaunchBillboard = {},
            onOpenLocalBillboard = {},
            onOpenHostSetup = {},
            onFinish = {},
            initialStep = WizardStep.PHONE_SPEAKER
        )
    }
}

// 16. Device Setup Wizard — Tablet Connected to Host Phone (Big Green Tick!)
@Preview(name = "16 • Setup Wizard: Tablet Connected", showBackground = true, widthDp = 1024, heightDp = 700)
@Composable
fun Preview16_WizardTabletConnected() {
    Dj_MSTheme {
        DeviceSetupWizardScreen(
            hostServerState = BillboardHostServerState(),
            clientConnectionState = BillboardClientConnectionState.Connected(
                hostAddress = "192.168.1.42:8765",
                hostDeviceName = "SM-S931B",
                partyTitle = "Lørdagsfest",
                lastSyncMs = 1_000L
            ),
            discoveredHosts = emptyList(),
            isDiscovering = false,
            lastHostAddress = "192.168.1.42:8765",
            spotifyState = SpotifyConnectionState.Disconnected,
            spotifyClientId = "",
            localAudioOutput = LocalAudioOutputInfo(LocalOutputType.PHONE_SPEAKER, "Tablet Speaker"),
            spotifyDevices = emptyList(),
            isWifiConnected = true,
            wifiLocalIp = "192.168.1.50",
            appLanguage = GuestLanguage.ENGLISH,
            onRefreshAudioOutputs = {},
            onRefreshNetworkStatus = {},
            onOpenBluetoothSettings = {},
            onOpenWifiSettings = {},
            onOpenSpeakersDialog = {},
            onConnectSpotifyOAuth = {},
            onConnectSpotifyDemo = {},
            onToggleHostBroadcast = {},
            onStartDiscovery = {},
            onStopDiscovery = {},
            onConnectToHost = {},
            onLaunchBillboard = {},
            onOpenLocalBillboard = {},
            onOpenHostSetup = {},
            onFinish = {},
            initialStep = WizardStep.TABLET_CONNECT
        )
    }
}

// 17. Pre-Party Master Planner Screen
@Preview(name = "17 • Pre-Party Master Planner", showBackground = true, widthDp = 412, heightDp = 1200)
@Composable
fun Preview17_PrePartyPlannerScreen() {
    Dj_MSTheme {
        PrePartyPlannerScreen(
            hostSettings = sampleSettings,
            onUpdateSettings = {},
            onNavigateBackToHome = {},
            appLanguage = GuestLanguage.DANISH
        )
    }
}

// 18. Practical Pre-Party Notes & Guest Privacy Info Screen
@Preview(name = "18 • Practical Pre-Party Notes", showBackground = true, widthDp = 412, heightDp = 950)
@Composable
fun Preview18_PracticalPrePartyNotesScreen() {
    Dj_MSTheme {
        PracticalPrePartyNotesScreen(
            hostSettings = sampleSettings,
            billboardHostState = BillboardHostServerState(isHosting = true, connectedClients = 1),
            appLanguage = GuestLanguage.DANISH,
            onStartPartyNow = {},
            onProceedToStandbyHome = {},
            onOpenSetupGuide = {}
        )
    }
}
