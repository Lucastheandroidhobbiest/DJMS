package com.example.dj_ms.ui.screen

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Message
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dj_ms.audio.HostVoiceRecorder
import com.example.dj_ms.audio.VoiceClipCategory
import com.example.dj_ms.model.ActiveSpeaker
import com.example.dj_ms.model.BarItem
import com.example.dj_ms.model.GuestLanguage
import com.example.dj_ms.model.GuestMessage
import com.example.dj_ms.model.HostSettings
import com.example.dj_ms.model.PartySession
import com.example.dj_ms.model.QueueTrack
import com.example.dj_ms.spotify.SpotifyAuthManager
import com.example.dj_ms.ui.strings.djStrings
import com.example.dj_ms.ui.theme.Dj_MSTheme
import com.example.dj_ms.viewmodel.DjPartyViewModel
import com.example.dj_ms.viewmodel.SpotifyConnectionState
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HostDashboardScreen(
    hostSettings: HostSettings,
    spotifyState: SpotifyConnectionState,
    activeSession: PartySession?,
    currentTrack: QueueTrack?,
    activeSpeaker: ActiveSpeaker?,
    isDucked: Boolean,
    isSpeaking: Boolean,
    isEndingParty: Boolean = false,
    lastSpokenText: String?,
    statusBanner: String?,
    queueCount: Int = 0,
    shoutoutCount: Int = 0,
    onUpdateSettings: (HostSettings) -> Unit,
    onConnectSpotifyOAuth: (clientId: String) -> Unit,
    onConnectSpotifyDemo: () -> Unit,
    onDisconnectSpotify: () -> Unit,
    onToggleLiveSms: (Boolean) -> Unit,
    onStartParty: () -> Unit,
    onEndParty: () -> Unit,
    onPreviewIntro: () -> Unit,
    onAnnounceCommands: () -> Unit,
    onResumeMusic: () -> Unit,
    onPlayNextOrSync: () -> Unit,
    onDismissBanner: () -> Unit,
    onBackToHome: (() -> Unit)? = null,
    appLanguage: GuestLanguage = GuestLanguage.ENGLISH,
    onToggleContactsLookup: (Boolean) -> Unit = {},
    onToggleGuestDjDeck: (Boolean) -> Unit = {},
    onOpenSpeakerSwitcher: () -> Unit = {},
    onOpenSetupGuide: () -> Unit = {},
    messages: List<GuestMessage> = emptyList(),
    barOrders: List<com.example.dj_ms.model.BarOrderLog> = emptyList(),
    onSendSmsReply: (String, String) -> Unit = { _, _ -> },
    onOpenGuestList: () -> Unit = {},
    onOpenBarOrdersLog: () -> Unit = {},
    hostVoiceRecorder: HostVoiceRecorder? = null,
    modifier: Modifier = Modifier
) {
    val s = remember(appLanguage) { djStrings(appLanguage) }
    val scrollState = rememberScrollState()

    var partyTitle by remember(hostSettings.partyTitle) { mutableStateOf(hostSettings.partyTitle) }
    var hostName by remember(hostSettings.hostName) { mutableStateOf(hostSettings.hostName) }
    var phoneNumber by remember(hostSettings.hostPhoneNumber) { mutableStateOf(hostSettings.hostPhoneNumber) }
    var dinnerTrack by remember(hostSettings.dinnerTrackQuery) { mutableStateOf(hostSettings.dinnerTrackQuery) }
    var welcomeTrack by remember(hostSettings.welcomeTrackQuery) { mutableStateOf(hostSettings.welcomeTrackQuery) }
    var wrapUpTrack by remember(hostSettings.wrapUpTrackQuery) { mutableStateOf(hostSettings.wrapUpTrackQuery) }
    var tonightMenu by remember(hostSettings.tonightMenu) { mutableStateOf(hostSettings.tonightMenu) }
    var scheduledSpeeches by remember(hostSettings.scheduledSpeeches) { mutableStateOf(hostSettings.scheduledSpeeches) }
    var hostIntroduction by remember(hostSettings.hostIntroduction) { mutableStateOf(hostSettings.hostIntroduction) }
    var barName by remember(hostSettings.barName) { mutableStateOf(hostSettings.barName) }

    var showSpotifyDialog by remember { mutableStateOf(false) }
    var showStartTimePicker by remember { mutableStateOf(false) }
    var showEndTimePicker by remember { mutableStateOf(false) }
    var showDinnerStartTimePicker by remember { mutableStateOf(false) }
    var showDinnerEndTimePicker by remember { mutableStateOf(false) }

    val durationLabel = remember(hostSettings.startTime, hostSettings.endTime) {
        DjPartyViewModel.formatDurationLabel(hostSettings.startTime, hostSettings.endTime)
    }
    val dinnerWindowLabel = remember(hostSettings.dinnerStartTime, hostSettings.dinnerEndTime) {
        DjPartyViewModel.formatDinnerWindowLabel(hostSettings.dinnerStartTime, hostSettings.dinnerEndTime)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                navigationIcon = {
                    if (onBackToHome != null) {
                        IconButton(onClick = onBackToHome) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back to Home"
                            )
                        }
                    }
                },
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "DJ-MS - here to keep the vibe going",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1
                        )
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
                    IconButton(onClick = onOpenSpeakerSwitcher) {
                        Icon(
                            imageVector = Icons.Rounded.SpeakerGroup,
                            contentDescription = s.speakersButton,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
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
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            if (!statusBanner.isNullOrBlank()) {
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
                            style = MaterialTheme.typography.bodyMedium,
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

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = s.scrollHintText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(14.dp),
                    textAlign = TextAlign.Center
                )
            }

            Card(
                onClick = onOpenGuestList,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.People, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(22.dp))
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = s.guestListShortcutTitle,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = s.guestListShortcutSub,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                        )
                    }
                    val pendingCount = remember(messages, hostSettings.confirmedGuests) {
                        messages.distinctBy { it.senderPhone }
                            .count { msg -> msg.guestName !in hostSettings.confirmedGuests && msg.senderPhone !in hostSettings.confirmedGuests }
                    }
                    if (pendingCount > 0) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.error
                        ) {
                            Text(
                                text = "$pendingCount",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onError,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            Card(
                onClick = onOpenBarOrdersLog,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.LocalBar, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondary, modifier = Modifier.size(22.dp))
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (appLanguage == GuestLanguage.DANISH) "🍺 Bar-overblik & hændelseslog" else "🍺 Bar Log & eventlog",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = if (appLanguage == GuestLanguage.DANISH) "Se, hvem som har hentet eller givet drikkelse til selskabet" else "check, who has picked or provided drinks to the community",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.75f)
                        )
                    }
                    val barCount = barOrders.size
                    if (barCount > 0) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondary
                        ) {
                            Text(
                                text = "$barCount",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSecondary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Live Mic / Audio Ducked Alert Banner (when a guest texted SPEAK)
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
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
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
                                    text = "LIVE MIC — Music Faded",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Text(
                                    text = "${activeSpeaker.guestName} is sharing a few words. Waiting for them to text DONE.",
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
                            Text("Resume Music Now")
                        }
                    }
                }
            }

            // Active Party Live Control Banner
            if (activeSession != null) {
                ActivePartyBanner(
                    session = activeSession.copy(queueCount = queueCount, shoutOutCount = shoutoutCount),
                    currentTrack = currentTrack,
                    isDemoMode = (spotifyState as? SpotifyConnectionState.Connected)?.isDemoMode ?: true,
                    isDucked = isDucked,
                    isEndingParty = isEndingParty,
                    onAnnounceCommands = onAnnounceCommands,
                    onPlayNextOrSync = onPlayNextOrSync,
                    onEndParty = onEndParty
                )
            }

            // Live DJ-MS Voice Transcript / Status Strip
            if (isSpeaking || !lastSpokenText.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (isSpeaking) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = if (isSpeaking) Icons.Rounded.RecordVoiceOver else Icons.AutoMirrored.Rounded.VolumeDown,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isSpeaking) "DJ-MS Speaking Live (Music Faded)" else "Last DJ-MS Announcement",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = lastSpokenText.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 4
                            )
                        }
                    }
                }
            }

            // Step 1: Spotify Account Connection Card
            SpotifyConnectionCard(
                spotifyState = spotifyState,
                onOpenConnectDialog = { showSpotifyDialog = true },
                onDisconnect = onDisconnectSpotify
            )

            // Step 2: Party Preparation & Schedule Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Event,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = s.setupCardTitle,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        AssistChip(
                            onClick = { showStartTimePicker = true },
                            label = { Text(durationLabel, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) }
                        )
                    }

                    OutlinedTextField(
                        value = partyTitle,
                        onValueChange = {
                            partyTitle = it
                            onUpdateSettings(hostSettings.copy(partyTitle = it))
                        },
                        label = { Text("Party Title") },
                        leadingIcon = { Icon(Icons.Rounded.Celebration, contentDescription = null) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = hostName,
                        onValueChange = {
                            hostName = it
                            onUpdateSettings(hostSettings.copy(hostName = it))
                        },
                        label = { Text("Host Name (announced by DJ-MS)") },
                        placeholder = { Text("Enter your name") },
                        leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = phoneNumber,
                        onValueChange = {
                            phoneNumber = it
                            onUpdateSettings(hostSettings.copy(hostPhoneNumber = it))
                        },
                        label = { Text("Host Phone Number (guests text here)") },
                        placeholder = { Text("Enter your phone number") },
                        leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = hostIntroduction,
                        onValueChange = {
                            hostIntroduction = it
                            onUpdateSettings(hostSettings.copy(hostIntroduction = it))
                        },
                        label = { Text(s.hostIntroFieldLabel) },
                        placeholder = { Text(s.hostIntroFieldPlaceholder) },
                        leadingIcon = { Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        maxLines = 6
                    )

                    HostVoiceRecorderCard(
                        voiceRecorder = hostVoiceRecorder,
                        hostSettings = hostSettings,
                        onUpdateSettings = onUpdateSettings,
                        appLanguage = appLanguage
                    )

                    // Interactive Start & End Time Selectors
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedCard(
                            onClick = { showStartTimePicker = true },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Rounded.Schedule,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Starts At", style = MaterialTheme.typography.labelMedium)
                                }
                                Text(
                                    text = hostSettings.startTime,
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }

                        OutlinedCard(
                            onClick = { showEndTimePicker = true },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Rounded.Nightlight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Ends At", style = MaterialTheme.typography.labelMedium)
                                }
                                Text(
                                    text = hostSettings.endTime,
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    // Live Real-SMS Mode Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = s.liveSmsTitle,
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold)
                            )
                            Text(
                                text = s.liveSmsSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = hostSettings.liveSmsEnabled,
                            onCheckedChange = onToggleLiveSms
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    // Contacts Name Lookup Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = s.contactsLookupTitle,
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold)
                            )
                            Text(
                                text = s.contactsLookupSub,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = hostSettings.useContactsLookup,
                            onCheckedChange = onToggleContactsLookup
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    // Guest List Shortcut Card
                    Surface(
                        onClick = { },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(42.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.People, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(22.dp))
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = s.guestListButtonTitle,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = s.guestListButtonSub,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                                )
                            }
                            val pendingCount = remember(messages, hostSettings.confirmedGuests) {
                                messages.distinctBy { it.senderPhone }
                                    .count { msg -> msg.guestName !in hostSettings.confirmedGuests && msg.senderPhone !in hostSettings.confirmedGuests }
                            }
                            if (pendingCount > 0) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.error
                                ) {
                                    Text(
                                        text = "$pendingCount",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onError,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    // Host Signature Soundtracks (Dinner Hour, Welcoming & Wrap-Up)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.LibraryMusic,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = s.soundtracksSectionTitle,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }

                    // Planned Dinner Hour Toggle + Start & End Times + Cozy Song
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = s.dinnerEnabledTitle,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = if (hostSettings.dinnerEnabled) dinnerWindowLabel else s.dinnerEnabledSub,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (hostSettings.dinnerEnabled) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = hostSettings.dinnerEnabled,
                            onCheckedChange = { enabled ->
                                onUpdateSettings(hostSettings.copy(dinnerEnabled = enabled))
                            }
                        )
                    }

                    if (hostSettings.dinnerEnabled) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedCard(
                                onClick = { showDinnerStartTimePicker = true },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Rounded.Restaurant,
                                            contentDescription = null,
                                            tint = Color(0xFFFFA000),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(s.dinnerStartsAtLabel, style = MaterialTheme.typography.labelMedium)
                                    }
                                    Text(
                                        text = hostSettings.dinnerStartTime,
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                            }

                            OutlinedCard(
                                onClick = { showDinnerEndTimePicker = true },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Rounded.Celebration,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(s.dinnerEndsAtLabel, style = MaterialTheme.typography.labelMedium)
                                    }
                                    Text(
                                        text = hostSettings.dinnerEndTime,
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = dinnerTrack,
                        onValueChange = {
                            val wasBlank = dinnerTrack.isBlank()
                            dinnerTrack = it
                            onUpdateSettings(
                                hostSettings.copy(
                                    dinnerTrackQuery = it,
                                    dinnerEnabled = if (wasBlank && it.isNotBlank()) true else hostSettings.dinnerEnabled
                                )
                            )
                        },
                        label = { Text(s.dinnerSoundtrackLabel) },
                        placeholder = { Text("e.g. Norah Jones Come Away With Me") },
                        leadingIcon = { Icon(Icons.Rounded.Restaurant, contentDescription = null) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = welcomeTrack,
                        onValueChange = {
                            welcomeTrack = it
                            onUpdateSettings(hostSettings.copy(welcomeTrackQuery = it))
                        },
                        label = { Text(s.welcomeSoundtrackLabel) },
                        placeholder = { Text("e.g. Levels Avicii") },
                        leadingIcon = { Icon(Icons.Rounded.WbTwilight, contentDescription = null) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = wrapUpTrack,
                        onValueChange = {
                            wrapUpTrack = it
                            onUpdateSettings(hostSettings.copy(wrapUpTrackQuery = it))
                        },
                        label = { Text(s.wrapUpSoundtrackLabel) },
                        placeholder = { Text("e.g. Closing Time") },
                        leadingIcon = { Icon(Icons.Rounded.Nightlight, contentDescription = null) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
            }

            // Tablet Event Billboard Display Controls & Menu Tonight
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Tv,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = s.billboardControlsCardTitle,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = s.billboardControlsCardSub,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    OutlinedTextField(
                        value = tonightMenu,
                        onValueChange = {
                            tonightMenu = it
                            onUpdateSettings(hostSettings.copy(tonightMenu = it))
                        },
                        label = { Text(s.billboardMenuFieldLabel) },
                        placeholder = { Text(s.billboardMenuFieldPlaceholder) },
                        leadingIcon = { Icon(Icons.Rounded.RestaurantMenu, contentDescription = null) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        maxLines = 6
                    )

                    OutlinedTextField(
                        value = scheduledSpeeches,
                        onValueChange = {
                            scheduledSpeeches = it
                            onUpdateSettings(hostSettings.copy(scheduledSpeeches = it))
                        },
                        label = { Text(s.billboardSpeechesFieldLabel) },
                        placeholder = { Text(s.billboardSpeechesFieldPlaceholder) },
                        leadingIcon = { Icon(Icons.Rounded.Mic, contentDescription = null) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                        maxLines = 5
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    BillboardControlSwitchRow(
                        label = s.billboardToggleNowPlaying,
                        checked = hostSettings.billboardShowNowPlaying,
                        onCheckedChange = {
                            onUpdateSettings(hostSettings.copy(billboardShowNowPlaying = it))
                        }
                    )
                    BillboardControlSwitchRow(
                        label = s.billboardToggleTop3,
                        checked = hostSettings.billboardShowUpNext,
                        onCheckedChange = {
                            onUpdateSettings(hostSettings.copy(billboardShowUpNext = it))
                        }
                    )
                    BillboardControlSwitchRow(
                        label = s.billboardToggleMenu,
                        checked = hostSettings.billboardShowMenu,
                        onCheckedChange = {
                            onUpdateSettings(hostSettings.copy(billboardShowMenu = it))
                        }
                    )
                    BillboardControlSwitchRow(
                        label = s.billboardToggleSchedule,
                        checked = hostSettings.billboardShowSchedule,
                        onCheckedChange = {
                            onUpdateSettings(hostSettings.copy(billboardShowSchedule = it))
                        }
                    )
                    BillboardControlSwitchRow(
                        label = s.billboardToggleHostNumber,
                        checked = hostSettings.billboardShowHostNumber,
                        onCheckedChange = {
                            onUpdateSettings(hostSettings.copy(billboardShowHostNumber = it))
                        }
                    )
                    BillboardControlSwitchRow(
                        label = s.billboardToggleShoutout,
                        checked = hostSettings.billboardShowShoutout,
                        onCheckedChange = {
                            onUpdateSettings(hostSettings.copy(billboardShowShoutout = it))
                        }
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    BillboardControlSwitchRow(
                        label = s.billboardToggleWalkUpWishes,
                        subtitle = s.billboardToggleWalkUpWishesSub,
                        checked = hostSettings.billboardAllowWalkUpWishes,
                        onCheckedChange = {
                            onUpdateSettings(hostSettings.copy(billboardAllowWalkUpWishes = it))
                        }
                    )
                    BillboardControlSwitchRow(
                        label = s.billboardToggleAttentionSms,
                        checked = hostSettings.billboardShowAttentionSms,
                        onCheckedChange = {
                            onUpdateSettings(hostSettings.copy(billboardShowAttentionSms = it))
                        }
                    )
                    BillboardControlSwitchRow(
                        label = s.billboardToggleDrinkToast,
                        checked = hostSettings.billboardShowDrinkToast,
                        onCheckedChange = {
                            onUpdateSettings(hostSettings.copy(billboardShowDrinkToast = it))
                        }
                    )
                }
            }

            // Bar & Drinks / Kioskvogn Management Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.LocalBar,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = s.barMenuTitle,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = s.barMenuSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    BillboardControlSwitchRow(
                        label = s.billboardToggleBar,
                        checked = hostSettings.billboardShowBar,
                        onCheckedChange = {
                            onUpdateSettings(hostSettings.copy(billboardShowBar = it))
                        }
                    )

                    OutlinedTextField(
                        value = barName,
                        onValueChange = {
                            barName = it
                            onUpdateSettings(hostSettings.copy(barName = it))
                        },
                        label = { Text(s.barNameFieldLabel) },
                        leadingIcon = { Icon(Icons.Rounded.LocalBar, contentDescription = null) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                    if (hostSettings.barItems.isEmpty()) {
                        Text(
                            text = s.barMenuEmpty,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            hostSettings.barItems.forEach { item ->
                                val isSoldOut = item.stockCount != null && item.stockCount <= 0
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.name,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                                            )
                                            val stockText = item.stockCount?.let {
                                                if (it <= 0) "⚠️ UDSELT" else "📦 $it stk. tilbage"
                                            } ?: "🍹 Fri bar"
                                            Text(
                                                text = stockText,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (isSoldOut) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            IconButton(
                                                onClick = {
                                                    val current = item.stockCount ?: 0
                                                    val next = (current - 1).coerceAtLeast(0)
                                                    val updated = hostSettings.barItems.map {
                                                        if (it.id == item.id) it.copy(stockCount = next) else it
                                                    }
                                                    onUpdateSettings(hostSettings.copy(barItems = updated))
                                                }
                                            ) {
                                                Icon(Icons.Rounded.Remove, contentDescription = "Decrease Stock", modifier = Modifier.size(18.dp))
                                            }

                                            Text(
                                                text = item.stockCount?.toString() ?: "∞",
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                                            )

                                            IconButton(
                                                onClick = {
                                                    val current = item.stockCount ?: 0
                                                    val next = current + 1
                                                    val updated = hostSettings.barItems.map {
                                                        if (it.id == item.id) it.copy(stockCount = next) else it
                                                    }
                                                    onUpdateSettings(hostSettings.copy(barItems = updated))
                                                }
                                            ) {
                                                Icon(Icons.Rounded.Add, contentDescription = "Increase Stock", modifier = Modifier.size(18.dp))
                                            }

                                            IconButton(
                                                onClick = {
                                                    val updated = hostSettings.barItems.filterNot { it.id == item.id }
                                                    onUpdateSettings(hostSettings.copy(barItems = updated))
                                                }
                                            ) {
                                                Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    var newName by remember { mutableStateOf("") }
                    var newStockInput by remember { mutableStateOf("") }

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = newName,
                            onValueChange = { newName = it },
                            label = { Text(s.barItemNameLabel) },
                            placeholder = { Text(if (appLanguage == GuestLanguage.DANISH) "f.eks. Sodavand, Fadøl, Shots, Drinks" else "e.g. Soda, Draft Beer, Shots, Cocktails") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = newStockInput,
                            onValueChange = { newStockInput = it },
                            label = { Text(if (appLanguage == GuestLanguage.DANISH) "Beholdning i stk. (valgfri — tom for fri bar)" else "Stock count (optional — leave blank for free bar)") },
                            placeholder = { Text(if (appLanguage == GuestLanguage.DANISH) "f.eks. 20" else "e.g. 20") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Button(
                            onClick = {
                                if (newName.isNotBlank()) {
                                    val stockVal = newStockInput.trim().toIntOrNull()
                                    val newItem = BarItem(
                                        name = newName.trim(),
                                        stockCount = stockVal
                                    )
                                    val updated = hostSettings.barItems + newItem
                                    onUpdateSettings(hostSettings.copy(barItems = updated))
                                    newName = ""
                                    newStockInput = ""
                                }
                            },
                            enabled = newName.isNotBlank(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(s.addBarItemCta, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Step 3: HUGE Start Party Button + Guest Text Prompt
            if (activeSession == null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = s.readyToKickOff(partyTitle.ifBlank { "the party" }),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            textAlign = TextAlign.Center
                        )

                        // HUGE Prominent Start Party Button
                        Button(
                            onClick = onStartParty,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(76.dp),
                            shape = RoundedCornerShape(22.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayCircle,
                                contentDescription = null,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = s.startPartyHeroCta,
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.5.sp
                                )
                            )
                        }

                        Text(
                            text = s.hostShortcutButtonsTitle,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )

                        // Prompt to text card
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Message,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(26.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = s.orTextFromPhone(phoneNumber),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        TextButton(onClick = onPreviewIntro) {
                            Icon(Icons.Rounded.Campaign, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(s.previewIntroSpeech)
                        }
                    }
                }
            }

            // Key Commands Card (Announced Aloud)
            KeyCommandsCard(
                hostPhoneNumber = phoneNumber,
                onAnnounceAloud = onAnnounceCommands,
                appLanguage = appLanguage
            )
        }
    }

    if (showSpotifyDialog) {
        SpotifyConnectDialog(
            initialClientId = hostSettings.spotifyClientId,
            onDismiss = { showSpotifyDialog = false },
            onLoginWithSpotify = { clientId ->
                showSpotifyDialog = false
                onConnectSpotifyOAuth(clientId)
            },
            onConnectDemo = {
                showSpotifyDialog = false
                onConnectSpotifyDemo()
            }
        )
    }

    if (showStartTimePicker) {
        val (h, m) = DjPartyViewModel.parseHourMinute(hostSettings.startTime, 21, 0)
        PartyTimePickerDialog(
            title = "Select Party Start Time",
            initialHour = h,
            initialMinute = m,
            onDismiss = { showStartTimePicker = false },
            onConfirm = { hour, minute ->
                showStartTimePicker = false
                val formatted = String.format(Locale.US, "%02d:%02d", hour, minute)
                onUpdateSettings(hostSettings.copy(startTime = formatted))
            }
        )
    }

    if (showEndTimePicker) {
        val (h, m) = DjPartyViewModel.parseHourMinute(hostSettings.endTime, 2, 0)
        PartyTimePickerDialog(
            title = "Select Party End Time",
            initialHour = h,
            initialMinute = m,
            onDismiss = { showEndTimePicker = false },
            onConfirm = { hour, minute ->
                showEndTimePicker = false
                val formatted = String.format(Locale.US, "%02d:%02d", hour, minute)
                onUpdateSettings(hostSettings.copy(endTime = formatted))
            }
        )
    }

    if (showDinnerStartTimePicker) {
        val (h, m) = DjPartyViewModel.parseHourMinute(hostSettings.dinnerStartTime, 18, 30)
        PartyTimePickerDialog(
            title = s.dinnerStartsAtLabel,
            initialHour = h,
            initialMinute = m,
            onDismiss = { showDinnerStartTimePicker = false },
            onConfirm = { hour, minute ->
                showDinnerStartTimePicker = false
                val formatted = String.format(Locale.US, "%02d:%02d", hour, minute)
                onUpdateSettings(hostSettings.copy(dinnerStartTime = formatted, dinnerEnabled = true))
            }
        )
    }

    if (showDinnerEndTimePicker) {
        val (h, m) = DjPartyViewModel.parseHourMinute(hostSettings.dinnerEndTime, 20, 30)
        PartyTimePickerDialog(
            title = s.dinnerEndsAtLabel,
            initialHour = h,
            initialMinute = m,
            onDismiss = { showDinnerEndTimePicker = false },
            onConfirm = { hour, minute ->
                showDinnerEndTimePicker = false
                val formatted = String.format(Locale.US, "%02d:%02d", hour, minute)
                onUpdateSettings(hostSettings.copy(dinnerEndTime = formatted, dinnerEnabled = true))
            }
        )
    }
}

@Composable
private fun KeyCommandsCard(
    hostPhoneNumber: String,
    onAnnounceAloud: () -> Unit,
    appLanguage: GuestLanguage = GuestLanguage.ENGLISH
) {
    val commands = listOf(
        "PLAY / SPIL <song>" to "Queues a track on Spotify (EN / DA)",
        "SPEAK / TAL" to "Fades the music while you share a few words",
        "DONE / FÆRDIG" to "Brings the music back up when finished",
        "SHOUTOUT / HILSEN" to "DJ-MS fades music & reads your message aloud",
        "QUEUE / KØ • HELP" to "See what's up next or get commands (HJÆLP)"
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Terminal,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (appLanguage == GuestLanguage.DANISH) "SMS-Kommandoer" else "Key Commands",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                FilledTonalButton(
                    onClick = onAnnounceAloud,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Campaign, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (appLanguage == GuestLanguage.DANISH) "Oplæs 📢" else "Announce 📢",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Text(
                text = "Guests can text ${hostPhoneNumber.ifBlank { "your number" }} in English or Danish. DJ-MS automatically replies to each number in their language!",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            commands.forEach { (cmd, desc) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = cmd,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Text(
                        text = desc,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun SpotifyConnectDialog(
    initialClientId: String,
    onDismiss: () -> Unit,
    onLoginWithSpotify: (String) -> Unit,
    onConnectDemo: () -> Unit
) {
    var clientId by remember(initialClientId) { mutableStateOf(initialClientId) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = Color(0xFF1DB954)
            )
        },
        title = {
            Text("Connect Spotify Account", fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "To queue tracks directly on your real Spotify account, enter your Spotify App Client ID from developer.spotify.com and add this Redirect URI in your app settings:",
                    style = MaterialTheme.typography.bodySmall
                )
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = SpotifyAuthManager.REDIRECT_URI,
                        modifier = Modifier.padding(10.dp),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
                OutlinedTextField(
                    value = clientId,
                    onValueChange = { clientId = it },
                    label = { Text("Spotify Client ID") },
                    placeholder = { Text("Paste your 32-char Client ID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                HorizontalDivider()
                Text(
                    text = "Or jump straight in with Demo Mode to test queue, voice intro, and SMS flows right now.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onLoginWithSpotify(clientId) },
                enabled = clientId.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF1DB954),
                    contentColor = Color.White
                )
            ) {
                Text("Login with Spotify")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onConnectDemo) {
                    Text("Demo Mode")
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PartyTimePickerDialog(
    title: String,
    initialHour: Int,
    initialMinute: Int,
    onDismiss: () -> Unit,
    onConfirm: (hour: Int, minute: Int) -> Unit
) {
    val state = rememberTimePickerState(
        initialHour = initialHour,
        initialMinute = initialMinute,
        is24Hour = true
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                TimePicker(state = state)
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(state.hour, state.minute) }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun SpotifyConnectionCard(
    spotifyState: SpotifyConnectionState,
    onOpenConnectDialog: () -> Unit,
    onDisconnect: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = when (spotifyState) {
                is SpotifyConnectionState.Connected -> MaterialTheme.colorScheme.secondaryContainer
                is SpotifyConnectionState.Error -> MaterialTheme.colorScheme.errorContainer
                else -> MaterialTheme.colorScheme.surfaceContainer
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = when (spotifyState) {
                        is SpotifyConnectionState.Connected -> Color(0xFF1DB954)
                        else -> MaterialTheme.colorScheme.outlineVariant
                    },
                    modifier = Modifier.size(50.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column {
                    Text(
                        text = "Spotify Account",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    when (spotifyState) {
                        is SpotifyConnectionState.Disconnected -> {
                            Text(
                                text = "Not connected — link Spotify or Demo",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        is SpotifyConnectionState.Connecting -> {
                            Text(
                                text = "Connecting to Spotify...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        is SpotifyConnectionState.Connected -> {
                            val modeTag = if (spotifyState.isDemoMode) "Demo Mode" else "Live Spotify API"
                            Text(
                                text = "${spotifyState.accountName} • $modeTag",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = Color(0xFF1DB954)
                            )
                        }
                        is SpotifyConnectionState.Error -> {
                            Text(
                                text = spotifyState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            when (spotifyState) {
                is SpotifyConnectionState.Connected -> {
                    OutlinedButton(
                        onClick = onDisconnect,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Disconnect")
                    }
                }
                is SpotifyConnectionState.Connecting -> {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.dp
                    )
                }
                is SpotifyConnectionState.Disconnected, is SpotifyConnectionState.Error -> {
                    Button(
                        onClick = onOpenConnectDialog,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF1DB954),
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Login,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Connect")
                    }
                }
            }
        }
    }
}

@Composable
fun ActivePartyBanner(
    session: PartySession,
    currentTrack: QueueTrack?,
    isDemoMode: Boolean,
    isDucked: Boolean,
    isEndingParty: Boolean = false,
    onAnnounceCommands: () -> Unit,
    onPlayNextOrSync: () -> Unit,
    onEndParty: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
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
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(12.dp)
                    ) {}
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "LIVE: ${session.title}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Text(
                            text = "${session.startTimeLabel} – ${session.endTimeLabel} • Text ${session.hostPhoneNumber}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f)
                        )
                    }
                }

                FilledTonalButton(
                    onClick = onEndParty,
                    enabled = !isEndingParty,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isEndingParty) "Stopping..." else "End")
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.2f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isDucked) "Now Playing (Faded)" else "Now Playing",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.75f)
                    )
                    val nowPlayingLabel = if (currentTrack != null) {
                        "${currentTrack.title} - ${currentTrack.artist}"
                    } else if (!isDemoMode) {
                        "No active song — press play in Spotify"
                    } else {
                        "Nothing playing"
                    }
                    Text(
                        text = nowPlayingLabel,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Activity",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.75f)
                    )
                    Text(
                        text = "${session.queueCount} queued • ${session.shoutOutCount} msgs",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onAnnounceCommands,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Campaign, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Announce Rules", maxLines = 1)
                }

                OutlinedButton(
                    onClick = onPlayNextOrSync,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = if (isDemoMode) Icons.Rounded.SkipNext else Icons.Rounded.Sync,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isDemoMode) "Next Track" else "Sync Spotify", maxLines = 1)
                }
            }
        }
    }
}

@Preview(showBackground = true, device = "id:pixel_6")
@Composable
fun HostDashboardScreenPreview() {
    Dj_MSTheme {
        HostDashboardScreen(
            hostSettings = HostSettings(),
            spotifyState = SpotifyConnectionState.Connected("Host", isDemoMode = true),
            activeSession = null,
            currentTrack = null,
            activeSpeaker = null,
            isDucked = false,
            isSpeaking = false,
            lastSpokenText = null,
            statusBanner = null,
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
            onDismissBanner = {}
        )
    }
}

@Composable
private fun BillboardControlSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    subtitle: String? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
fun HostVoiceRecorderCard(
    voiceRecorder: HostVoiceRecorder?,
    hostSettings: HostSettings,
    onUpdateSettings: (HostSettings) -> Unit,
    appLanguage: GuestLanguage,
    modifier: Modifier = Modifier
) {
    if (voiceRecorder == null) return
    var triggerRefresh by remember { mutableIntStateOf(0) }
    val context = LocalContext.current

    val isRecording by voiceRecorder.isRecording.collectAsStateWithLifecycle()
    val isPlaying by voiceRecorder.isPlaying.collectAsStateWithLifecycle()
    val activeCategory by voiceRecorder.activeCategory.collectAsStateWithLifecycle()

    var pendingCategoryToRecord by remember { mutableStateOf<VoiceClipCategory?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            pendingCategoryToRecord?.let { category ->
                voiceRecorder.startRecording(category)
                triggerRefresh++
            }
        }
        pendingCategoryToRecord = null
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Mic,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = if (appLanguage == GuestLanguage.DANISH) "Optag Værtens Egen Stemme (Egen stemme-overstyring)" else "Record Host Voice Prompts (Natural Voice Override)",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = if (appLanguage == GuestLanguage.DANISH) "Optag din egen stemme til annonceringer, så festen slipper for syntetisk robotstemme." else "Record your own human voice for announcements so guests hear your real voice instead of TTS.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            BillboardControlSwitchRow(
                label = if (appLanguage == GuestLanguage.DANISH) "Aktivér optaget stemme (overstyr robotstemme)" else "Use Recorded Voice Prompts (Override Synthetic TTS)",
                checked = hostSettings.useRecordedVoiceOverride,
                onCheckedChange = { onUpdateSettings(hostSettings.copy(useRecordedVoiceOverride = it)) },
                subtitle = if (appLanguage == GuestLanguage.DANISH) "Slå fra hvis du midlertidigt vil bruge syntetisk robotstemme selvom du har optagelser gemt." else "Disable if you temporarily want to use synthetic TTS even though you have clips recorded."
            )

            VoiceClipCategory.entries.forEach { category ->
                val hasClip = remember(category, triggerRefresh) { voiceRecorder.hasVoiceClip(category) }
                val categoryName = if (appLanguage == GuestLanguage.DANISH) category.displayNameDa else category.displayNameEn

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = categoryName,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (hasClip) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest
                            ) {
                                Text(
                                    text = if (hasClip) {
                                        if (appLanguage == GuestLanguage.DANISH) "Egen stemme klar 🎙️" else "Recorded 🎙️"
                                    } else {
                                        if (appLanguage == GuestLanguage.DANISH) "Bruger TTS (Robot)" else "Using TTS"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (hasClip) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val isRecordingThis = isRecording && activeCategory == category
                            val isPlayingThis = isPlaying && activeCategory == category

                            Button(
                                onClick = {
                                    if (isRecordingThis) {
                                        voiceRecorder.stopRecording()
                                        triggerRefresh++
                                    } else {
                                        val hasPermission = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.RECORD_AUDIO
                                        ) == PackageManager.PERMISSION_GRANTED

                                        if (hasPermission) {
                                            voiceRecorder.startRecording(category)
                                            triggerRefresh++
                                        } else {
                                            pendingCategoryToRecord = category
                                            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isRecordingThis) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = if (isRecordingThis) Icons.Rounded.Stop else Icons.Rounded.FiberManualRecord,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isRecordingThis) {
                                        if (appLanguage == GuestLanguage.DANISH) "Stop optagelse" else "Stop Recording"
                                    } else {
                                        if (appLanguage == GuestLanguage.DANISH) "Optag stemme" else "Record Voice"
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                )
                            }

                            if (hasClip) {
                                IconButton(
                                    onClick = {
                                        if (isPlayingThis) {
                                            voiceRecorder.stopPlayback()
                                        } else {
                                            voiceRecorder.playVoiceClip(category)
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (isPlayingThis) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }

                                IconButton(
                                    onClick = {
                                        voiceRecorder.deleteVoiceClip(category)
                                        triggerRefresh++
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
