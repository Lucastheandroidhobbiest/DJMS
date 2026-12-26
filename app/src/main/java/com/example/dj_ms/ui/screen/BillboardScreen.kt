package com.example.dj_ms.ui.screen

/**
 * =============================================================================
 * 🏢 FILE ARCHITECTURE & PURPOSE: BillboardScreen.kt
 * =============================================================================
 * Role: Tablet Billboard Slideshow & Practical Standby Display
 * 
 * 🏬 APARTMENT COMPLEX VISUAL BREAKDOWN:
 * ├── 👑 PENTHOUSE (Header Bar): Title, Event phase pill, Live clock, Connect button
 * ├── 📺 3rd FLOOR (Slideshow Decks): Now Playing, Top 3 Up Next, Menu, Speeches, Bar
 * ├── 🔒 2nd FLOOR (Practical Standby): Venue rules, Toilet guidance, Host SMS number, Friendly Guest Info
 * └── ⚓ BASEMENT (Display Guard): Full brightness lock, Sensor landscape lock, WebSocket snapshot binding
 * =============================================================================
 */

import android.app.Activity
import android.content.pm.ActivityInfo
import android.view.WindowManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Message
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items as lazyColumnItems
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.BorderStroke
import com.example.dj_ms.model.BarItem
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.dj_ms.model.ActiveSpeaker
import com.example.dj_ms.model.EarlySongRequest
import com.example.dj_ms.model.GuestCommandType
import com.example.dj_ms.model.GuestLanguage
import com.example.dj_ms.model.GuestMessage
import com.example.dj_ms.model.HostSettings
import com.example.dj_ms.model.PartyPhase
import com.example.dj_ms.model.PartySession
import com.example.dj_ms.model.QueueTrack
import com.example.dj_ms.model.RequestStatus
import com.example.dj_ms.ui.components.DjMsLogo
import com.example.dj_ms.ui.screen.BillboardSlide.*
import com.example.dj_ms.ui.strings.DjStrings
import com.example.dj_ms.ui.strings.djStrings
import com.example.dj_ms.ui.theme.Dj_MSTheme
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val BILLBOARD_KIOSK_PREFIX = "kiosk:billboard:"
private const val SLIDE_DURATION_MS = 9_000

private enum class BillboardSlide {
    NOW_PLAYING,
    TOP_3_UP_NEXT,
    MENU_TONIGHT,
    EVENT_SCHEDULE,
    BAR_MENU,
    VENUE_RULES,
    TEXT_TO_REQUEST,
    LATEST_SHOUTOUT,
    ATTENTION_SMS_REQUEST,
    DRINK_TOAST_REMINDER,
    GOODBEY_RECAP
}

enum class BillboardThemePreset(
    val id: String,
    val title: String,
    val isDark: Boolean,
    val primaryAccent: Color,
    val secondaryAccent: Color,
    val bgGradient: List<Color>,
    val cardBg: Color,
    val textPrimary: Color,
    val textSecondary: Color
) {
    NEON_NIGHTS(
        id = "NEON_NIGHTS",
        title = "Neon Nights 🌌",
        isDark = true,
        primaryAccent = Color(0xFF00E5FF),
        secondaryAccent = Color(0xFFFF2E93),
        bgGradient = listOf(Color(0xFF0F1020), Color(0xFF090912), Color(0xFF140D24)),
        cardBg = Color(0xFF1B1630).copy(alpha = 0.82f),
        textPrimary = Color.White,
        textSecondary = Color.White.copy(alpha = 0.72f)
    ),
    MIDNIGHT_GOLD(
        id = "MIDNIGHT_GOLD",
        title = "Midnight Gold 🎷",
        isDark = true,
        primaryAccent = Color(0xFFFFD54F),
        secondaryAccent = Color(0xFFFFB300),
        bgGradient = listOf(Color(0xFF1E170A), Color(0xFF0D0B08), Color(0xFF1A1208)),
        cardBg = Color(0xFF281F10).copy(alpha = 0.85f),
        textPrimary = Color.White,
        textSecondary = Color(0xFFFFECB3).copy(alpha = 0.75f)
    ),
    CYBERPUNK(
        id = "CYBERPUNK",
        title = "Cyberpunk ⚡",
        isDark = true,
        primaryAccent = Color(0xFFFF2E93),
        secondaryAccent = Color(0xFF00E5FF),
        bgGradient = listOf(Color(0xFF230722), Color(0xFF090510), Color(0xFF1F082B)),
        cardBg = Color(0xFF2C0F2F).copy(alpha = 0.85f),
        textPrimary = Color.White,
        textSecondary = Color(0xFFFF80AB).copy(alpha = 0.85f)
    ),
    SUNSET_PARTY(
        id = "SUNSET_PARTY",
        title = "Sunset Party 🌅",
        isDark = true,
        primaryAccent = Color(0xFFFF6E40),
        secondaryAccent = Color(0xFFFFD740),
        bgGradient = listOf(Color(0xFF280E14), Color(0xFF0F070A), Color(0xFF220C1F)),
        cardBg = Color(0xFF33141C).copy(alpha = 0.85f),
        textPrimary = Color.White,
        textSecondary = Color(0xFFFFCCBC).copy(alpha = 0.85f)
    ),
    CLEAN_LIGHT(
        id = "CLEAN_LIGHT",
        title = "Crisp Light ☀️",
        isDark = false,
        primaryAccent = Color(0xFF00897B),
        secondaryAccent = Color(0xFF1E88E5),
        bgGradient = listOf(Color(0xFFF8FAFC), Color(0xFFE2E8F0), Color(0xFFCBD5E1)),
        cardBg = Color(0xFFFFFFFF).copy(alpha = 0.94f),
        textPrimary = Color(0xFF0F172A),
        textSecondary = Color(0xFF475569)
    ),
    ELEGANT_DARK(
        id = "ELEGANT_DARK",
        title = "Luxury Obsidian 💎",
        isDark = true,
        primaryAccent = Color(0xFFB388FF),
        secondaryAccent = Color(0xFF82B1FF),
        bgGradient = listOf(Color(0xFF121420), Color(0xFF080910), Color(0xFF111428)),
        cardBg = Color(0xFF1C2035).copy(alpha = 0.85f),
        textPrimary = Color.White,
        textSecondary = Color(0xFFD1C4E9).copy(alpha = 0.75f)
    );

    companion object {
        fun fromId(id: String?): BillboardThemePreset {
            return entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: NEON_NIGHTS
        }
    }
}

@Composable
fun BillboardScreen(
    hostSettings: HostSettings,
    activeSession: PartySession?,
    currentTrack: QueueTrack?,
    queue: List<QueueTrack>,
    earlyRequests: List<EarlySongRequest>,
    messages: List<GuestMessage>,
    activeSpeaker: ActiveSpeaker?,
    isDucked: Boolean,
    isSpeaking: Boolean,
    lastSpokenText: String?,
    dinnerRemainingSeconds: Long?,
    wrapUpRemainingSeconds: Long?,
    appLanguage: GuestLanguage,
    onSubmitGuestWish: (senderKey: String, guestName: String, text: String) -> Unit,
    onExitBillboard: () -> Unit,
    modifier: Modifier = Modifier,
    remoteSyncLabel: String? = null,
    isRemoteReconnecting: Boolean = false,
    isWaitingForInitialRemoteSync: Boolean = false,
    partyEndsInMinutes: Int? = null,
    isPartyWrappingUpSoon: Boolean = false,
    partyRecap: com.example.dj_ms.model.PartyRecap? = null,
    activeBeverageSpotlight: com.example.dj_ms.model.PopularBeverageSpotlight? = null,
    barOrdersCount: Int = 0,
    onAnnounceWaiting: () -> Unit = {},
    onOpenSetupGuide: () -> Unit = {},
    onUpdateHostSettings: ((HostSettings) -> Unit)? = null
) {
    val s = remember(appLanguage) { djStrings(appLanguage) }
    val context = LocalContext.current

    if (partyRecap != null) {
        SlidePartyOutroRecap(
            recap = partyRecap,
            barOrdersCount = barOrdersCount,
            appLanguage = appLanguage,
            s = s,
            onExitBillboard = onExitBillboard
        )
        return
    }

    val isBillboardActive = hostSettings.isBillboardActivated || activeSession != null
    if (!isBillboardActive) {
        SlidePracticalDetailsAndGuestNotice(
            hostSettings = hostSettings,
            appLanguage = appLanguage,
            s = s,
            onOpenSetupGuide = onOpenSetupGuide,
            onExitBillboard = onExitBillboard,
            onSubmitGuestWish = onSubmitGuestWish
        )
        return
    }

    LaunchedEffect(isWaitingForInitialRemoteSync) {
        if (isWaitingForInitialRemoteSync) {
            onAnnounceWaiting()
        }
    }

    // Keep tablet screen fixed in landscape, at full brightness, and awake while running as Billboard
    DisposableEffect(context) {
        val activity = context as? Activity
        val window = activity?.window

        // 1. Lock screen orientation fixed in sensor landscape mode
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE

        // 2. Force full 100% screen brightness for maximum visibility on tablet billboard
        window?.let { win ->
            val lp = win.attributes
            lp.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_FULL
            win.attributes = lp
            win.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }

        onDispose { }
    }

    // Live event clock (HH:mm)
    var clockText by remember {
        mutableStateOf(SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()))
    }
    LaunchedEffect(Unit) {
        val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        while (true) {
            clockText = fmt.format(Date())
            delay(10_000L)
        }
    }

    // Quick walk-up song wish dialog
    var showWalkUpDialog by remember { mutableStateOf(false) }
    var guestName by remember { mutableStateOf("") }
    var songInput by remember { mutableStateOf("") }
    var lastSubmittedKey by remember { mutableStateOf<String?>(null) }

    // Dedicated Bar / Fridge order dialog
    var showBarDialog by remember { mutableStateOf(false) }
    var selectedBarItem by remember { mutableStateOf<BarItem?>(null) }
    var barGuestPhone by remember { mutableStateOf("") }
    var barGuestName by remember { mutableStateOf("") }

    val latestDialogReply = remember(messages, lastSubmittedKey) {
        val key = lastSubmittedKey ?: return@remember null
        messages.firstOrNull { it.senderPhone == key }
    }

    val latestShoutout = remember(messages) {
        messages.firstOrNull {
            it.command.type == GuestCommandType.SHOUTOUT && it.status == RequestStatus.APPROVED
        }
    }

    // Build active slideshow deck from the host's chosen display toggles.
    // Culinary Menu is only included when the host actually provided menu items!
    val activeSlides = remember(
        hostSettings.billboardShowNowPlaying,
        hostSettings.billboardShowUpNext,
        hostSettings.billboardShowMenu,
        hostSettings.tonightMenu,
        hostSettings.billboardShowSchedule,
        hostSettings.billboardShowBar,
        hostSettings.barItems,
        hostSettings.billboardShowHostNumber,
        hostSettings.billboardAllowWalkUpWishes,
        hostSettings.billboardShowShoutout,
        hostSettings.billboardShowAttentionSms,
        hostSettings.billboardShowDrinkToast,
        latestShoutout
    ) {
        buildList {
            if (hostSettings.billboardShowNowPlaying) add(BillboardSlide.NOW_PLAYING)
            if (hostSettings.billboardShowUpNext) add(BillboardSlide.TOP_3_UP_NEXT)
            if (hostSettings.billboardShowMenu && hostSettings.tonightMenu.isNotBlank()) {
                add(BillboardSlide.MENU_TONIGHT)
            }
            if (hostSettings.billboardShowSchedule) add(BillboardSlide.EVENT_SCHEDULE)
            if (hostSettings.billboardShowBar && hostSettings.barItems.isNotEmpty()) {
                add(BillboardSlide.BAR_MENU)
            }
            if (hostSettings.billboardShowVenueRules && hostSettings.venueRulesAndGuidance.isNotBlank()) {
                add(BillboardSlide.VENUE_RULES)
            }
            if (hostSettings.billboardShowAttentionSms && (hostSettings.billboardShowHostNumber || hostSettings.billboardAllowWalkUpWishes)) {
                add(BillboardSlide.ATTENTION_SMS_REQUEST)
            }
            if (hostSettings.billboardShowHostNumber || hostSettings.billboardAllowWalkUpWishes) {
                add(BillboardSlide.TEXT_TO_REQUEST)
            }
            if (hostSettings.billboardShowShoutout && latestShoutout != null) {
                add(BillboardSlide.LATEST_SHOUTOUT)
            }
            if (hostSettings.billboardShowDrinkToast) {
                add(BillboardSlide.DRINK_TOAST_REMINDER)
            }
        }.ifEmpty { listOf(BillboardSlide.NOW_PLAYING) }
    }

    var currentSlideIndex by remember { mutableIntStateOf(0) }
    var isSlideshowPaused by remember { mutableStateOf(false) }
    val safeSlideIndex = currentSlideIndex.coerceIn(0, activeSlides.lastIndex)
    val currentSlide = activeSlides[safeSlideIndex]

    LaunchedEffect(activeSlides.size) {
        if (currentSlideIndex >= activeSlides.size) {
            currentSlideIndex = 0
        }
    }

    // Smooth relaxing progress animation that gently advances slides every 9 seconds
    val slideProgress = remember { Animatable(0f) }
    LaunchedEffect(safeSlideIndex, activeSlides.size, isSlideshowPaused, showWalkUpDialog, showBarDialog, isWaitingForInitialRemoteSync) {
        slideProgress.snapTo(0f)
        if (!isSlideshowPaused && !showWalkUpDialog && !showBarDialog && !isWaitingForInitialRemoteSync && activeSlides.size > 1) {
            slideProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = SLIDE_DURATION_MS, easing = LinearEasing)
            )
            currentSlideIndex = (safeSlideIndex + 1) % activeSlides.size
        }
    }

    // Gentle relaxing breathing ambient motion
    val infiniteTransition = rememberInfiniteTransition(label = "ambientAura")
    val ambientScale by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7_000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ambientScale"
    )
    val ambientAlpha by infiniteTransition.animateFloat(
        initialValue = 0.14f,
        targetValue = 0.28f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6_500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ambientAlpha"
    )

    val phase = activeSession?.phase
    val partyTitle = activeSession?.title?.ifBlank { hostSettings.partyTitle }
        ?: hostSettings.partyTitle.ifBlank { "DJ-MS Event" }
    val hostName = activeSession?.hostName?.ifBlank { hostSettings.hostName }
        ?: hostSettings.hostName
    val phoneDisplay = activeSession?.hostPhoneNumber?.ifBlank { hostSettings.hostPhoneNumber }
        ?: hostSettings.hostPhoneNumber
    val scheduleLabel = if (activeSession != null) {
        "${activeSession.startTimeLabel} – ${activeSession.endTimeLabel}"
    } else {
        "${hostSettings.startTime} – ${hostSettings.endTime}"
    }

    val slideAccent = when (currentSlide) {
        NOW_PLAYING -> when (phase) {
            PartyPhase.DINNER_HOUR -> Color(0xFFFFB300)
            PartyPhase.WRAPPING_UP -> Color(0xFFCE93D8)
            PartyPhase.PARTY_LIVE -> Color(0xFF1DB954)
            null -> Color(0xFF7C4DFF)
        }
        TOP_3_UP_NEXT -> Color(0xFF00E5FF)
        MENU_TONIGHT -> Color(0xFFFFB300)
        EVENT_SCHEDULE -> Color(0xFFB388FF)
        BAR_MENU -> Color(0xFFFFB300)
        VENUE_RULES -> Color(0xFF00E5FF)
        TEXT_TO_REQUEST -> Color(0xFFFF4081)
        LATEST_SHOUTOUT -> Color(0xFFFF80AB)
        ATTENTION_SMS_REQUEST -> Color(0xFF00E5FF)
        DRINK_TOAST_REMINDER -> Color(0xFFFFB300)
        GOODBEY_RECAP -> Color(0xFF1DB954)
    }

    val bgGradient = when (currentSlide) {
        MENU_TONIGHT -> listOf(Color(0xFF1D1308), Color(0xFF0C090C), Color(0xFF1A100A))
        EVENT_SCHEDULE -> listOf(Color(0xFF130E26), Color(0xFF090913), Color(0xFF190E29))
        BAR_MENU -> listOf(Color(0xFF1D1308), Color(0xFF0C090C), Color(0xFF1A100A))
        VENUE_RULES -> listOf(Color(0xFF0D111D), Color(0xFF080A12), Color(0xFF111728))
        TOP_3_UP_NEXT -> listOf(Color(0xFF091722), Color(0xFF080A12), Color(0xFF101528))
        TEXT_TO_REQUEST -> listOf(Color(0xFF1E0D26), Color(0xFF0A0913), Color(0xFF260B1E))
        LATEST_SHOUTOUT -> listOf(Color(0xFF220E24), Color(0xFF0B0914), Color(0xFF1C0C24))
        ATTENTION_SMS_REQUEST -> listOf(Color(0xFF0D1B2A), Color(0xFF090A10), Color(0xFF1B1428))
        DRINK_TOAST_REMINDER -> listOf(Color(0xFF261A08), Color(0xFF0D0B09), Color(0xFF201308))
        NOW_PLAYING -> when (phase) {
            PartyPhase.DINNER_HOUR -> listOf(Color(0xFF1A1109), Color(0xFF0C0A0E), Color(0xFF161018))
            PartyPhase.WRAPPING_UP -> listOf(Color(0xFF1A0D2E), Color(0xFF0B0914), Color(0xFF220A26))
            PartyPhase.PARTY_LIVE -> listOf(Color(0xFF0B1622), Color(0xFF090912), Color(0xFF160B24))
            null -> listOf(Color(0xFF0F1020), Color(0xFF090912), Color(0xFF140D24))
        }

        GOODBEY_RECAP -> listOf(Color(0xFF0C0914), Color(0xFF090912), Color(0xFF130E26))
    }

    val dinnerEnabledForBoard = hostSettings.dinnerEnabled || phase == PartyPhase.DINNER_HOUR
    val resolvedDinnerStart = activeSession?.dinnerStartTimeLabel?.ifBlank { hostSettings.dinnerStartTime }
        ?: hostSettings.dinnerStartTime
    val resolvedDinnerEnd = activeSession?.dinnerEndTimeLabel?.ifBlank { hostSettings.dinnerEndTime }
        ?: hostSettings.dinnerEndTime
    val resolvedPartyStart = activeSession?.startTimeLabel?.ifBlank { hostSettings.startTime }
        ?: hostSettings.startTime
    val resolvedPartyEnd = activeSession?.endTimeLabel?.ifBlank { hostSettings.endTime }
        ?: hostSettings.endTime

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(bgGradient))
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Soft breathing ambient glow behind the slideshow
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(540.dp)
                .scale(ambientScale)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            slideAccent.copy(alpha = ambientAlpha),
                            Color.Transparent
                        )
                    ),
                    shape = CircleShape
                )
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            if (isWaitingForInitialRemoteSync) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    DjMsLogo(size = 104.dp, isLive = false, showWordmark = true)
                    Spacer(modifier = Modifier.height(18.dp))
                    CircularProgressIndicator(color = Color(0xFF1DB954))
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = s.billboardWaitingForPairing,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    Button(
                        onClick = onOpenSetupGuide,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1DB954))
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Forbind / Vælg Vært", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onExitBillboard,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                    ) {
                        Icon(Icons.Rounded.CloseFullscreen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(s.exitBillboard, fontWeight = FontWeight.Bold)
                    }
                }
                return@BoxWithConstraints
            }

            val isWideBoard = maxWidth >= 680.dp
            val isCompactHeight = maxHeight < 650.dp

            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 10.dp else 14.dp)
            ) {
                // =============================================================
                // TOP HEADER BAR (Event Title, Sync Pill, Phase, Clock, Controls)
                // =============================================================
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        DjMsLogo(
                            size = if (isCompactHeight) 42.dp else 52.dp,
                            isLive = activeSession != null,
                            showWordmark = false
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = partyTitle,
                                style = (if (isCompactHeight) {
                                    MaterialTheme.typography.titleLarge
                                } else {
                                    MaterialTheme.typography.headlineSmall
                                }).copy(
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = (-0.4).sp
                                ),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (hostName.isNotBlank()) {
                                    Text(
                                        text = s.billboardHostedBy(hostName),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White.copy(alpha = 0.72f),
                                        maxLines = 1
                                    )
                                }
                                Text(
                                    text = "• $scheduleLabel",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = slideAccent
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (!remoteSyncLabel.isNullOrBlank()) {
                            val syncColor = if (isRemoteReconnecting) Color(0xFFFFB300) else Color(0xFF1DB954)
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = syncColor.copy(alpha = 0.18f),
                                modifier = Modifier.border(1.dp, syncColor.copy(alpha = 0.55f), RoundedCornerShape(50))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (isRemoteReconnecting) Icons.Rounded.WifiFind else Icons.Rounded.Wifi,
                                        contentDescription = null,
                                        tint = syncColor,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = remoteSyncLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        // Phase badge
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = slideAccent.copy(alpha = 0.18f),
                            modifier = Modifier.border(1.dp, slideAccent.copy(alpha = 0.5f), RoundedCornerShape(50))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = slideAccent,
                                    modifier = Modifier.size(8.dp)
                                ) {}
                                Spacer(modifier = Modifier.width(7.dp))
                                Text(
                                    text = when (phase) {
                                        PartyPhase.DINNER_HOUR -> "${s.dinnerHourBadge} • ${formatBoardCountdown(dinnerRemainingSeconds)}"
                                        PartyPhase.WRAPPING_UP -> "${s.wrapUpBadge} • ${formatBoardCountdown(wrapUpRemainingSeconds)}"
                                        PartyPhase.PARTY_LIVE -> s.partyLiveBadge
                                        null -> s.billboardStandbyBadge
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.8.sp
                                    ),
                                    color = Color.White
                                )
                            }
                        }

                        // Live Clock
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White.copy(alpha = 0.08f)
                        ) {
                            Text(
                                text = clockText,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.sp
                                ),
                                color = Color.White
                            )
                        }

                        // Pause / Play Slideshow toggle
                        if (activeSlides.size > 1) {
                            IconButton(
                                onClick = { isSlideshowPaused = !isSlideshowPaused },
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White.copy(alpha = 0.08f))
                            ) {
                                Icon(
                                    imageVector = if (isSlideshowPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                    contentDescription = if (isSlideshowPaused) s.billboardResumeSlideshow else s.billboardPauseSlideshow,
                                    tint = Color.White
                                )
                            }
                        }

                        // Exit Billboard button
                        OutlinedButton(
                            onClick = onExitBillboard,
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = Color.White.copy(alpha = 0.85f)
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloseFullscreen,
                                contentDescription = s.exitBillboard,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = s.exitBillboard,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }

                // =============================================================
                // PRIORITY LIVE SPOTLIGHT BANNER (Mic Active OR DJ-MS Speaking)
                // =============================================================
                if (activeSpeaker != null) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0xFFFF2E93).copy(alpha = 0.24f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.5.dp, Color(0xFFFF2E93), RoundedCornerShape(18.dp))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = null,
                                tint = Color(0xFFFF80AB),
                                modifier = Modifier.size(30.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = s.hasTheFloor(activeSpeaker.guestName),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                    color = Color.White
                                )
                                Text(
                                    text = s.nowPlayingFaded,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFFFFB2DD)
                                )
                            }
                        }
                    }
                } else if (isSpeaking && !lastSpokenText.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF7C4DFF).copy(alpha = 0.22f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color(0xFF7C4DFF).copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RecordVoiceOver,
                                contentDescription = null,
                                tint = Color(0xFFB388FF),
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = lastSpokenText,
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // =============================================================
                // RELAXING ANIMATED SLIDESHOW STAGE
                // =============================================================
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = currentSlide,
                        transitionSpec = {
                            (fadeIn(animationSpec = tween(850, easing = FastOutSlowInEasing)) +
                                slideInVertically(animationSpec = tween(850, easing = FastOutSlowInEasing)) { it / 16 } +
                                scaleIn(initialScale = 0.97f, animationSpec = tween(850, easing = FastOutSlowInEasing)))
                                .togetherWith(
                                    fadeOut(animationSpec = tween(650, easing = FastOutSlowInEasing)) +
                                        slideOutVertically(animationSpec = tween(650, easing = FastOutSlowInEasing)) { -it / 20 } +
                                        scaleOut(targetScale = 0.985f, animationSpec = tween(650, easing = FastOutSlowInEasing))
                                )
                        },
                        label = "billboardSlideshow"
                    ) { slide ->
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .widthIn(max = 1040.dp)
                                    .fillMaxWidth()
                            ) {
                                when (slide) {
                                    NOW_PLAYING -> SlideNowPlaying(
                                        currentTrack = currentTrack,
                                        phase = phase,
                                        isDucked = isDucked,
                                        accentColor = slideAccent,
                                        ambientScale = ambientScale,
                                        isWide = isWideBoard,
                                        isCompactHeight = isCompactHeight,
                                        s = s,
                                        dinnerStart = resolvedDinnerStart,
                                        dinnerEnd = resolvedDinnerEnd,
                                        dinnerRemainingSeconds = dinnerRemainingSeconds,
                                        wrapUpRemainingSeconds = wrapUpRemainingSeconds
                                    )

                                    TOP_3_UP_NEXT -> SlideTop3UpNext(
                                        queue = queue,
                                        earlyRequests = earlyRequests,
                                        phase = phase,
                                        accentColor = slideAccent,
                                        isWide = isWideBoard,
                                        isCompactHeight = isCompactHeight,
                                        s = s
                                    )

                                    MENU_TONIGHT -> SlideMenuTonight(
                                        menuText = hostSettings.tonightMenu,
                                        isWide = isWideBoard,
                                        isCompactHeight = isCompactHeight,
                                        s = s
                                    )

                                    EVENT_SCHEDULE -> SlideEventSchedule(
                                        dinnerEnabled = dinnerEnabledForBoard,
                                        dinnerStart = resolvedDinnerStart,
                                        dinnerEnd = resolvedDinnerEnd,
                                        partyStart = resolvedPartyStart,
                                        partyEnd = resolvedPartyEnd,
                                        phase = phase,
                                        scheduledSpeechesText = hostSettings.scheduledSpeeches,
                                        activeSpeaker = activeSpeaker,
                                        messages = messages,
                                        partyEndsInMinutes = partyEndsInMinutes,
                                        isPartyWrappingUpSoon = isPartyWrappingUpSoon || phase == PartyPhase.WRAPPING_UP,
                                        isWide = isWideBoard,
                                        isCompactHeight = isCompactHeight,
                                        s = s
                                    )

                                    BAR_MENU -> SlideBarMenu(
                                        barName = hostSettings.barName,
                                        appLanguage = appLanguage,
                                        s = s,
                                        onOpenBarDialog = {
                                            showBarDialog = true
                                        }
                                    )

                                    VENUE_RULES -> SlideVenueRulesAndGuidance(
                                        venueRules = hostSettings.venueRulesAndGuidance,
                                        accentColor = slideAccent,
                                        appLanguage = appLanguage,
                                        s = s
                                    )

                                    TEXT_TO_REQUEST -> SlideTextToRequest(
                                        phoneNumber = phoneDisplay,
                                        showHostNumber = hostSettings.billboardShowHostNumber,
                                        allowWalkUpWishes = hostSettings.billboardAllowWalkUpWishes,
                                        accentColor = slideAccent,
                                        isCompactHeight = isCompactHeight,
                                        s = s,
                                        onWalkUpTap = {
                                            songInput = ""
                                            lastSubmittedKey = null
                                            showWalkUpDialog = true
                                        }
                                    )

                                    LATEST_SHOUTOUT -> SlideLatestShoutout(
                                        guestName = latestShoutout?.guestName.orEmpty(),
                                        message = latestShoutout?.let {
                                            it.command.payload.ifBlank { it.rawText }
                                        }.orEmpty(),
                                        isCompactHeight = isCompactHeight,
                                        s = s
                                    )

                                    ATTENTION_SMS_REQUEST -> SlideAttentionSmsRequest(
                                        phoneNumber = phoneDisplay,
                                        accentColor = slideAccent,
                                        isCompactHeight = isCompactHeight,
                                        s = s,
                                        allowWalkUpWishes = hostSettings.billboardAllowWalkUpWishes,
                                        onWalkUpTap = {
                                            songInput = ""
                                            lastSubmittedKey = null
                                            showWalkUpDialog = true
                                        }
                                    )

                                    DRINK_TOAST_REMINDER -> SlideDrinkToastReminder(
                                        accentColor = slideAccent,
                                        isCompactHeight = isCompactHeight,
                                        s = s
                                    )

                                    GOODBEY_RECAP -> {
                                        partyRecap?.let {
                                            SlidePartyOutroRecap(
                                                recap = it,
                                                barOrdersCount = barOrdersCount,
                                                appLanguage = appLanguage,
                                                s = s,
                                                onExitBillboard = onExitBillboard
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // =============================================================
                // BOTTOM SLIDESHOW DOCK (Mini Now Playing + Clickable Slide Pills + Quick Wish)
                // =============================================================
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color.White.copy(alpha = 0.07f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(22.dp))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Persistent Mini Now Playing pill on wide screens when viewing other slides
                        if (isWideBoard && currentSlide != BillboardSlide.NOW_PLAYING && currentTrack != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .widthIn(max = 260.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        val idx = activeSlides.indexOf(BillboardSlide.NOW_PLAYING)
                                        if (idx >= 0) currentSlideIndex = idx
                                    }
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.GraphicEq,
                                    contentDescription = null,
                                    tint = Color(0xFF1DB954),
                                    modifier = Modifier.size(18.dp)
                                )
                                Column {
                                    Text(
                                        text = currentTrack.title,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = currentTrack.artist,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.68f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        // Clickable Slide Pills with Smooth Filling Progress Bar
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            activeSlides.forEachIndexed { idx, slide ->
                                val isActive = idx == safeSlideIndex
                                SlideDockPill(
                                    label = slideLabel(slide, s),
                                    icon = slideIcon(slide),
                                    isActive = isActive,
                                    progress = if (isActive) slideProgress.value else 0f,
                                    accentColor = slideAccent,
                                    onClick = { currentSlideIndex = idx }
                                )
                            }
                        }

                        // Always-visible Walk-Up Song Wish button for guests without the host's number!
                        if (hostSettings.billboardAllowWalkUpWishes) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    songInput = ""
                                    lastSubmittedKey = null
                                    showWalkUpDialog = true
                                },
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF1DB954),
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier.height(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LibraryMusic,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (appLanguage == GuestLanguage.DANISH) "Ønsk Sang" else "Request Song",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }

        // Full-Screen Animated Popular Beverage / High-Demand AI Milestone Takeover
        com.example.dj_ms.ui.components.PopularBeverageMilestoneOverlay(
            spotlight = activeBeverageSpotlight,
            appLanguage = appLanguage,
            onReserveFromTablet = { spotlight ->
                val matched = hostSettings.barItems.firstOrNull { item ->
                    item.id == spotlight.itemId ||
                        com.example.dj_ms.manager.HighDemandPredictionModel.normalizeDrinkName(item.name) ==
                        com.example.dj_ms.manager.HighDemandPredictionModel.normalizeDrinkName(spotlight.itemName)
                }
                selectedBarItem = matched
                showBarDialog = true
            },
            modifier = Modifier.fillMaxSize()
        )
    }

    // Walk-Up Guest Song OR Speech Request Dialog (when allowed by host)
    if (showWalkUpDialog && hostSettings.billboardAllowWalkUpWishes) {
        val isDanish = appLanguage == GuestLanguage.DANISH
        var isSpeechMode by remember { mutableStateOf(false) }
        var guestPhoneInput by remember { mutableStateOf("") }
        val showWrapUpAlert = isPartyWrappingUpSoon || phase == PartyPhase.WRAPPING_UP

        AlertDialog(
            onDismissRequest = { showWalkUpDialog = false },
            title = {
                Text(
                    text = if (isSpeechMode) s.billboardWalkUpSpeechTab else s.requestSongTitle,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = !isSpeechMode,
                            onClick = { isSpeechMode = false },
                            label = { Text(s.billboardWalkUpSongTab, maxLines = 1) },
                            leadingIcon = {
                                Icon(Icons.Rounded.LibraryMusic, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = isSpeechMode,
                            onClick = { isSpeechMode = true },
                            label = { Text(s.billboardWalkUpSpeechTab, maxLines = 1) },
                            leadingIcon = {
                                Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (showWrapUpAlert) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFFFB300).copy(alpha = 0.2f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = Color(0xFFE65100),
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (phase == PartyPhase.WRAPPING_UP || (partyEndsInMinutes != null && partyEndsInMinutes <= 5)) {
                                        s.billboardWrapUpFinalBanner
                                    } else {
                                        s.billboardWrapUpSoonBanner(partyEndsInMinutes ?: 15)
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFFE65100)
                                )
                            }
                        }
                    }

                    Text(
                        text = if (isSpeechMode) s.shareWordsDialogDesc else s.requestDialogDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val duplicateCollision = remember(guestName, hostSettings.confirmedGuests) {
                        val trimmed = guestName.trim()
                        if (trimmed.isNotBlank() && hostSettings.confirmedGuests.any { it.substringBefore("(").trim().equals(trimmed, ignoreCase = true) }) {
                            com.example.dj_ms.sms.GuestNameHelper.generateFunNickname(trimmed, hostSettings.confirmedGuests)
                        } else {
                            null
                        }
                    }

                    if (duplicateCollision != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.EmojiPeople, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(20.dp))
                                Column {
                                    Text(
                                        text = if (isDanish) "Der er allerede en '${guestName.trim()}' til festen! 👯" else "There is already a '${guestName.trim()}' at the party! 👯",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                    Text(
                                        text = if (isDanish) "DJ-MS anbefaler kaldenavnet: '$duplicateCollision' (eller skriv dit eget unike navn)." else "DJ-MS suggests nickname: '$duplicateCollision' (or type your own custom name).",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = guestName,
                        onValueChange = { guestName = it },
                        label = { Text(s.yourNameLabel) },
                        placeholder = { Text(if (isDanish) "f.eks. Emil" else "e.g. Sarah") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = guestPhoneInput,
                        onValueChange = { guestPhoneInput = it },
                        label = { Text(if (isDanish) "Tlf.nr. (valgfri — modtag SMS-kvittering)" else "Phone nr. (optional — receive SMS receipt)") },
                        placeholder = { Text(if (isDanish) "f.eks. 12345678" else "e.g. +4512345678") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (!isSpeechMode) {
                        OutlinedTextField(
                            value = songInput,
                            onValueChange = { songInput = it },
                            label = { Text(s.songNameLabel) },
                            placeholder = { Text("e.g. Flowers - Miley Cyrus") },
                            singleLine = true,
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
                                                val cleanName = guestName.trim().ifBlank { if (isDanish) "Gæst" else "Party Guest" }
                                                val cleanPhone = guestPhoneInput.trim()
                                                val display = if (cleanPhone.isNotBlank()) "$cleanName ($cleanPhone)" else cleanName
                                                val key = if (cleanPhone.isNotBlank()) cleanPhone else "$BILLBOARD_KIOSK_PREFIX${cleanName.lowercase(Locale.ROOT)}"
                                                onSubmitGuestWish(key, display, if (isDanish) "JA" else "YES")
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(s.yes)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                val cleanName = guestName.trim().ifBlank { if (isDanish) "Gæst" else "Party Guest" }
                                                val cleanPhone = guestPhoneInput.trim()
                                                val display = if (cleanPhone.isNotBlank()) "$cleanName ($cleanPhone)" else cleanName
                                                val key = if (cleanPhone.isNotBlank()) cleanPhone else "$BILLBOARD_KIOSK_PREFIX${cleanName.lowercase(Locale.ROOT)}"
                                                onSubmitGuestWish(key, display, if (isDanish) "NEJ" else "NO")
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
                if (isSpeechMode) {
                    Button(
                        onClick = {
                            val cleanName = guestName.trim().ifBlank { if (isDanish) "Gæst" else "Party Guest" }
                            val cleanPhone = guestPhoneInput.trim()
                            val display = if (cleanPhone.isNotBlank()) "$cleanName ($cleanPhone)" else cleanName
                            val key = if (cleanPhone.isNotBlank()) cleanPhone else "$BILLBOARD_KIOSK_PREFIX${cleanName.lowercase(Locale.ROOT)}"
                            lastSubmittedKey = key
                            onSubmitGuestWish(key, display, if (isDanish) "TAL" else "SPEAK")
                        },
                        enabled = guestName.isNotBlank()
                    ) {
                        Text(s.billboardWalkUpSpeechBtn)
                    }
                } else {
                    Button(
                        onClick = {
                            val trimmedSong = songInput.trim()
                            if (trimmedSong.isNotBlank()) {
                                val cleanName = guestName.trim().ifBlank { if (isDanish) "Gæst" else "Party Guest" }
                                val cleanPhone = guestPhoneInput.trim()
                                val display = if (cleanPhone.isNotBlank()) "$cleanName ($cleanPhone)" else cleanName
                                val key = if (cleanPhone.isNotBlank()) cleanPhone else "$BILLBOARD_KIOSK_PREFIX${cleanName.lowercase(Locale.ROOT)}"
                                val hasExplicitCmd = trimmedSong.startsWith("spil ", ignoreCase = true) ||
                                    trimmedSong.startsWith("play ", ignoreCase = true) ||
                                    trimmedSong.startsWith("ønsk ", ignoreCase = true) ||
                                    trimmedSong.startsWith("queue ", ignoreCase = true) ||
                                    trimmedSong.startsWith("hilsen ", ignoreCase = true) ||
                                    trimmedSong.startsWith("shoutout ", ignoreCase = true)
                                val formattedCommand = if (hasExplicitCmd) {
                                    trimmedSong
                                } else {
                                    val prefix = if (isDanish) "SPIL" else "PLAY"
                                    "$prefix $trimmedSong"
                                }
                                lastSubmittedKey = key
                                onSubmitGuestWish(key, display, formattedCommand)
                                songInput = ""
                            }
                        },
                        enabled = songInput.isNotBlank()
                    ) {
                        Text(s.thisIsMyRequest)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showWalkUpDialog = false }) {
                    Text(s.close)
                }
            }
        )
    }

    // Dedicated Bar / Fridge Self-Serve Order Dialog (unlimited time, pauses slideshow)
    if (showBarDialog) {
        val isDanish = appLanguage == GuestLanguage.DANISH
        var barDialogMode by remember { mutableIntStateOf(0) }
        var barOrderQuantity by remember { mutableIntStateOf(1) }
        var barContributionName by remember { mutableStateOf("") }
        var barContributionQty by remember { mutableIntStateOf(6) }

        AlertDialog(
            onDismissRequest = { showBarDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.LocalBar,
                    contentDescription = null,
                    tint = Color(0xFFFFB300),
                    modifier = Modifier.size(32.dp)
                )
            },
            title = {
                Text(
                    text = if (isDanish) "🍹 ${hostSettings.barName.ifBlank { "Bar & Køleskab" }}" else "🍹 ${hostSettings.barName.ifBlank { "Bar & Refreshments" }}",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = barDialogMode == 0,
                            onClick = { barDialogMode = 0 },
                            label = { Text(if (isDanish) "🍹 Hent drikkevare" else "🍹 Take Drink", maxLines = 1) },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = barDialogMode == 1,
                            onClick = { barDialogMode = 1 },
                            label = { Text(if (isDanish) "🎁 Bidrag til baren" else "🎁 Contribute Drinks", maxLines = 1) },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (barDialogMode == 0) {
                        Text(
                            text = if (isDanish) {
                                "Vælg den drikkevare du vil hente i køleskabet, og vælg dit navn nedenfor."
                            } else {
                                "Select the drink you want to grab from the fridge, and pick your name below."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            hostSettings.barItems.forEach { item ->
                                val isSoldOut = item.stockCount != null && item.stockCount <= 0
                                val isSelected = selectedBarItem?.id == item.id
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else if (isSoldOut) Color(0xFF3E1010).copy(alpha = 0.5f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                                    border = BorderStroke(1.5.dp, if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = !isSoldOut) { selectedBarItem = item }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.name,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                            )
                                            val stockInfo = item.stockCount?.let { if (it <= 0) "⚠️ UDSELT" else "📦 $it stk. tilbage" } ?: "🍹 Fri bar"
                                            Text(
                                                text = stockInfo,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (isSoldOut) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        RadioButton(
                                            selected = isSelected,
                                            onClick = { if (!isSoldOut) selectedBarItem = item },
                                            enabled = !isSoldOut
                                        )
                                    }
                                }
                            }
                        }

                        if (selectedBarItem != null) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = if (isDanish) "Antal du henter:" else "Quantity to take:",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        IconButton(
                                            onClick = { if (barOrderQuantity > 1) barOrderQuantity-- },
                                            enabled = barOrderQuantity > 1
                                        ) {
                                            Icon(Icons.Rounded.RemoveCircleOutline, contentDescription = "Decrease", modifier = Modifier.size(28.dp))
                                        }
                                        Text(
                                            text = "$barOrderQuantity stk.",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                        )
                                        IconButton(
                                            onClick = {
                                                val maxAvail = selectedBarItem?.stockCount
                                                if (maxAvail == null || barOrderQuantity < maxAvail) {
                                                    barOrderQuantity++
                                                }
                                            }
                                        ) {
                                            Icon(Icons.Rounded.AddCircleOutline, contentDescription = "Increase", modifier = Modifier.size(28.dp))
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // Contribution Mode
                        Text(
                            text = if (isDanish) {
                                "Har du taget dine egne drikkevarer med, som alle frit må tage af? Tilføj dem her, så baren holdes fyldt!"
                            } else {
                                "Brought your own drinks to share? Add them here so everyone can enjoy!"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        OutlinedTextField(
                            value = barContributionName,
                            onValueChange = { barContributionName = it },
                            label = { Text(if (isDanish) "Hvad lægger du i køleskabet?" else "What are you adding to the fridge?") },
                            placeholder = { Text(if (isDanish) "f.eks. Grøn Tuborg, Fanta, Cider" else "e.g. Tuborg Beer, Fanta, Cider") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (isDanish) "Antal du lægger i:" else "Quantity added:",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    IconButton(
                                        onClick = { if (barContributionQty > 1) barContributionQty-- },
                                        enabled = barContributionQty > 1
                                    ) {
                                        Icon(Icons.Rounded.RemoveCircleOutline, contentDescription = "Decrease", modifier = Modifier.size(28.dp))
                                    }
                                    Text(
                                        text = "$barContributionQty stk.",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                    IconButton(
                                        onClick = { barContributionQty++ }
                                    ) {
                                        Icon(Icons.Rounded.AddCircleOutline, contentDescription = "Increase", modifier = Modifier.size(28.dp))
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    Text(
                        text = if (isDanish) "👤 Vælg dit navn (Gæsteliste):" else "👤 Select your name (Guest List):",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )

                    var selectedBarProfileName by remember { mutableStateOf<String?>(null) }

                    if (hostSettings.confirmedGuests.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            hostSettings.confirmedGuests.forEach { guest ->
                                val cleanName = guest.substringBefore("(").trim()
                                val profilePhone = Regex("\\((.*?)\\)").find(guest)?.groupValues?.get(1)?.trim().orEmpty()
                                val isSelected = selectedBarProfileName == cleanName && barGuestName == cleanName
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        selectedBarProfileName = cleanName
                                        barGuestName = cleanName
                                        if (profilePhone.isNotBlank()) {
                                            barGuestPhone = profilePhone
                                        }
                                    },
                                    label = { Text(cleanName, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)) },
                                    leadingIcon = {
                                        if (isSelected) Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                    }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = barGuestName,
                        onValueChange = {
                            barGuestName = it
                            if (selectedBarProfileName != null && it != selectedBarProfileName) {
                                selectedBarProfileName = null
                            }
                        },
                        label = { Text(if (isDanish) "Deltagernavn (eller skriv nyt)" else "Participant name (or type new)") },
                        placeholder = { Text(if (isDanish) "f.eks. Sara" else "e.g. Sarah") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    val barDuplicateCollision = remember(barGuestName, selectedBarProfileName, hostSettings.confirmedGuests) {
                        val trimmed = barGuestName.trim()
                        val isOwnSelectedProfile = selectedBarProfileName != null &&
                            trimmed.equals(selectedBarProfileName, ignoreCase = true)
                        if (!isOwnSelectedProfile && trimmed.isNotBlank() && hostSettings.confirmedGuests.any { it.substringBefore("(").trim().equals(trimmed, ignoreCase = true) }) {
                            com.example.dj_ms.sms.GuestNameHelper.generateFunNickname(trimmed, hostSettings.confirmedGuests)
                        } else {
                            null
                        }
                    }

                    if (barDuplicateCollision != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.EmojiPeople, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(20.dp))
                                Column {
                                    Text(
                                        text = if (isDanish) "Der er allerede en '${barGuestName.trim()}' til festen! 👯" else "There is already a '${barGuestName.trim()}' at the party! 👯",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                    Text(
                                        text = if (isDanish) "DJ-MS anbefaler kaldenavnet: '$barDuplicateCollision' (eller skriv dit eget unike navn)." else "DJ-MS suggests nickname: '$barDuplicateCollision' (or type your own custom name).",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = barGuestPhone,
                        onValueChange = { barGuestPhone = it },
                        label = { Text(if (isDanish) "Tlf.nr. (valgfri — for SMS-kvittering)" else "Phone nr. (optional — for SMS receipt)") },
                        placeholder = { Text(if (isDanish) "f.eks. 12345678" else "e.g. +4512345678") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (latestDialogReply != null && (latestDialogReply.replyLog?.contains("køleskab") == true || latestDialogReply.replyLog?.contains("Mange tak") == true)) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF1DB954).copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, Color(0xFF1DB954)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "${latestDialogReply.replyLog} 🍹✨",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF1DB954),
                                modifier = Modifier.padding(12.dp),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            },
            confirmButton = {
                if (barDialogMode == 1) {
                    Button(
                        onClick = {
                            val item = barContributionName.trim()
                            if (item.isNotBlank()) {
                                val name = barGuestName.trim().ifBlank { if (isDanish) "Gæst" else "Guest" }
                                val phone = barGuestPhone.trim()
                                val display = if (phone.isNotBlank()) "$name ($phone)" else name
                                val key = if (phone.isNotBlank()) phone else "$BILLBOARD_KIOSK_PREFIX${name.lowercase(Locale.ROOT)}"
                                lastSubmittedKey = key
                                onSubmitGuestWish(key, display, "BAR_ADD_CONTRIBUTION:$item:$barContributionQty:$display")
                                barContributionName = ""
                            }
                        },
                        enabled = barContributionName.trim().isNotBlank()
                    ) {
                        Text(if (isDanish) "Tilføj til køleskabet 🎁" else "Add to Fridge 🎁")
                    }
                } else {
                    Button(
                        onClick = {
                            val item = selectedBarItem ?: return@Button
                            val name = barGuestName.trim().ifBlank { if (isDanish) "Gæst" else "Guest" }
                            val phone = barGuestPhone.trim()
                            val display = if (phone.isNotBlank()) "$name ($phone)" else name
                            val key = if (phone.isNotBlank()) phone else "$BILLBOARD_KIOSK_PREFIX${name.lowercase(Locale.ROOT)}"
                            lastSubmittedKey = key
                            onSubmitGuestWish(key, display, "BAR_TAKE_ITEM:${item.id}:$barOrderQuantity")
                        },
                        enabled = selectedBarItem != null && selectedBarItem?.let { it.stockCount == null || it.stockCount > 0 } == true
                    ) {
                        Text(if (isDanish) "Bekræft & Hent 🍹" else "Confirm & Collect 🍹")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showBarDialog = false }) {
                    Text(s.close)
                }
            }
        )
    }
}

// =============================================================================
// SLIDE 1: NOW PLAYING (Cinema Hero)
// =============================================================================
@Composable
private fun SlideNowPlaying(
    currentTrack: QueueTrack?,
    phase: PartyPhase?,
    isDucked: Boolean,
    accentColor: Color,
    ambientScale: Float,
    isWide: Boolean,
    isCompactHeight: Boolean,
    s: DjStrings,
    dinnerStart: String,
    dinnerEnd: String,
    dinnerRemainingSeconds: Long?,
    wrapUpRemainingSeconds: Long?
) {
    val cardPad = if (isCompactHeight) 22.dp else if (isWide) 32.dp else 24.dp
    val artSize = if (isCompactHeight) 146 else if (isWide) 182 else 152

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = Color.White.copy(alpha = 0.06f),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.2.dp, accentColor.copy(alpha = 0.42f), RoundedCornerShape(28.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(cardPad),
            verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 14.dp else 22.dp)
        ) {
            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(26.dp)
                ) {
                    NowPlayingArt(
                        albumArtUrl = currentTrack?.albumArtUrl,
                        accentColor = accentColor,
                        ambientScale = ambientScale,
                        sizeDp = artSize
                    )
                    NowPlayingInfoColumn(
                        currentTrack = currentTrack,
                        isDucked = isDucked,
                        accentColor = accentColor,
                        s = s,
                        centered = false,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    NowPlayingArt(
                        albumArtUrl = currentTrack?.albumArtUrl,
                        accentColor = accentColor,
                        ambientScale = ambientScale,
                        sizeDp = artSize
                    )
                    NowPlayingInfoColumn(
                        currentTrack = currentTrack,
                        isDucked = isDucked,
                        accentColor = accentColor,
                        s = s,
                        centered = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (phase == PartyPhase.DINNER_HOUR) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFFFB300).copy(alpha = 0.16f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = if (isCompactHeight) 10.dp else 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Restaurant, contentDescription = null, tint = Color(0xFFFFD54F), modifier = Modifier.size(24.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = s.dinnerHourCardTitle,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (dinnerStart.isNotBlank() && dinnerEnd.isNotBlank()) {
                                    Text(
                                        text = "$dinnerStart – $dinnerEnd",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color(0xFFFFD54F)
                                    )
                                }
                            }
                        }
                        Text(
                            text = formatBoardCountdown(dinnerRemainingSeconds),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black),
                            color = Color(0xFFFFD54F)
                        )
                    }
                }
            } else if (phase == PartyPhase.WRAPPING_UP) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF9C27B0).copy(alpha = 0.24f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = if (isCompactHeight) 10.dp else 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Nightlight, contentDescription = null, tint = Color(0xFFFFD54F), modifier = Modifier.size(24.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = s.wrapUpCardTitle,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = formatBoardCountdown(wrapUpRemainingSeconds),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black),
                            color = Color(0xFFFFD54F)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NowPlayingArt(
    albumArtUrl: String?,
    accentColor: Color,
    ambientScale: Float,
    sizeDp: Int
) {
    Box(contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size((sizeDp + 22).dp)
                .scale(ambientScale)
                .clip(RoundedCornerShape(32.dp))
                .background(accentColor.copy(alpha = 0.22f))
        )
        Box(
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(
                    Brush.linearGradient(listOf(Color(0xFF7C4DFF), Color(0xFFFF2E93)))
                ),
            contentAlignment = Alignment.Center
        ) {
            if (!albumArtUrl.isNullOrBlank()) {
                AsyncImage(
                    model = albumArtUrl,
                    contentDescription = "Album art",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size((sizeDp / 2).dp)
                )
            }
        }
    }
}

@Composable
private fun NowPlayingInfoColumn(
    currentTrack: QueueTrack?,
    isDucked: Boolean,
    accentColor: Color,
    s: DjStrings,
    centered: Boolean,
    modifier: Modifier = Modifier
) {
    val alignment = if (centered) Alignment.CenterHorizontally else Alignment.Start
    val textAlign = if (centered) TextAlign.Center else TextAlign.Start

    Column(
        modifier = modifier,
        horizontalAlignment = alignment,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = if (isDucked) s.nowPlayingFaded else s.nowPlayingSpotify,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.8.sp
            ),
            color = accentColor,
            textAlign = textAlign
        )
        Text(
            text = currentTrack?.title ?: s.waitingForTrack,
            style = MaterialTheme.typography.displaySmall.copy(
                fontWeight = FontWeight.Black,
                lineHeight = 44.sp
            ),
            color = Color.White,
            textAlign = textAlign,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = currentTrack?.artist ?: s.pressPlayInSpotify,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Medium),
            color = Color.White.copy(alpha = 0.8f),
            textAlign = textAlign,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (!currentTrack?.requestedBy.isNullOrBlank() && currentTrack.requestedBy != "Spotify") {
            Surface(
                shape = RoundedCornerShape(50),
                color = accentColor.copy(alpha = 0.24f)
            ) {
                Text(
                    text = "★ ${currentTrack.requestedBy}",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
            }
        }
    }
}

// =============================================================================
// SLIDE 2: TOP 3 COMING UP NEXT
// =============================================================================
@Composable
private fun SlideTop3UpNext(
    queue: List<QueueTrack>,
    earlyRequests: List<EarlySongRequest>,
    phase: PartyPhase?,
    accentColor: Color,
    isWide: Boolean,
    isCompactHeight: Boolean,
    s: DjStrings
) {
    val showEarly = (phase == null || phase == PartyPhase.DINNER_HOUR) && earlyRequests.isNotEmpty()
    val displayTracks = if (showEarly) earlyRequests.map { it.track } else queue
    val cardPad = if (isCompactHeight) 22.dp else 28.dp

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = Color.White.copy(alpha = 0.06f),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.2.dp, accentColor.copy(alpha = 0.4f), RoundedCornerShape(28.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(cardPad),
            verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 14.dp else 18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(30.dp)
                    )
                    Text(
                        text = if (showEarly) s.earlyWishesWaitingBanner(earlyRequests.size) else s.billboardTop3UpNext,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black),
                        color = Color.White
                    )
                }
                if (displayTracks.size > 3) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = accentColor.copy(alpha = 0.22f)
                    ) {
                        Text(
                            text = s.billboardMoreInQueue(displayTracks.size - 3),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                }
            }

            if (displayTracks.isEmpty()) {
                Text(
                    text = s.billboardUpNextEmpty,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium),
                    color = Color.White.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp)
                )
            } else if (isWide) {
                // Sleek 3-column podium in landscape -> zero scrolling!
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    displayTracks.take(3).forEachIndexed { idx, track ->
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = Color.White.copy(alpha = if (idx == 0) 0.12f else 0.06f),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .then(
                                    if (idx == 0) {
                                        Modifier.border(1.2.dp, accentColor.copy(alpha = 0.55f), RoundedCornerShape(22.dp))
                                    } else {
                                        Modifier.border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(22.dp))
                                    }
                                )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = accentColor.copy(alpha = if (idx == 0) 0.35f else 0.2f),
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "#${idx + 1}",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                            color = Color.White
                                        )
                                    }
                                }
                                Text(
                                    text = track.title,
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color.White,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = track.artist,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = Color.White.copy(alpha = 0.78f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (track.requestedBy.isNotBlank() && track.requestedBy != "Spotify") {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = accentColor.copy(alpha = 0.22f)
                                    ) {
                                        Text(
                                            text = "★ ${track.requestedBy}",
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                displayTracks.take(3).forEachIndexed { idx, track ->
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.White.copy(alpha = if (idx == 0) 0.11f else 0.06f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (idx == 0) {
                                    Modifier.border(1.dp, accentColor.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                                } else {
                                    Modifier
                                }
                            )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = accentColor.copy(alpha = if (idx == 0) 0.35f else 0.2f),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "#${idx + 1}",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                        color = Color.White
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = track.title,
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = buildString {
                                        append(track.artist)
                                        if (track.requestedBy.isNotBlank() && track.requestedBy != "Spotify") {
                                            append("  •  ★ ${track.requestedBy}")
                                        }
                                    },
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = Color.White.copy(alpha = 0.78f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// =============================================================================
// SLIDE 3: MENU TONIGHT
// =============================================================================
@Composable
private fun SlideMenuTonight(
    menuText: String,
    isWide: Boolean,
    isCompactHeight: Boolean,
    s: DjStrings
) {
    val menuLines = remember(menuText) {
        menuText.lines()
            .map { it.trim().trimStart('•', '-', '*').trim() }
            .filter { it.isNotBlank() }
    }
    val cardPad = if (isCompactHeight) 22.dp else 28.dp

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = Color(0xFFFFB300).copy(alpha = 0.10f),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.2.dp, Color(0xFFFFB300).copy(alpha = 0.45f), RoundedCornerShape(28.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(cardPad),
            verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 14.dp else 18.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.RestaurantMenu,
                    contentDescription = null,
                    tint = Color(0xFFFFD54F),
                    modifier = Modifier.size(30.dp)
                )
                Text(
                    text = s.billboardMenuTitle,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black),
                    color = Color.White
                )
            }

            if (menuLines.isEmpty()) {
                Text(
                    text = s.billboardMenuEmpty,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp)
                )
            } else if (isWide && menuLines.size >= 2) {
                val cols = if (menuLines.size >= 5) 3 else 2
                val rows = menuLines.take(6).chunked(cols)
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    rows.forEach { rowItems ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowItems.forEach { line ->
                                MenuItemTile(
                                    line = line,
                                    isCompact = isCompactHeight,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                            }
                            repeat(cols - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    menuLines.take(6).forEach { line ->
                        MenuItemTile(line = line, isCompact = isCompactHeight, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuItemTile(
    line: String,
    isCompact: Boolean,
    modifier: Modifier = Modifier
) {
    val colonIdx = line.indexOf(':')
    val hasCourseLabel = colonIdx in 1..24 && colonIdx < line.lastIndex

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = 0.07f),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = if (isCompact) 12.dp else 15.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = Color(0xFFFFD54F),
                modifier = Modifier.size(9.dp)
            ) {}
            if (hasCourseLabel) {
                val course = line.substring(0, colonIdx).trim()
                val dish = line.substring(colonIdx + 1).trim()
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = course.uppercase(Locale.ROOT),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.1.sp
                        ),
                        color = Color(0xFFFFD54F),
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = dish,
                        style = (if (isCompact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge)
                            .copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                Text(
                    text = line,
                    style = (if (isCompact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge)
                        .copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

// =============================================================================
// SLIDE 4: SPEECHES & SCHEDULE FOR OUR EVENT
// =============================================================================
@Composable
private fun SlideEventSchedule(
    dinnerEnabled: Boolean,
    dinnerStart: String,
    dinnerEnd: String,
    partyStart: String,
    partyEnd: String,
    phase: PartyPhase?,
    scheduledSpeechesText: String,
    activeSpeaker: ActiveSpeaker?,
    messages: List<GuestMessage>,
    partyEndsInMinutes: Int?,
    isPartyWrappingUpSoon: Boolean,
    isWide: Boolean,
    isCompactHeight: Boolean,
    s: DjStrings
) {
    val plannedSpeeches = remember(scheduledSpeechesText) {
        scheduledSpeechesText.lines()
            .map { it.trim().trimStart('•', '-', '*').trim() }
            .filter { it.isNotBlank() }
    }
    val guestSpeechHistory = remember(messages) {
        messages.filter { it.command.type == GuestCommandType.SPEAK }.take(3)
    }

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = Color.White.copy(alpha = 0.06f),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.2.dp, Color(0xFFB388FF).copy(alpha = 0.42f), RoundedCornerShape(28.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (isCompactHeight) 20.dp else 26.dp),
            verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 12.dp else 16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Event,
                    contentDescription = null,
                    tint = Color(0xFFFFD54F),
                    modifier = Modifier.size(30.dp)
                )
                Text(
                    text = s.billboardScheduleTitle,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black),
                    color = Color.White
                )
            }

            if (isPartyWrappingUpSoon) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFFFB300).copy(alpha = 0.22f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color(0xFFFFB300).copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = Color(0xFFFFD54F),
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = if (phase == PartyPhase.WRAPPING_UP || (partyEndsInMinutes != null && partyEndsInMinutes <= 5)) {
                                s.billboardWrapUpFinalBanner
                            } else {
                                s.billboardWrapUpSoonBanner(partyEndsInMinutes ?: 15)
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color(0xFFFFF8E1),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (isWide) {
                // Two-column layout in landscape: Timeline on Left, Speeches on Right -> ZERO scrolling!
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(0.45f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (dinnerEnabled) {
                            CompactScheduleRow(
                                icon = Icons.Rounded.Restaurant,
                                label = s.billboardScheduleDinner,
                                timeText = "$dinnerStart – $dinnerEnd",
                                dotColor = Color(0xFFFFB300),
                                isActive = phase == PartyPhase.DINNER_HOUR
                            )
                        }
                        CompactScheduleRow(
                            icon = Icons.Rounded.Celebration,
                            label = s.billboardSchedulePartyStarts,
                            timeText = partyStart,
                            dotColor = Color(0xFF1DB954),
                            isActive = phase == PartyPhase.PARTY_LIVE
                        )
                        CompactScheduleRow(
                            icon = Icons.Rounded.Nightlight,
                            label = s.billboardSchedulePartyEnds,
                            timeText = partyEnd,
                            dotColor = Color(0xFFCE93D8),
                            isActive = phase == PartyPhase.WRAPPING_UP
                        )
                    }

                    SpeechesSchedulePanel(
                        plannedSpeeches = plannedSpeeches,
                        activeSpeaker = activeSpeaker,
                        guestSpeechHistory = guestSpeechHistory,
                        maxPlanned = 4,
                        s = s,
                        modifier = Modifier
                            .weight(0.55f)
                            .fillMaxHeight()
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (dinnerEnabled) {
                        CompactScheduleRow(
                            icon = Icons.Rounded.Restaurant,
                            label = s.billboardScheduleDinner,
                            timeText = "$dinnerStart – $dinnerEnd",
                            dotColor = Color(0xFFFFB300),
                            isActive = phase == PartyPhase.DINNER_HOUR
                        )
                    }
                    CompactScheduleRow(
                        icon = Icons.Rounded.Celebration,
                        label = s.billboardSchedulePartyStarts,
                        timeText = partyStart,
                        dotColor = Color(0xFF1DB954),
                        isActive = phase == PartyPhase.PARTY_LIVE
                    )
                    CompactScheduleRow(
                        icon = Icons.Rounded.Nightlight,
                        label = s.billboardSchedulePartyEnds,
                        timeText = partyEnd,
                        dotColor = Color(0xFFCE93D8),
                        isActive = phase == PartyPhase.WRAPPING_UP
                    )
                    SpeechesSchedulePanel(
                        plannedSpeeches = plannedSpeeches,
                        activeSpeaker = activeSpeaker,
                        guestSpeechHistory = guestSpeechHistory,
                        maxPlanned = 4,
                        s = s,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactScheduleRow(
    icon: ImageVector,
    label: String,
    timeText: String,
    dotColor: Color,
    isActive: Boolean
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (isActive) dotColor.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f),
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isActive) {
                    Modifier.border(1.5.dp, dotColor, RoundedCornerShape(18.dp))
                } else {
                    Modifier.border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(18.dp))
                }
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = CircleShape,
                    color = dotColor.copy(alpha = 0.24f),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = dotColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = timeText,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                color = if (isActive) Color(0xFFFFD54F) else Color.White.copy(alpha = 0.92f)
            )
        }
    }
}

@Composable
private fun SpeechesSchedulePanel(
    plannedSpeeches: List<String>,
    activeSpeaker: ActiveSpeaker?,
    guestSpeechHistory: List<GuestMessage>,
    maxPlanned: Int,
    s: DjStrings,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.White.copy(alpha = 0.06f),
        modifier = modifier.border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(20.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Mic,
                    contentDescription = null,
                    tint = Color(0xFFFF80AB),
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = s.billboardSpeechesSectionTitle,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.White
                )
            }

            if (activeSpeaker != null) {
                SpeechScheduleRow(
                    label = activeSpeaker.guestName,
                    badgeText = s.billboardSpeakingNowBadge,
                    badgeColor = Color(0xFFFF2E93)
                )
            }

            plannedSpeeches.take(maxPlanned).forEach { entry ->
                SpeechScheduleRow(
                    label = entry,
                    badgeText = s.billboardSpeechScheduledBadge,
                    badgeColor = Color(0xFFB388FF)
                )
            }

            guestSpeechHistory
                .filter { msg -> activeSpeaker == null || msg.guestName != activeSpeaker.guestName }
                .take(2)
                .forEach { msg ->
                    SpeechScheduleRow(
                        label = msg.guestName,
                        badgeText = if (msg.status == RequestStatus.SPEAKING) {
                            s.billboardSpeakingNowBadge
                        } else {
                            s.billboardSpeechDoneBadge
                        },
                        badgeColor = Color(0xFF1DB954)
                    )
                }

            if (activeSpeaker == null && plannedSpeeches.isEmpty() && guestSpeechHistory.isEmpty()) {
                Text(
                    text = s.billboardSpeechesEmpty,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.72f),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SpeechScheduleRow(
    label: String,
    badgeText: String,
    badgeColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
            color = Color.White,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.width(8.dp))
        Surface(
            shape = RoundedCornerShape(50),
            color = badgeColor.copy(alpha = 0.28f)
        ) {
            Text(
                text = badgeText,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = Color.White
            )
        }
    }
}

// =============================================================================
// SLIDE 5: TEXT YOUR SONG REQUEST / WALK-UP WISH
// =============================================================================
@Composable
private fun SlideTextToRequest(
    phoneNumber: String,
    showHostNumber: Boolean,
    allowWalkUpWishes: Boolean,
    accentColor: Color,
    isCompactHeight: Boolean,
    s: DjStrings,
    onWalkUpTap: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.5.dp, accentColor.copy(alpha = 0.55f), RoundedCornerShape(28.dp))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(listOf(Color(0xFF231347), Color(0xFF3E1042)))
                )
                .padding(if (isCompactHeight) 24.dp else 34.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 12.dp else 18.dp)
            ) {
                if (showHostNumber) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color(0xFF1DB954).copy(alpha = 0.25f),
                        border = BorderStroke(1.dp, Color(0xFF1DB954).copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.LibraryMusic, contentDescription = null, tint = Color(0xFF1DB954), modifier = Modifier.size(20.dp))
                            Text(
                                text = s.billboardSlideRequests,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Message,
                            contentDescription = null,
                            tint = Color(0xFFFF80AB),
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = s.billboardTextToRequest,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black),
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                    }

                    if (phoneNumber.isNotBlank()) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = s.mitNummerLabel,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color.White.copy(alpha = 0.85f),
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = phoneNumber,
                                style = (if (isCompactHeight) MaterialTheme.typography.displaySmall else MaterialTheme.typography.displayMedium).copy(
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.5.sp
                                ),
                                color = Color(0xFFFFD54F),
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    Text(
                        text = "${s.billboardCmdSong}  •  TAL / SPEAK  •  HILSEN / SHOUTOUT",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White.copy(alpha = 0.85f),
                        textAlign = TextAlign.Center
                    )
                }

                if (allowWalkUpWishes && !showHostNumber) {
                    Button(
                        onClick = onWalkUpTap,
                        modifier = Modifier
                            .widthIn(min = 260.dp, max = 460.dp)
                            .fillMaxWidth()
                            .height(if (isCompactHeight) 52.dp else 60.dp),
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF1DB954),
                            contentColor = Color.White
                        )
                    ) {
                        Icon(Icons.Rounded.LibraryMusic, contentDescription = null, modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = s.billboardWalkUpCta,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                        )
                    }
                }
            }
        }
    }
}

// =============================================================================
// SLIDE 6: LATEST SHOUTOUT
// =============================================================================
@Composable
private fun SlideLatestShoutout(
    guestName: String,
    message: String,
    isCompactHeight: Boolean,
    s: DjStrings
) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = Color(0xFFFF2E93).copy(alpha = 0.14f),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.2.dp, Color(0xFFFF80AB).copy(alpha = 0.55f), RoundedCornerShape(28.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (isCompactHeight) 26.dp else 38.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Campaign,
                contentDescription = null,
                tint = Color(0xFFFF80AB),
                modifier = Modifier.size(if (isCompactHeight) 36.dp else 44.dp)
            )
            Text(
                text = "${s.billboardLatestShoutout} • $guestName",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.4.sp
                ),
                color = Color(0xFFFF80AB)
            )
            Text(
                text = "\"$message\"",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// =============================================================================
// BOTTOM SLIDE DOCK PILL WITH PROGRESS FILL
// =============================================================================
@Composable
private fun SlideDockPill(
    label: String,
    icon: ImageVector,
    isActive: Boolean,
    progress: Float,
    accentColor: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (isActive) accentColor.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.05f),
        modifier = Modifier
            .then(
                if (isActive) {
                    Modifier.border(1.dp, accentColor.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                } else {
                    Modifier
                }
            )
    ) {
        Column(
            modifier = Modifier.width(IntrinsicSize.Max)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isActive) accentColor else Color.White.copy(alpha = 0.65f),
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.Medium
                    ),
                    color = if (isActive) Color.White else Color.White.copy(alpha = 0.72f),
                    maxLines = 1
                )
            }
            if (isActive) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(Color.White.copy(alpha = 0.12f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(progress.coerceIn(0f, 1f))
                            .background(accentColor)
                    )
                }
            }
        }
    }
}

private fun slideLabel(slide: BillboardSlide, s: DjStrings): String = when (slide) {
    NOW_PLAYING -> s.billboardSlideNowPlaying
    TOP_3_UP_NEXT -> s.billboardSlideTop3
    MENU_TONIGHT -> s.billboardSlideMenu
    EVENT_SCHEDULE -> s.billboardSlideSchedule
    BAR_MENU -> s.billboardSlideBar
    VENUE_RULES -> "Praktisk Info & Toilet"
    TEXT_TO_REQUEST -> s.billboardSlideRequests
    LATEST_SHOUTOUT -> s.billboardSlideShoutout
    ATTENTION_SMS_REQUEST -> if (s.billboardQuickWishCta.isNotBlank()) s.billboardQuickWishCta else "Ønsk på tablet"
    DRINK_TOAST_REMINDER -> "Snacks og drikke"
    GOODBEY_RECAP -> "Tak for i aften"
}

private fun slideIcon(slide: BillboardSlide): ImageVector = when (slide) {
    NOW_PLAYING -> Icons.Rounded.MusicNote
    TOP_3_UP_NEXT -> Icons.AutoMirrored.Rounded.QueueMusic
    MENU_TONIGHT -> Icons.Rounded.RestaurantMenu
    EVENT_SCHEDULE -> Icons.Rounded.Event
    BAR_MENU -> Icons.Rounded.LocalBar
    VENUE_RULES -> Icons.Rounded.Info
    TEXT_TO_REQUEST -> Icons.AutoMirrored.Rounded.Message
    LATEST_SHOUTOUT -> Icons.Rounded.Campaign
    ATTENTION_SMS_REQUEST -> Icons.AutoMirrored.Rounded.Message
    DRINK_TOAST_REMINDER -> Icons.Rounded.LocalBar
    GOODBEY_RECAP -> Icons.Rounded.Celebration
}

@Composable
private fun SlideAttentionSmsRequest(
    phoneNumber: String,
    accentColor: Color,
    isCompactHeight: Boolean,
    s: DjStrings,
    allowWalkUpWishes: Boolean = false,
    onWalkUpTap: () -> Unit = {}
) {
    val infiniteTransition = rememberInfiniteTransition(label = "smsPulse")
    val scale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = RoundedCornerShape(32.dp),
            color = Color.Black,
            tonalElevation = 16.dp,
            shadowElevation = 24.dp,
            border = BorderStroke(2.dp, Color.White.copy(alpha = 0.4f)),
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .scale(scale)
        ) {
            Column(
                modifier = Modifier.padding(if (isCompactHeight) 28.dp else 40.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .background(accentColor.copy(alpha = 0.25f), shape = CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Message,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(40.dp)
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = s.billboardAttentionSmsTitle,
                    style = androidx.compose.ui.text.TextStyle(
                        fontFamily = androidx.compose.ui.text.font.FontFamily.SansSerif,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                        fontSize = 22.sp,
                        color = Color.White,
                        letterSpacing = 1.2.sp
                    ),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = if (phoneNumber.isNotBlank()) {
                        s.billboardAttentionSmsSubPhone(phoneNumber)
                    } else {
                        s.billboardAttentionSmsSubTouch
                    },
                    style = androidx.compose.ui.text.TextStyle(
                        fontFamily = androidx.compose.ui.text.font.FontFamily.SansSerif,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                        fontSize = 18.sp,
                        color = Color.White,
                        lineHeight = 26.sp
                    ),
                    textAlign = TextAlign.Center
                )

                if (allowWalkUpWishes) {
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(
                        onClick = onWalkUpTap,
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF1DB954),
                            contentColor = Color.White
                        ),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp),
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(imageVector = Icons.Rounded.TouchApp, contentDescription = null, modifier = Modifier.size(22.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = if (s.billboardQuickWishCta.isNotBlank()) "✨ ${s.billboardQuickWishCta.uppercase()} ✨" else "✨ TRYK HER FOR AT ØNSKE SANG ✨",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Black,
                                    color = Color.White
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SlideDrinkToastReminder(
    accentColor: Color,
    isCompactHeight: Boolean,
    s: DjStrings
) {
    val infiniteTransition = rememberInfiniteTransition(label = "toastPulse")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = RoundedCornerShape(32.dp),
            color = Color(0xFF1D150C).copy(alpha = 0.94f),
            tonalElevation = 16.dp,
            shadowElevation = 24.dp,
            border = BorderStroke(2.dp, accentColor),
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxWidth()
                .scale(pulse)
        ) {
            Column(
                modifier = Modifier.padding(if (isCompactHeight) 28.dp else 40.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .background(accentColor.copy(alpha = 0.2f), shape = CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalBar,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(40.dp)
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = s.billboardDrinkToastTitle,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.5.sp
                    ),
                    color = accentColor,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = s.billboardDrinkToastBody,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        lineHeight = 26.sp
                    ),
                    color = Color.White.copy(alpha = 0.9f),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(24.dp))

                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFFFFB300),
                    modifier = Modifier.height(48.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 24.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = s.billboardDrinkToastCta,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color.Black
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SlideBarMenu(
    barName: String,
    appLanguage: GuestLanguage,
    s: DjStrings,
    onOpenBarDialog: (() -> Unit)? = null
) {
    val isDanish = appLanguage == GuestLanguage.DANISH
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = Color(0xFF1F1409).copy(alpha = 0.92f),
            border = BorderStroke(1.5.dp, Color(0xFFFFB300).copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 32.dp, vertical = 30.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFFFFB300).copy(alpha = 0.18f),
                    modifier = Modifier.size(68.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.LocalBar,
                            contentDescription = null,
                            tint = Color(0xFFFFB300),
                            modifier = Modifier.size(38.dp)
                        )
                    }
                }

                Text(
                    text = barName.ifBlank { s.barMenuTitle },
                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Black),
                    color = Color.White,
                    textAlign = TextAlign.Center
                )

                if (onOpenBarDialog != null) {
                    Button(
                        onClick = onOpenBarDialog,
                        shape = RoundedCornerShape(20.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFFFB300),
                            contentColor = Color.Black
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(62.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalBar,
                            contentDescription = null,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = if (isDanish) "Åbn Baren" else "Open Bar",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Black,
                                color = Color.Black
                            ),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SlidePartyOutroRecap(
    recap: com.example.dj_ms.model.PartyRecap,
    barOrdersCount: Int,
    appLanguage: GuestLanguage,
    s: DjStrings,
    onExitBillboard: () -> Unit
) {
    val isDanish = appLanguage == GuestLanguage.DANISH
    val host = recap.hostName.ifBlank { if (isDanish) "Værten" else "The Host" }
    val title = recap.partyTitle.ifBlank { "Saturday Night Vibes" }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color(0xFF0C0914)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(28.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Header Banner
            Surface(
                shape = RoundedCornerShape(32.dp),
                color = Color(0xFF1DB954).copy(alpha = 0.18f),
                border = BorderStroke(2.dp, Color(0xFF1DB954))
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 32.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (isDanish) "🎉 TAK FOR EN DEJLIG FEST! 🎉" else "🎉 THANKS FOR A WONDERFUL PARTY! 🎉",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp
                        ),
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (isDanish) "DJ-MS & $host takker for i aften — $title • God tur hjem! 🎶✨" else "DJ-MS & $host thank you for tonight — $title • Have a safe trip home! 🎶✨",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White.copy(alpha = 0.85f),
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Stats Cards
            Row(
                modifier = Modifier.widthIn(max = 1000.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.People, contentDescription = null, tint = Color(0xFF00E5FF), modifier = Modifier.size(22.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (isDanish) "Gæster & Sange" else "Guests & Songs", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = Color.White)
                        }
                        Text("${recap.uniqueGuestsCount} ${if (isDanish) "bekræftede gæster" else "guests"}", style = MaterialTheme.typography.bodyLarge, color = Color.White.copy(alpha = 0.9f))
                        Text("${recap.totalWishesCount} ${if (isDanish) "ønskede sange i køen" else "song requests"}", style = MaterialTheme.typography.bodyLarge, color = Color.White.copy(alpha = 0.9f))
                    }
                }

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = Color(0xFFFFB300), modifier = Modifier.size(22.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (isDanish) "Top Ønske-Gæst (MVP)" else "Top Requester (MVP)", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = Color.White)
                        }
                        Text(recap.topRequesterName ?: if (isDanish) "Alle gæster" else "All guests", style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold), color = Color(0xFFFFD54F))
                        Text("${recap.topRequesterCount} ${if (isDanish) "ønsker indsendt" else "requests submitted"}", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.8f))
                    }
                }

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.LocalBar, contentDescription = null, tint = Color(0xFFFF80AB), modifier = Modifier.size(22.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (isDanish) "Drikkevarer & Bar" else "Bar & Drinks", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = Color.White)
                        }
                        Text("$barOrdersCount ${if (isDanish) "drinks & sodavand hentet" else "drinks collected"}", style = MaterialTheme.typography.bodyLarge, color = Color.White.copy(alpha = 0.9f))
                        Text("${recap.shoutouts.size} ${if (isDanish) "live hilsner sendt" else "shoutouts sent"}", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.8f))
                    }
                }
            }

            // Top Requested Tracks List
            if (recap.requestedTracks.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color.White.copy(alpha = 0.05f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
                    modifier = Modifier.widthIn(max = 1000.dp).fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.QueueMusic, contentDescription = null, tint = Color(0xFF1DB954), modifier = Modifier.size(22.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = if (isDanish) "Aftenens Banger-Spilleliste 🎵" else "Tonight's Banger Playlist 🎵",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            recap.requestedTracks.take(8).forEachIndexed { idx, track ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Text("${idx + 1}.", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = Color(0xFF1DB954))
                                        Column {
                                            Text(track.title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = Color.White)
                                            Text(track.artist, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.7f))
                                        }
                                    }
                                    Text(
                                        text = "${if (isDanish) "Ønsket af" else "By"} ${track.requestedBy}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = Color(0xFFFFD54F)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Close Billboard Button
            Button(
                onClick = onExitBillboard,
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White.copy(alpha = 0.15f),
                    contentColor = Color.White
                ),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
            ) {
                Icon(Icons.Rounded.Close, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (isDanish) "Luk skærmen" else "Close Screen", fontWeight = FontWeight.Bold)
            }
        }
    }
}

private fun formatBoardCountdown(seconds: Long?): String {
    if (seconds == null) return "--:--"
    val clamped = seconds.coerceAtLeast(0L)
    val mins = clamped / 60L
    val secs = clamped % 60L
    return String.format(Locale.US, "%d:%02d", mins, secs)
}

@Preview(showBackground = true, widthDp = 1100, heightDp = 680)
@Composable
fun BillboardLandscapePreview() {
    Dj_MSTheme {
        BillboardScreen(
            hostSettings = HostSettings(
                partyTitle = "Saturday Night Vibes",
                hostName = "Mads",
                hostPhoneNumber = "+45 20 30 40 50",
                startTime = "21:00",
                endTime = "02:00",
                dinnerEnabled = true,
                dinnerStartTime = "18:30",
                dinnerEndTime = "20:30",
                tonightMenu = "Forret: Rejecocktail\nHovedret: Langtidsstegt oksefilet\nDessert: Chokolademousse"
            ),
            activeSession = PartySession(
                sessionId = "demo",
                title = "Saturday Night Vibes",
                hostName = "Mads",
                hostPhoneNumber = "+45 20 30 40 50",
                startTimeLabel = "21:00",
                endTimeLabel = "02:00",
                startTimeMs = 0L,
                endTimeMs = 1L,
                phase = PartyPhase.PARTY_LIVE,
                dinnerStartTimeLabel = "18:30",
                dinnerEndTimeLabel = "20:30"
            ),
            currentTrack = QueueTrack(
                id = "1",
                title = "Uptown Funk",
                artist = "Mark Ronson ft. Bruno Mars",
                albumArtUrl = null,
                requestedBy = "Sarah"
            ),
            queue = listOf(
                QueueTrack("2", "Blinding Lights", "The Weeknd", null, "Jonas"),
                QueueTrack("3", "Boogie Woogie", "Shu-Bi-Dua", null, "Emil"),
                QueueTrack("4", "Levels", "Avicii", null, "Maria")
            ),
            earlyRequests = emptyList(),
            messages = emptyList(),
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

@Composable
private fun SlideVenueRulesAndGuidance(
    venueRules: String,
    accentColor: Color,
    appLanguage: GuestLanguage,
    s: DjStrings
) {
    val isDanish = appLanguage == GuestLanguage.DANISH
    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF0F111A).copy(alpha = 0.94f)
        ),
        border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(26.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = accentColor.copy(alpha = 0.2f),
                    modifier = Modifier.size(46.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = if (isDanish) "Praktisk Information & Toilet-Vejledning" else "Practical Info & Restroom Guidance",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                        color = Color.White
                    )
                    Text(
                        text = if (isDanish) "Regler og information til gæster" else "Venue rules and guidance",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.72f)
                    )
                }
            }

            if (venueRules.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White.copy(alpha = 0.06f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = venueRules,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = FontWeight.Medium,
                            lineHeight = 24.sp
                        ),
                        color = Color.White,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }

            // Friendly Guest Info Footer
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = accentColor.copy(alpha = 0.12f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MarkChatUnread,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = if (isDanish)
                            "💬 Gæst-info: For at skabe den bedste feststemning, registrere ønsker og vise skåltaler, gemmer DJ-MS gæst-navne og beskeder under festen. Alt slettes selvfølgelig igen ved festens afslutning!"
                        else
                            "💬 Guest Info: To create the best party vibe, track your requests, and display shoutouts, DJ-MS logs guest names and text messages for the event. All data is cleared when the party wraps up!",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                }
            }
        }
    }
}

@Composable
private fun SlidePracticalDetailsAndGuestNotice(
    hostSettings: HostSettings,
    appLanguage: GuestLanguage,
    s: DjStrings,
    onOpenSetupGuide: () -> Unit,
    onExitBillboard: () -> Unit,
    onSubmitGuestWish: ((senderKey: String, guestName: String, text: String) -> Unit)? = null
) {
    val isDanish = appLanguage == GuestLanguage.DANISH
    val resolvedPhone = hostSettings.hostPhoneNumber.ifBlank { if (isDanish) "Værtens nummer" else "Host's number" }
    val resolvedStartTime = hostSettings.startTime.ifBlank { "21:00" }
    val resolvedEndTime = hostSettings.endTime.ifBlank { "02:00" }
    val resolvedTitle = hostSettings.partyTitle.ifBlank { "DJ-MS Event" }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF090A12))
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 880.dp)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DjMsLogo(size = 52.dp, isLive = false, showWordmark = false)
                    Column {
                        Text(
                            text = "DJ-MS",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Black,
                                letterSpacing = 3.sp
                            ),
                            color = Color.White
                        )
                        Text(
                            text = "YOUR DIGITAL PARTY DJ",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 2.sp
                            ),
                            color = Color(0xFF00E5FF)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFFFFB300).copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, Color(0xFFFFB300).copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = Color(0xFFFFB300),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isDanish)
                                "Praktisk Standby • Venter på feststart ($resolvedStartTime)"
                            else
                                "Practical Standby • Waiting for event start ($resolvedStartTime)",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFFFFB300)
                        )
                    }
                }
            }

            // Practical Details & Venue Rules Card
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF141726)),
                border = BorderStroke(1.5.dp, Color(0xFF00E5FF).copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFF00E5FF).copy(alpha = 0.2f),
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Info,
                                    contentDescription = null,
                                    tint = Color(0xFF00E5FF),
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = if (isDanish) "Praktisk Information & Vejledning til Gæster" else "Practical Info & Venue Guidance",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                                color = Color.White
                            )
                            Text(
                                text = resolvedTitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.72f)
                            )
                        }
                    }

                    if (hostSettings.venueRulesAndGuidance.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color.White.copy(alpha = 0.06f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = hostSettings.venueRulesAndGuidance,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = FontWeight.Medium,
                                    lineHeight = 24.sp
                                ),
                                color = Color.White,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFF1DB954).copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, Color(0xFF1DB954).copy(alpha = 0.4f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Message, contentDescription = null, tint = Color(0xFF1DB954), modifier = Modifier.size(20.dp))
                                Column {
                                    Text(
                                        text = if (isDanish) "Send SMS Ønsker" else "Text Song Wishes",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                    Text(
                                        text = resolvedPhone,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF1DB954)
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFF7C4DFF).copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, Color(0xFF7C4DFF).copy(alpha = 0.4f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Schedule, contentDescription = null, tint = Color(0xFFB388FF), modifier = Modifier.size(20.dp))
                                Column {
                                    Text(
                                        text = if (isDanish) "Fest Tidsrum" else "Party Window",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                    Text(
                                        text = "$resolvedStartTime – $resolvedEndTime",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFB388FF)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Friendly Guest Info Card
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF19152B)),
                border = BorderStroke(1.dp, Color(0xFF7C4DFF).copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MarkChatUnread,
                        contentDescription = null,
                        tint = Color(0xFFB388FF),
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = if (isDanish)
                            "💬 Gæst-info: For at skabe den bedste feststemning, registrere dine ønsker og vise skåltaler, gemmer DJ-MS gæst-navne og beskeder under festen. Alt slettes selvfølgelig igen ved festens afslutning!"
                        else
                            "💬 Guest Info: To create the best party vibe, track your requests, and display shoutouts, DJ-MS logs guest names and text messages for the duration of the event. All data is cleared when the party wraps up!",
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                        color = Color.White.copy(alpha = 0.88f)
                    )
                }
            }

            // Status Indicator & Interactive Buttons
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.08f)
                ) {
                    Text(
                        text = if (isDanish)
                            "🔒 Venter på at værten starter festen / aktiverer billboardet fra telefonen..."
                        else
                            "🔒 Waiting for host to start event / activate billboard from phone...",
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.72f),
                        textAlign = TextAlign.Center
                    )
                }

                var showCheckInDialog by remember { mutableStateOf(false) }

                // High-visibility tablet check-in & connection buttons!
                Button(
                    onClick = { showCheckInDialog = true },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C4DFF)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Badge,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isDanish) "🏷️ Gæst Tjek-ind & Sjovt Kaldenavn" else "🏷️ Guest Check-in & Creative Nickname",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = onOpenSetupGuide,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1DB954)),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WifiTethering,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isDanish) "Forbind til Værtstelefon 🔗" else "Connect to Host Phone 🔗",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White
                        )
                    }

                    OutlinedButton(
                        onClick = onExitBillboard,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        modifier = Modifier.height(52.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isDanish) "Luk Standby" else "Exit Standby",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }

                if (showCheckInDialog) {
                    var checkInName by remember { mutableStateOf("") }
                    var checkInWish by remember { mutableStateOf("") }

                    AlertDialog(
                        onDismissRequest = { showCheckInDialog = false },
                        title = {
                            Text(
                                text = if (isDanish) "🏷️ Gæst Tjek-ind & Kaldenavn" else "🏷️ Guest Check-in & Nickname",
                                fontWeight = FontWeight.Bold
                            )
                        },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = if (isDanish)
                                        "Skriv dit navn eller opfind et sjovt kaldenavn til festen (f.eks. Onkel Rocker, Disco-Dronningen eller dit eget navn). Ingen filtre stopper dig!"
                                    else
                                        "Enter your name or invent a fun fantasy nickname for the party (e.g. Uncle Rocker, Disco Queen, or your real name). Zero restrictions!",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                OutlinedTextField(
                                    value = checkInName,
                                    onValueChange = { checkInName = it },
                                    label = { Text(if (isDanish) "Dit Navn / Kaldenavn" else "Your Name / Nickname") },
                                    placeholder = { Text(if (isDanish) "f.eks. Onkel Rocker" else "e.g. Uncle Rocker") },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                                OutlinedTextField(
                                    value = checkInWish,
                                    onValueChange = { checkInWish = it },
                                    label = { Text(if (isDanish) "Tidligt Sangønske (valgfrit)" else "Early Song Wish (optional)") },
                                    placeholder = { Text(if (isDanish) "f.eks. Papirsklip" else "e.g. Uptown Funk") },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                            }
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    val name = checkInName.trim().ifBlank { if (isDanish) "Festgæst" else "Party Guest" }
                                    val key = "kiosk:checkin:${name.lowercase(Locale.ROOT)}"
                                    onSubmitGuestWish?.invoke(key, name, "GÆST_TJEKIND:$name")
                                    if (checkInWish.isNotBlank()) {
                                        val cmd = if (isDanish) "SPIL ${checkInWish.trim()}" else "PLAY ${checkInWish.trim()}"
                                        onSubmitGuestWish?.invoke(key, name, cmd)
                                    }
                                    showCheckInDialog = false
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1DB954))
                            ) {
                                Text(if (isDanish) "Tjek Ind & Start Fest!" else "Check In & Join Party!")
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showCheckInDialog = false }) {
                                Text(if (isDanish) "Annuller" else "Cancel")
                            }
                        }
                    )
                }
            }
        }
    }
}
