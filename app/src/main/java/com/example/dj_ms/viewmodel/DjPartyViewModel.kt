package com.example.dj_ms.viewmodel

import android.Manifest
import android.annotation.SuppressLint
import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.provider.Telephony
import android.telephony.SmsManager
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.dj_ms.audio.AudioDuckingManager
import com.example.dj_ms.audio.DjTtsManager
import com.example.dj_ms.data.HostPreferencesRepository
import com.example.dj_ms.data.StoredSpotifyAuth
import com.example.dj_ms.manager.ClarificationDialogManager
import com.example.dj_ms.service.DjPartyService
import com.example.dj_ms.model.ActiveSpeaker
import com.example.dj_ms.model.BarItem
import com.example.dj_ms.model.BarOrderLog
import com.example.dj_ms.model.EarlySongRequest
import com.example.dj_ms.model.GuestLanguage
import com.example.dj_ms.model.HostSettings
import com.example.dj_ms.model.LocalAudioOutputInfo
import com.example.dj_ms.model.PartyPhase
import com.example.dj_ms.model.PartyRecap
import com.example.dj_ms.model.PartySession
import com.example.dj_ms.model.SpotifyDeviceInfo
import com.example.dj_ms.sms.AndroidContactNameResolver
import com.example.dj_ms.sms.GuestRequestManager
import com.example.dj_ms.sms.SmsBroadcastReceiver
import com.example.dj_ms.spotify.SpotifyAuthManager
import com.example.dj_ms.spotify.SpotifyQueueManager
import com.example.dj_ms.spotify.SpotifyWebApiClient
import com.example.dj_ms.sync.BillboardClientConnectionState
import com.example.dj_ms.sync.BillboardClientManager
import com.example.dj_ms.sync.BillboardHostServer
import com.example.dj_ms.sync.BillboardHostServerState
import com.example.dj_ms.sync.BillboardSnapshot
import com.example.dj_ms.sync.DiscoveredBillboardHost
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.UUID

sealed interface SpotifyConnectionState {
    data object Disconnected : SpotifyConnectionState
    data object Connecting : SpotifyConnectionState
    data class Connected(
        val accountName: String,
        val isDemoMode: Boolean = false
    ) : SpotifyConnectionState
    data class Error(val message: String) : SpotifyConnectionState
}

class DjPartyViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = HostPreferencesRepository(application)
    private val spotifyAuthManager = SpotifyAuthManager()
    private val spotifyApiClient = SpotifyWebApiClient()

    private val ttsManager = DjTtsManager(application)
    private val guestRequestManager = GuestRequestManager()
    private val contactNameResolver = AndroidContactNameResolver(application)

    private var cachedAuth: StoredSpotifyAuth = StoredSpotifyAuth()

    private val spotifyQueueManager = SpotifyQueueManager(
        apiClient = spotifyApiClient,
        tokenProvider = { getValidAccessToken() }
    )

    private val duckingManager = AudioDuckingManager(
        context = application,
        onDuckStateChanged = { ducked ->
            viewModelScope.launch {
                spotifyQueueManager.fadeSpotifyVolume(ducked)
            }
        }
    )

    private val clarificationDialogManager = ClarificationDialogManager(
        ttsManager = ttsManager,
        audioFader = duckingManager,
        spotifyQueueManager = spotifyQueueManager,
        externalScope = viewModelScope
    )

    private val _hostSettings = MutableStateFlow(HostSettings())
    val hostSettings: StateFlow<HostSettings> = _hostSettings.asStateFlow()

    private val _spotifyState = MutableStateFlow<SpotifyConnectionState>(SpotifyConnectionState.Disconnected)
    val spotifyState: StateFlow<SpotifyConnectionState> = _spotifyState.asStateFlow()

    private val _activeSession = MutableStateFlow<PartySession?>(null)
    val activeSession: StateFlow<PartySession?> = _activeSession.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _isWithinScheduledWindow = MutableStateFlow(false)
    val isWithinScheduledWindow: StateFlow<Boolean> = _isWithinScheduledWindow.asStateFlow()

    private val _isEndingParty = MutableStateFlow(false)
    val isEndingParty: StateFlow<Boolean> = _isEndingParty.asStateFlow()

    private val _partyEndedEvent = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val partyEndedEvent: SharedFlow<Unit> = _partyEndedEvent.asSharedFlow()

    private val _appLanguage = MutableStateFlow(GuestLanguage.ENGLISH)
    val appLanguage: StateFlow<GuestLanguage> = _appLanguage.asStateFlow()

    private val _barOrders = MutableStateFlow<List<BarOrderLog>>(emptyList())
    val barOrders: StateFlow<List<BarOrderLog>> = _barOrders.asStateFlow()

    fun toggleBarOrderPaidStatus(orderId: String) {
        // No-op (payments/accounting removed)
    }

    // Sequential onboarding state: 1. Language -> 2. Device Pairing -> 3. Practical Pre-Party Notes
    private val _showLanguagePicker = MutableStateFlow(true)
    val showLanguagePicker: StateFlow<Boolean> = _showLanguagePicker.asStateFlow()

    private val _showSetupWizard = MutableStateFlow(false)
    val showSetupWizard: StateFlow<Boolean> = _showSetupWizard.asStateFlow()

    private val _showPrePartyNotes = MutableStateFlow(false)
    val showPrePartyNotes: StateFlow<Boolean> = _showPrePartyNotes.asStateFlow()

    private val _isPreparingNewPartyPrompt = MutableStateFlow(false)
    val isPreparingNewPartyPrompt: StateFlow<Boolean> = _isPreparingNewPartyPrompt.asStateFlow()

    val isDucked: StateFlow<Boolean> = duckingManager.isDucked
    val isCrowdMuted: StateFlow<Boolean> = duckingManager.isCrowdMuted
    val isPlaybackPaused: StateFlow<Boolean> = spotifyQueueManager.isPlaybackPaused
    val isSpeaking: StateFlow<Boolean> = ttsManager.isSpeaking

    private val _djVolumeFraction = MutableStateFlow(duckingManager.getDeviceVolumeFraction())
    val djVolumeFraction: StateFlow<Float> = _djVolumeFraction.asStateFlow()

    private val _localAudioOutput = MutableStateFlow(duckingManager.detectLocalAudioOutput())
    val localAudioOutput: StateFlow<LocalAudioOutputInfo> = _localAudioOutput.asStateFlow()

    private val _spotifyDevices = MutableStateFlow<List<SpotifyDeviceInfo>>(emptyList())
    val spotifyDevices: StateFlow<List<SpotifyDeviceInfo>> = _spotifyDevices.asStateFlow()

    private val _isLoadingDevices = MutableStateFlow(false)
    val isLoadingDevices: StateFlow<Boolean> = _isLoadingDevices.asStateFlow()

    private val _lastPartyRecap = MutableStateFlow<PartyRecap?>(null)
    val lastPartyRecap: StateFlow<PartyRecap?> = _lastPartyRecap.asStateFlow()

    private val _dinnerRemainingSeconds = MutableStateFlow<Long?>(null)
    val dinnerRemainingSeconds: StateFlow<Long?> = _dinnerRemainingSeconds.asStateFlow()

    private val _wrapUpRemainingSeconds = MutableStateFlow<Long?>(null)
    val wrapUpRemainingSeconds: StateFlow<Long?> = _wrapUpRemainingSeconds.asStateFlow()

    private var activeDinnerSoundtrackLabel: String? = null
    private var activeWelcomeSoundtrackLabel: String? = null
    private var activeWrapUpSoundtrackLabel: String? = null
    private var preDinnerDeviceVolume: Int? = null
    private var preDinnerSpotifyVolume: Int? = null
    private var cachedSpotifyVolumePercent: Int? = null
    private var preCrowdMuteSpotifyVolume: Int? = null
    private var spotifyVolumeJob: Job? = null
    private var crowdMuteJob: Job? = null
    val lastSpokenText: StateFlow<String?> = ttsManager.lastSpokenText
    val hostVoiceRecorder = ttsManager.hostVoiceRecorder
    val activeSpeaker: StateFlow<ActiveSpeaker?> = clarificationDialogManager.activeSpeaker
    val messages = clarificationDialogManager.messages
    val hostReplyAdvisories = clarificationDialogManager.hostReplyAdvisories
    val earlyRequests = clarificationDialogManager.earlyRequests
    val queue = spotifyQueueManager.queue
    val currentTrack = spotifyQueueManager.currentTrack
    val spotifyError = spotifyQueueManager.lastSpotifyError
    val isOfflineFallback = spotifyQueueManager.isOfflineFallback

    private var smsCollectionJob: Job? = null
    private var dinnerTimerJob: Job? = null
    private var wrapUpWatcherJob: Job? = null
    private var partyEndWatcherJob: Job? = null
    private var spotifyPollingJob: Job? = null
    private var scheduleClockJob: Job? = null
    private var isScheduledAutoStartArmed: Boolean = false

    private val billboardHostServer = BillboardHostServer(
        context = application.applicationContext,
        scope = viewModelScope,
        snapshotProvider = { buildCurrentBillboardSnapshot() },
        onGuestWishReceived = { senderKey, guestName, text ->
            viewModelScope.launch {
                simulateGuestMessage(senderKey, guestName, text)
            }
        }
    )

    private val billboardClientManager = BillboardClientManager(
        context = application.applicationContext,
        scope = viewModelScope
    )

    val billboardHostState: StateFlow<BillboardHostServerState> = billboardHostServer.state
    val billboardClientState: StateFlow<BillboardClientConnectionState> = billboardClientManager.connectionState
    val discoveredBillboardHosts: StateFlow<List<DiscoveredBillboardHost>> = billboardClientManager.discoveredHosts
    val isDiscoveringBillboardHosts: StateFlow<Boolean> = billboardClientManager.isDiscovering
    val remoteBillboardSnapshot: StateFlow<BillboardSnapshot?> = billboardClientManager.latestSnapshot

    private val _lastBillboardHostAddress = MutableStateFlow("")
    val lastBillboardHostAddress: StateFlow<String> = _lastBillboardHostAddress.asStateFlow()

    private val _isWifiConnected = MutableStateFlow(false)
    val isWifiConnected: StateFlow<Boolean> = _isWifiConnected.asStateFlow()

    private val _wifiLocalIp = MutableStateFlow("")
    val wifiLocalIp: StateFlow<String> = _wifiLocalIp.asStateFlow()

    init {
        refreshNetworkStatus()
        viewModelScope.launch {
            combine(billboardHostServer.state, billboardClientManager.connectionState) { host, client ->
                (host.isHosting && host.connectedClients > 0) || (client is BillboardClientConnectionState.Connected)
            }.collect { isLinked ->
                ttsManager.isWifiLinked = isLinked
            }
        }
        viewModelScope.launch {
            _activeSession.collect { session ->
                if (session != null) {
                    DjPartyService.startService(application)
                } else {
                    DjPartyService.stopService(application)
                }
                updateSmsReceiverRegistration()
            }
        }
        viewModelScope.launch {
            val savedSettings = prefsRepo.hostSettingsFlow.first()
            _hostSettings.value = savedSettings
            ttsManager.isVoiceOverrideEnabled = savedSettings.useRecordedVoiceOverride
            _lastBillboardHostAddress.value = prefsRepo.lastBillboardHostAddressFlow.first()
            refreshScheduledWindowState()
            startScheduleClockWatcher()
            updateSmsReceiverRegistration()

            val savedAuth = prefsRepo.spotifyAuthFlow.first()
            cachedAuth = savedAuth
            if (savedAuth.isDemoMode) {
                spotifyQueueManager.configureMode(isRealSpotify = false)
                _spotifyState.value = SpotifyConnectionState.Connected(
                    accountName = savedAuth.accountName.ifBlank { savedSettings.hostName },
                    isDemoMode = true
                )
            } else if (savedAuth.accessToken.isNotBlank()) {
                spotifyQueueManager.configureMode(isRealSpotify = true)
                _spotifyState.value = SpotifyConnectionState.Connected(
                    accountName = savedAuth.accountName.ifBlank { "Spotify Account" },
                    isDemoMode = false
                )
                spotifyQueueManager.syncWithSpotify()
                syncSessionMetadata()
                startSpotifyPolling()
            }
        }
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    // -------------------------------------------------------------------------
    // Phone (Host) <-> Tablet (Companion Billboard) Local Wi-Fi Sync
    // -------------------------------------------------------------------------

    private fun computePartyEndsInMinutes(): Int? {
        val wrapSecs = _wrapUpRemainingSeconds.value
        if (wrapSecs != null) {
            return ((wrapSecs + 59L) / 60L).toInt().coerceAtLeast(1)
        }
        val session = _activeSession.value ?: return null
        val diffMs = session.endTimeMs - System.currentTimeMillis()
        if (diffMs <= 0L) return 0
        return ((diffMs + 59_999L) / 60_000L).toInt()
    }

    fun refreshNetworkStatus() {
        val app = getApplication<Application>()
        val cm = app.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val activeNetwork = cm?.activeNetwork
        val caps = if (activeNetwork != null) cm.getNetworkCapabilities(activeNetwork) else null
        val hasWifiTransport = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        val localIp = BillboardHostServer.findLocalIpv4Address().orEmpty()
        _wifiLocalIp.value = localIp
        // Treat Wi-Fi OR phone hotspot (local LAN IP present) as ready for local pairing!
        _isWifiConnected.value = hasWifiTransport || (localIp.isNotBlank() && localIp != "127.0.0.1")
    }

    private fun buildCurrentBillboardSnapshot(): BillboardSnapshot {
        val safeHostSettings = _hostSettings.value.copy(spotifyClientId = "")
        val deviceLabel = Build.MODEL?.takeIf { it.isNotBlank() } ?: "Host Phone"
        val session = _activeSession.value
        val endsInMins = computePartyEndsInMinutes()
        val wrappingUpSoon = session?.phase == PartyPhase.WRAPPING_UP ||
            (endsInMins != null && endsInMins <= 20)
        return BillboardSnapshot(
            hostDeviceName = deviceLabel,
            hostSettings = safeHostSettings,
            activeSession = session,
            currentTrack = currentTrack.value,
            queue = queue.value,
            earlyRequests = earlyRequests.value,
            messages = messages.value.take(30),
            activeSpeaker = activeSpeaker.value,
            isDucked = isDucked.value,
            isSpeaking = isSpeaking.value,
            lastSpokenText = lastSpokenText.value,
            dinnerRemainingSeconds = _dinnerRemainingSeconds.value,
            wrapUpRemainingSeconds = _wrapUpRemainingSeconds.value,
            partyEndsInMinutes = endsInMins,
            isPartyWrappingUpSoon = wrappingUpSoon,
            partyRecap = _lastPartyRecap.value,
            appLanguage = _appLanguage.value,
            updatedAtMs = System.currentTimeMillis()
        )
    }

    fun setBillboardHostBroadcastEnabled(enabled: Boolean) {
        if (enabled) {
            billboardClientManager.disconnect()
            billboardHostServer.start()
            val addr = billboardHostServer.state.value.hostAddress
            if (addr.isNotBlank()) {
                _statusBanner.value = if (_appLanguage.value == GuestLanguage.DANISH) {
                    "Deler nu til Tablet-Billboard på $addr"
                } else {
                    "Now broadcasting to Tablet Billboard on $addr"
                }
            }
        } else {
            billboardHostServer.stop()
        }
    }

    fun startBillboardHostDiscovery() {
        billboardClientManager.startDiscovery()
    }

    fun stopBillboardHostDiscovery() {
        billboardClientManager.stopDiscovery()
    }

    fun connectToRemoteBillboardHost(rawAddress: String): Boolean {
        val normalized = BillboardClientManager.normalizeHostAddress(rawAddress) ?: return false
        billboardHostServer.stop()
        billboardClientManager.stopDiscovery()
        _lastBillboardHostAddress.value = normalized
        viewModelScope.launch {
            prefsRepo.saveLastBillboardHostAddress(normalized)
        }
        billboardClientManager.connect(normalized)
        return true
    }

    fun disconnectRemoteBillboard() {
        billboardClientManager.disconnect()
    }

    fun submitBillboardWish(senderKey: String, guestName: String, text: String) {
        val isCompanionMode = billboardClientState.value !is BillboardClientConnectionState.Disconnected
        if (isCompanionMode) {
            viewModelScope.launch {
                billboardClientManager.sendGuestWish(senderKey, guestName, text)
            }
        } else {
            simulateGuestMessage(senderKey, guestName, text)
        }
    }

    fun dismissHostAdvisory(advisoryId: String) {
        clarificationDialogManager.dismissHostAdvisory(advisoryId)
    }

    fun sendHostSmsReply(phone: String, message: String) {
        sendSmsReplySafely(phone, message)
    }

    fun triggerBoogieWoogieHeyDrop() {
        viewModelScope.launch {
            setCrowdMute(true)
            delay(850L)
            setCrowdMute(false)
        }
    }

    fun clearRequestHistory() {
        clarificationDialogManager.clearSession(clearMessageHistory = true, clearEarlyRequests = true)
        spotifyQueueManager.clearRequestHistory(hideCurrentRemoteQueue = true)
        syncSessionMetadata()
        _statusBanner.value = if (_appLanguage.value == GuestLanguage.DANISH) {
            "Historikken over ønskede sange er ryddet!"
        } else {
            "Requested song history cleared!"
        }
    }

    fun selectAppLanguage(language: GuestLanguage) {
        _appLanguage.value = language
        _showLanguagePicker.value = false
        _isPreparingNewPartyPrompt.value = false
        _showSetupWizard.value = true
        _showPrePartyNotes.value = false
        syncSessionMetadata()
    }

    fun setTabletBillboardMode() {
        _showLanguagePicker.value = false
        _showSetupWizard.value = false
        _showPrePartyNotes.value = false
    }

    fun proceedFromSetupWizard() {
        _showSetupWizard.value = false
        _showPrePartyNotes.value = true
    }

    fun setBillboardActivated(activated: Boolean) {
        val updated = _hostSettings.value.copy(isBillboardActivated = activated)
        updateHostSettings(updated)
    }

    fun proceedFromPrePartyNotesToHome() {
        _showPrePartyNotes.value = false
        isScheduledAutoStartArmed = true
        refreshScheduledWindowState()
    }

    fun startPartyFromNotes() {
        _showPrePartyNotes.value = false
        startParty()
    }

    fun openLanguagePicker(forNewParty: Boolean = false) {
        _isPreparingNewPartyPrompt.value = forNewParty
        _showLanguagePicker.value = true
    }

    fun updateHostSettings(newSettings: HostSettings) {
        _hostSettings.value = newSettings
        ttsManager.isVoiceOverrideEnabled = newSettings.useRecordedVoiceOverride
        refreshScheduledWindowState()
        syncSessionMetadata()
        viewModelScope.launch {
            prefsRepo.saveHostSettings(newSettings)
        }
        updateSmsReceiverRegistration()
    }

    private fun refreshScheduledWindowState() {
        val s = _hostSettings.value
        val nowInWindow = isTimeInWindow(s.startTime, s.endTime)
        _isWithinScheduledWindow.value = nowInWindow

        if (isScheduledAutoStartArmed && nowInWindow && _activeSession.value == null && _lastPartyRecap.value == null) {
            isScheduledAutoStartArmed = false
            _showLanguagePicker.value = false
            _showSetupWizard.value = false
            _showPrePartyNotes.value = false
            startParty()
        }
    }

    private fun startScheduleClockWatcher() {
        scheduleClockJob?.cancel()
        scheduleClockJob = viewModelScope.launch {
            while (true) {
                refreshScheduledWindowState()
                delay(15_000L)
            }
        }
    }

    fun setLiveSmsEnabled(enabled: Boolean) {
        val updated = _hostSettings.value.copy(liveSmsEnabled = enabled)
        updateHostSettings(updated)
    }

    fun setContactsLookupEnabled(enabled: Boolean) {
        val updated = _hostSettings.value.copy(useContactsLookup = enabled)
        updateHostSettings(updated)
    }

    fun setAllowGuestDjDeck(enabled: Boolean) {
        val updated = _hostSettings.value.copy(allowGuestDjDeck = enabled)
        updateHostSettings(updated)
    }

    // =========================================================================
    // LIVE GUEST DJ MIX DECK CONTROLS (Crowd Drop Mute, Volume Fader, Mixing)
    // =========================================================================
    fun refreshDeckVolume() {
        val localFraction = duckingManager.getDeviceVolumeFraction()
        _djVolumeFraction.value = localFraction
        viewModelScope.launch {
            val remotePercent = spotifyQueueManager.getSpotifyVolumePercent()
            if (remotePercent != null) {
                cachedSpotifyVolumePercent = remotePercent
                _djVolumeFraction.value = (remotePercent / 100f).coerceIn(0f, 1f)
            }
        }
    }

    fun setCrowdMute(muted: Boolean) {
        // 1. Instant local Android STREAM_MUSIC mute/unmute (0ms for on-device playback)
        duckingManager.setCrowdMute(muted)

        // 2. Also mute/unmute Spotify Connect device (PC, speaker, TV, etc.) immediately
        crowdMuteJob?.cancel()
        crowdMuteJob = viewModelScope.launch {
            if (muted) {
                val restoreTarget = preCrowdMuteSpotifyVolume
                    ?: cachedSpotifyVolumePercent
                    ?: (_djVolumeFraction.value * 100f).toInt().coerceIn(10, 100)
                if (restoreTarget > 0) {
                    preCrowdMuteSpotifyVolume = restoreTarget
                }
                spotifyQueueManager.setSpotifyVolumePercentDirect(0)
            } else {
                val targetVol = preCrowdMuteSpotifyVolume
                    ?: cachedSpotifyVolumePercent
                    ?: (_djVolumeFraction.value * 100f).toInt().coerceIn(20, 100)
                preCrowdMuteSpotifyVolume = null
                spotifyQueueManager.setSpotifyVolumePercentDirect(targetVol)
            }
        }
    }

    fun setDjVolumeFraction(fraction: Float, commitImmediately: Boolean = false) {
        val clamped = fraction.coerceIn(0f, 1f)
        _djVolumeFraction.value = clamped

        // 1. Update local Android device media volume immediately
        duckingManager.setDeviceVolumeFraction(clamped)

        // 2. Update remote Spotify Connect volume (throttled while dragging, immediate on release)
        val targetPercent = (clamped * 100f).toInt().coerceIn(0, 100)
        cachedSpotifyVolumePercent = targetPercent
        if (targetPercent > 0) {
            preCrowdMuteSpotifyVolume = targetPercent
        }
        spotifyVolumeJob?.cancel()
        spotifyVolumeJob = viewModelScope.launch {
            if (!commitImmediately) {
                delay(120L)
            }
            spotifyQueueManager.setSpotifyVolumePercentDirect(targetPercent)
        }
    }

    fun moveQueueTrack(fromIndex: Int, toIndex: Int) {
        spotifyQueueManager.moveQueueTrack(fromIndex, toIndex)
        syncSessionMetadata()
    }

    fun playQueueTrackNow(trackId: String) {
        viewModelScope.launch {
            val ok = spotifyQueueManager.playQueueTrackNow(trackId)
            syncSessionMetadata()
            if (!ok) {
                _statusBanner.value = spotifyQueueManager.lastSpotifyError.value
                    ?: "Open Spotify and make sure a player is active!"
            }
        }
    }

    fun skipToNextTrack() {
        viewModelScope.launch {
            spotifyQueueManager.skipToNextTrack()
            syncSessionMetadata()
        }
    }

    fun togglePlayPause() {
        viewModelScope.launch {
            spotifyQueueManager.togglePlayPause()
        }
    }

    fun rewindPlayback10s() {
        viewModelScope.launch {
            spotifyQueueManager.rewindSeconds(10)
        }
    }

    // =========================================================================
    // SPEAKER & AUDIO OUTPUT SWITCHER (Bluetooth, USB, Spotify Connect / Cast)
    // =========================================================================
    fun refreshAudioOutputs() {
        _localAudioOutput.value = duckingManager.detectLocalAudioOutput()
        viewModelScope.launch {
            _isLoadingDevices.value = true
            try {
                spotifyQueueManager.getAvailableDevices().onSuccess { devices ->
                    _spotifyDevices.value = devices
                    val activeVol = devices.firstOrNull { it.isActive }?.volumePercent
                    if (activeVol != null) {
                        cachedSpotifyVolumePercent = activeVol
                        _djVolumeFraction.value = (activeVol / 100f).coerceIn(0f, 1f)
                    }
                }
            } finally {
                _isLoadingDevices.value = false
            }
        }
    }

    fun transferSpotifyToDevice(deviceId: String) {
        viewModelScope.launch {
            _isLoadingDevices.value = true
            try {
                spotifyQueueManager.transferPlaybackToDevice(deviceId).fold(
                    onSuccess = {
                        refreshAudioOutputs()
                        val targetName = _spotifyDevices.value.firstOrNull { it.id == deviceId }?.name ?: "Speaker"
                        _statusBanner.value = if (_appLanguage.value == GuestLanguage.DANISH) {
                            "Skiftede Spotify til $targetName!"
                        } else {
                            "Switched Spotify output to $targetName!"
                        }
                    },
                    onFailure = { err ->
                        _statusBanner.value = err.message ?: "Could not switch Spotify speaker"
                    }
                )
            } finally {
                _isLoadingDevices.value = false
            }
        }
    }

    fun announceLatestRequestersOverSpeaker() {
        val requesters = clarificationDialogManager.getLatestRequesterCallouts(5)
        val lang = _appLanguage.value
        viewModelScope.launch {
            duckingManager.acquireDuck(ClarificationDialogManager.DUCK_REASON_ANNOUNCEMENT)
            try {
                ttsManager.announceLatestRequesters(requesters, lang)
            } finally {
                duckingManager.releaseDuck(ClarificationDialogManager.DUCK_REASON_ANNOUNCEMENT)
            }
        }
    }

    fun dismissRecapAndPrepareNextParty() {
        _lastPartyRecap.value = null
        _isPreparingNewPartyPrompt.value = true
        _showLanguagePicker.value = true
        _showSetupWizard.value = false
        _showPrePartyNotes.value = false
    }

    fun connectSpotifyDemo() {
        stopSpotifyPolling()
        spotifyQueueManager.configureMode(isRealSpotify = false)
        val account = _hostSettings.value.hostName.ifBlank { "DJ Host" }
        val auth = StoredSpotifyAuth(accountName = account, isDemoMode = true)
        cachedAuth = auth
        _spotifyState.value = SpotifyConnectionState.Connected(accountName = account, isDemoMode = true)
        _statusBanner.value = "Connected in Demo Mode — ready to test queue & DJ-MS!"
        syncSessionMetadata()
        viewModelScope.launch {
            prefsRepo.saveSpotifyAuth(auth)
        }
    }

    suspend fun prepareSpotifyLoginIntent(clientId: String): Intent? {
        val trimmedId = clientId.trim()
        if (trimmedId.isBlank()) {
            _spotifyState.value = SpotifyConnectionState.Error("Please enter your Spotify Client ID first.")
            return null
        }

        val updatedSettings = _hostSettings.value.copy(spotifyClientId = trimmedId)
        _hostSettings.value = updatedSettings
        prefsRepo.saveHostSettings(updatedSettings)

        val request = spotifyAuthManager.createAuthorizationRequest(trimmedId)
        prefsRepo.savePkceSession(request.codeVerifier, request.state)
        _spotifyState.value = SpotifyConnectionState.Connecting

        return Intent(Intent.ACTION_VIEW, request.authUri)
    }

    fun handleSpotifyCallback(uri: Uri) {
        if (uri.scheme != "djms" || uri.host != "spotify-callback") return

        val errorParam = uri.getQueryParameter("error")
        if (!errorParam.isNullOrBlank()) {
            _spotifyState.value = SpotifyConnectionState.Error("Spotify login cancelled or denied: $errorParam")
            return
        }

        val code = uri.getQueryParameter("code")
        val returnedState = uri.getQueryParameter("state")
        if (code.isNullOrBlank()) {
            _spotifyState.value = SpotifyConnectionState.Error("Missing authorization code from Spotify.")
            return
        }

        viewModelScope.launch {
            _spotifyState.value = SpotifyConnectionState.Connecting
            val (verifier, expectedState) = prefsRepo.getPkceSession()
            if (verifier.isBlank() || expectedState != returnedState) {
                _spotifyState.value = SpotifyConnectionState.Error("Spotify login state mismatch. Please try again.")
                return@launch
            }

            val clientId = _hostSettings.value.spotifyClientId.ifBlank {
                prefsRepo.hostSettingsFlow.first().spotifyClientId
            }

            val tokenResult = spotifyAuthManager.exchangeCodeForToken(clientId, code, verifier)
            tokenResult.fold(
                onSuccess = { token ->
                    val displayName = spotifyApiClient.getCurrentUserDisplayName(token.accessToken)
                        .getOrDefault(_hostSettings.value.hostName.ifBlank { "Spotify Host" })
                    val stored = StoredSpotifyAuth(
                        accessToken = token.accessToken,
                        refreshToken = token.refreshToken,
                        expiresAtMs = token.expiresAtMs,
                        accountName = displayName,
                        isDemoMode = false
                    )
                    cachedAuth = stored
                    prefsRepo.saveSpotifyAuth(stored)
                    spotifyQueueManager.configureMode(isRealSpotify = true)
                    _spotifyState.value = SpotifyConnectionState.Connected(
                        accountName = displayName,
                        isDemoMode = false
                    )
                    _statusBanner.value = "Connected to Spotify as $displayName!"
                    spotifyQueueManager.syncWithSpotify()
                    syncSessionMetadata()
                    startSpotifyPolling()
                },
                onFailure = { err ->
                    _spotifyState.value = SpotifyConnectionState.Error(
                        err.message ?: "Failed to connect to Spotify."
                    )
                }
            )
        }
    }

    fun disconnectSpotify() {
        stopSpotifyPolling()
        cachedAuth = StoredSpotifyAuth()
        clarificationDialogManager.clearSession(clearMessageHistory = true)
        spotifyQueueManager.clearRequestHistory(hideCurrentRemoteQueue = false)
        spotifyQueueManager.configureMode(isRealSpotify = false)
        _spotifyState.value = SpotifyConnectionState.Disconnected
        syncSessionMetadata()
        viewModelScope.launch {
            prefsRepo.clearSpotifyAuth()
        }
    }

    fun syncSpotifyQueue() {
        viewModelScope.launch {
            when (val result = spotifyQueueManager.syncWithSpotify()) {
                is com.example.dj_ms.spotify.SpotifySyncResult.Synced -> {
                    syncSessionMetadata()
                    _statusBanner.value = if (result.currentTrack != null) {
                        "Playing: ${result.currentTrack.title} - ${result.currentTrack.artist} (${result.queueCount} in queue)"
                    } else {
                        "Connected to Spotify, but no active song is playing right now. Press play in Spotify!"
                    }
                }
                com.example.dj_ms.spotify.SpotifySyncResult.NotConnected -> {
                    _statusBanner.value = "Connect your real Spotify account first to sync playback."
                }
                is com.example.dj_ms.spotify.SpotifySyncResult.Error -> {
                    _statusBanner.value = "Spotify sync error: ${result.message}"
                }
            }
        }
    }

    private fun startSpotifyPolling() {
        spotifyPollingJob?.cancel()
        spotifyPollingJob = viewModelScope.launch {
            while (true) {
                delay(5_000L)
                if (!cachedAuth.isDemoMode && cachedAuth.accessToken.isNotBlank()) {
                    spotifyQueueManager.syncWithSpotify()
                    syncSessionMetadata()
                }
            }
        }
    }

    private fun stopSpotifyPolling() {
        spotifyPollingJob?.cancel()
        spotifyPollingJob = null
    }

    fun playNextTrack() {
        spotifyQueueManager.playNext()
        syncSessionMetadata()
    }

    fun startParty() {
        isScheduledAutoStartArmed = false
        // Preserve any early pre-party song wishes & pending host reply advisories!
        clarificationDialogManager.clearSession(clearMessageHistory = false, clearEarlyRequests = false)
        if (cachedAuth.isDemoMode || cachedAuth.accessToken.isBlank()) {
            spotifyQueueManager.clearRequestHistory(hideCurrentRemoteQueue = false)
        }
        dinnerTimerJob?.cancel()
        dinnerTimerJob = null
        wrapUpWatcherJob?.cancel()
        wrapUpWatcherJob = null
        _dinnerRemainingSeconds.value = null
        _wrapUpRemainingSeconds.value = null
        preDinnerDeviceVolume = null
        preDinnerSpotifyVolume = null
        activeDinnerSoundtrackLabel = null
        activeWelcomeSoundtrackLabel = null
        activeWrapUpSoundtrackLabel = null

        val settings = _hostSettings.value.copy(isBillboardActivated = true)
        _hostSettings.value = settings
        viewModelScope.launch { prefsRepo.saveHostSettings(settings) }
        val (startMs, endMs) = computeScheduleWindow(settings.startTime, settings.endTime)
        val hasDinnerHour = settings.dinnerEnabled || settings.dinnerDurationMinutes > 0
        val (dinnerEndMs, dinnerMinutes) = if (settings.dinnerEnabled) {
            computeDinnerEndTimeMs(settings.dinnerStartTime, settings.dinnerEndTime)
        } else if (settings.dinnerDurationMinutes > 0) {
            val mins = settings.dinnerDurationMinutes.coerceAtLeast(1)
            (System.currentTimeMillis() + mins * 60_000L) to mins
        } else {
            null to 0
        }

        val session = PartySession(
            sessionId = UUID.randomUUID().toString().take(8),
            title = settings.partyTitle.ifBlank { "DJ-MS Party" },
            hostName = settings.hostName.ifBlank { "Host" },
            hostPhoneNumber = settings.hostPhoneNumber,
            startTimeLabel = settings.startTime,
            endTimeLabel = settings.endTime,
            startTimeMs = startMs,
            endTimeMs = endMs,
            isActive = true,
            phase = if (hasDinnerHour) PartyPhase.DINNER_HOUR else PartyPhase.PARTY_LIVE,
            dinnerStartTimeLabel = settings.dinnerStartTime,
            dinnerEndTimeLabel = settings.dinnerEndTime,
            dinnerEndTimeMs = dinnerEndMs,
            currentSongTitle = currentTrack.value?.title ?: "",
            currentArtist = currentTrack.value?.artist ?: "",
            queueCount = queue.value.size,
            shoutOutCount = 0
        )
        _activeSession.value = session
        _lastPartyRecap.value = null
        updateSmsReceiverRegistration()
        startPartyEndWatcher(endMs)

        if (hasDinnerHour && dinnerEndMs != null) {
            _dinnerRemainingSeconds.value = ((dinnerEndMs - System.currentTimeMillis()).coerceAtLeast(0L) + 999L) / 1000L
            startDinnerCountdown(dinnerEndMs)

            viewModelScope.launch {
                // 1. Gently dial down BOTH local device volume and Spotify Connect to a cozy ~30%
                coroutineScope {
                    val devFade = async { duckingManager.fadeDeviceMediaToFraction(0.30f, durationMs = 1_400L) }
                    val spotFade = async { spotifyQueueManager.fadeSpotifyToPercent(30, durationMs = 1_400L) }
                    preDinnerDeviceVolume = devFade.await()
                    val origSpot = spotFade.await()
                    if (origSpot != null) {
                        preDinnerSpotifyVolume = origSpot
                        cachedSpotifyVolumePercent = 30
                    }
                    _djVolumeFraction.value = 0.30f
                }

                // 2. Start the host's cozy Dinner Hour song if chosen
                if (settings.dinnerTrackQuery.isNotBlank()) {
                    val dinnerLabel = if (_appLanguage.value == GuestLanguage.DANISH) {
                        "Middagsmusik"
                    } else {
                        "Dinner Hour"
                    }
                    val startedDinner = spotifyQueueManager.playSoundtrackQuery(
                        query = settings.dinnerTrackQuery,
                        label = dinnerLabel
                    )
                    activeDinnerSoundtrackLabel = startedDinner?.let { "${it.title} — ${it.artist}" }
                        ?: settings.dinnerTrackQuery.trim()
                } else {
                    spotifyQueueManager.syncWithSpotify()
                }
                syncSessionMetadata()

                // 3. Deliver a warm, chill Dinner Hour welcome
                duckingManager.acquireDuck(ClarificationDialogManager.DUCK_REASON_ANNOUNCEMENT)
                try {
                    ttsManager.announceDinnerHourStart(
                        hostName = session.hostName,
                        partyTitle = session.title,
                        durationMinutes = dinnerMinutes,
                        language = _appLanguage.value
                    )
                } finally {
                    duckingManager.releaseDuck(ClarificationDialogManager.DUCK_REASON_ANNOUNCEMENT)
                }
            }
        } else {
            viewModelScope.launch {
                launchMainPartyPhase(session, settings)
            }
        }
    }

    fun skipDinnerToPartyTime() {
        viewModelScope.launch {
            transitionFromDinnerToParty()
        }
    }

    private fun startDinnerCountdown(dinnerEndTimeMs: Long) {
        dinnerTimerJob?.cancel()
        dinnerTimerJob = viewModelScope.launch {
            while (true) {
                val remainingMs = dinnerEndTimeMs - System.currentTimeMillis()
                if (remainingMs <= 0L) {
                    _dinnerRemainingSeconds.value = 0L
                    transitionFromDinnerToParty()
                    break
                }
                _dinnerRemainingSeconds.value = (remainingMs + 999L) / 1000L
                delay(1_000L)
            }
        }
    }

    private suspend fun transitionFromDinnerToParty() {
        val currentSession = _activeSession.value ?: return
        if (currentSession.phase != PartyPhase.DINNER_HOUR) return

        dinnerTimerJob?.cancel()
        dinnerTimerJob = null
        _dinnerRemainingSeconds.value = null

        val liveSession = currentSession.copy(
            phase = PartyPhase.PARTY_LIVE,
            dinnerEndTimeMs = null
        )
        _activeSession.value = liveSession

        val savedDev = preDinnerDeviceVolume
        val savedSpot = preDinnerSpotifyVolume
        preDinnerDeviceVolume = null
        preDinnerSpotifyVolume = null

        val lang = _appLanguage.value
        _statusBanner.value = if (lang == GuestLanguage.DANISH) {
            "Middagstiden er slut — skruer op for musikken og starter den store fest!"
        } else {
            "Dinner hour complete — turning up the music for Greater Party Time!"
        }

        // Smoothly swell both local and Spotify Connect volumes back up to party level!
        coroutineScope {
            val devSwell = async {
                if (savedDev != null && savedDev > 0) {
                    duckingManager.fadeDeviceMediaToVolume(savedDev, durationMs = 2_000L)
                } else {
                    duckingManager.fadeDeviceMediaToFraction(0.75f, durationMs = 2_000L)
                }
            }
            val spotSwell = async {
                val targetSpot = savedSpot?.takeIf { it > 35 } ?: 75
                val ok = spotifyQueueManager.fadeSpotifyToPercent(targetSpot, durationMs = 2_000L)
                if (ok != null) {
                    cachedSpotifyVolumePercent = targetSpot
                }
            }
            devSwell.await()
            spotSwell.await()
            _djVolumeFraction.value = (cachedSpotifyVolumePercent?.div(100f))
                ?: duckingManager.getDeviceVolumeFraction()
        }

        launchMainPartyPhase(liveSession, _hostSettings.value)
    }

    private suspend fun launchMainPartyPhase(session: PartySession, settings: HostSettings) {
        duckingManager.ensureMinimumPartyVolume(0.80f)
        // 0. Announce Over-the-top Grand Party Opening!
        duckingManager.acquireDuck(ClarificationDialogManager.DUCK_REASON_ANNOUNCEMENT)
        try {
            ttsManager.announceGrandPartyOpening(_appLanguage.value)
        } finally {
            duckingManager.releaseDuck(ClarificationDialogManager.DUCK_REASON_ANNOUNCEMENT)
        }

        // 1. If the host set a Welcoming Soundtrack, drop straight into it!
        val hasWelcome = settings.welcomeTrackQuery.isNotBlank()
        if (hasWelcome) {
            val welcomeLabel = if (_appLanguage.value == GuestLanguage.DANISH) {
                "Velkomst-soundtrack"
            } else {
                "Welcoming Soundtrack"
            }
            val startedTrack = spotifyQueueManager.playSoundtrackQuery(
                query = settings.welcomeTrackQuery,
                label = welcomeLabel
            )
            activeWelcomeSoundtrackLabel = startedTrack?.let { "${it.title} — ${it.artist}" }
                ?: settings.welcomeTrackQuery.trim()
        }

        // 2. Automatically play/queue any early song requests that texted in before party time!
        val flushedEarlyCount = clarificationDialogManager.flushEarlyRequestsIntoLiveQueue(
            hasWelcomingSoundtrack = hasWelcome,
            onSendSmsReply = { phone, replyText -> sendSmsReplySafely(phone, replyText) }
        )
        if (!hasWelcome && flushedEarlyCount == 0) {
            spotifyQueueManager.syncWithSpotify()
        }
        syncSessionMetadata()

        duckingManager.acquireDuck(ClarificationDialogManager.DUCK_REASON_ANNOUNCEMENT)
        try {
            ttsManager.announcePartyIntro(
                hostName = session.hostName,
                hostPhoneNumber = session.hostPhoneNumber,
                partyTitle = session.title,
                language = _appLanguage.value
            )
        } finally {
            duckingManager.releaseDuck(ClarificationDialogManager.DUCK_REASON_ANNOUNCEMENT)
        }
    }

    fun previewIntroSpeech() {
        val settings = _hostSettings.value
        viewModelScope.launch {
            duckingManager.acquireDuck(ClarificationDialogManager.DUCK_REASON_ANNOUNCEMENT)
            try {
                ttsManager.announcePartyIntro(
                    hostName = settings.hostName.ifBlank { "Host" },
                    hostPhoneNumber = settings.hostPhoneNumber,
                    partyTitle = settings.partyTitle.ifBlank { "the party" },
                    language = _appLanguage.value,
                    isManualTrigger = true
                )
            } finally {
                duckingManager.releaseDuck(ClarificationDialogManager.DUCK_REASON_ANNOUNCEMENT)
            }
        }
    }

    fun overrideEarlyRequest(early: EarlySongRequest, playNow: Boolean = true) {
        viewModelScope.launch {
            clarificationDialogManager.overrideEarlyRequest(
                early = early,
                playNow = playNow,
                onSendSmsReply = { phone, replyText -> sendSmsReplySafely(phone, replyText) }
            )
            syncSessionMetadata()
        }
    }

    fun announceKeyCommands() {
        val phone = _hostSettings.value.hostPhoneNumber
        viewModelScope.launch {
            duckingManager.acquireDuck(ClarificationDialogManager.DUCK_REASON_ANNOUNCEMENT)
            try {
                ttsManager.announceCommands(phone, _appLanguage.value, isManualTrigger = true)
            } finally {
                duckingManager.releaseDuck(ClarificationDialogManager.DUCK_REASON_ANNOUNCEMENT)
            }
        }
    }

    fun announceCompanionWaiting() {
        viewModelScope.launch {
            val title = _hostSettings.value.partyTitle
            val phone = _hostSettings.value.hostPhoneNumber
            val lang = _appLanguage.value
            ttsManager.announcePrePartyWelcome(title, phone, lang)
        }
    }

    fun resumeMusicFromHost() {
        viewModelScope.launch {
            duckingManager.ensureMinimumPartyVolume(0.80f)
            clarificationDialogManager.hostResumeMusic()
            syncSessionMetadata()
        }
    }

    fun simulateGuestMessage(senderPhone: String, guestName: String, rawText: String) {
        handleGuestMessageInternal(
            senderPhone = senderPhone,
            guestName = guestName,
            rawText = rawText,
            sendRealSms = false
        )
    }

    private fun handleGuestMessageInternal(
        senderPhone: String,
        guestName: String,
        rawText: String,
        sendRealSms: Boolean
    ) {
        if (rawText.startsWith("GÆST_TJEKIND:")) {
            val namePayload = rawText.substringAfter("GÆST_TJEKIND:").trim().ifBlank { guestName }
            val currentGuests = _hostSettings.value.confirmedGuests
            val uniqueName = com.example.dj_ms.sms.GuestNameHelper.generateFunNickname(namePayload, currentGuests)
            if (uniqueName !in currentGuests) {
                val updatedGuests = currentGuests + uniqueName
                val newSettings = _hostSettings.value.copy(confirmedGuests = updatedGuests)
                _hostSettings.value = newSettings
                viewModelScope.launch { prefsRepo.saveHostSettings(newSettings) }
            }
            _statusBanner.value = if (_appLanguage.value == GuestLanguage.DANISH) {
                "Velkommen til festen, $uniqueName! 🎉"
            } else {
                "Welcome to the party, $uniqueName! 🎉"
            }
            syncSessionMetadata()
            return
        }

        if (rawText.startsWith("BAR_TAKE_ITEM:")) {
            val payload = rawText.substringAfter("BAR_TAKE_ITEM:").trim()
            val parts = payload.split(":")
            val itemId = parts.getOrNull(0)?.trim().orEmpty()
            val qty = parts.getOrNull(1)?.trim()?.toIntOrNull()?.coerceAtLeast(1) ?: 1

            val currentItems = _hostSettings.value.barItems
            val targetItem = currentItems.firstOrNull {
                it.id == itemId || it.name.equals(itemId, ignoreCase = true) || it.name.contains(itemId, ignoreCase = true)
            } ?: BarItem(name = itemId.ifBlank { if (_appLanguage.value == GuestLanguage.DANISH) "Drikkevare" else "Drink" })

            if (targetItem.stockCount != null && targetItem.stockCount <= 0) {
                val reply = if (_appLanguage.value == GuestLanguage.DANISH) {
                    "Beklager! ${targetItem.name} er desværre udgået / udsolgt! 😔"
                } else {
                    "Sorry! ${targetItem.name} is currently out of stock! 😔"
                }
                _statusBanner.value = reply
                if (sendRealSms) sendSmsReplySafely(senderPhone, reply)
                return
            }

            val actualQty = targetItem.stockCount?.let { minOf(qty, it.coerceAtLeast(0)) } ?: qty
            val updatedItems = currentItems.map { barItem ->
                if (barItem.id == targetItem.id && barItem.stockCount != null) {
                    barItem.copy(stockCount = (barItem.stockCount - actualQty).coerceAtLeast(0))
                } else {
                    barItem
                }
            }
            val newSettings = _hostSettings.value.copy(barItems = updatedItems)
            _hostSettings.value = newSettings
            viewModelScope.launch {
                prefsRepo.saveHostSettings(newSettings)
            }

            val newOrder = BarOrderLog(
                senderPhone = senderPhone,
                guestName = guestName.ifBlank { if (_appLanguage.value == GuestLanguage.DANISH) "Gæst" else "Guest" },
                itemName = targetItem.name,
                quantity = actualQty
            )
            _barOrders.update { listOf(newOrder) + it }

            val remainingText = targetItem.stockCount?.let { " (${(it - actualQty).coerceAtLeast(0)} left)" } ?: ""
            val reply = if (_appLanguage.value == GuestLanguage.DANISH) {
                "Kvittering: Du har taget ${actualQty}x ${targetItem.name}! Nyd den! 🍹✨$remainingText"
            } else {
                "Receipt: You took ${actualQty}x ${targetItem.name}! Enjoy! 🍹✨$remainingText"
            }
            _statusBanner.value = reply
            if (sendRealSms) sendSmsReplySafely(senderPhone, reply)
            syncSessionMetadata()
            return
        }

        if (rawText.startsWith("BAR_ADD_CONTRIBUTION:")) {
            val payload = rawText.substringAfter("BAR_ADD_CONTRIBUTION:").trim()
            val parts = payload.split(":")
            val itemNameRaw = parts.getOrNull(0)?.trim().orEmpty()
            val qty = parts.getOrNull(1)?.trim()?.toIntOrNull()?.coerceAtLeast(1) ?: 1
            val contributor = parts.getOrNull(2)?.trim().orEmpty().ifBlank { guestName.substringBefore("(").trim() }

            if (itemNameRaw.isNotBlank()) {
                val currentItems = _hostSettings.value.barItems
                val existing = currentItems.firstOrNull { it.name.equals(itemNameRaw, ignoreCase = true) || it.name.contains(itemNameRaw, ignoreCase = true) }
                val updatedItems = if (existing != null) {
                    currentItems.map { item ->
                        if (item.id == existing.id) {
                            val currentStock = item.stockCount ?: 0
                            item.copy(stockCount = currentStock + qty)
                        } else {
                            item
                        }
                    }
                } else {
                    val formattedName = if (contributor.isNotBlank()) "$itemNameRaw (fra $contributor)" else itemNameRaw
                    val newItem = BarItem(name = formattedName, stockCount = qty)
                    currentItems + newItem
                }
                val newSettings = _hostSettings.value.copy(barItems = updatedItems)
                _hostSettings.value = newSettings
                viewModelScope.launch {
                    prefsRepo.saveHostSettings(newSettings)
                }
                val reply = if (_appLanguage.value == GuestLanguage.DANISH) {
                    "Mange tak, $contributor! Du har tilføjet ${qty}x $itemNameRaw til fælles-køleskabet! 🎁🍹"
                } else {
                    "Thanks $contributor! Added ${qty}x $itemNameRaw to the bar! 🎁🍹"
                }
                _statusBanner.value = reply
                if (sendRealSms) sendSmsReplySafely(senderPhone, reply)
                syncSessionMetadata()
            }
            return
        }

        val fallbackLang = clarificationDialogManager.getLanguageForSender(senderPhone)
            .takeIf { clarificationDialogManager.hasKnownLanguage(senderPhone) }
            ?: _appLanguage.value
        val command = guestRequestManager.parseMessage(rawText, fallbackLang)

        // Check if sender is on the confirmed guest list
        val currentGuests = _hostSettings.value.confirmedGuests
        val cleanGuestName = guestName.substringBefore("(").trim()
        val isConfirmed = cleanGuestName.ifBlank { senderPhone } in currentGuests ||
                senderPhone in currentGuests ||
                currentGuests.any { g ->
                    val gName = g.substringBefore("(").trim()
                    val gDigits = g.filter { it.isDigit() }
                    val sDigits = senderPhone.filter { it.isDigit() }
                    (cleanGuestName.isNotBlank() && gName.equals(cleanGuestName, ignoreCase = true)) ||
                    (gDigits.length >= 8 && sDigits.length >= 8 && gDigits.endsWith(sDigits.takeLast(8)))
                }

        val isClearDjCommand = command.type in setOf(
            com.example.dj_ms.model.GuestCommandType.SONG_REQUEST,
            com.example.dj_ms.model.GuestCommandType.SHOUTOUT,
            com.example.dj_ms.model.GuestCommandType.SPEAK,
            com.example.dj_ms.model.GuestCommandType.DONE_SPEAKING,
            com.example.dj_ms.model.GuestCommandType.QUEUE_STATUS,
            com.example.dj_ms.model.GuestCommandType.HELP
        )

        // If the sender is NOT a confirmed guest and sends a casual/unclear text, do NOT auto-reply with bot prompts!
        if (!isConfirmed && !isClearDjCommand) {
            clarificationDialogManager.handleIncomingMessage(
                senderPhone = senderPhone,
                guestName = guestName,
                rawText = rawText,
                command = com.example.dj_ms.model.GuestCommand(com.example.dj_ms.model.GuestCommandType.PERSONAL_MESSAGE, rawText, command.language, command.isLanguageExplicit),
                onSendSmsReply = { _, _ -> },
                isPrePartyOrDinner = false,
                isRealSms = sendRealSms,
                partyEndsInMinutes = computePartyEndsInMinutes(),
                isPartyWrappingUp = _activeSession.value?.phase == PartyPhase.WRAPPING_UP
            )
            syncSessionMetadata()
            return
        }

        // If they sent a clear DJ command and were not on the list, add them with a fun unique nickname if name collision occurs
        if (!isConfirmed && isClearDjCommand) {
            val rawName = guestName.substringBefore("(").trim().ifBlank { senderPhone }
            val uniqueName = com.example.dj_ms.sms.GuestNameHelper.generateFunNickname(rawName, currentGuests)
            val senderClean = if (senderPhone.isNotBlank() && !senderPhone.startsWith("kiosk:")) {
                "$uniqueName ($senderPhone)"
            } else {
                uniqueName
            }
            if (senderClean !in currentGuests && senderPhone !in currentGuests) {
                val updated = currentGuests + senderClean
                val newSettings = _hostSettings.value.copy(confirmedGuests = updated)
                _hostSettings.value = newSettings
                viewModelScope.launch {
                    prefsRepo.saveHostSettings(newSettings)
                }
            }
        }

        val currentSession = _activeSession.value
        val isPrePartyOrDinner = currentSession == null || currentSession.phase == PartyPhase.DINNER_HOUR
        val endsInMins = computePartyEndsInMinutes()
        val isWrappingUp = currentSession?.phase == PartyPhase.WRAPPING_UP
        clarificationDialogManager.handleIncomingMessage(
            senderPhone = senderPhone,
            guestName = guestName,
            rawText = rawText,
            command = command,
            onSendSmsReply = { phone, replyText ->
                if (sendRealSms) {
                    sendSmsReplySafely(phone, replyText)
                }
                syncSessionMetadata()
            },
            isPrePartyOrDinner = isPrePartyOrDinner,
            isRealSms = sendRealSms,
            partyEndsInMinutes = endsInMins,
            isPartyWrappingUp = isWrappingUp
        )
        syncSessionMetadata()
    }

    fun endParty() {
        if (_isEndingParty.value) return
        val currentSession = _activeSession.value
        val settings = _hostSettings.value

        // If the host chose a Wrap-Up Closing Song and we haven't started playing it yet,
        // enter WRAPPING_UP phase so the closing song plays all the way to the end
        // (while letting the host click "Fade Out Now" at any moment!).
        if (currentSession != null &&
            currentSession.phase != PartyPhase.WRAPPING_UP &&
            settings.wrapUpTrackQuery.isNotBlank()
        ) {
            startClosingSongPhase(currentSession, settings)
            return
        }

        fadeOutAndFinishParty()
    }

    private fun startClosingSongPhase(session: PartySession, settings: HostSettings) {
        val lang = _appLanguage.value
        dinnerTimerJob?.cancel()
        dinnerTimerJob = null
        _dinnerRemainingSeconds.value = null
        partyEndWatcherJob?.cancel()
        partyEndWatcherJob = null

        viewModelScope.launch {
            // If wrapping up directly from Dinner Hour, gently bring volume back up for the final song
            val savedDev = preDinnerDeviceVolume
            val savedSpot = preDinnerSpotifyVolume
            if (savedDev != null || savedSpot != null) {
                preDinnerDeviceVolume = null
                preDinnerSpotifyVolume = null
                coroutineScope {
                    val devRestore = async {
                        if (savedDev != null && savedDev > 0) {
                            duckingManager.fadeDeviceMediaToVolume(savedDev, durationMs = 1_200L)
                        }
                    }
                    val spotRestore = async {
                        if (savedSpot != null && savedSpot > 0) {
                            spotifyQueueManager.fadeSpotifyToPercent(savedSpot, durationMs = 1_200L)
                            cachedSpotifyVolumePercent = savedSpot
                        }
                    }
                    devRestore.await()
                    spotRestore.await()
                }
            }

            val wrapLabel = if (lang == GuestLanguage.DANISH) {
                "Afslutnings-soundtrack"
            } else {
                "Wrap-Up Soundtrack"
            }
            val wrapTrack = spotifyQueueManager.playSoundtrackQuery(
                query = settings.wrapUpTrackQuery,
                label = wrapLabel
            )
            val resolvedLabel = wrapTrack?.let { "${it.title} — ${it.artist}" }
                ?: settings.wrapUpTrackQuery.trim()
            activeWrapUpSoundtrackLabel = resolvedLabel

            val fallbackDurationMs = (wrapTrack?.durationMs ?: 210_000L).coerceAtLeast(15_000L)
            _wrapUpRemainingSeconds.value = fallbackDurationMs / 1000L
            _activeSession.value = session.copy(
                phase = PartyPhase.WRAPPING_UP,
                dinnerEndTimeMs = null,
                wrapUpTrackTitle = resolvedLabel,
                currentSongTitle = wrapTrack?.title ?: session.currentSongTitle,
                currentArtist = wrapTrack?.artist ?: session.currentArtist
            )
            _statusBanner.value = if (lang == GuestLanguage.DANISH) {
                "Afspiller afslutningssangen \"$resolvedLabel\" til ende — tryk Fad Ud Nu når som helst!"
            } else {
                "Playing closing song \"$resolvedLabel\" until the end — tap Fade Out Now anytime!"
            }

            startWrapUpEndWatcher(
                expectedUri = wrapTrack?.spotifyUri,
                fallbackDurationMs = fallbackDurationMs
            )
        }
    }

    private fun startWrapUpEndWatcher(expectedUri: String?, fallbackDurationMs: Long) {
        wrapUpWatcherJob?.cancel()
        wrapUpWatcherJob = viewModelScope.launch {
            // Give Spotify a moment to start the closing track before polling
            delay(2_000L)
            var seenPlaying = false
            var demoRemainingMs = (fallbackDurationMs - 2_000L).coerceAtLeast(1_000L)

            while (_activeSession.value?.phase == PartyPhase.WRAPPING_UP && !_isEndingParty.value) {
                val timing = spotifyQueueManager.getPlaybackTiming()
                if (timing != null) {
                    val effectiveDuration = timing.durationMs.takeIf { it > 0L } ?: fallbackDurationMs
                    val remainingMs = (effectiveDuration - timing.progressMs).coerceAtLeast(0L)
                    _wrapUpRemainingSeconds.value = (remainingMs + 999L) / 1000L

                    if (timing.isPlaying) {
                        seenPlaying = true
                    }

                    val switchedPastClosingSong = seenPlaying &&
                        expectedUri != null &&
                        timing.trackUri != null &&
                        timing.trackUri != expectedUri
                    val reachedNaturalEnd = seenPlaying && (
                        (effectiveDuration > 10_000L && remainingMs <= 4_000L) ||
                            (!timing.isPlaying && timing.progressMs == 0L)
                        )

                    if (switchedPastClosingSong || reachedNaturalEnd) {
                        fadeOutAndFinishParty()
                        break
                    }
                    delay(1_500L)
                } else {
                    // Demo mode or Spotify timing unavailable: count down smoothly from track duration
                    _wrapUpRemainingSeconds.value = (demoRemainingMs + 999L) / 1000L
                    if (demoRemainingMs <= 4_000L) {
                        fadeOutAndFinishParty()
                        break
                    }
                    delay(1_000L)
                    demoRemainingMs = (demoRemainingMs - 1_000L).coerceAtLeast(0L)
                }
            }
        }
    }

    fun fadeOutAndFinishParty() {
        if (_isEndingParty.value) return
        val endingSession = _activeSession.value
        val lang = _appLanguage.value
        _isEndingParty.value = true
        dinnerTimerJob?.cancel()
        dinnerTimerJob = null
        wrapUpWatcherJob?.cancel()
        wrapUpWatcherJob = null
        _dinnerRemainingSeconds.value = null
        _wrapUpRemainingSeconds.value = null
        partyEndWatcherJob?.cancel()
        partyEndWatcherJob = null
        unregisterSmsReceiver()

        viewModelScope.launch {
            var savedDeviceVolume: Int? = null
            val settings = _hostSettings.value
            try {
                if (endingSession != null) {
                    _statusBanner.value = if (lang == GuestLanguage.DANISH) {
                        "Fader musikken blidt ud og afslutter ${endingSession.title}..."
                    } else {
                        "Smoothly fading out music & wrapping up ${endingSession.title}..."
                    }
                }

                // 1. Smoothly fade music all the way down to complete silence (both local Android
                //    media volume AND Spotify Connect volume in parallel over ~3.5 seconds).
                coroutineScope {
                    val deviceFade = async { duckingManager.fadeOutDeviceMedia(durationMs = 3_500L) }
                    val spotifyFade = async { spotifyQueueManager.fadeOutSpotifyConnect(durationMs = 3_500L) }
                    val originalDeviceVol = deviceFade.await()
                    savedDeviceVolume = preDinnerDeviceVolume ?: originalDeviceVol
                    val savedSpotifyVol = preDinnerSpotifyVolume ?: spotifyFade.await()

                    // 2. Once volume is completely at 0 (silent), pause playback with zero abrupt cut.
                    delay(250L)
                    spotifyQueueManager.pausePlaybackAndClearState()
                    duckingManager.stopExternalPlaybackFocus()

                    // Wait for audio buffers to finish halting while still silent.
                    delay(450L)
                    duckingManager.releaseAll()

                    // 3. Silently restore volumes now that music is paused so DJ-MS outro plays clearly.
                    val restoreDevVol = preDinnerDeviceVolume ?: originalDeviceVol
                    preDinnerDeviceVolume = null
                    duckingManager.restoreDeviceMediaVolume(restoreDevVol)
                    savedDeviceVolume = null
                    preDinnerSpotifyVolume = null
                    if (savedSpotifyVol != null && savedSpotifyVol > 0) {
                        spotifyQueueManager.restoreSpotifyConnectVolume(savedSpotifyVol)
                    }
                }

                // 4. Deliver DJ-MS's warm closing outro after the music has smoothly melted out.
                if (endingSession != null) {
                    ttsManager.announcePartyOutro(endingSession.hostName, endingSession.title, lang)
                }
            } finally {
                // Capture the full Party Recap before wiping session logs!
                val recap = endingSession?.let { session ->
                    clarificationDialogManager.buildPartyRecap(
                        partyTitle = session.title,
                        hostName = session.hostName,
                        startTimeLabel = session.startTimeLabel,
                        endTimeLabel = session.endTimeLabel,
                        dinnerSoundtrack = activeDinnerSoundtrackLabel
                            ?: settings.dinnerTrackQuery.takeIf { it.isNotBlank() },
                        welcomeSoundtrack = activeWelcomeSoundtrackLabel
                            ?: settings.welcomeTrackQuery.takeIf { it.isNotBlank() },
                        wrapUpSoundtrack = activeWrapUpSoundtrackLabel
                            ?: settings.wrapUpTrackQuery.takeIf { it.isNotBlank() }
                    )
                }

                // Safety net: never leave the user's device media volume stuck at 0 or 30%.
                (preDinnerDeviceVolume ?: savedDeviceVolume)?.let {
                    duckingManager.restoreDeviceMediaVolume(it)
                }
                preDinnerDeviceVolume = null
                preDinnerSpotifyVolume = null
                clarificationDialogManager.clearSession(clearMessageHistory = true, clearEarlyRequests = true)
                spotifyQueueManager.clearRequestHistory(hideCurrentRemoteQueue = true)
                duckingManager.releaseAll()
                _activeSession.value = null
                _isEndingParty.value = false
                activeDinnerSoundtrackLabel = null
                activeWelcomeSoundtrackLabel = null
                activeWrapUpSoundtrackLabel = null
                updateSmsReceiverRegistration()
                if (cachedAuth.isDemoMode) {
                    spotifyQueueManager.configureMode(isRealSpotify = false)
                }
                _statusBanner.value = if (lang == GuestLanguage.DANISH) {
                    "Festen er afsluttet — musikken er stoppet. Klar til næste fest!"
                } else {
                    "Party ended — music stopped. Ready to prepare your next party!"
                }
                _partyEndedEvent.tryEmit(Unit)

                if (recap != null) {
                    // Show the Event Recap first; tapping "Prepare Next Party" then opens the Flag Picker!
                    _lastPartyRecap.value = recap
                } else {
                    _isPreparingNewPartyPrompt.value = true
                    _showLanguagePicker.value = true
                }
            }
        }
    }

    fun purgeGuestDataForGdpr() {
        val currentSettings = _hostSettings.value
        val clearedSettings = currentSettings.copy(
            confirmedGuests = emptyList(),
            confirmedGuestProfiles = emptyList()
        )
        _hostSettings.value = clearedSettings
        _barOrders.value = emptyList()
        clarificationDialogManager.clearSession(clearMessageHistory = true, clearEarlyRequests = true)

        viewModelScope.launch {
            prefsRepo.saveHostSettings(clearedSettings)
        }
    }

    private fun startPartyEndWatcher(endTimeMs: Long) {
        partyEndWatcherJob?.cancel()
        partyEndWatcherJob = viewModelScope.launch {
            val remaining = endTimeMs - System.currentTimeMillis()
            if (remaining > 0L) {
                delay(remaining)
                if (_activeSession.value != null && !_isEndingParty.value) {
                    _statusBanner.value = "Designated party end time reached — fading out music!"
                    endParty()
                }
            }
        }
    }

    private fun syncSessionMetadata() {
        _activeSession.update { session ->
            session?.copy(
                currentSongTitle = currentTrack.value?.title ?: session.currentSongTitle,
                currentArtist = currentTrack.value?.artist ?: session.currentArtist,
                queueCount = queue.value.size,
                shoutOutCount = messages.value.size,
                activeSpeakerName = activeSpeaker.value?.guestName,
                activeSpeakerPhone = activeSpeaker.value?.phone
            )
        }
    }

    private suspend fun resolveGuestDisplayName(senderPhone: String): String {
        val senderDigits = senderPhone.filter { it.isDigit() }
        val confirmedList = _hostSettings.value.confirmedGuests

        for (guest in confirmedList) {
            val guestDigits = guest.filter { it.isDigit() }
            if (guestDigits.length >= 8 && senderDigits.length >= 8) {
                if (guestDigits.endsWith(senderDigits.takeLast(8)) || senderDigits.endsWith(guestDigits.takeLast(8))) {
                    val nameOnly = guest.substringBefore("(").trim()
                    if (nameOnly.isNotBlank()) return nameOnly
                    return guest
                }
            }
        }

        val contactName = contactNameResolver.resolveContactName(senderPhone)
        if (!contactName.isNullOrBlank()) {
            for (guest in confirmedList) {
                val nameOnly = guest.substringBefore("(").trim()
                if (nameOnly.equals(contactName.trim(), ignoreCase = true)) {
                    return nameOnly
                }
            }
            return contactName.trim()
        }

        return if (_appLanguage.value == GuestLanguage.DANISH) "Gæst" else "Guest"
    }

    private fun updateSmsReceiverRegistration() {
        val app = getApplication<Application>()
        val shouldListen = _hostSettings.value.liveSmsEnabled &&
            _activeSession.value != null &&
            ContextCompat.checkSelfPermission(app, Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED

        if (shouldListen && smsCollectionJob == null) {
            smsCollectionJob = viewModelScope.launch {
                SmsBroadcastReceiver.smsFlow.collect { (sender, message) ->
                    val displayName = resolveGuestDisplayName(sender)
                    handleGuestMessageInternal(
                        senderPhone = sender,
                        guestName = displayName,
                        rawText = message,
                        sendRealSms = true
                    )
                }
            }
        } else if (!shouldListen && smsCollectionJob != null) {
            unregisterSmsReceiver()
        }
    }

    private fun unregisterSmsReceiver() {
        smsCollectionJob?.cancel()
        smsCollectionJob = null
    }

    private fun sendSmsReplySafely(phone: String, replyText: String) {
        val app = getApplication<Application>()
        if (ContextCompat.checkSelfPermission(app, Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) {
            return
        }
        runCatching {
            val smsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                app.getSystemService(SmsManager::class.java)
            } else {
                @Suppress("DEPRECATION")
                SmsManager.getDefault()
            }
            val parts = smsManager.divideMessage(replyText)
            if (parts.size > 1) {
                smsManager.sendMultipartTextMessage(phone, null, parts, null, null)
            } else {
                smsManager.sendTextMessage(phone, null, replyText, null, null)
            }
        }.onFailure { err ->
            Log.e("DjPartyViewModel", "Failed to send SMS reply", err)
        }
    }

    private suspend fun getValidAccessToken(): String? {
        if (cachedAuth.isDemoMode || cachedAuth.accessToken.isBlank()) return null
        if (System.currentTimeMillis() < cachedAuth.expiresAtMs) {
            return cachedAuth.accessToken
        }
        if (cachedAuth.refreshToken.isBlank()) return null

        val clientId = _hostSettings.value.spotifyClientId
        if (clientId.isBlank()) return null

        return spotifyAuthManager.refreshAccessToken(clientId, cachedAuth.refreshToken).fold(
            onSuccess = { refreshed ->
                val updated = cachedAuth.copy(
                    accessToken = refreshed.accessToken,
                    refreshToken = refreshed.refreshToken,
                    expiresAtMs = refreshed.expiresAtMs
                )
                cachedAuth = updated
                prefsRepo.saveSpotifyAuth(updated)
                refreshed.accessToken
            },
            onFailure = { null }
        )
    }

    override fun onCleared() {
        super.onCleared()
        stopSpotifyPolling()
        scheduleClockJob?.cancel()
        dinnerTimerJob?.cancel()
        wrapUpWatcherJob?.cancel()
        partyEndWatcherJob?.cancel()
        billboardHostServer.stop()
        billboardClientManager.shutdown()
        unregisterSmsReceiver()
        ttsManager.shutdown()
        duckingManager.releaseAll()
    }

    companion object {
        fun isTimeInWindow(startTime: String, endTime: String, nowCal: Calendar = Calendar.getInstance()): Boolean {
            val (startH, startM) = parseHourMinute(startTime, 21, 0)
            val (endH, endM) = parseHourMinute(endTime, 2, 0)
            val nowMins = nowCal.get(Calendar.HOUR_OF_DAY) * 60 + nowCal.get(Calendar.MINUTE)
            val startMins = startH * 60 + startM
            val endMins = endH * 60 + endM
            return if (startMins <= endMins) {
                nowMins in startMins until endMins
            } else {
                // Overnight window e.g. 21:00 -> 02:00
                nowMins >= startMins || nowMins < endMins
            }
        }
        fun computeScheduleWindow(startTime: String, endTime: String): Pair<Long, Long> {
            val (startH, startM) = parseHourMinute(startTime, 21, 0)
            val (endH, endM) = parseHourMinute(endTime, 2, 0)

            val now = Calendar.getInstance()
            val startCal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, startH)
                set(Calendar.MINUTE, startM)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val endCal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, endH)
                set(Calendar.MINUTE, endM)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            if (!endCal.after(startCal)) {
                endCal.add(Calendar.DAY_OF_YEAR, 1)
            }
            // If the computed end time is already in the past relative to now, roll to tomorrow
            if (!endCal.after(now)) {
                endCal.add(Calendar.DAY_OF_YEAR, 1)
            }
            return startCal.timeInMillis to endCal.timeInMillis
        }

        fun formatDurationLabel(startTime: String, endTime: String): String {
            val (startH, startM) = parseHourMinute(startTime, 21, 0)
            val (endH, endM) = parseHourMinute(endTime, 2, 0)
            val startTotal = startH * 60 + startM
            var endTotal = endH * 60 + endM
            if (endTotal <= startTotal) endTotal += 24 * 60
            val diff = endTotal - startTotal
            val hours = diff / 60
            val mins = diff % 60
            return if (mins == 0) "${hours}h party window" else "${hours}h ${mins}m party window"
        }

        fun formatDinnerWindowLabel(dinnerStartTime: String, dinnerEndTime: String): String {
            val (startH, startM) = parseHourMinute(dinnerStartTime, 18, 30)
            val (endH, endM) = parseHourMinute(dinnerEndTime, 20, 30)
            val startTotal = startH * 60 + startM
            var endTotal = endH * 60 + endM
            if (endTotal <= startTotal) endTotal += 24 * 60
            val diff = (endTotal - startTotal).coerceAtLeast(15)
            val hours = diff / 60
            val mins = diff % 60
            val durStr = when {
                hours > 0 && mins > 0 -> "${hours}h ${mins}m"
                hours > 0 -> "${hours}h"
                else -> "${mins}m"
            }
            return "$dinnerStartTime – $dinnerEndTime ($durStr)"
        }

        /**
         * Computes the target Dinner Hour end timestamp and remaining duration in minutes directly
         * from the host's scheduled dinner end time [dinnerEndTime].
         */
        fun computeDinnerEndTimeMs(
            dinnerStartTime: String,
            dinnerEndTime: String,
            nowCal: Calendar = Calendar.getInstance()
        ): Pair<Long, Int> {
            val (startH, startM) = parseHourMinute(dinnerStartTime, 18, 30)
            val (endH, endM) = parseHourMinute(dinnerEndTime, 20, 30)

            val startCal = (nowCal.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY, startH)
                set(Calendar.MINUTE, startM)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val endCal = (nowCal.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY, endH)
                set(Calendar.MINUTE, endM)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            if (!endCal.after(startCal)) {
                endCal.add(Calendar.DAY_OF_YEAR, 1)
            }

            val nowMs = nowCal.timeInMillis
            if (!endCal.after(nowCal)) {
                endCal.add(Calendar.DAY_OF_YEAR, 1)
            }

            val remainingMs = (endCal.timeInMillis - nowMs).coerceAtLeast(1_000L)
            val minsLeft = ((remainingMs + 59_999L) / 60_000L).toInt().coerceAtLeast(1)
            return endCal.timeInMillis to minsLeft
        }

        /**
         * Computes exact remaining seconds from current system clock until a scheduled target time string.
         */
        fun computeSecondsUntilTime(targetTimeStr: String, fallbackHour: Int, fallbackMinute: Int): Long {
            val (h, m) = parseHourMinute(targetTimeStr, fallbackHour, fallbackMinute)
            val nowCal = Calendar.getInstance()
            val targetCal = (nowCal.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY, h)
                set(Calendar.MINUTE, m)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            if (!targetCal.after(nowCal)) {
                targetCal.add(Calendar.DAY_OF_YEAR, 1)
            }
            return ((targetCal.timeInMillis - nowCal.timeInMillis) / 1000L).coerceAtLeast(0L)
        }

        fun parseHourMinute(raw: String, fallbackHour: Int, fallbackMinute: Int): Pair<Int, Int> {
            val parts = raw.trim().split(":")
            if (parts.size != 2) return fallbackHour to fallbackMinute
            val h = parts[0].toIntOrNull()?.coerceIn(0, 23) ?: return fallbackHour to fallbackMinute
            val m = parts[1].toIntOrNull()?.coerceIn(0, 59) ?: return fallbackHour to fallbackMinute
            return h to m
        }
    }
}
