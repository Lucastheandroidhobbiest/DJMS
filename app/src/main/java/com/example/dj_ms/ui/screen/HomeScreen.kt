package com.example.dj_ms.ui.screen

/**
 * =============================================================================
 * 🏢 FILE ARCHITECTURE & PURPOSE: HomeScreen.kt
 * =============================================================================
 * Role: Phone Master Controller Home Screen & Event Steering Hub
 * 
 * 🏬 APARTMENT COMPLEX VISUAL BREAKDOWN:
 * ├── 👑 PENTHOUSE (Top Bar): Event title, Live SMS toggle, Status Banner, Flag picker
 * ├── 🔊 3rd FLOOR (Now Playing Deck): Song title, Album art, Play/Pause, Volume ducking
 * ├── 🗓️ 2nd FLOOR (Event Schedule & Bar Hub): Dinner Countdown & Fridge Beverage Hub
 * ├── ⚡ 1st FLOOR (Direct Shortcuts Grid): Pre-Party Planner, DJ Deck, Guest List, Billboard Sync
 * └── ⚓ BASEMENT (Dialog Containers): Guest wish walk-up dialogs & speaker output dialogs
 * =============================================================================
 */

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Message
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.dj_ms.model.ActiveSpeaker
import com.example.dj_ms.model.EarlySongRequest
import com.example.dj_ms.model.GuestLanguage
import com.example.dj_ms.model.GuestMessage
import com.example.dj_ms.model.HostReplyAdvisory
import com.example.dj_ms.model.HostSettings
import com.example.dj_ms.model.PartyPhase
import com.example.dj_ms.model.PartySession
import com.example.dj_ms.model.QueueTrack
import com.example.dj_ms.model.RequestStatus
import com.example.dj_ms.model.BarOrderLog
import com.example.dj_ms.ui.components.CompactFlagButton
import com.example.dj_ms.ui.components.DinnerMenuAndFridgeBarDialog
import com.example.dj_ms.ui.components.DjMsLogo
import com.example.dj_ms.ui.strings.djStrings
import com.example.dj_ms.ui.theme.Dj_MSTheme
import com.example.dj_ms.sync.BillboardHostServerState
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
    barOrders: List<BarOrderLog> = emptyList()
) {
    val isPartyLive = activeSession != null
    val isDinnerHour = activeSession?.phase == PartyPhase.DINNER_HOUR
    val isWrappingUp = activeSession?.phase == PartyPhase.WRAPPING_UP
    val s = remember(appLanguage) { djStrings(appLanguage) }
    val scrollState = rememberScrollState()

    var activeDialog by remember { mutableStateOf(HomeGuestDialog.NONE) }
    var dialogGuestName by remember { mutableStateOf("") }
    var dialogInput by remember { mutableStateOf("") }
    var dialogSubmittedSenderKey by remember { mutableStateOf<String?>(null) }

    val latestDialogReply = remember(messages, dialogSubmittedSenderKey) {
        val key = dialogSubmittedSenderKey ?: return@remember null
        messages.firstOrNull { it.senderPhone == key }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    if (isPartyLive) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = when {
                                    isWrappingUp -> Color(0xFF9C27B0)
                                    isDinnerHour -> Color(0xFFFFB300)
                                    else -> Color(0xFF1DB954)
                                },
                                modifier = Modifier.size(10.dp)
                            ) {}
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = activeSession.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = onOpenSetupGuide) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                            contentDescription = s.guideButton,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = onOpenBillboard) {
                        Icon(
                            imageVector = if (billboardHostState.isHosting) {
                                Icons.Rounded.CastConnected
                            } else {
                                Icons.Rounded.Tv
                            },
                            contentDescription = s.billboardButton,
                            tint = if (billboardHostState.isHosting) {
                                Color(0xFF1DB954)
                            } else {
                                MaterialTheme.colorScheme.primary
                            }
                        )
                    }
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
                        modifier = Modifier.padding(end = 4.dp)
                    )
                    FilledTonalButton(
                        onClick = onOpenSetup,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(s.hostSetup)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                )
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            if (billboardHostState.isHosting) {
                Surface(
                    onClick = onOpenBillboard,
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF1DB954).copy(alpha = 0.14f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WifiTethering,
                            contentDescription = null,
                            tint = Color(0xFF13823D),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = s.billboardHostBannerText(
                                billboardHostState.hostAddress,
                                billboardHostState.connectedClients
                            ),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFF13823D),
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = Color(0xFF13823D),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (isEndingParty) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.5.dp,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Text(
                            text = s.closingBannerText,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            } else if (!statusBanner.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = statusBanner,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onDismissBanner, modifier = Modifier.size(28.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Dismiss",
                                tint = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }
            }

            if (!hostSettings.isBillboardActivated && !isPartyLive) {
                Surface(
                    onClick = { onStartParty() },
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFF1DB954).copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, Color(0xFF1DB954).copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFF1DB954),
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Tv,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (appLanguage == GuestLanguage.DANISH) "Aktiver Billboard & Start Festen 📺" else "Activate Billboard & Start Event 📺",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (appLanguage == GuestLanguage.DANISH) "Tabletten viser kun praktisk info indtil du trykker her" else "Tablet displays practical info only until you tap here",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = Color(0xFF1DB954)
                        )
                    }
                }
            }

            // =============================================================================
            // DINNER SERVICE COUNTDOWN & FRIDGE BEVERAGE BAR CARD
            // =============================================================================
            var showDinnerBarDialog by remember { mutableStateOf(false) }

            val formatDinnerTime: (Long?) -> String = { totalSecs ->
                if (totalSecs == null || totalSecs <= 0L) "00:00"
                else {
                    val hours = totalSecs / 3600
                    val mins = (totalSecs % 3600) / 60
                    val secs = totalSecs % 60
                    if (hours > 0) {
                        String.format(Locale.getDefault(), "%02d:%02d:%02d", hours, mins, secs)
                    } else {
                        String.format(Locale.getDefault(), "%02d:%02d", mins, secs)
                    }
                }
            }

            val isDinnerActive = dinnerRemainingSeconds != null && dinnerRemainingSeconds > 0L

            Surface(
                onClick = { showDinnerBarDialog = true },
                shape = RoundedCornerShape(20.dp),
                color = if (isDinnerActive) Color(0xFFFFB300).copy(alpha = 0.16f) else MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, if (isDinnerActive) Color(0xFFFFB300).copy(alpha = 0.5f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (isDinnerActive) Color(0xFFFFB300) else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isDinnerActive) Icons.Rounded.Timer else Icons.Rounded.RestaurantMenu,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isDinnerActive)
                                if (appLanguage == GuestLanguage.DANISH) "Middagsnedtælling: ${formatDinnerTime(dinnerRemainingSeconds)}" else "Dinner Countdown: ${formatDinnerTime(dinnerRemainingSeconds)}"
                            else
                                if (appLanguage == GuestLanguage.DANISH) "Aftenens Menu & Køleskabs-Bar" else "Evening Menu & Fridge Bar",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (isDinnerActive)
                                if (appLanguage == GuestLanguage.DANISH) "Middagsbetjening igang — tryk for menu & kolde drikke" else "Dinner service active — tap for menu & cold drinks"
                            else
                                if (appLanguage == GuestLanguage.DANISH) "Se aftenens menu & hent kolde drikke fra køleskabet" else "View evening menu & collect cold drinks from fridge",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (showDinnerBarDialog) {
                DinnerMenuAndFridgeBarDialog(
                    hostSettings = hostSettings,
                    dinnerRemainingSeconds = dinnerRemainingSeconds,
                    barOrders = barOrders,
                    appLanguage = appLanguage,
                    onDismiss = { showDinnerBarDialog = false },
                    onRecordFridgeOrder = { guestName, guestPhone, item ->
                        val key = if (guestPhone.isNotBlank()) guestPhone else "kiosk:fridge:${java.util.UUID.randomUUID().toString().take(6)}"
                        onSubmitGuestWish(key, guestName, "BAR_ORDER:${item.id}:1")
                    },
                    onAddFridgeContribution = { item, qty, name ->
                        onSubmitGuestWish("kiosk:fridge:contrib", name, "BAR_ADD_CONTRIBUTION:$item:$qty:$name")
                    }
                )
            }

            // =============================================================================
            // QUICK ACTION SHORTCUT BUTTONS (Pre-Party Planner, Mix Deck, Guest List, etc.)
            // =============================================================================
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Apps,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (appLanguage == GuestLanguage.DANISH) "Genveje til Feststyring" else "Event Direct Shortcuts",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            onClick = onOpenPrePartyPlanner,
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Event,
                                    contentDescription = if (appLanguage == GuestLanguage.DANISH) "Planlæg Før-Fest" else "Plan Pre-Party",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column {
                                    Text(
                                        text = if (appLanguage == GuestLanguage.DANISH) "Før-Fest Planlægger" else "Pre-Party Planner",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = if (appLanguage == GuestLanguage.DANISH) "Tidsplan & taler" else "Schedule & speeches",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                    )
                                }
                            }
                        }

                        Surface(
                            onClick = onOpenDjMixDeck,
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFF7C4DFF).copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, Color(0xFF7C4DFF).copy(alpha = 0.4f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Equalizer,
                                    contentDescription = "DJ Mix Deck",
                                    tint = Color(0xFFB388FF),
                                    modifier = Modifier.size(22.dp)
                                )
                                Column {
                                    Text(
                                        text = "DJ Mix Deck",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (appLanguage == GuestLanguage.DANISH) "Fadere & publikumsdrops" else "Faders & crowd drops",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            onClick = onOpenGuestList,
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.People,
                                    contentDescription = "Guest List",
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column {
                                    Text(
                                        text = if (appLanguage == GuestLanguage.DANISH) "Gæsteliste & SMS" else "Guest List & SMS",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Text(
                                        text = if (appLanguage == GuestLanguage.DANISH) "Godkendelser & SMS" else "Approvals & SMS",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                                    )
                                }
                            }
                        }

                        Surface(
                            onClick = onOpenBillboard,
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFF1DB954).copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, Color(0xFF1DB954).copy(alpha = 0.4f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Tv,
                                    contentDescription = "Billboard Sync",
                                    tint = Color(0xFF1DB954),
                                    modifier = Modifier.size(22.dp)
                                )
                                Column {
                                    Text(
                                        text = if (appLanguage == GuestLanguage.DANISH) "Billboard Skærm" else "Billboard Tablet",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (appLanguage == GuestLanguage.DANISH) "Forbind tablet-skærm" else "Link display tablet",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Host Reply Advisories (Personal / "Sorry I'm Late" texts ignored by DJ-MS!)
            if (hostReplyAdvisories.isNotEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.MarkChatUnread,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = s.hostReplyNeededTitle,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = s.hostReplyNeededSub,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                                )
                            }
                        }

                        hostReplyAdvisories.take(3).forEach { advisory ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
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
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Dismiss",
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "\"${advisory.messageText}\"",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (!advisory.senderPhone.startsWith("kiosk:")) {
                                        FilledTonalButton(
                                            onClick = { onReplyToAdvisorySms(advisory.senderPhone) },
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.height(34.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.Message,
                                                contentDescription = null,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = s.replyInSmsCta,
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (!isPartyLive) {
                // ==========================================
                // STANDBY HOME SCREEN (Before Party Starts)
                // ==========================================
                if (earlyRequests.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF1DB954).copy(alpha = 0.14f),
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
                                    tint = Color(0xFF13823D),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = s.earlyWishesWaitingBanner(earlyRequests.size),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFF13823D)
                                )
                            }
                            earlyRequests.forEach { early ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${early.track.title} — ${early.track.artist} (${early.guestName})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    TextButton(
                                        onClick = { onOverrideEarlyRequest(early) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            if (appLanguage == GuestLanguage.DANISH) "Afspil nu (Vært-override)" else "Play Now (Host Override)",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = Color(0xFF13823D)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val isWideStandby = maxWidth >= 640.dp

                    if (isWideStandby) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(24.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                DjMsLogo(
                                    size = 128.dp,
                                    isLive = false,
                                    showWordmark = true
                                )
                                Text(
                                    text = s.standbySubtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                StandbyPartyStatusCard(
                                    hostSettings = hostSettings,
                                    spotifyState = spotifyState,
                                    spotifyNotConnectedLabel = s.spotifyNotConnected,
                                    onOpenSetup = onOpenSetup
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                StandbyActionButtons(
                                    isWithinScheduledWindow = isWithinScheduledWindow,
                                    openPartySetupLabel = s.openPartySetup,
                                    partyTimeLaunchLabel = s.partyTimeLaunch,
                                    startPartyNowLabel = s.startPartyNow,
                                    wizardTitle = s.wizardButtonTitle,
                                    wizardSub = s.wizardButtonSub,
                                    onOpenSetup = onOpenSetup,
                                    onStartParty = onStartParty,
                                    onOpenDeviceWizard = onOpenDeviceWizard
                                )
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Spacer(modifier = Modifier.height(8.dp))
                            DjMsLogo(
                                size = 164.dp,
                                isLive = false,
                                showWordmark = true
                            )
                            Text(
                                text = s.standbySubtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            )
                            StandbyPartyStatusCard(
                                hostSettings = hostSettings,
                                spotifyState = spotifyState,
                                spotifyNotConnectedLabel = s.spotifyNotConnected,
                                onOpenSetup = onOpenSetup
                            )
                            StandbyActionButtons(
                                isWithinScheduledWindow = isWithinScheduledWindow,
                                openPartySetupLabel = s.openPartySetup,
                                partyTimeLaunchLabel = s.partyTimeLaunch,
                                startPartyNowLabel = s.startPartyNow,
                                wizardTitle = s.wizardButtonTitle,
                                wizardSub = s.wizardButtonSub,
                                onOpenSetup = onOpenSetup,
                                onStartParty = onStartParty,
                                onOpenDeviceWizard = onOpenDeviceWizard
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                    }
                }
            } else {
                // =========================================================
                // LIVE PARTY HOME SCREEN (Interactive Guest Controls!)
                // =========================================================
                DjMsLogo(
                    size = 112.dp,
                    isLive = true,
                    showWordmark = true
                )

                // Live status & designated time pill (Dinner Hour amber / Wrap-Up purple / Party Live green)
                Surface(
                    shape = RoundedCornerShape(50),
                    color = when {
                        isWrappingUp -> Color(0xFF9C27B0).copy(alpha = 0.20f)
                        isDinnerHour -> Color(0xFFFFB300).copy(alpha = 0.20f)
                        else -> Color(0xFF1DB954).copy(alpha = 0.16f)
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = when {
                                isWrappingUp -> Color(0xFF9C27B0)
                                isDinnerHour -> Color(0xFFFFA000)
                                else -> Color(0xFF1DB954)
                            },
                            modifier = Modifier.size(8.dp)
                        ) {}
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = when {
                                isWrappingUp -> {
                                    val left = formatDinnerCountdown(wrapUpRemainingSeconds)
                                    "${s.wrapUpBadge} • $left"
                                }
                                isDinnerHour -> {
                                    val countdown = formatDinnerCountdown(dinnerRemainingSeconds)
                                    "${s.dinnerHourBadge} • $countdown"
                                }
                                else -> "${s.partyLiveBadge} • ${activeSession.startTimeLabel} – ${activeSession.endTimeLabel}"
                            },
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.sp
                            ),
                            color = when {
                                isWrappingUp -> Color(0xFF7B1FA2)
                                isDinnerHour -> Color(0xFFE65100)
                                else -> Color(0xFF13823D)
                            }
                        )
                    }
                }

                // Closing Song / Wrap-Up Card — lets the final song play all the way to the end
                // with an instant one-tap "Fade Out Now & Say Goodnight!" button!
                if (isWrappingUp) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFF311B92), Color(0xFF880E4F))
                                    )
                                )
                                .padding(18.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = Color.White.copy(alpha = 0.2f),
                                            modifier = Modifier.size(42.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Nightlight,
                                                    contentDescription = null,
                                                    tint = Color(0xFFFFD54F),
                                                    modifier = Modifier.size(24.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = s.wrapUpCardTitle,
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                                color = Color.White
                                            )
                                            if (!activeSession.wrapUpTrackTitle.isNullOrBlank()) {
                                                Text(
                                                    text = activeSession.wrapUpTrackTitle,
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                    color = Color(0xFFFFD54F),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = Color.Black.copy(alpha = 0.32f)
                                    ) {
                                        Text(
                                            text = formatDinnerCountdown(wrapUpRemainingSeconds),
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.Black,
                                                letterSpacing = 1.sp
                                            ),
                                            color = Color(0xFFFFD54F)
                                        )
                                    }
                                }

                                Text(
                                    text = s.wrapUpCardDesc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.92f)
                                )

                                Button(
                                    onClick = onFadeOutNow,
                                    enabled = !isEndingParty,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFFFD54F),
                                        contentColor = Color(0xFF311B92)
                                    )
                                ) {
                                    Icon(Icons.Rounded.GraphicEq, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (isEndingParty) s.fadingOutAndStopping else s.fadeOutNowCta,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
                                    )
                                }
                            }
                        }
                    }
                }

                // Cozy Dinner Hour Countdown Card + Instant "Start Party Time Now!" CTA
                if (isDinnerHour) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFF4E342E), Color(0xFF8D5524))
                                    )
                                )
                                .padding(18.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = Color(0xFFFFD54F).copy(alpha = 0.22f),
                                            modifier = Modifier.size(42.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Restaurant,
                                                    contentDescription = null,
                                                    tint = Color(0xFFFFD54F),
                                                    modifier = Modifier.size(24.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = s.dinnerHourCardTitle,
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                                color = Color.White
                                            )
                                            if (activeSession.dinnerStartTimeLabel.isNotBlank() && activeSession.dinnerEndTimeLabel.isNotBlank()) {
                                                Text(
                                                    text = "${activeSession.dinnerStartTimeLabel} – ${activeSession.dinnerEndTimeLabel}",
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                    color = Color(0xFFFFD54F)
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
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.Black,
                                                letterSpacing = 1.sp
                                            ),
                                            color = Color(0xFFFFD54F)
                                        )
                                    }
                                }

                                Text(
                                    text = s.dinnerHourCardDesc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.9f)
                                )

                                if (earlyRequests.isNotEmpty()) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = Color.Black.copy(alpha = 0.25f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = s.earlyWishesWaitingBanner(earlyRequests.size),
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = Color(0xFFFFD54F)
                                            )
                                            Text(
                                                text = earlyRequests.take(3).joinToString(" • ") { "${it.track.title} (${it.guestName})" },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White.copy(alpha = 0.85f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }

                                Button(
                                    onClick = onStartPartyTimeNow,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFFFD54F),
                                        contentColor = Color(0xFF3E2723)
                                    )
                                ) {
                                    Icon(Icons.Rounded.Celebration, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = s.startPartyTimeNowCta,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
                                    )
                                }
                            }
                        }
                    }
                }

                // Active Speaker / Live Mic Banner (if a guest is currently sharing words)
                if (activeSpeaker != null) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Mic,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = s.hasTheFloor(activeSpeaker.guestName),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                    Text(
                                        text = s.musicFadedTapDone,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }
                            }
                            Button(
                                onClick = onResumeMusic,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(s.finishedBringMusicBack)
                            }
                        }
                    }
                }

                // Now Playing Hero Card
                Card(
                    onClick = onOpenSetup,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFF7C4DFF), Color(0xFFFF2E93))
                                    )
                                ),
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
                                    tint = Color.White,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isDucked) s.nowPlayingFaded else s.nowPlayingSpotify,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp
                                ),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = currentTrack?.title ?: s.pressPlayInSpotify,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = currentTrack?.artist ?: s.waitingForTrack,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Column(horizontalAlignment = Alignment.End) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primary
                            ) {
                                Text(
                                    text = "${queue.size} ${s.upNextSuffix}",
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = "Open Queue",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                // Live DJ-MS Voice Transcript Pill (when DJ-MS is speaking)
                if (isSpeaking && !lastSpokenText.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RecordVoiceOver,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Spacer(modifier = Modifier.width(10.dp))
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

                // Section Title for Live Guest Buttons
                Text(
                    text = s.tapToJoinParty,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.fillMaxWidth()
                )

                // Row 1: Request a Song + What's Playing & Queue
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PartyActionTile(
                        title = s.requestSongTitle,
                        subtitle = s.requestSongSub,
                        icon = Icons.Rounded.LibraryMusic,
                        containerColor = Color(0xFF1DB954),
                        contentColor = Color.White,
                        onClick = {
                            dialogInput = ""
                            dialogSubmittedSenderKey = null
                            activeDialog = HomeGuestDialog.REQUEST_SONG
                        },
                        modifier = Modifier.weight(1f)
                    )

                    PartyActionTile(
                        title = s.playingAndQueueTitle,
                        subtitle = "${queue.size} ${s.songsInLineSuffix}",
                        icon = Icons.AutoMirrored.Rounded.QueueMusic,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        onClick = onOpenSetup,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Row 2: Share a Few Words + Send a Shoutout
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PartyActionTile(
                        title = s.shareWordsTitle,
                        subtitle = s.shareWordsSub,
                        icon = Icons.Rounded.Mic,
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        onClick = {
                            dialogInput = ""
                            dialogSubmittedSenderKey = null
                            activeDialog = HomeGuestDialog.SHARE_WORDS
                        },
                        modifier = Modifier.weight(1f)
                    )

                    PartyActionTile(
                        title = s.shoutoutTitle,
                        subtitle = s.shoutoutSub,
                        icon = Icons.Rounded.Campaign,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        onClick = {
                            dialogInput = ""
                            dialogSubmittedSenderKey = null
                            activeDialog = HomeGuestDialog.SHOUTOUT
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Boogie Woogie — Mek Pek Auto-Hey Drop Button
                ElevatedCard(
                    onClick = onTriggerBoogieWoogie,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    elevation = CardDefaults.elevatedCardElevation(defaultElevation = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xFFE65100), Color(0xFFFFB300))
                                )
                            )
                            .padding(horizontal = 18.dp, vertical = 16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color.White.copy(alpha = 0.2f),
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Campaign,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = s.boogieWoogieTitle,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = Color.White
                                    )
                                    Text(
                                        text = s.boogieWoogieSub,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.9f)
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.Rounded.FlashOn,
                                contentDescription = null,
                                tint = Color.White
                            )
                        }
                    }
                }

                // Guest List & SMS Approval Shortcut
                Surface(
                    onClick = onOpenGuestList,
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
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
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.People,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = s.guestListButtonTitle,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = s.guestListShortcutSub,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                // Live Event Billboard Mode + Speaker Callout buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = onOpenBillboard,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Rounded.Tv, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = s.billboardButton,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    FilledTonalButton(
                        onClick = onCalloutLatestWishes,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = s.calloutLatestWishes,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Host quick End & Fade Out button at the bottom of the live screen
                OutlinedButton(
                    onClick = if (isWrappingUp) onFadeOutNow else onEndParty,
                    enabled = !isEndingParty,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Icon(Icons.Rounded.StopCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = when {
                            isEndingParty -> s.fadingOutAndStopping
                            isWrappingUp -> s.fadeOutNowCta
                            hostSettings.wrapUpTrackQuery.isNotBlank() -> s.playClosingSongAndWrapUp
                            else -> s.fadeOutAndEndParty
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    // =========================================================
    // QUICK WALK-UP GUEST DIALOGS (No Phone Needed!)
    // =========================================================
    if (activeDialog != HomeGuestDialog.NONE) {
        val isDanish = appLanguage == GuestLanguage.DANISH
        val (title, description, inputLabel, inputPlaceholder, buttonLabel) = when (activeDialog) {
            HomeGuestDialog.REQUEST_SONG -> DialogMeta(
                title = s.requestSongTitle,
                description = s.requestDialogDesc,
                inputLabel = s.songNameLabel,
                inputPlaceholder = "e.g. Uptown Funk",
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

                    // Show DJ-MS's live response (including YES/NO confirmation if needed!)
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
                                                val displayName = dialogGuestName.trim().ifBlank { "Party Guest" }
                                                val key = "$HOME_KIOSK_PREFIX${displayName.lowercase(Locale.ROOT)}"
                                                onSubmitGuestWish(key, displayName, if (isDanish) "JA" else "YES")
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(s.yes)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                val displayName = dialogGuestName.trim().ifBlank { "Party Guest" }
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
                        val displayName = dialogGuestName.trim().ifBlank { "Party Guest" }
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

private data class DialogMeta(
    val title: String,
    val description: String,
    val inputLabel: String,
    val inputPlaceholder: String,
    val buttonLabel: String
)

@Composable
private fun PartyActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    ElevatedCard(
        onClick = onClick,
        modifier = modifier.height(132.dp),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(32.dp)
            )
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = contentColor.copy(alpha = 0.85f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun StandbyPartyStatusCard(
    hostSettings: HostSettings,
    spotifyState: SpotifyConnectionState,
    spotifyNotConnectedLabel: String,
    onOpenSetup: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        onClick = onOpenSetup
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Celebration,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = hostSettings.partyTitle.ifBlank { "DJ-MS Party" },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "${hostSettings.startTime} – ${hostSettings.endTime}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val isConnected = spotifyState is SpotifyConnectionState.Connected
                Surface(
                    shape = CircleShape,
                    color = if (isConnected) Color(0xFF1DB954) else Color(0xFFFFB300),
                    modifier = Modifier.size(9.dp)
                ) {}
                Text(
                    text = when (spotifyState) {
                        is SpotifyConnectionState.Connected ->
                            if (spotifyState.isDemoMode) "Spotify Demo (${spotifyState.accountName})"
                            else "Spotify • ${spotifyState.accountName}"
                        else -> spotifyNotConnectedLabel
                    },
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun StandbyActionButtons(
    isWithinScheduledWindow: Boolean,
    openPartySetupLabel: String,
    partyTimeLaunchLabel: String,
    startPartyNowLabel: String,
    wizardTitle: String,
    wizardSub: String,
    onOpenSetup: () -> Unit,
    onStartParty: () -> Unit,
    onOpenDeviceWizard: () -> Unit
) {
    Button(
        onClick = onOpenSetup,
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Icon(Icons.Rounded.Tune, contentDescription = null)
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = openPartySetupLabel,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
        )
    }

    val startButtonColors = if (isWithinScheduledWindow) {
        ButtonDefaults.filledTonalButtonColors(
            containerColor = Color(0xFF1DB954),
            contentColor = Color.White
        )
    } else {
        ButtonDefaults.filledTonalButtonColors()
    }
    FilledTonalButton(
        onClick = onStartParty,
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp),
        shape = RoundedCornerShape(16.dp),
        colors = startButtonColors
    ) {
        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = if (isWithinScheduledWindow) partyTimeLaunchLabel else startPartyNowLabel,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
        )
    }

    OutlinedCard(
        onClick = onOpenDeviceWizard,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.42f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Devices,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = wizardTitle,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = wizardSub,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Preview(showBackground = true, device = "id:pixel_6")
@Composable
private fun HomeScreenStandbyPreview() {
    Dj_MSTheme {
        HomeScreen(
            hostSettings = HostSettings(),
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
            onResumeMusic = {}
        )
    }
}

@Preview(showBackground = true, device = "id:pixel_6")
@Composable
private fun HomeScreenLivePreview() {
    Dj_MSTheme {
        HomeScreen(
            hostSettings = HostSettings(),
            spotifyState = SpotifyConnectionState.Connected("Lucas", isDemoMode = false),
            activeSession = PartySession(
                sessionId = "abc",
                title = "Saturday Night Vibes",
                hostName = "Lucas",
                hostPhoneNumber = "60560207",
                startTimeLabel = "21:00",
                endTimeLabel = "02:00",
                startTimeMs = 0L,
                endTimeMs = 1L
            ),
            isWithinScheduledWindow = true,
            currentTrack = QueueTrack("1", "Money For Nothing", "Dire Straits", null, "Spotify"),
            queue = listOf(QueueTrack("2", "Uptown Funk", "Bruno Mars", null, "Sarah")),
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
            onResumeMusic = {}
        )
    }
}
