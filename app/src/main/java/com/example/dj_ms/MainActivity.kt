package com.example.dj_ms

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.example.dj_ms.model.GuestLanguage
import com.example.dj_ms.sync.BillboardClientConnectionState
import com.example.dj_ms.ui.components.BillboardLinkDialog
import com.example.dj_ms.ui.components.LanguageSelectionScreen
import com.example.dj_ms.ui.components.SpeakerOutputDialog
import com.example.dj_ms.ui.screen.BarOrdersLogScreen
import com.example.dj_ms.ui.screen.BillboardScreen
import com.example.dj_ms.ui.screen.DeviceSetupWizardScreen
import com.example.dj_ms.ui.screen.DjMixDeckScreen
import com.example.dj_ms.ui.screen.GuestListScreen
import com.example.dj_ms.ui.screen.HomeScreen
import com.example.dj_ms.ui.screen.HostDashboardScreen
import com.example.dj_ms.ui.screen.PartyRecapScreen
import com.example.dj_ms.ui.screen.PracticalPrePartyNotesScreen
import com.example.dj_ms.ui.screen.PrePartyPlannerScreen
import com.example.dj_ms.ui.screen.WizardStep
import com.example.dj_ms.ui.strings.djStrings
import com.example.dj_ms.ui.theme.Dj_MSTheme
import com.example.dj_ms.viewmodel.DjPartyViewModel
import com.example.dj_ms.viewmodel.SpotifyConnectionState
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@Serializable
private data object HomeRoute : NavKey

@Serializable
private data object SetupRoute : NavKey

@Serializable
private data object GuestListRoute : NavKey

@Serializable
private data object BarOrdersLogRoute : NavKey

@Serializable
private data object BillboardRoute : NavKey

@Serializable
private data object DeviceWizardRoute : NavKey

@Serializable
private data object PrePartyPlannerRoute : NavKey

@Serializable
private data object DjMixDeckRoute : NavKey

class MainActivity : ComponentActivity() {

    private val viewModel: DjPartyViewModel by viewModels()

    private fun isTabletScreen(): Boolean = resources.configuration.smallestScreenWidthDp >= 600

    private fun enforceDeviceOrientation() {
        requestedOrientation = if (isTabletScreen()) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntent(intent)

        val isTabletDevice = isTabletScreen()
        enforceDeviceOrientation()
        if (isTabletDevice) {
            viewModel.setTabletBillboardMode()
        }

        setContent {
            Dj_MSTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    val context = LocalContext.current
                    val hostSettings by viewModel.hostSettings.collectAsStateWithLifecycle()
                    val spotifyState by viewModel.spotifyState.collectAsStateWithLifecycle()
                    val activeSession by viewModel.activeSession.collectAsStateWithLifecycle()
                    val activityWindow = (context as? Activity)?.window
                    val activity = context as? Activity

                    DisposableEffect(isTabletDevice, activeSession) {
                        if (isTabletDevice) {
                            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                        } else {
                            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                        }

                        // Always force 100% maximum screen brightness and keep screen awake while using DJ-MS
                        activityWindow?.let { win ->
                            val lp = win.attributes
                            lp.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_FULL
                            win.attributes = lp
                            win.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                        }
                        onDispose { }
                    }
                    val isWithinScheduledWindow by viewModel.isWithinScheduledWindow.collectAsStateWithLifecycle()
                    val activeSpeaker by viewModel.activeSpeaker.collectAsStateWithLifecycle()
                    val isDucked by viewModel.isDucked.collectAsStateWithLifecycle()
                    val isCrowdMuted by viewModel.isCrowdMuted.collectAsStateWithLifecycle()
                    val isPlaybackPaused by viewModel.isPlaybackPaused.collectAsStateWithLifecycle()
                    val djVolumeFraction by viewModel.djVolumeFraction.collectAsStateWithLifecycle()
                    val isSpeaking by viewModel.isSpeaking.collectAsStateWithLifecycle()
                    val isEndingParty by viewModel.isEndingParty.collectAsStateWithLifecycle()
                    val lastSpokenText by viewModel.lastSpokenText.collectAsStateWithLifecycle()
                    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
                    val messages by viewModel.messages.collectAsStateWithLifecycle()
                    val queue by viewModel.queue.collectAsStateWithLifecycle()
                    val currentTrack by viewModel.currentTrack.collectAsStateWithLifecycle()
                    val appLanguage by viewModel.appLanguage.collectAsStateWithLifecycle()
                    val s = remember(appLanguage) { djStrings(appLanguage) }
                    val showLanguagePicker by viewModel.showLanguagePicker.collectAsStateWithLifecycle()
                    val showSetupWizard by viewModel.showSetupWizard.collectAsStateWithLifecycle()
                    val showPrePartyNotes by viewModel.showPrePartyNotes.collectAsStateWithLifecycle()
                    val isPreparingNewPartyPrompt by viewModel.isPreparingNewPartyPrompt.collectAsStateWithLifecycle()
                    val localAudioOutput by viewModel.localAudioOutput.collectAsStateWithLifecycle()
                    val spotifyDevices by viewModel.spotifyDevices.collectAsStateWithLifecycle()
                    val isLoadingDevices by viewModel.isLoadingDevices.collectAsStateWithLifecycle()
                    val lastPartyRecap by viewModel.lastPartyRecap.collectAsStateWithLifecycle()
                    val dinnerRemainingSeconds by viewModel.dinnerRemainingSeconds.collectAsStateWithLifecycle()
                    val wrapUpRemainingSeconds by viewModel.wrapUpRemainingSeconds.collectAsStateWithLifecycle()
                    val hostReplyAdvisories by viewModel.hostReplyAdvisories.collectAsStateWithLifecycle()
                    val earlyRequests by viewModel.earlyRequests.collectAsStateWithLifecycle()
                    val billboardHostState by viewModel.billboardHostState.collectAsStateWithLifecycle()
                    val billboardClientState by viewModel.billboardClientState.collectAsStateWithLifecycle()
                    val discoveredBillboardHosts by viewModel.discoveredBillboardHosts.collectAsStateWithLifecycle()
                    val isDiscoveringBillboardHosts by viewModel.isDiscoveringBillboardHosts.collectAsStateWithLifecycle()
                    val remoteBillboardSnapshot by viewModel.remoteBillboardSnapshot.collectAsStateWithLifecycle()
                    val lastBillboardHostAddress by viewModel.lastBillboardHostAddress.collectAsStateWithLifecycle()
                    val isWifiConnected by viewModel.isWifiConnected.collectAsStateWithLifecycle()
                    val wifiLocalIp by viewModel.wifiLocalIp.collectAsStateWithLifecycle()
                    val barOrders by viewModel.barOrders.collectAsStateWithLifecycle()
                    val crowdVibe by viewModel.crowdVibe.collectAsStateWithLifecycle()
                    val activeBeverageSpotlight by viewModel.activeBeverageSpotlight.collectAsStateWithLifecycle()
                    val beverageIntelligence by viewModel.beverageIntelligence.collectAsStateWithLifecycle()

                    var showSpeakerDialog by remember { mutableStateOf(false) }
                    var showBillboardLinkDialog by remember { mutableStateOf(false) }
                    var showSmsPermissionRationaleDialog by remember { mutableStateOf(false) }

                    val smsPermissionLauncher = rememberLauncherForActivityResult(
                        contract = ActivityResultContracts.RequestMultiplePermissions(),
                    ) { results ->
                        val granted = (results[Manifest.permission.RECEIVE_SMS] == true) &&
                            (results[Manifest.permission.SEND_SMS] == true)
                        if (granted) {
                            viewModel.setLiveSmsEnabled(true)
                        } else {
                            viewModel.setLiveSmsEnabled(false)
                            showSmsPermissionRationaleDialog = true
                        }
                    }

                    val contactsPermissionLauncher = rememberLauncherForActivityResult(
                        contract = ActivityResultContracts.RequestPermission(),
                    ) { granted ->
                        viewModel.setContactsLookupEnabled(granted)
                    }

                    var pendingLocalNetworkAction by remember { mutableStateOf<(() -> Unit)?>(null) }
                    val localNetworkPermissionLauncher = rememberLauncherForActivityResult(
                        contract = ActivityResultContracts.RequestPermission(),
                    ) { granted ->
                        val action = pendingLocalNetworkAction
                        pendingLocalNetworkAction = null
                        if (granted) {
                            action?.invoke()
                        }
                    }

                    fun runWithLocalNetworkPermission(action: () -> Unit) {
                        if (Build.VERSION.SDK_INT >= 37) {
                            val perm = "android.permission.ACCESS_LOCAL_NETWORK"
                            val hasPerm = ContextCompat.checkSelfPermission(
                                context,
                                perm
                            ) == PackageManager.PERMISSION_GRANTED
                            if (!hasPerm) {
                                pendingLocalNetworkAction = action
                                localNetworkPermissionLauncher.launch(perm)
                                return
                            }
                        }
                        action()
                    }

                    val configuration = LocalConfiguration.current
                    val isTablet = configuration.smallestScreenWidthDp >= 600
                    val initialRoute = if (isTablet) BillboardRoute else HomeRoute
                    val backStack = rememberNavBackStack(initialRoute)
                    val coroutineScope = rememberCoroutineScope()

                    // Automatically switch back to Standby Home Screen once party fade-out & stop completes
                    LaunchedEffect(Unit) {
                        viewModel.partyEndedEvent.collect {
                            while (backStack.size > 1) {
                                backStack.removeLastOrNull()
                            }
                        }
                    }

                    val currentRoute = backStack.lastOrNull() ?: HomeRoute
                    val currentRecap = lastPartyRecap
                    val showBottomBar = !isTablet && currentRoute != BillboardRoute && !showLanguagePicker && !showSetupWizard && !showPrePartyNotes && currentRecap == null

                    Scaffold(
                        modifier = Modifier.fillMaxSize(),
                        bottomBar = {
                            if (showBottomBar) {
                                NavigationBar(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                    tonalElevation = 6.dp
                                ) {
                                    NavigationBarItem(
                                        selected = currentRoute is HomeRoute,
                                        onClick = {
                                            while (backStack.size > 1) { backStack.removeLastOrNull() }
                                        },
                                        icon = { Icon(Icons.Rounded.Home, contentDescription = null) },
                                        label = { Text(if (appLanguage == GuestLanguage.DANISH) "Hjem" else "Home") }
                                    )
                                    NavigationBarItem(
                                        selected = currentRoute is PrePartyPlannerRoute,
                                        onClick = {
                                            if (currentRoute !is PrePartyPlannerRoute) {
                                                while (backStack.size > 1) { backStack.removeLastOrNull() }
                                                backStack.add(PrePartyPlannerRoute)
                                            }
                                        },
                                        icon = { Icon(Icons.Rounded.EventNote, contentDescription = null) },
                                        label = { Text(if (appLanguage == GuestLanguage.DANISH) "Planlægger" else "Planner") }
                                    )
                                    NavigationBarItem(
                                        selected = currentRoute is DjMixDeckRoute,
                                        onClick = {
                                            if (currentRoute !is DjMixDeckRoute) {
                                                while (backStack.size > 1) { backStack.removeLastOrNull() }
                                                backStack.add(DjMixDeckRoute)
                                            }
                                        },
                                        icon = { Icon(Icons.Rounded.Album, contentDescription = null) },
                                        label = { Text("DJ Deck") }
                                    )
                                    NavigationBarItem(
                                        selected = currentRoute is GuestListRoute,
                                        onClick = {
                                            if (currentRoute !is GuestListRoute) {
                                                while (backStack.size > 1) { backStack.removeLastOrNull() }
                                                backStack.add(GuestListRoute)
                                            }
                                        },
                                        icon = { Icon(Icons.Rounded.People, contentDescription = null) },
                                        label = { Text(if (appLanguage == GuestLanguage.DANISH) "Gæster" else "Guests") }
                                    )
                                    NavigationBarItem(
                                        selected = currentRoute is SetupRoute || currentRoute is DeviceWizardRoute,
                                        onClick = {
                                            if (currentRoute !is SetupRoute) {
                                                while (backStack.size > 1) { backStack.removeLastOrNull() }
                                                backStack.add(SetupRoute)
                                            }
                                        },
                                        icon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
                                        label = { Text(if (appLanguage == GuestLanguage.DANISH) "Styring af fremviser" else "Setup of infoscreen") }
                                    )
                                }
                            }
                        }
                    ) { innerPadding ->
                        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                            if (currentRecap != null) {
                                PartyRecapScreen(
                                    recap = currentRecap,
                                    appLanguage = appLanguage,
                                    onPrepareNextParty = { viewModel.dismissRecapAndPrepareNextParty() },
                                    barOrders = barOrders,
                                    onClearGuestData = { viewModel.clearGuestDataAfterParty() }
                                )
                            } else if (showLanguagePicker) {
                        LanguageSelectionScreen(
                            isPreparingNewParty = isPreparingNewPartyPrompt,
                            onSelectLanguage = { viewModel.selectAppLanguage(it) }
                        )
                    } else if (showSetupWizard) {
                        DeviceSetupWizardScreen(
                            hostServerState = billboardHostState,
                            clientConnectionState = billboardClientState,
                            discoveredHosts = discoveredBillboardHosts,
                            isDiscovering = isDiscoveringBillboardHosts,
                            lastHostAddress = lastBillboardHostAddress,
                            spotifyState = spotifyState,
                            spotifyClientId = hostSettings.spotifyClientId,
                            localAudioOutput = localAudioOutput,
                            spotifyDevices = spotifyDevices,
                            isWifiConnected = isWifiConnected,
                            wifiLocalIp = wifiLocalIp,
                            appLanguage = appLanguage,
                            onRefreshAudioOutputs = { viewModel.refreshAudioOutputs() },
                            onRefreshNetworkStatus = { viewModel.refreshNetworkStatus() },
                            onOpenBluetoothSettings = {
                                val intent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
                                runCatching { startActivity(intent) }
                            },
                            onOpenWifiSettings = {
                                val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                    Intent(Settings.Panel.ACTION_WIFI)
                                } else {
                                    Intent(Settings.ACTION_WIFI_SETTINGS)
                                }
                                runCatching { startActivity(intent) }.onFailure {
                                    runCatching { startActivity(Intent(Settings.ACTION_WIFI_SETTINGS)) }
                                }
                            },
                            onOpenSpeakersDialog = { showSpeakerDialog = true },
                            onConnectSpotifyOAuth = { clientId ->
                                coroutineScope.launch {
                                    val authIntent = viewModel.prepareSpotifyLoginIntent(clientId)
                                    if (authIntent != null) {
                                        runCatching { startActivity(authIntent) }
                                    }
                                }
                            },
                            onConnectSpotifyDemo = { viewModel.connectSpotifyDemo() },
                            onToggleHostBroadcast = { enabled ->
                                if (enabled) {
                                    runWithLocalNetworkPermission {
                                        viewModel.setBillboardHostBroadcastEnabled(true)
                                    }
                                } else {
                                    viewModel.setBillboardHostBroadcastEnabled(false)
                                }
                            },
                            onStartDiscovery = {
                                runWithLocalNetworkPermission {
                                    viewModel.startBillboardHostDiscovery()
                                }
                            },
                            onStopDiscovery = { viewModel.stopBillboardHostDiscovery() },
                            onConnectToHost = { addr ->
                                runWithLocalNetworkPermission {
                                    viewModel.connectToRemoteBillboardHost(addr)
                                }
                            },
                            onLaunchBillboard = { viewModel.proceedFromSetupWizard() },
                            onOpenLocalBillboard = {
                                viewModel.disconnectRemoteBillboard()
                                viewModel.proceedFromSetupWizard()
                            },
                            onOpenHostSetup = { viewModel.proceedFromSetupWizard() },
                            onFinish = { viewModel.proceedFromSetupWizard() }
                        )
                    } else if (showPrePartyNotes) {
                        PracticalPrePartyNotesScreen(
                            hostSettings = hostSettings,
                            billboardHostState = billboardHostState,
                            appLanguage = appLanguage,
                            onStartPartyNow = { viewModel.startPartyFromNotes() },
                            onProceedToStandbyHome = { viewModel.proceedFromPrePartyNotesToHome() },
                            onOpenSetupGuide = { viewModel.openLanguagePicker(forNewParty = false) }
                        )
                    } else {
                        NavDisplay(
                            backStack = backStack,
                            onBack = {
                                if (backStack.lastOrNull() == BillboardRoute) {
                                    viewModel.disconnectRemoteBillboard()
                                }
                                if (backStack.size > 1) {
                                    backStack.removeLastOrNull()
                                }
                            },
                            entryProvider = { key ->
                                when (key) {
                                    is HomeRoute -> NavEntry(key) {
                                        HomeScreen(
                                            hostSettings = hostSettings,
                                            spotifyState = spotifyState,
                                            activeSession = activeSession,
                                            isWithinScheduledWindow = isWithinScheduledWindow,
                                            currentTrack = currentTrack,
                                            queue = queue,
                                            messages = messages,
                                            activeSpeaker = activeSpeaker,
                                            isDucked = isDucked,
                                            isSpeaking = isSpeaking,
                                            isEndingParty = isEndingParty,
                                            lastSpokenText = lastSpokenText,
                                            statusBanner = statusBanner,
                                            onOpenSetup = { backStack.add(SetupRoute) },
                                            onStartParty = { viewModel.startParty() },
                                            onEndParty = { viewModel.endParty() },
                                            onDismissBanner = { viewModel.clearStatusBanner() },
                                            onSubmitGuestWish = { senderKey, name, text ->
                                                viewModel.simulateGuestMessage(senderKey, name, text)
                                            },
                                            onResumeMusic = { viewModel.resumeMusicFromHost() },
                                            appLanguage = appLanguage,
                                            onOpenLanguagePicker = { viewModel.openLanguagePicker(forNewParty = false) },
                                            onTriggerBoogieWoogie = { viewModel.triggerBoogieWoogieHeyDrop() },
                                            onOpenSpeakerSwitcher = { showSpeakerDialog = true },
                                            onCalloutLatestWishes = { viewModel.announceLatestRequestersOverSpeaker() },
                                            dinnerRemainingSeconds = dinnerRemainingSeconds,
                                            onStartPartyTimeNow = { viewModel.skipDinnerToPartyTime() },
                                            hostReplyAdvisories = hostReplyAdvisories,
                                            earlyRequests = earlyRequests,
                                            onOverrideEarlyRequest = { early -> viewModel.overrideEarlyRequest(early) },
                                            onDismissHostAdvisory = { viewModel.dismissHostAdvisory(it) },
                                            onReplyToAdvisorySms = { phone ->
                                                val smsIntent = Intent(Intent.ACTION_SENDTO, "smsto:$phone".toUri())
                                                runCatching { startActivity(smsIntent) }
                                            },
                                            wrapUpRemainingSeconds = wrapUpRemainingSeconds,
                                            onFadeOutNow = { viewModel.fadeOutAndFinishParty() },
                                            onOpenBillboard = { showBillboardLinkDialog = true },
                                            onOpenGuestList = { backStack.add(GuestListRoute) },
                                            billboardHostState = billboardHostState,
                                            onOpenSetupGuide = {
                                                if (backStack.lastOrNull() != DeviceWizardRoute) {
                                                    backStack.add(DeviceWizardRoute)
                                                }
                                            },
                                            onOpenDeviceWizard = {
                                                if (backStack.lastOrNull() != DeviceWizardRoute) {
                                                    backStack.add(DeviceWizardRoute)
                                                }
                                            },
                                            onOpenPrePartyPlanner = {
                                                backStack.add(PrePartyPlannerRoute)
                                            },
                                            onOpenDjMixDeck = {
                                                backStack.add(DjMixDeckRoute)
                                            },
                                            barOrders = barOrders,
                                            crowdVibe = crowdVibe,
                                            onQueueVibeRecommendation = { rec ->
                                                viewModel.queueVibeRecommendation(rec)
                                            },
                                            beverageIntelligence = beverageIntelligence,
                                            onTriggerHighDemandSpotlight = { viewModel.triggerHighDemandSpotlightNow() },
                                            onTriggerDrinkSpotlight = { item -> viewModel.triggerPopularDrinkSpotlight(item) },
                                            onDismissSpotlight = { viewModel.dismissBeverageSpotlight() }
                                        )
                                    }

                                    is SetupRoute -> NavEntry(key) {
                                        HostDashboardScreen(
                                            hostSettings = hostSettings,
                                            spotifyState = spotifyState,
                                            activeSession = activeSession,
                                            currentTrack = currentTrack,
                                            activeSpeaker = activeSpeaker,
                                            isDucked = isDucked,
                                            isSpeaking = isSpeaking,
                                            isEndingParty = isEndingParty,
                                            lastSpokenText = lastSpokenText,
                                            statusBanner = statusBanner,
                                            queueCount = queue.size,
                                            shoutoutCount = messages.size,
                                            messages = messages,
                                            onSendSmsReply = { phone, text -> viewModel.sendHostSmsReply(phone, text) },
                                            onUpdateSettings = { viewModel.updateHostSettings(it) },
                                            onConnectSpotifyOAuth = { clientId ->
                                                coroutineScope.launch {
                                                    val authIntent = viewModel.prepareSpotifyLoginIntent(clientId)
                                                    if (authIntent != null) {
                                                        runCatching { startActivity(authIntent) }
                                                    }
                                                }
                                            },
                                            onConnectSpotifyDemo = { viewModel.connectSpotifyDemo() },
                                            onDisconnectSpotify = { viewModel.disconnectSpotify() },
                                            onToggleLiveSms = { enable ->
                                                if (!enable) {
                                                    viewModel.setLiveSmsEnabled(false)
                                                } else {
                                                    val hasReceive = ContextCompat.checkSelfPermission(
                                                        context,
                                                        Manifest.permission.RECEIVE_SMS
                                                    ) == PackageManager.PERMISSION_GRANTED
                                                    val hasSend = ContextCompat.checkSelfPermission(
                                                        context,
                                                        Manifest.permission.SEND_SMS
                                                    ) == PackageManager.PERMISSION_GRANTED
                                                    if (hasReceive && hasSend) {
                                                        viewModel.setLiveSmsEnabled(true)
                                                    } else {
                                                        smsPermissionLauncher.launch(
                                                            arrayOf(
                                                                Manifest.permission.RECEIVE_SMS,
                                                                Manifest.permission.SEND_SMS
                                                            )
                                                        )
                                                    }
                                                }
                                            },
                                            onStartParty = {
                                                viewModel.startParty()
                                                // Return straight to the Live Party Home Screen!
                                                while (backStack.size > 1) {
                                                    backStack.removeLastOrNull()
                                                }
                                            },
                                            onEndParty = {
                                                viewModel.endParty()
                                                if (hostSettings.wrapUpTrackQuery.isNotBlank()) {
                                                    while (backStack.size > 1) {
                                                        backStack.removeLastOrNull()
                                                    }
                                                }
                                            },
                                            onPreviewIntro = { viewModel.previewIntroSpeech() },
                                            onAnnounceCommands = { viewModel.announceKeyCommands() },
                                            onResumeMusic = { viewModel.resumeMusicFromHost() },
                                            onPlayNextOrSync = {
                                                val isDemo = (spotifyState as? SpotifyConnectionState.Connected)?.isDemoMode ?: true
                                                if (isDemo) viewModel.playNextTrack() else viewModel.syncSpotifyQueue()
                                            },
                                            onDismissBanner = { viewModel.clearStatusBanner() },
                                            onBackToHome = {
                                                if (backStack.size > 1) {
                                                    backStack.removeLastOrNull()
                                                }
                                            },
                                            appLanguage = appLanguage,
                                            onToggleContactsLookup = { enable ->
                                                if (!enable) {
                                                    viewModel.setContactsLookupEnabled(false)
                                                } else {
                                                    val hasContacts = ContextCompat.checkSelfPermission(
                                                        context,
                                                        Manifest.permission.READ_CONTACTS
                                                    ) == PackageManager.PERMISSION_GRANTED
                                                    if (hasContacts) {
                                                        viewModel.setContactsLookupEnabled(true)
                                                    } else {
                                                        contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                                                    }
                                                }
                                            },
                                            onToggleGuestDjDeck = { enable ->
                                                viewModel.setAllowGuestDjDeck(enable)
                                            },
                                            onOpenSpeakerSwitcher = { showSpeakerDialog = true },
                                            barOrders = barOrders,
                                            onOpenGuestList = { backStack.add(GuestListRoute) },
                                            onOpenBarOrdersLog = { backStack.add(BarOrdersLogRoute) },
                                            hostVoiceRecorder = viewModel.hostVoiceRecorder,
                                            onOpenSetupGuide = {
                                                if (backStack.lastOrNull() != DeviceWizardRoute) {
                                                    backStack.add(DeviceWizardRoute)
                                                }
                                            }
                                        )
                                    }

                                    is GuestListRoute -> NavEntry(key) {
                                        GuestListScreen(
                                            hostSettings = hostSettings,
                                            messages = messages,
                                            onUpdateSettings = { viewModel.updateHostSettings(it) },
                                            onSendSmsReply = { phone, text -> viewModel.sendHostSmsReply(phone, text) },
                                            onBack = {
                                                if (backStack.size > 1) {
                                                    backStack.removeLastOrNull()
                                                }
                                            },
                                            appLanguage = appLanguage
                                        )
                                    }

                                    is BarOrdersLogRoute -> NavEntry(key) {
                                        BarOrdersLogScreen(
                                            orders = barOrders,
                                            messages = messages,
                                            earlyRequests = earlyRequests,
                                            onTogglePaidStatus = { viewModel.toggleBarOrderPaidStatus(it) },
                                            onBack = {
                                                if (backStack.size > 1) {
                                                    backStack.removeLastOrNull()
                                                }
                                            },
                                            appLanguage = appLanguage,
                                            beverageIntelligence = beverageIntelligence,
                                            onTriggerHighDemandSpotlight = { viewModel.triggerHighDemandSpotlightNow() },
                                            onTriggerDrinkSpotlight = { item -> viewModel.triggerPopularDrinkSpotlight(item) },
                                            onDismissSpotlight = { viewModel.dismissBeverageSpotlight() }
                                        )
                                    }

                                    is BillboardRoute -> NavEntry(key) {
                                        val isCompanionMode = billboardClientState !is BillboardClientConnectionState.Disconnected
                                        val remote = remoteBillboardSnapshot
                                        val activeLang = if ((isCompanionMode) && (remote != null)) {
                                            remote.appLanguage
                                        } else {
                                            appLanguage
                                        }
                                        val boardStrings = remember(activeLang) { djStrings(activeLang) }
                                        val syncLabel = when (val cs = billboardClientState) {
                                            is BillboardClientConnectionState.Disconnected -> null
                                            is BillboardClientConnectionState.Connecting -> boardStrings.billboardConnectingToHost
                                            is BillboardClientConnectionState.Connected -> boardStrings.billboardSyncedWith(cs.hostDeviceName)
                                            is BillboardClientConnectionState.Reconnecting -> boardStrings.billboardReconnecting
                                        }

                                        BillboardScreen(
                                            hostSettings = if ((isCompanionMode) && (remote != null)) remote.hostSettings else hostSettings,
                                            activeSession = if (isCompanionMode) remote?.activeSession else activeSession,
                                            currentTrack = if (isCompanionMode) remote?.currentTrack else currentTrack,
                                            queue = if (isCompanionMode) remote?.queue.orEmpty() else queue,
                                            earlyRequests = if (isCompanionMode) remote?.earlyRequests.orEmpty() else earlyRequests,
                                            messages = if (isCompanionMode) remote?.messages.orEmpty() else messages,
                                            activeSpeaker = if (isCompanionMode) remote?.activeSpeaker else activeSpeaker,
                                            isDucked = if (isCompanionMode) remote?.isDucked ?: false else isDucked,
                                            isSpeaking = if (isCompanionMode) remote?.isSpeaking ?: false else isSpeaking,
                                            lastSpokenText = if (isCompanionMode) remote?.lastSpokenText else lastSpokenText,
                                            dinnerRemainingSeconds = if (isCompanionMode) remote?.dinnerRemainingSeconds else dinnerRemainingSeconds,
                                            wrapUpRemainingSeconds = if (isCompanionMode) remote?.wrapUpRemainingSeconds else wrapUpRemainingSeconds,
                                            appLanguage = activeLang,
                                            remoteSyncLabel = syncLabel,
                                            isRemoteReconnecting = billboardClientState is BillboardClientConnectionState.Reconnecting,
                                            isWaitingForInitialRemoteSync = remote == null,
                                            partyEndsInMinutes = if (isCompanionMode) {
                                                remote?.partyEndsInMinutes
                                            } else {
                                                val wrapSecs = wrapUpRemainingSeconds
                                                if (wrapSecs != null) {
                                                    ((wrapSecs + 59L) / 60L).toInt().coerceAtLeast(1)
                                                } else {
                                                    activeSession?.let { ssn ->
                                                        val diff = ssn.endTimeMs - System.currentTimeMillis()
                                                        if (diff <= 0L) 0 else ((diff + 59_999L) / 60_000L).toInt()
                                                    }
                                                }
                                            },
                                            activeBeverageSpotlight = if (isCompanionMode) {
                                                remote?.activeBeverageSpotlight
                                            } else {
                                                activeBeverageSpotlight
                                            },
                                            isPartyWrappingUpSoon = if (isCompanionMode) {
                                                remote?.isPartyWrappingUpSoon ?: false
                                            } else {
                                                val localSession = activeSession
                                                localSession?.phase == com.example.dj_ms.model.PartyPhase.WRAPPING_UP ||
                                                    (localSession != null && (localSession.endTimeMs - System.currentTimeMillis()) <= 20 * 60_000L)
                                            },
                                            onSubmitGuestWish = { senderKey, name, text ->
                                                viewModel.submitBillboardWish(senderKey, name, text)
                                            },
                                            onAnnounceWaiting = {
                                                viewModel.announceCompanionWaiting()
                                            },
                                            onOpenSetupGuide = {
                                                if (backStack.lastOrNull() != DeviceWizardRoute) {
                                                    backStack.add(DeviceWizardRoute)
                                                }
                                            },
                                            onExitBillboard = {
                                                if (isCompanionMode) {
                                                    viewModel.disconnectRemoteBillboard()
                                                }
                                                if (backStack.size > 1) {
                                                    backStack.removeLastOrNull()
                                                }
                                            }
                                        )
                                    }

                                    is DeviceWizardRoute -> NavEntry(key) {
                                        DeviceSetupWizardScreen(
                                            hostServerState = billboardHostState,
                                            clientConnectionState = billboardClientState,
                                            discoveredHosts = discoveredBillboardHosts,
                                            isDiscovering = isDiscoveringBillboardHosts,
                                            lastHostAddress = lastBillboardHostAddress,
                                            spotifyState = spotifyState,
                                            spotifyClientId = hostSettings.spotifyClientId,
                                            localAudioOutput = localAudioOutput,
                                            spotifyDevices = spotifyDevices,
                                            isWifiConnected = isWifiConnected,
                                            wifiLocalIp = wifiLocalIp,
                                            appLanguage = appLanguage,
                                            onRefreshAudioOutputs = { viewModel.refreshAudioOutputs() },
                                            onRefreshNetworkStatus = { viewModel.refreshNetworkStatus() },
                                            onOpenBluetoothSettings = {
                                                val intent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
                                                runCatching { startActivity(intent) }
                                            },
                                            onOpenWifiSettings = {
                                                val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                                    Intent(Settings.Panel.ACTION_WIFI)
                                                } else {
                                                    Intent(Settings.ACTION_WIFI_SETTINGS)
                                                }
                                                runCatching { startActivity(intent) }.onFailure {
                                                    runCatching { startActivity(Intent(Settings.ACTION_WIFI_SETTINGS)) }
                                                }
                                            },
                                            onOpenSpeakersDialog = { showSpeakerDialog = true },
                                            onConnectSpotifyOAuth = { clientId ->
                                                coroutineScope.launch {
                                                    val authIntent = viewModel.prepareSpotifyLoginIntent(clientId)
                                                    if (authIntent != null) {
                                                        runCatching { startActivity(authIntent) }
                                                    }
                                                }
                                            },
                                            onConnectSpotifyDemo = { viewModel.connectSpotifyDemo() },
                                            onToggleHostBroadcast = { enabled ->
                                                if (enabled) {
                                                    runWithLocalNetworkPermission {
                                                        viewModel.setBillboardHostBroadcastEnabled(true)
                                                    }
                                                } else {
                                                    viewModel.setBillboardHostBroadcastEnabled(false)
                                                }
                                            },
                                            onStartDiscovery = {
                                                runWithLocalNetworkPermission {
                                                    viewModel.startBillboardHostDiscovery()
                                                }
                                            },
                                            onStopDiscovery = { viewModel.stopBillboardHostDiscovery() },
                                            onConnectToHost = { addr ->
                                                runWithLocalNetworkPermission {
                                                    viewModel.connectToRemoteBillboardHost(addr)
                                                }
                                            },
                                            onLaunchBillboard = {
                                                if (backStack.lastOrNull() == DeviceWizardRoute) {
                                                    backStack.removeLastOrNull()
                                                }
                                                if (backStack.lastOrNull() != BillboardRoute) {
                                                    backStack.add(BillboardRoute)
                                                }
                                            },
                                            onOpenLocalBillboard = {
                                                viewModel.disconnectRemoteBillboard()
                                                if (backStack.lastOrNull() == DeviceWizardRoute) {
                                                    backStack.removeLastOrNull()
                                                }
                                                if (backStack.lastOrNull() != BillboardRoute) {
                                                    backStack.add(BillboardRoute)
                                                }
                                            },
                                            onOpenHostSetup = {
                                                if (backStack.lastOrNull() == DeviceWizardRoute) {
                                                    backStack.removeLastOrNull()
                                                }
                                                if (backStack.lastOrNull() != SetupRoute) {
                                                    backStack.add(SetupRoute)
                                                }
                                            },
                                            onFinish = {
                                                if (backStack.size > 1) {
                                                    backStack.removeLastOrNull()
                                                }
                                            },
                                            initialStep = if (isTablet) WizardStep.TABLET_CONNECT else WizardStep.CHOOSE_ROLE
                                        )
                                    }

                                    is PrePartyPlannerRoute -> NavEntry(key) {
                                        PrePartyPlannerScreen(
                                            hostSettings = hostSettings,
                                            onUpdateSettings = { viewModel.updateHostSettings(it) },
                                            onNavigateBackToHome = {
                                                if (backStack.size > 1) {
                                                    backStack.removeLastOrNull()
                                                }
                                            },
                                            appLanguage = appLanguage,
                                            onOpenGuestList = { backStack.add(GuestListRoute) }
                                        )
                                    }

                                    is DjMixDeckRoute -> NavEntry(key) {
                                        DjMixDeckScreen(
                                            currentTrack = currentTrack,
                                            queue = queue,
                                            isCrowdMuted = isCrowdMuted,
                                            isPlaybackPaused = isPlaybackPaused,
                                            volumeFraction = djVolumeFraction,
                                            onRefreshVolume = { viewModel.refreshDeckVolume() },
                                            onCrowdMuteChanged = { mute -> viewModel.setCrowdMute(mute) },
                                            onVolumeFractionChanged = { frac, isUser -> viewModel.setDjVolumeFraction(frac, isUser) },
                                            onRewind10s = { viewModel.rewindPlayback10s() },
                                            onTogglePlayPause = { viewModel.togglePlayPause() },
                                            onSkipNext = { viewModel.skipToNextTrack() },
                                            onMoveTrack = { from, to -> viewModel.moveQueueTrack(from, to) },
                                            onPlayTrackNow = { trackId -> viewModel.playQueueTrackNow(trackId) },
                                            onBack = {
                                                if (backStack.size > 1) {
                                                    backStack.removeLastOrNull()
                                                }
                                            },
                                            appLanguage = appLanguage,
                                            onOpenSpeakerSwitcher = { showSpeakerDialog = true },
                                            crowdVibe = crowdVibe,
                                            onQueueVibeRecommendation = { rec ->
                                                viewModel.queueVibeRecommendation(rec)
                                            }
                                        )
                                    }

                                    else -> error("Unknown route: $key")
                                }
                            }
                        )
                    }

                    if (showSmsPermissionRationaleDialog) {
                        AlertDialog(
                            onDismissRequest = { showSmsPermissionRationaleDialog = false },
                            title = { Text(s.smsPermissionDialogTitle) },
                            text = { Text(s.smsPermissionDialogMessage) },
                            confirmButton = {
                                TextButton(
                                    onClick = {
                                        showSmsPermissionRationaleDialog = false
                                        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                            data = Uri.fromParts("package", context.packageName, null)
                                        }
                                        runCatching { context.startActivity(intent) }
                                    }
                                ) {
                                    Text(s.openAppSettings)
                                }
                            },
                            dismissButton = {
                                Row {
                                    TextButton(
                                        onClick = {
                                            showSmsPermissionRationaleDialog = false
                                            smsPermissionLauncher.launch(
                                                arrayOf(
                                                    Manifest.permission.RECEIVE_SMS,
                                                    Manifest.permission.SEND_SMS
                                                )
                                            )
                                        }
                                    ) {
                                        Text(s.tryAgain)
                                    }
                                    TextButton(
                                        onClick = { showSmsPermissionRationaleDialog = false }
                                    ) {
                                        Text(s.close)
                                    }
                                }
                            }
                        )
                    }

                    if (showSpeakerDialog) {
                        SpeakerOutputDialog(
                            localOutput = localAudioOutput,
                            spotifyDevices = spotifyDevices,
                            isLoadingDevices = isLoadingDevices,
                            appLanguage = appLanguage,
                            onRefresh = { viewModel.refreshAudioOutputs() },
                            onSelectSpotifyDevice = { deviceId ->
                                viewModel.transferSpotifyToDevice(deviceId)
                            },
                            onOpenBluetoothSettings = {
                                val panelIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                    Intent(Settings.Panel.ACTION_VOLUME)
                                } else {
                                    Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
                                }
                                runCatching { startActivity(panelIntent) }.onFailure {
                                    runCatching { startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) }
                                }
                            },
                            onDismiss = { showSpeakerDialog = false },
                            onRouteMusicToHeadset = {
                                viewModel.routeMusicToPhoneHeadset(
                                    playImmediately = true,
                                    onWakeLocalSpotify = { trackUri ->
                                        runCatching {
                                            val spotifyIntent = if (!trackUri.isNullOrBlank()) {
                                                Intent(Intent.ACTION_VIEW, trackUri.toUri()).apply {
                                                    setPackage("com.spotify.music")
                                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                }
                                            } else {
                                                context.packageManager.getLaunchIntentForPackage("com.spotify.music")
                                            }
                                            if (spotifyIntent != null) {
                                                context.startActivity(spotifyIntent)
                                            }
                                        }
                                    }
                                )
                            }
                        )
                    }

                    if (showBillboardLinkDialog) {
                        BillboardLinkDialog(
                            hostServerState = billboardHostState,
                            discoveredHosts = discoveredBillboardHosts,
                            isDiscovering = isDiscoveringBillboardHosts,
                            lastHostAddress = lastBillboardHostAddress,
                            appLanguage = appLanguage,
                            onToggleHostBroadcast = { enabled ->
                                if (enabled) {
                                    runWithLocalNetworkPermission {
                                        viewModel.setBillboardHostBroadcastEnabled(true)
                                    }
                                } else {
                                    viewModel.setBillboardHostBroadcastEnabled(false)
                                }
                            },
                            onStartDiscovery = {
                                runWithLocalNetworkPermission {
                                    viewModel.startBillboardHostDiscovery()
                                }
                            },
                            onStopDiscovery = { viewModel.stopBillboardHostDiscovery() },
                            onConnectToHost = { addr ->
                                runWithLocalNetworkPermission {
                                    if (viewModel.connectToRemoteBillboardHost(addr)) {
                                        showBillboardLinkDialog = false
                                        if (backStack.lastOrNull() != BillboardRoute) {
                                            backStack.add(BillboardRoute)
                                        }
                                    }
                                }
                            },
                            onOpenLocalBillboard = {
                                viewModel.disconnectRemoteBillboard()
                                showBillboardLinkDialog = false
                                if (backStack.lastOrNull() != BillboardRoute) {
                                    backStack.add(BillboardRoute)
                                }
                            },
                            onDismiss = { showBillboardLinkDialog = false },
                            onOpenDeviceWizard = {
                                showBillboardLinkDialog = false
                                if (backStack.lastOrNull() != DeviceWizardRoute) {
                                    backStack.add(DeviceWizardRoute)
                                }
                            }
                        )
                    }
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        enforceDeviceOrientation()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        enforceDeviceOrientation()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        val data = intent?.data ?: return
        if (data.scheme == "djms" && data.host == "spotify-callback") {
            viewModel.handleSpotifyCallback(data)
        }
    }
}
