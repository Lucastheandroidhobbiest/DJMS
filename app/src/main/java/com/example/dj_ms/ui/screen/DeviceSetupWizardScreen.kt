package com.example.dj_ms.ui.screen

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dj_ms.model.GuestLanguage
import com.example.dj_ms.model.LocalAudioOutputInfo
import com.example.dj_ms.model.LocalOutputType
import com.example.dj_ms.model.SpotifyDeviceInfo
import com.example.dj_ms.sync.BillboardClientConnectionState
import com.example.dj_ms.sync.BillboardHostServerState
import com.example.dj_ms.sync.DiscoveredBillboardHost
import com.example.dj_ms.ui.strings.djStrings
import com.example.dj_ms.viewmodel.SpotifyConnectionState
import kotlinx.coroutines.delay

enum class WizardStep {
    CHOOSE_ROLE,
    PHONE_SPEAKER,
    PHONE_WIFI,
    PHONE_SPOTIFY,
    PHONE_PAIR_TABLET,
    PHONE_ALL_SET,
    TABLET_WIFI,
    TABLET_CONNECT
}

private enum class WizardDeviceRole {
    PHONE,
    TABLET
}

private val WizardGreen = Color(0xFF1DB954)
private val WizardGreenDark = Color(0xFF13823D)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeviceSetupWizardScreen(
    hostServerState: BillboardHostServerState,
    clientConnectionState: BillboardClientConnectionState,
    discoveredHosts: List<DiscoveredBillboardHost>,
    isDiscovering: Boolean,
    lastHostAddress: String,
    spotifyState: SpotifyConnectionState,
    spotifyClientId: String,
    localAudioOutput: LocalAudioOutputInfo,
    spotifyDevices: List<SpotifyDeviceInfo>,
    isWifiConnected: Boolean,
    wifiLocalIp: String,
    appLanguage: GuestLanguage,
    onRefreshAudioOutputs: () -> Unit,
    onRefreshNetworkStatus: () -> Unit,
    onOpenBluetoothSettings: () -> Unit,
    onOpenWifiSettings: () -> Unit,
    onOpenSpeakersDialog: () -> Unit,
    onConnectSpotifyOAuth: (String) -> Unit,
    onConnectSpotifyDemo: () -> Unit,
    onToggleHostBroadcast: (Boolean) -> Unit,
    onStartDiscovery: () -> Unit,
    onStopDiscovery: () -> Unit,
    onConnectToHost: (String) -> Unit,
    onLaunchBillboard: () -> Unit,
    onOpenLocalBillboard: () -> Unit,
    onOpenHostSetup: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
    initialStep: WizardStep = WizardStep.CHOOSE_ROLE
) {
    val s = remember(appLanguage) { djStrings(appLanguage) }
    var currentStep by remember { mutableStateOf(initialStep) }
    var manualAddress by remember(lastHostAddress) { mutableStateOf(lastHostAddress) }
    var showManualIpInput by remember { mutableStateOf(false) }

    // Auto-poll live connections while user is on Speaker or Wi-Fi steps so the BIG TICK appears immediately!
    LaunchedEffect(currentStep) {
        when (currentStep) {
            WizardStep.PHONE_SPEAKER -> {
                while (true) {
                    onRefreshAudioOutputs()
                    delay(1_600L)
                }
            }
            WizardStep.PHONE_WIFI, WizardStep.TABLET_WIFI -> {
                while (true) {
                    onRefreshNetworkStatus()
                    delay(1_500L)
                }
            }
            WizardStep.PHONE_PAIR_TABLET -> {
                onRefreshNetworkStatus()
                if (!hostServerState.isHosting) {
                    onToggleHostBroadcast(true)
                }
            }
            else -> Unit
        }
    }

    // Automatically scan local Wi-Fi when on Tablet Connect step
    DisposableEffect(currentStep) {
        if (currentStep == WizardStep.TABLET_CONNECT) {
            onStartDiscovery()
        }
        onDispose {
            if (currentStep == WizardStep.TABLET_CONNECT) {
                onStopDiscovery()
            }
        }
    }

    // Determine live connection statuses for the big green tick!
    val activeSpotifyWifiSpeaker = remember(spotifyDevices) {
        spotifyDevices.firstOrNull { it.isActive && !it.type.equals("Smartphone", ignoreCase = true) }
    }
    val isExternalSpeakerConnected =
        localAudioOutput.type != LocalOutputType.PHONE_SPEAKER || activeSpotifyWifiSpeaker != null
    val connectedSpeakerLabel = remember(localAudioOutput, activeSpotifyWifiSpeaker) {
        when {
            localAudioOutput.type == LocalOutputType.BLUETOOTH -> "${localAudioOutput.name} • Bluetooth"
            localAudioOutput.type == LocalOutputType.WIRED_HEADSET -> "${localAudioOutput.name} • AUX"
            localAudioOutput.type == LocalOutputType.USB -> "${localAudioOutput.name} • USB"
            activeSpotifyWifiSpeaker != null -> "${activeSpotifyWifiSpeaker.name} • Wi-Fi"
            else -> localAudioOutput.name
        }
    }
    val isSpotifyConnected = spotifyState is SpotifyConnectionState.Connected
    val spotifyConnectedLabel = when (spotifyState) {
        is SpotifyConnectionState.Connected -> {
            val mode = if (spotifyState.isDemoMode) "Demo" else "Spotify"
            "${spotifyState.accountName} • $mode"
        }
        else -> ""
    }
    val isTabletLinkedOnPhone = hostServerState.isHosting && hostServerState.connectedClients > 0
    val isTabletConnectedToPhone = clientConnectionState is BillboardClientConnectionState.Connected

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isTabletScreen = maxWidth >= 600.dp
        val isCompactHeight = maxHeight < 650.dp
        var selectedRole by remember(isTabletScreen) {
            mutableStateOf(if (isTabletScreen) WizardDeviceRole.TABLET else WizardDeviceRole.PHONE)
        }

        val (stepIndex, totalSteps) = when (currentStep) {
            WizardStep.CHOOSE_ROLE -> 1 to if (selectedRole == WizardDeviceRole.TABLET) 3 else 6
            WizardStep.PHONE_SPEAKER -> 2 to 6
            WizardStep.PHONE_WIFI -> 3 to 6
            WizardStep.PHONE_SPOTIFY -> 4 to 6
            WizardStep.PHONE_PAIR_TABLET -> 5 to 6
            WizardStep.PHONE_ALL_SET -> 6 to 6
            WizardStep.TABLET_WIFI -> 2 to 3
            WizardStep.TABLET_CONNECT -> 3 to 3
        }

        val progressFraction by animateFloatAsState(
            targetValue = stepIndex.toFloat() / totalSteps.toFloat(),
            animationSpec = tween(durationMillis = 350),
            label = "wizardProgress"
        )

        val goBack: () -> Unit = {
            when (currentStep) {
                WizardStep.CHOOSE_ROLE -> onFinish()
                WizardStep.PHONE_SPEAKER -> currentStep = WizardStep.CHOOSE_ROLE
                WizardStep.PHONE_WIFI -> currentStep = WizardStep.PHONE_SPEAKER
                WizardStep.PHONE_SPOTIFY -> currentStep = WizardStep.PHONE_WIFI
                WizardStep.PHONE_PAIR_TABLET -> currentStep = WizardStep.PHONE_SPOTIFY
                WizardStep.PHONE_ALL_SET -> currentStep = WizardStep.PHONE_PAIR_TABLET
                WizardStep.TABLET_WIFI -> currentStep = WizardStep.CHOOSE_ROLE
                WizardStep.TABLET_CONNECT -> currentStep = WizardStep.TABLET_WIFI
            }
        }

        val goNext: () -> Unit = {
            when (currentStep) {
                WizardStep.CHOOSE_ROLE -> {
                    currentStep = if (selectedRole == WizardDeviceRole.TABLET) {
                        WizardStep.TABLET_WIFI
                    } else {
                        WizardStep.PHONE_SPEAKER
                    }
                }
                WizardStep.PHONE_SPEAKER -> currentStep = WizardStep.PHONE_WIFI
                WizardStep.PHONE_WIFI -> currentStep = WizardStep.PHONE_SPOTIFY
                WizardStep.PHONE_SPOTIFY -> currentStep = WizardStep.PHONE_PAIR_TABLET
                WizardStep.PHONE_PAIR_TABLET -> currentStep = WizardStep.PHONE_ALL_SET
                WizardStep.PHONE_ALL_SET -> onFinish()
                WizardStep.TABLET_WIFI -> currentStep = WizardStep.TABLET_CONNECT
                WizardStep.TABLET_CONNECT -> onLaunchBillboard()
            }
        }

        val isPrimaryNextReady = when (currentStep) {
            WizardStep.CHOOSE_ROLE -> true
            WizardStep.PHONE_SPEAKER -> isExternalSpeakerConnected
            WizardStep.PHONE_WIFI -> isWifiConnected
            WizardStep.PHONE_SPOTIFY -> isSpotifyConnected
            WizardStep.PHONE_PAIR_TABLET -> isTabletLinkedOnPhone
            WizardStep.PHONE_ALL_SET -> true
            WizardStep.TABLET_WIFI -> isWifiConnected
            WizardStep.TABLET_CONNECT -> isTabletConnectedToPhone
        }

        val primaryNextLabel = when (currentStep) {
            WizardStep.PHONE_ALL_SET -> s.wizardPhoneDoneCta
            WizardStep.TABLET_CONNECT -> s.wizardLaunchBillboardCta
            else -> s.wizardNext
        }

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color(0xFF0C0C12),
            topBar = {
                Column {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = Color(0xFF0C0C12),
                            titleContentColor = Color.White,
                            navigationIconContentColor = Color.White,
                            actionIconContentColor = Color.White
                        ),
                        navigationIcon = {
                            IconButton(onClick = goBack) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = s.wizardBack
                                )
                            }
                        },
                        title = {
                            Text(
                                text = s.wizardTitle,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        actions = {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0xFF1E1E2C),
                                modifier = Modifier.padding(end = 12.dp)
                            ) {
                                Text(
                                    text = s.wizardStepCounter(stepIndex, totalSteps),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                            }
                        }
                    )
                    LinearProgressIndicator(
                        progress = { progressFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp),
                        color = WizardGreen,
                        trackColor = Color(0xFF1E1E2C)
                    )
                }
            },
            bottomBar = {
                Surface(
                    color = Color(0xFF14141F),
                    tonalElevation = 6.dp,
                    shadowElevation = 8.dp,
                    border = BorderStroke(1.dp, Color(0xFF2B2B3E))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = goBack,
                            modifier = Modifier.height(54.dp),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, Color(0xFF3E3E54)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = Color.White
                            )
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(s.wizardBack, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = goNext,
                            enabled = isPrimaryNextReady,
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = WizardGreen,
                                contentColor = Color.White,
                                disabledContainerColor = WizardGreen.copy(alpha = 0.35f),
                                disabledContentColor = Color.White.copy(alpha = 0.5f)
                            )
                        ) {
                            Text(
                                text = primaryNextLabel,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            },
            contentWindowInsets = WindowInsets.safeDrawing
        ) { innerPadding ->
            AnimatedContent(
                targetState = currentStep,
                transitionSpec = {
                    (fadeIn(tween(300)) + slideInHorizontally(tween(300)) { it / 12 })
                        .togetherWith(fadeOut(tween(220)) + slideOutHorizontally(tween(220)) { -it / 12 })
                },
                label = "wizardStep",
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) { step ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(
                            horizontal = 24.dp,
                            vertical = if (isCompactHeight) 10.dp else 20.dp
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = if (isTabletScreen) 760.dp else 680.dp)
                            .fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 12.dp else 20.dp)
                    ) {
                        when (step) {
                            // =================================================
                            // STEP 1: CHOOSE ROLE (PHONE vs TABLET)
                            // =================================================
                            WizardStep.CHOOSE_ROLE -> {
                                WizardStepHeader(
                                    icon = Icons.Rounded.Devices,
                                    title = s.wizardStep1Title,
                                    subtitle = s.wizardStep1Sub
                                )

                                if (isTabletScreen) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(IntrinsicSize.Min),
                                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                                    ) {
                                        WizardRoleCard(
                                            icon = Icons.Rounded.Smartphone,
                                            title = s.wizardRolePhoneTitle,
                                            subtitle = s.wizardRolePhoneSub,
                                            recommendedLabel = null,
                                            isSelected = selectedRole == WizardDeviceRole.PHONE,
                                            onClick = { selectedRole = WizardDeviceRole.PHONE },
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                        )
                                        WizardRoleCard(
                                            icon = Icons.Rounded.TabletAndroid,
                                            title = s.wizardRoleTabletTitle,
                                            subtitle = s.wizardRoleTabletSub,
                                            recommendedLabel = s.wizardRecommendedBadge,
                                            isSelected = selectedRole == WizardDeviceRole.TABLET,
                                            onClick = { selectedRole = WizardDeviceRole.TABLET },
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                        )
                                    }
                                } else {
                                    WizardRoleCard(
                                        icon = Icons.Rounded.Smartphone,
                                        title = s.wizardRolePhoneTitle,
                                        subtitle = s.wizardRolePhoneSub,
                                        recommendedLabel = s.wizardRecommendedBadge,
                                        isSelected = selectedRole == WizardDeviceRole.PHONE,
                                        onClick = { selectedRole = WizardDeviceRole.PHONE },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    WizardRoleCard(
                                        icon = Icons.Rounded.TabletAndroid,
                                        title = s.wizardRoleTabletTitle,
                                        subtitle = s.wizardRoleTabletSub,
                                        recommendedLabel = null,
                                        isSelected = selectedRole == WizardDeviceRole.TABLET,
                                        onClick = { selectedRole = WizardDeviceRole.TABLET },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }

                            // =================================================
                            // PHONE STEP 2: SPEAKER (BLUETOOTH / AUX / USB / WIFI)
                            // =================================================
                            WizardStep.PHONE_SPEAKER -> {
                                WizardStepHeader(
                                    icon = Icons.Rounded.SpeakerGroup,
                                    title = s.wizardSpeakerStepTitle,
                                    subtitle = s.wizardSpeakerStepDesc
                                )

                                if (isExternalSpeakerConnected) {
                                    ConnectionEstablishedHero(
                                        detailText = connectedSpeakerLabel,
                                        message = s.wizardConnectionEstablished
                                    )
                                } else {
                                    WizardWaitingCard(text = s.wizardSpeakerWaiting)
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    FilledTonalButton(
                                        onClick = onOpenBluetoothSettings,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(52.dp),
                                        shape = RoundedCornerShape(16.dp)
                                    ) {
                                        Icon(Icons.Rounded.Bluetooth, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = s.wizardSpeakerBluetoothBtn,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = onOpenSpeakersDialog,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(52.dp),
                                        shape = RoundedCornerShape(16.dp)
                                    ) {
                                        Icon(Icons.Rounded.Cast, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = s.wizardSpeakerWifiBtn,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                if (!isExternalSpeakerConnected) {
                                    TextButton(onClick = goNext) {
                                        Text(s.wizardSpeakerUseDeviceLink)
                                    }
                                }
                            }

                            // =================================================
                            // PHONE STEP 3 / TABLET STEP 2: WI-FI CONNECTION
                            // =================================================
                            WizardStep.PHONE_WIFI, WizardStep.TABLET_WIFI -> {
                                val isTabletPath = step == WizardStep.TABLET_WIFI
                                WizardStepHeader(
                                    icon = Icons.Rounded.Wifi,
                                    title = s.wizardWifiStepTitle,
                                    subtitle = if (isTabletPath) s.wizardWifiTabletDesc else s.wizardWifiStepDesc
                                )

                                if (isWifiConnected) {
                                    ConnectionEstablishedHero(
                                        detailText = if (wifiLocalIp.isNotBlank()) "Wi-Fi • $wifiLocalIp" else "Wi-Fi",
                                        message = s.wizardConnectionEstablished
                                    )
                                } else {
                                    WizardWaitingCard(text = s.wizardWifiWaiting)
                                }

                                FilledTonalButton(
                                    onClick = onOpenWifiSettings,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp),
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Icon(Icons.Rounded.Wifi, contentDescription = null, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(s.wizardWifiSettingsBtn, fontWeight = FontWeight.Bold)
                                }

                                if (!isWifiConnected) {
                                    TextButton(onClick = goNext) {
                                        Text(s.wizardSkipStep)
                                    }
                                }
                            }

                            // =================================================
                            // PHONE STEP 4: CONNECT SPOTIFY
                            // =================================================
                            WizardStep.PHONE_SPOTIFY -> {
                                WizardStepHeader(
                                    icon = Icons.Rounded.MusicNote,
                                    title = s.wizardSpotifyStepTitle,
                                    subtitle = s.wizardSpotifyStepDesc
                                )

                                if (isSpotifyConnected) {
                                    ConnectionEstablishedHero(
                                        detailText = spotifyConnectedLabel,
                                        message = s.wizardConnectionEstablished
                                    )
                                } else {
                                    WizardWaitingCard(text = s.wizardSpotifyWaiting)

                                    Button(
                                        onClick = { onConnectSpotifyOAuth(spotifyClientId) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(58.dp),
                                        shape = RoundedCornerShape(18.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = WizardGreen,
                                            contentColor = Color.White
                                        )
                                    ) {
                                        Icon(Icons.Rounded.MusicNote, contentDescription = null)
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = s.wizardSpotifyConnectBtn,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                                        )
                                    }

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        TextButton(onClick = onConnectSpotifyDemo) {
                                            Text(s.wizardSpotifyDemoBtn)
                                        }
                                        TextButton(onClick = goNext) {
                                            Text(s.wizardSkipStep)
                                        }
                                    }
                                }
                            }

                            // =================================================
                            // PHONE STEP 5: PAIR TABLET BILLBOARD
                            // =================================================
                            WizardStep.PHONE_PAIR_TABLET -> {
                                WizardStepHeader(
                                    icon = Icons.Rounded.WifiTethering,
                                    title = s.wizardPhonePairTitle,
                                    subtitle = s.wizardPhonePairDesc
                                )

                                if (isTabletLinkedOnPhone) {
                                    ConnectionEstablishedHero(
                                        detailText = s.wizardPhoneTabletConnected(hostServerState.connectedClients),
                                        message = s.wizardConnectionEstablished
                                    )
                                } else if (!hostServerState.isHosting) {
                                    Button(
                                        onClick = { onToggleHostBroadcast(true) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(58.dp),
                                        shape = RoundedCornerShape(18.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = WizardGreen,
                                            contentColor = Color.White
                                        )
                                    ) {
                                        Icon(Icons.Rounded.WifiTethering, contentDescription = null)
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = s.wizardPhoneTurnOnCta,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                                        )
                                    }
                                } else {
                                    WizardWaitingCard(text = s.wizardPhoneWaitingForTablet)

                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(16.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = s.wizardPhoneIpCaption,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                textAlign = TextAlign.Center
                                            )
                                            Text(
                                                text = hostServerState.hostAddress.ifBlank { "..." },
                                                style = MaterialTheme.typography.headlineSmall.copy(
                                                    fontFamily = FontFamily.Monospace,
                                                    fontWeight = FontWeight.Black,
                                                    letterSpacing = 1.sp
                                                ),
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }

                                if (!isTabletLinkedOnPhone) {
                                    TextButton(onClick = goNext) {
                                        Text(s.wizardPhoneSkipTabletLink)
                                    }
                                }
                            }

                            // =================================================
                            // PHONE STEP 6: ALL SET!
                            // =================================================
                            WizardStep.PHONE_ALL_SET -> {
                                ConnectionEstablishedHero(
                                    detailText = s.wizardPhoneAllSetTitle,
                                    message = s.wizardPhoneAllSetDesc
                                )

                                FilledTonalButton(
                                    onClick = onOpenHostSetup,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(56.dp),
                                    shape = RoundedCornerShape(18.dp)
                                ) {
                                    Icon(Icons.Rounded.Tune, contentDescription = null)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = s.wizardPhoneOpenSetupCta,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                                    )
                                }
                            }

                            // =================================================
                            // TABLET STEP 3: CONNECT TO HOST PHONE
                            // =================================================
                            WizardStep.TABLET_CONNECT -> {
                                WizardStepHeader(
                                    icon = Icons.Rounded.Tv,
                                    title = s.wizardTabletLinkTitle,
                                    subtitle = s.wizardTabletLinkDesc
                                )

                                when (val cs = clientConnectionState) {
                                    is BillboardClientConnectionState.Connected -> {
                                        ConnectionEstablishedHero(
                                            detailText = "${cs.hostDeviceName} • ${cs.hostAddress}",
                                            message = s.wizardConnectionEstablished
                                        )
                                    }

                                    is BillboardClientConnectionState.Connecting -> {
                                        WizardWaitingCard(text = s.wizardTabletConnecting)
                                    }

                                    else -> {
                                        val reconnectError = (cs as? BillboardClientConnectionState.Reconnecting)
                                        if (reconnectError != null) {
                                            Surface(
                                                shape = RoundedCornerShape(16.dp),
                                                color = MaterialTheme.colorScheme.errorContainer,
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
                                                        imageVector = Icons.Rounded.Warning,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onErrorContainer,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                    Text(
                                                        text = "${reconnectError.hostAddress}: ${reconnectError.errorMessage}",
                                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }

                                        if (discoveredHosts.isNotEmpty()) {
                                            Column(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                discoveredHosts.forEach { host ->
                                                    Surface(
                                                        onClick = { onConnectToHost(host.addressWithPort) },
                                                        shape = RoundedCornerShape(22.dp),
                                                        color = WizardGreen,
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        Row(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .padding(horizontal = 20.dp, vertical = 18.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.SpaceBetween
                                                        ) {
                                                            Row(
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                                                modifier = Modifier.weight(1f)
                                                            ) {
                                                                Icon(
                                                                    imageVector = Icons.Rounded.Smartphone,
                                                                    contentDescription = null,
                                                                    tint = Color.White,
                                                                    modifier = Modifier.size(32.dp)
                                                                )
                                                                Column {
                                                                    Text(
                                                                        text = host.serviceName,
                                                                        style = MaterialTheme.typography.titleMedium.copy(
                                                                            fontWeight = FontWeight.ExtraBold
                                                                        ),
                                                                        color = Color.White
                                                                    )
                                                                    Text(
                                                                        text = "${s.wizardTabletFoundHost} (${host.addressWithPort})",
                                                                        style = MaterialTheme.typography.labelMedium,
                                                                        color = Color.White.copy(alpha = 0.92f)
                                                                    )
                                                                }
                                                            }
                                                            Icon(
                                                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                                                contentDescription = null,
                                                                tint = Color.White,
                                                                modifier = Modifier.size(26.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        } else {
                                            WizardWaitingCard(
                                                text = if (isDiscovering) s.billboardScanningHosts else s.billboardNoHostsFound,
                                                trailingAction = {
                                                    IconButton(
                                                        onClick = {
                                                            onStopDiscovery()
                                                            onStartDiscovery()
                                                        }
                                                    ) {
                                                        Icon(Icons.Rounded.Refresh, contentDescription = s.refreshLabel)
                                                    }
                                                }
                                            )
                                        }

                                        // Clean collapsible manual IP option (hidden unless user taps!)
                                        TextButton(onClick = { showManualIpInput = !showManualIpInput }) {
                                            Icon(
                                                imageVector = if (showManualIpInput) Icons.Rounded.ExpandLess else Icons.Rounded.Keyboard,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(s.wizardTabletManualToggle)
                                        }

                                        if (showManualIpInput) {
                                            Card(
                                                modifier = Modifier.fillMaxWidth(),
                                                shape = RoundedCornerShape(18.dp),
                                                colors = CardDefaults.cardColors(
                                                    containerColor = Color(0xFF161622)
                                                ),
                                                border = BorderStroke(1.dp, Color(0xFF2B2B3E))
                                            ) {
                                                if (isTabletScreen) {
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(12.dp),
                                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        OutlinedTextField(
                                                            value = manualAddress,
                                                            onValueChange = { manualAddress = it },
                                                            label = { Text(s.billboardManualIpLabel, color = Color.LightGray) },
                                                            placeholder = { Text("192.168.1.42:8765", color = Color.Gray) },
                                                            singleLine = true,
                                                            colors = OutlinedTextFieldDefaults.colors(
                                                                focusedTextColor = Color.White,
                                                                unfocusedTextColor = Color.White,
                                                                focusedBorderColor = Color(0xFF1DB954),
                                                                unfocusedBorderColor = Color(0xFF3E3E54),
                                                                focusedContainerColor = Color(0xFF1C1C2A),
                                                                unfocusedContainerColor = Color(0xFF1C1C2A)
                                                            ),
                                                            modifier = Modifier.weight(1f),
                                                            shape = RoundedCornerShape(14.dp)
                                                        )
                                                        Button(
                                                            onClick = { onConnectToHost(manualAddress) },
                                                            enabled = manualAddress.isNotBlank(),
                                                            modifier = Modifier.height(54.dp),
                                                            shape = RoundedCornerShape(14.dp)
                                                        ) {
                                                            Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                                                            Spacer(modifier = Modifier.width(6.dp))
                                                            Text(s.billboardConnectAndOpen, fontWeight = FontWeight.Bold)
                                                        }
                                                    }
                                                } else {
                                                    Column(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(14.dp),
                                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                                    ) {
                                                        OutlinedTextField(
                                                            value = manualAddress,
                                                            onValueChange = { manualAddress = it },
                                                            label = { Text(s.billboardManualIpLabel, color = Color.LightGray) },
                                                            placeholder = { Text("192.168.1.42:8765", color = Color.Gray) },
                                                            singleLine = true,
                                                            colors = OutlinedTextFieldDefaults.colors(
                                                                focusedTextColor = Color.White,
                                                                unfocusedTextColor = Color.White,
                                                                focusedBorderColor = Color(0xFF1DB954),
                                                                unfocusedBorderColor = Color(0xFF3E3E54),
                                                                focusedContainerColor = Color(0xFF1C1C2A),
                                                                unfocusedContainerColor = Color(0xFF1C1C2A)
                                                            ),
                                                            modifier = Modifier.fillMaxWidth(),
                                                            shape = RoundedCornerShape(14.dp)
                                                        )
                                                        Button(
                                                            onClick = { onConnectToHost(manualAddress) },
                                                            enabled = manualAddress.isNotBlank(),
                                                            modifier = Modifier.fillMaxWidth(),
                                                            shape = RoundedCornerShape(14.dp)
                                                        ) {
                                                            Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                                                            Spacer(modifier = Modifier.width(8.dp))
                                                            Text(s.billboardConnectAndOpen, fontWeight = FontWeight.Bold)
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        TextButton(onClick = onOpenLocalBillboard) {
                                            Text(s.wizardOpenStandaloneCta)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WizardStepHeader(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = Color(0xFF1E1E2C),
            modifier = Modifier.size(64.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = WizardGreen,
                    modifier = Modifier.size(32.dp)
                )
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black),
            color = Color.White,
            textAlign = TextAlign.Center
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyLarge,
            color = Color(0xFFB0B0C4),
            textAlign = TextAlign.Center
        )
    }
}

/**
 * Large animated green checkmark hero shown whenever a connection (Bluetooth, AUX, USB, Wi-Fi,
 * Spotify, or Phone <-> Tablet) is established!
 */
@Composable
private fun ConnectionEstablishedHero(
    detailText: String,
    message: String
) {
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }
    val tickScale by animateFloatAsState(
        targetValue = if (appeared) 1f else 0.55f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "bigTickScale"
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = WizardGreen.copy(alpha = 0.13f)
        ),
        border = BorderStroke(2.dp, WizardGreen)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = WizardGreen,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .size(82.dp)
                    .scale(tickScale)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(50.dp)
                    )
                }
            }

            if (detailText.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = WizardGreen.copy(alpha = 0.2f)
                ) {
                    Text(
                        text = detailText,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = WizardGreenDark,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Text(
                text = message,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = WizardGreenDark,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun WizardWaitingCard(
    text: String,
    trailingAction: (@Composable () -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color(0xFF161622),
        border = BorderStroke(1.dp, Color(0xFF2B2B3E)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(24.dp),
                strokeWidth = 2.8.dp,
                color = Color(0xFF1DB954)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White,
                modifier = Modifier.weight(1f)
            )
            trailingAction?.invoke()
        }
    }
}

@Composable
private fun WizardRoleCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    recommendedLabel: String?,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = if (isSelected) WizardGreen else Color(0xFF8E8EA8)
    Card(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) {
                WizardGreen.copy(alpha = 0.18f)
            } else {
                Color(0xFF161622)
            }
        ),
        border = BorderStroke(
            width = if (isSelected) 2.2.dp else 1.dp,
            color = if (isSelected) WizardGreen else Color(0xFF2D2D40)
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
                Surface(
                    shape = CircleShape,
                    color = accent.copy(alpha = 0.18f),
                    modifier = Modifier.size(54.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (recommendedLabel != null) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = WizardGreen
                        ) {
                            Text(
                                text = recommendedLabel,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White
                            )
                        }
                    }
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = WizardGreen,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }

            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = Color.White
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFC0C0D4)
            )
        }
    }
}
