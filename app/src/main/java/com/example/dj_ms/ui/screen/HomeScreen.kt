package com.example.dj_ms.ui.screen

/**
 * =============================================================================
 * 🏢 FILE ARCHITECTURE & PURPOSE: HomeScreen.kt
 * =============================================================================
 * Role: Phone Master Controller "DJ-MS Cockpit" — Clean, Zero-Clutter Event Hub
 *
 * 🏬 APARTMENT COMPLEX VISUAL BREAKDOWN:
 * ├── 👑 PENTHOUSE (Minimal Top Bar): Status dot, party title/state, Speaker, Flag & Guide
 * ├── 🎯 3rd FLOOR (Adaptive Hero Card): Standby Launch / Dinner Countdown / Live Now Playing
 * ├── ⚡ 2nd FLOOR (2x2 Cockpit Grid): Menu & Bar, Tablet Billboard, Speak on Mic, Shoutout
 * ├── ✨ 1st FLOOR (Live AI & Controls): AI Crowd Vibe Match, Callout & End Party button
 * └── ⚓ BASEMENT (Dialog Containers): Menu & Fridge Bar dialog + Walk-up Guest dialogs
 * =============================================================================
 */

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Message
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.dj_ms.model.ActiveSpeaker
import com.example.dj_ms.model.BarOrderLog
import com.example.dj_ms.model.BeverageIntelligenceSnapshot
import com.example.dj_ms.model.CrowdMood
import com.example.dj_ms.model.CrowdVibeSnapshot
import com.example.dj_ms.model.EarlySongRequest
import com.example.dj_ms.model.GuestLanguage
import com.example.dj_ms.model.GuestMessage
import com.example.dj_ms.model.HostReplyAdvisory
import com.example.dj_ms.model.HostSettings
import com.example.dj_ms.model.PartyPhase
import com.example.dj_ms.model.PartySession
import com.example.dj_ms.model.QueueTrack
import com.example.dj_ms.model.RequestStatus
import com.example.dj_ms.model.VibeTrackRecommendation
import com.example.dj_ms.model.VibeTrend
import com.example.dj_ms.sync.BillboardHostServerState
import com.example.dj_ms.ui.components.CompactFlagButton
import com.example.dj_ms.ui.components.CrowdVibeMatchCard
import com.example.dj_ms.ui.components.DinnerMenuAndFridgeBarDialog
import com.example.dj_ms.ui.components.DjMsLogo
import com.example.dj_ms.ui.strings.djStrings
import com.example.dj_ms.ui.theme.Dj_MSTheme
import com.example.dj_ms.viewmodel.SpotifyConnectionState
import java.util.Locale

private const val HOME_KIOSK_PREFIX = "kiosk:"

private enum class HomeGuestDialog {
    NONE,
    REQUEST_SONG,
    SHARE_WORDS,
    SHOUTOUT
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    hostSettings: HostSettings,
    spotifyState: SpotifyConnectionState,
    activeSession: PartySession?,
    isWithinScheduledWindow: Boolean,
    currentTrack: QueueTrack?,
    queue: List<QueueTrack>,
    messages: List<GuestMessage>,
    activeSpeaker: ActiveSpeaker?,
    isDucked: Boolean,
    isSpeaking: Boolean,
    isEndingParty: Boolean,
    lastSpokenText: String?,
    statusBanner: String?,
    onOpenSetup: () -> Unit,
    onStartParty: () -> Unit,
    onEndParty: () -> Unit,
    onDismissBanner: () -> Unit,
    onSubmitGuestWish: (senderKey: String, guestName: String, text: String) -> Unit,
    onResumeMusic: () -> Unit,
    modifier: Modifier = Modifier,
    appLanguage: GuestLanguage = GuestLanguage.ENGLISH,
    onOpenLanguagePicker: () -> Unit = {},
    onTriggerBoogieWoogie: () -> Unit = {},
    onOpenSpeakerSwitcher: () -> Unit = {},
    onCalloutLatestWishes: () -> Unit = {},
    dinnerRemainingSeconds: Long? = null,
    onStartPartyTimeNow: () -> Unit = {},
    hostReplyAdvisories: List<HostReplyAdvisory> = emptyList(),
    earlyRequests: List<EarlySongRequest> = emptyList(),
    onOverrideEarlyRequest: (EarlySongRequest) -> Unit = {},
    onDismissHostAdvisory: (String) -> Unit = {},
    onReplyToAdvisorySms: (String) -> Unit = {},
    wrapUpRemainingSeconds: Long? = null,
    onFadeOutNow: () -> Unit = {},
    onOpenBillboard: () -> Unit = {},
    onOpenGuestList: () -> Unit = {},
    billboardHostState: BillboardHostServerState = BillboardHostServerState(),
    onOpenSetupGuide: () -> Unit = {},
    onOpenDeviceWizard: () -> Unit = {},
    onOpenPrePartyPlanner: () -> Unit = {},
    onOpenDjMixDeck: () -> Unit = {},
    barOrders: List<BarOrderLog> = emptyList(),
    crowdVibe: CrowdVibeSnapshot? = null,
    onQueueVibeRecommendation: (VibeTrackRecommendation) -> Unit = {},
    beverageIntelligence: BeverageIntelligenceSnapshot? = null,
    onTriggerHighDemandSpotlight: () -> Unit = {},
    onTriggerDrinkSpotlight: (String) -> Unit = {},
    onDismissSpotlight: () -> Unit = {}
) {
    val isDanish = appLanguage == GuestLanguage.DANISH
    val isPartyLive = activeSession != null
    val isDinnerHour = activeSession?.phase == PartyPhase.DINNER_HOUR
    val isWrappingUp = activeSession?.phase == PartyPhase.WRAPPING_UP
    val isDinnerCountdownActive = dinnerRemainingSeconds != null && dinnerRemainingSeconds > 0L
    val s = remember(appLanguage) { djStrings(appLanguage) }
    val scrollState = rememberScrollState()

    var activeDialog by remember { mutableStateOf(HomeGuestDialog.NONE) }
    var dialogGuestName by remember { mutableStateOf("") }
    var dialogInput by remember { mutableStateOf("") }
    var dialogSubmittedSenderKey by remember { mutableStateOf<String?>(null) }
    var showDinnerBarDialog by remember { mutableStateOf(false) }

    val latestDialogReply = remember(messages, dialogSubmittedSenderKey) {
        val key = dialogSubmittedSenderKey ?: return@remember null
        messages.firstOrNull { it.senderPhone == key }
    }

    val resolvedTitle = activeSession?.title?.ifBlank { hostSettings.partyTitle }
        ?: hostSettings.partyTitle.ifBlank { "DJ-MS Party" }

    val statusDotColor = when {
        isWrappingUp -> Color(0xFF9C27B0)
        isDinnerHour -> Color(0xFFFFB300)
        isPartyLive -> Color(0xFF1DB954)
        else -> Color(0xFFFFB300)
    }

    val topSubtitle = remember(
        isPartyLive,
        isDinnerHour,
        isWrappingUp,
        billboardHostState.isHosting,
        billboardHostState.connectedClients,
        hostSettings.startTime,
        hostSettings.endTime,
        isDanish
    ) {
        val phaseLabel = when {
            isWrappingUp -> if (isDanish) "Afrunding" else "Wrapping Up"
            isDinnerHour -> if (isDanish) "Middag" else "Dinner Hour"
            isPartyLive -> if (isDanish) "Live Fest" else "Live Party"
            else -> if (isDanish) "Standby • ${hostSettings.startTime} – ${hostSettings.endTime}" else "Standby • ${hostSettings.startTime} – ${hostSettings.endTime}"
        }
        val tabletPart = when {
            billboardHostState.isHosting && billboardHostState.connectedClients > 0 ->
                if (isDanish) " • Tablet forbundet" else " • Tablet linked"
            billboardHostState.isHosting ->
                if (isDanish) " • Deling klar" else " • Cast ready"
            else -> ""
        }
        phaseLabel + tabletPart
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = statusDotColor,
                            modifier = Modifier.size(10.dp)
                        ) {}
                        Column {
                            Text(
                                text = resolvedTitle,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = topSubtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isPartyLive && !isDinnerHour && !isWrappingUp) {
                                    Color(0xFF1DB954)
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = onOpenSpeakerSwitcher) {
                        Icon(
                            imageVector = Icons.Rounded.SpeakerGroup,
                            contentDescription = s.speakersButton,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    CompactFlagButton(
                        language = appLanguage,
                        onClick = onOpenLanguagePicker,
                        modifier = Modifier.padding(end = 2.dp)
                    )
                    IconButton(onClick = onOpenSetupGuide) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                            contentDescription = s.guideButton,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(scrollState)
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Subtle dismissible toast banner (only for real-time feedback, never duplicating Billboard pill)
            if (!statusBanner.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(start = 14.dp, top = 8.dp, bottom = 8.dp, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = statusBanner,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.weight(1f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        IconButton(
                            onClick = onDismissBanner,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Dismiss",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Active Microphone Speaker Alert (only while a guest is on the mic or manually ducked — never during automatic DJ-MS TTS)
            if (activeSpeaker != null || (isDucked && !isSpeaking)) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFF1744).copy(alpha = 0.16f)),
                    border = BorderStroke(1.dp, Color(0xFFFF1744).copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Mic, contentDescription = null, tint = Color(0xFFFF5252))
                            Column {
                                Text(
                                    text = activeSpeaker?.guestName?.let {
                                        if (isDanish) "$it er på mikrofonen" else "$it is on the mic"
                                    } ?: if (isDanish) "Musik dæmpet" else "Music Ducked",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (isDanish) "Tryk når talen er færdig" else "Tap when speech finishes",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Button(
                            onClick = onResumeMusic,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1DB954)),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = if (isDanish) "Genoptag" else "Resume",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }

            // =========================================================================
            // 3rd FLOOR: ADAPTIVE HERO CARD (Standby / Dinner / Wrapping Up / Live Now)
            // =========================================================================
            when {
                !isPartyLive -> {
                    StandbyCockpitHeroCard(
                        hostSettings = hostSettings,
                        spotifyState = spotifyState,
                        isWithinScheduledWindow = isWithinScheduledWindow,
                        dinnerRemainingSeconds = dinnerRemainingSeconds,
                        isDanish = isDanish,
                        s = s,
                        onStartParty = onStartParty
                    )
                }

                isDinnerHour -> {
                    DinnerCockpitHeroCard(
                        activeSession = activeSession,
                        dinnerRemainingSeconds = dinnerRemainingSeconds,
                        isDanish = isDanish,
                        s = s,
                        onOpenMenuAndBar = { showDinnerBarDialog = true },
                        onStartPartyNow = onStartPartyTimeNow
                    )
                }

                isWrappingUp -> {
                    WrapUpCockpitHeroCard(
                        wrapUpRemainingSeconds = wrapUpRemainingSeconds,
                        currentTrack = currentTrack,
                        isEndingParty = isEndingParty,
                        isDanish = isDanish,
                        s = s,
                        onFadeOutNow = onFadeOutNow
                    )
                }

                else -> {
                    LiveNowPlayingHeroCard(
                        currentTrack = currentTrack,
                        queueCount = queue.size,
                        isDanish = isDanish,
                        s = s,
                        onOpenDeck = onOpenDjMixDeck,
                        onRequestSong = {
                            dialogInput = ""
                            dialogSubmittedSenderKey = null
                            activeDialog = HomeGuestDialog.REQUEST_SONG
                        },
                        onTriggerHeyDrop = onTriggerBoogieWoogie
                    )
                }
            }

            // Live TTS Voice Transcript Pill (only while DJ-MS is actively speaking)
            if (isSpeaking && !lastSpokenText.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RecordVoiceOver,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = lastSpokenText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // =========================================================================
            // 2nd FLOOR: CLEAN 2x2 COCKPIT GRID (Zero Duplicates of Bottom Nav Bar!)
            // =========================================================================
            val menuBarSubtitle = when {
                isDinnerCountdownActive -> if (isDanish) {
                    "Middag • ${formatDinnerCountdown(dinnerRemainingSeconds)}"
                } else {
                    "Dinner • ${formatDinnerCountdown(dinnerRemainingSeconds)}"
                }
                else -> if (isDanish) "Middag + Køleskab" else "Dinner + Fridge"
            }

            val billboardSubtitle = when {
                billboardHostState.isHosting && billboardHostState.connectedClients > 0 ->
                    if (isDanish) "Live • ${billboardHostState.connectedClients} forbundet" else "Live • ${billboardHostState.connectedClients} linked"
                billboardHostState.isHosting ->
                    if (isDanish) "Deling aktiv • Venter" else "Casting • Waiting"
                else ->
                    if (isDanish) "Forbind tablet" else "Connect tablet"
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CockpitActionTile(
                        title = if (isDanish) "Menu & Bar" else "Menu & Bar",
                        subtitle = menuBarSubtitle,
                        icon = if (isDinnerCountdownActive) Icons.Rounded.Timer else Icons.Rounded.RestaurantMenu,
                        accent = Color(0xFFFFB300),
                        onClick = { showDinnerBarDialog = true },
                        modifier = Modifier.weight(1f)
                    )
                    CockpitActionTile(
                        title = if (isDanish) "Tablet Billboard" else "Tablet Billboard",
                        subtitle = billboardSubtitle,
                        icon = if (billboardHostState.isHosting) Icons.Rounded.CastConnected else Icons.Rounded.Tv,
                        accent = Color(0xFF1DB954),
                        onClick = onOpenBillboard,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CockpitActionTile(
                        title = if (isDanish) "Sig Et Par Ord" else "Share a Word",
                        subtitle = if (isDanish) "Mikrofon & skåltale" else "Mic & toast",
                        icon = Icons.Rounded.Mic,
                        accent = Color(0xFF7C4DFF),
                        onClick = {
                            dialogInput = ""
                            dialogSubmittedSenderKey = null
                            activeDialog = HomeGuestDialog.SHARE_WORDS
                        },
                        modifier = Modifier.weight(1f)
                    )
                    CockpitActionTile(
                        title = if (isDanish) "Send Hilsen" else "Send Shoutout",
                        subtitle = if (isDanish) "Vis på skærmen" else "Show on screen",
                        icon = Icons.Rounded.Campaign,
                        accent = Color(0xFFFF2E93),
                        onClick = {
                            dialogInput = ""
                            dialogSubmittedSenderKey = null
                            activeDialog = HomeGuestDialog.SHOUTOUT
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Early Pre-Party Song Wishes (only shown when guests submitted early wishes)
            if (earlyRequests.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFF1DB954).copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, Color(0xFF1DB954).copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.LibraryMusic,
                                contentDescription = null,
                                tint = Color(0xFF1DB954),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = s.earlyWishesWaitingBanner(earlyRequests.size),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF1DB954)
                            )
                        }
                        earlyRequests.take(4).forEach { early ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${early.track.title} — ${early.guestName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                TextButton(
                                    onClick = { onOverrideEarlyRequest(early) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = if (isDanish) "Afspil nu" else "Play now",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color(0xFF1DB954)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Personal SMS Host Reply Advisories (only shown when a guest asked a direct question)
            if (hostReplyAdvisories.isNotEmpty()) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = s.hostReplyNeededTitle,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        hostReplyAdvisories.take(3).forEach { advisory ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = advisory.guestName,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        IconButton(
                                            onClick = { onDismissHostAdvisory(advisory.id) },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Dismiss", modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    Text(
                                        text = "\"${advisory.messageText}\"",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    if (!advisory.senderPhone.startsWith("kiosk:")) {
                                        FilledTonalButton(
                                            onClick = { onReplyToAdvisorySms(advisory.senderPhone) },
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.height(34.dp)
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.Message, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(s.replyInSmsCta, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // =========================================================================
            // 1st FLOOR: LIVE AI CROWD VIBE MATCH & DISCREET PARTY CONTROLS
            // =========================================================================
            if (isPartyLive && crowdVibe != null) {
                CrowdVibeMatchCard(
                    snapshot = crowdVibe,
                    appLanguage = appLanguage,
                    onQueueRecommendation = onQueueVibeRecommendation
                )
            }

            if (isPartyLive) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = onCalloutLatestWishes,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = s.calloutLatestWishes,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    OutlinedButton(
                        onClick = if (isWrappingUp) onFadeOutNow else onEndParty,
                        enabled = !isEndingParty,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Icon(Icons.Rounded.StopCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when {
                                isEndingParty -> if (isDanish) "Stopper..." else "Stopping..."
                                isWrappingUp -> if (isDanish) "Fade ud nu" else "Fade Out"
                                else -> if (isDanish) "Afslut Fest" else "End Party"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
        }
    }

    // =========================================================================
    // BASEMENT: DINNER MENU & FRIDGE BAR DIALOG + WALK-UP GUEST DIALOGS
    // =========================================================================
    if (showDinnerBarDialog) {
        DinnerMenuAndFridgeBarDialog(
            hostSettings = hostSettings,
            dinnerRemainingSeconds = dinnerRemainingSeconds,
            barOrders = barOrders,
            appLanguage = appLanguage,
            onDismiss = { showDinnerBarDialog = false },
            onRecordFridgeOrder = { guestName, guestPhone, item ->
                val key = if (guestPhone.isNotBlank()) guestPhone else "kiosk:fridge:${java.util.UUID.randomUUID().toString().take(6)}"
                onSubmitGuestWish(key, guestName, "BAR_TAKE_ITEM:${item.id}:1")
            },
            onAddFridgeContribution = { item, qty, name ->
                onSubmitGuestWish("kiosk:fridge:contrib", name, "BAR_ADD_CONTRIBUTION:$item:$qty:$name")
            },
            beverageIntelligence = beverageIntelligence,
            onTriggerHighDemandSpotlight = onTriggerHighDemandSpotlight,
            onTriggerDrinkSpotlight = onTriggerDrinkSpotlight,
            onDismissSpotlight = onDismissSpotlight
        )
    }

    if (activeDialog != HomeGuestDialog.NONE) {
        val (title, description, inputLabel, inputPlaceholder, buttonLabel) = when (activeDialog) {
            HomeGuestDialog.REQUEST_SONG -> DialogMeta(
                title = s.requestSongTitle,
                description = s.requestDialogDesc,
                inputLabel = s.songNameLabel,
                inputPlaceholder = if (isDanish) "f.eks. Papirsklip Kim Larsen" else "e.g. Uptown Funk",
                buttonLabel = s.thisIsMyRequest
            )
            HomeGuestDialog.SHARE_WORDS -> DialogMeta(
                title = s.shareWordsTitle,
                description = s.shareWordsDialogDesc,
                inputLabel = "",
                inputPlaceholder = "",
                buttonLabel = s.fadeMusicGrabMic
            )
            HomeGuestDialog.SHOUTOUT -> DialogMeta(
                title = s.shoutoutTitle,
                description = s.shoutoutDialogDesc,
                inputLabel = s.shoutoutMsgLabel,
                inputPlaceholder = if (isDanish) "f.eks. Tillykke med fødselsdagen!" else "e.g. Happy Birthday!",
                buttonLabel = s.announceMyShoutout
            )
            HomeGuestDialog.NONE -> DialogMeta("", "", "", "", "")
        }

        val needsTextInput = activeDialog != HomeGuestDialog.SHARE_WORDS

        AlertDialog(
            onDismissRequest = { activeDialog = HomeGuestDialog.NONE },
            title = { Text(title, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = dialogGuestName,
                        onValueChange = { dialogGuestName = it },
                        label = { Text(s.yourNameLabel) },
                        placeholder = { Text(if (isDanish) "f.eks. Emil" else "e.g. Sarah") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (needsTextInput) {
                        OutlinedTextField(
                            value = dialogInput,
                            onValueChange = { dialogInput = it },
                            label = { Text(inputLabel) },
                            placeholder = { Text(inputPlaceholder) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (latestDialogReply != null && !latestDialogReply.replyLog.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "DJ-MS: ${latestDialogReply.replyLog}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                if (latestDialogReply.status == RequestStatus.CLARIFYING) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = {
                                                val displayName = dialogGuestName.trim().ifBlank { if (isDanish) "Gæst" else "Party Guest" }
                                                val key = "$HOME_KIOSK_PREFIX${displayName.lowercase(Locale.ROOT)}"
                                                onSubmitGuestWish(key, displayName, if (isDanish) "JA" else "YES")
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(s.yes)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                val displayName = dialogGuestName.trim().ifBlank { if (isDanish) "Gæst" else "Party Guest" }
                                                val key = "$HOME_KIOSK_PREFIX${displayName.lowercase(Locale.ROOT)}"
                                                onSubmitGuestWish(key, displayName, if (isDanish) "NEJ" else "NO")
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(s.no)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val displayName = dialogGuestName.trim().ifBlank { if (isDanish) "Gæst" else "Party Guest" }
                        val key = "$HOME_KIOSK_PREFIX${displayName.lowercase(Locale.ROOT)}"
                        dialogSubmittedSenderKey = key
                        when (activeDialog) {
                            HomeGuestDialog.REQUEST_SONG -> {
                                val song = dialogInput.trim()
                                if (song.isNotBlank()) {
                                    val cmdPrefix = if (isDanish) "SPIL" else "PLAY"
                                    onSubmitGuestWish(key, displayName, "$cmdPrefix $song")
                                    dialogInput = ""
                                }
                            }
                            HomeGuestDialog.SHARE_WORDS -> {
                                onSubmitGuestWish(key, displayName, if (isDanish) "TAL" else "SPEAK")
                                activeDialog = HomeGuestDialog.NONE
                            }
                            HomeGuestDialog.SHOUTOUT -> {
                                val msg = dialogInput.trim()
                                if (msg.isNotBlank()) {
                                    val cmdPrefix = if (isDanish) "HILSEN" else "SHOUTOUT"
                                    onSubmitGuestWish(key, displayName, "$cmdPrefix $msg")
                                    dialogInput = ""
                                    activeDialog = HomeGuestDialog.NONE
                                }
                            }
                            HomeGuestDialog.NONE -> {}
                        }
                    },
                    enabled = !needsTextInput || dialogInput.isNotBlank()
                ) {
                    Text(buttonLabel)
                }
            },
            dismissButton = {
                TextButton(onClick = { activeDialog = HomeGuestDialog.NONE }) {
                    Text(s.close)
                }
            }
        )
    }
}

@Composable
private fun StandbyCockpitHeroCard(
    hostSettings: HostSettings,
    spotifyState: SpotifyConnectionState,
    isWithinScheduledWindow: Boolean,
    dinnerRemainingSeconds: Long?,
    isDanish: Boolean,
    s: com.example.dj_ms.ui.strings.DjStrings,
    onStartParty: () -> Unit
) {
    val spotifyPart = when (spotifyState) {
        is SpotifyConnectionState.Connected ->
            if (spotifyState.isDemoMode) "Demo" else "Spotify klar"
        else -> if (isDanish) "Spotify offline" else "Spotify offline"
    }
    val dinnerPart = when {
        dinnerRemainingSeconds != null && dinnerRemainingSeconds > 0L ->
            if (isDanish) "Middag ${formatDinnerCountdown(dinnerRemainingSeconds)}" else "Dinner ${formatDinnerCountdown(dinnerRemainingSeconds)}"
        hostSettings.dinnerEnabled ->
            if (isDanish) "Middag kl. ${hostSettings.dinnerStartTime}" else "Dinner ${hostSettings.dinnerStartTime}"
        else -> null
    }
    val guestPart = if (hostSettings.confirmedGuests.isNotEmpty()) {
        if (isDanish) "${hostSettings.confirmedGuests.size} gæster" else "${hostSettings.confirmedGuests.size} guests"
    } else null

    val summaryLine = listOfNotNull(spotifyPart, dinnerPart, guestPart).joinToString(" • ")

    Card(
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF151828)),
        border = BorderStroke(1.dp, Color(0xFF1DB954).copy(alpha = 0.42f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                DjMsLogo(size = 62.dp, isLive = false, showWordmark = false)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isWithinScheduledWindow) {
                            if (isDanish) "Tid til fest 🎉" else "It's Party Time 🎉"
                        } else {
                            if (isDanish) "Klar til fest 🎉" else "Ready to Party 🎉"
                        },
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                        color = Color.White
                    )
                    Text(
                        text = summaryLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.78f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Button(
                onClick = onStartParty,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1DB954)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isWithinScheduledWindow) {
                        if (isDanish) "Skyd Festen I Gang Nu 🚀" else "It's Party Time — Launch! 🚀"
                    } else {
                        if (isDanish) "Start Festen Nu" else "Start Party Now"
                    },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                )
            }
        }
    }
}

@Composable
private fun DinnerCockpitHeroCard(
    activeSession: PartySession,
    dinnerRemainingSeconds: Long?,
    isDanish: Boolean,
    s: com.example.dj_ms.ui.strings.DjStrings,
    onOpenMenuAndBar: () -> Unit,
    onStartPartyNow: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF4E342E), Color(0xFF8D5524))))
            .padding(18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFFFFD54F).copy(alpha = 0.22f),
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Restaurant, null, tint = Color(0xFFFFD54F), modifier = Modifier.size(22.dp))
                        }
                    }
                    Column {
                        Text(
                            text = if (isDanish) "Middagstid" else "Dinner Hour",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                            color = Color.White,
                            maxLines = 1
                        )
                        if (activeSession.dinnerStartTimeLabel.isNotBlank() && activeSession.dinnerEndTimeLabel.isNotBlank()) {
                            Text(
                                text = "${activeSession.dinnerStartTimeLabel} – ${activeSession.dinnerEndTimeLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFFFD54F),
                                maxLines = 1
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.Black.copy(alpha = 0.30f)
                ) {
                    Text(
                        text = formatDinnerCountdown(dinnerRemainingSeconds),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp
                        ),
                        color = Color(0xFFFFD54F),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = onOpenMenuAndBar,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.RestaurantMenu, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isDanish) "Menu & Bar" else "Menu & Bar",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                Button(
                    onClick = onStartPartyNow,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1DB954)),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.RocketLaunch, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isDanish) "Start Festen" else "Start Party",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
private fun WrapUpCockpitHeroCard(
    wrapUpRemainingSeconds: Long?,
    currentTrack: QueueTrack?,
    isEndingParty: Boolean,
    isDanish: Boolean,
    s: com.example.dj_ms.ui.strings.DjStrings,
    onFadeOutNow: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF311B92), Color(0xFF6A1B9A))))
            .padding(18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Nightlight, null, tint = Color(0xFFE1BEE7), modifier = Modifier.size(26.dp))
                    Column {
                        Text(
                            text = if (isDanish) "Festen rundes af" else "Wrapping Up Party",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White
                        )
                        currentTrack?.let {
                            Text(
                                text = "${it.title} • ${it.artist}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.8f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (wrapUpRemainingSeconds != null) {
                    Surface(shape = RoundedCornerShape(12.dp), color = Color.Black.copy(alpha = 0.3f)) {
                        Text(
                            text = formatDinnerCountdown(wrapUpRemainingSeconds),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                            color = Color(0xFFE1BEE7)
                        )
                    }
                }
            }
            Button(
                onClick = onFadeOutNow,
                enabled = !isEndingParty,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF4A148C)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(s.fadeOutNowCta, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
private fun LiveNowPlayingHeroCard(
    currentTrack: QueueTrack?,
    queueCount: Int,
    isDanish: Boolean,
    s: com.example.dj_ms.ui.strings.DjStrings,
    onOpenDeck: () -> Unit,
    onRequestSong: () -> Unit,
    onTriggerHeyDrop: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF1D2240), Color(0xFF132E27))))
            .padding(18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenDeck),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF1DB954).copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    if (!currentTrack?.albumArtUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = currentTrack.albumArtUrl,
                            contentDescription = "Album art",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = Color(0xFF1DB954),
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isDanish) "SPILLER NU • $queueCount I KØEN" else "NOW PLAYING • $queueCount UP NEXT",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.6.sp
                        ),
                        color = Color(0xFF1DB954),
                        maxLines = 1
                    )
                    Text(
                        text = currentTrack?.title ?: s.pressPlayInSpotify,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = currentTrack?.let { track ->
                            if (track.requestedBy.isNotBlank()) "${track.artist} • ${track.requestedBy}" else track.artist
                        } ?: s.waitingForTrack,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.7f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onRequestSong,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1DB954)),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.LibraryMusic, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isDanish) "Ønsk Sang" else "Request",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }

                FilledTonalButton(
                    onClick = onTriggerHeyDrop,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.FlashOn, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "HEY! Drop",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun CockpitActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = accent.copy(alpha = 0.18f),
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private data class DialogMeta(
    val title: String,
    val description: String,
    val inputLabel: String,
    val inputPlaceholder: String,
    val buttonLabel: String
)

private fun formatDinnerCountdown(remainingSeconds: Long?): String {
    val total = (remainingSeconds ?: 0L).coerceAtLeast(0L)
    val hours = total / 3600
    val minutes = (total % 3600) / 60
    val seconds = total % 60
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}

@Preview(showBackground = true, device = "id:pixel_6")
@Composable
private fun HomeScreenStandbyPreview() {
    Dj_MSTheme(darkTheme = true) {
        HomeScreen(
            hostSettings = HostSettings(partyTitle = "Grand Release Party", dinnerEnabled = true),
            spotifyState = SpotifyConnectionState.Connected("Lucas", isDemoMode = false),
            activeSession = null,
            isWithinScheduledWindow = false,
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
            appLanguage = GuestLanguage.DANISH
        )
    }
}

@Preview(showBackground = true, device = "id:pixel_6")
@Composable
private fun HomeScreenLivePreview() {
    Dj_MSTheme(darkTheme = true) {
        HomeScreen(
            hostSettings = HostSettings(partyTitle = "Grand Release Party"),
            spotifyState = SpotifyConnectionState.Connected("Lucas", isDemoMode = false),
            activeSession = PartySession(
                sessionId = "abc",
                title = "Grand Release Party",
                hostName = "Lucas",
                hostPhoneNumber = "60560207",
                startTimeLabel = "21:00",
                endTimeLabel = "02:00",
                startTimeMs = 0L,
                endTimeMs = 1L
            ),
            isWithinScheduledWindow = true,
            currentTrack = QueueTrack("1", "Papirsklip", "Kim Larsen", null, "Sofie"),
            queue = listOf(QueueTrack("2", "Uptown Funk", "Bruno Mars", null, "Emil")),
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
            crowdVibe = CrowdVibeSnapshot(
                dominantMood = CrowdMood.SING_ALONG_CLASSIC,
                energyPercent = 78,
                energyTrend = VibeTrend.RISING,
                headlineDa = "🎤 Fællessang & Klassikere",
                summaryDa = "Baseret på 4 gæsteønsker — stærk dansk feststemning.",
                recommendations = listOf(
                    VibeTrackRecommendation(
                        id = "1",
                        title = "Stor Mand",
                        artist = "Tobias Rahim & Andreas Odbjerg",
                        mood = CrowdMood.SING_ALONG_CLASSIC,
                        bpmEstimate = 120,
                        energyPercent = 82,
                        matchScore = 97,
                        transitionHintDa = "Tæt BPM-match (~120 BPM) • Dansk fællessang-hit",
                        transitionHintEn = "Tight BPM match"
                    )
                )
            )
        )
    }
}
