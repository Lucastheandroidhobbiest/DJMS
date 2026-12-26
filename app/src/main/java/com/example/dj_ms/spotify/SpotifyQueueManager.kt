package com.example.dj_ms.spotify

import com.example.dj_ms.model.QueueTrack
import com.example.dj_ms.model.SpotifyDeviceInfo
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale
import java.util.UUID

sealed interface TrackSearchResult {
    data class ExactMatch(val track: QueueTrack) : TrackSearchResult
    data class NeedsConfirmation(val candidate: QueueTrack) : TrackSearchResult
    data object NotFound : TrackSearchResult
}

sealed interface SpotifySyncResult {
    data class Synced(val currentTrack: QueueTrack?, val queueCount: Int) : SpotifySyncResult
    data object NotConnected : SpotifySyncResult
    data class Error(val message: String) : SpotifySyncResult
}

class SpotifyQueueManager(
    private val apiClient: SpotifyWebApiClient = SpotifyWebApiClient(),
    private val tokenProvider: suspend () -> String? = { null },
    private val preferPhoneOutput: () -> Boolean = { false }
) {
    private val demoCatalog: List<Pair<String, String>> = listOf(
        "Get Lucky" to "Daft Punk ft. Pharrell Williams",
        "One More Time" to "Daft Punk",
        "Blinding Lights" to "The Weeknd",
        "Starboy" to "The Weeknd ft. Daft Punk",
        "Levitating" to "Dua Lipa",
        "Don't Start Now" to "Dua Lipa",
        "Uptown Funk" to "Mark Ronson ft. Bruno Mars",
        "24K Magic" to "Bruno Mars",
        "Levels" to "Avicii",
        "Wake Me Up" to "Avicii",
        "Titanium" to "David Guetta ft. Sia",
        "Mr. Brightside" to "The Killers",
        "Flowers" to "Miley Cyrus",
        "As It Was" to "Harry Styles",
        "Cruel Summer" to "Taylor Swift",
        "Espresso" to "Sabrina Carpenter",
        "Not Like Us" to "Kendrick Lamar",
        "Yeah!" to "Usher ft. Lil Jon & Ludacris"
    )

    private val defaultDemoCurrent = QueueTrack(
        id = "track_current",
        title = "Get Lucky",
        artist = "Daft Punk ft. Pharrell Williams",
        albumArtUrl = null,
        requestedBy = "Demo Playlist"
    )

    private val _currentTrack = MutableStateFlow<QueueTrack?>(null)
    val currentTrack: StateFlow<QueueTrack?> = _currentTrack.asStateFlow()

    private val _queue = MutableStateFlow<List<QueueTrack>>(emptyList())
    val queue: StateFlow<List<QueueTrack>> = _queue.asStateFlow()

    private val _lastSpotifyError = MutableStateFlow<String?>(null)
    val lastSpotifyError: StateFlow<String?> = _lastSpotifyError.asStateFlow()

    private val _isPlaybackPaused = MutableStateFlow(false)
    val isPlaybackPaused: StateFlow<Boolean> = _isPlaybackPaused.asStateFlow()

    private val _isOfflineFallback = MutableStateFlow(false)
    val isOfflineFallback: StateFlow<Boolean> = _isOfflineFallback.asStateFlow()

    private var savedSpotifyVolume: Int? = null
    private val guestRequestedByUri = mutableMapOf<String, String>()
    private val hiddenRemoteQueueUris = mutableSetOf<String>()
    private var customOrderUntilMs: Long = 0L

    fun configureMode(isRealSpotify: Boolean) {
        guestRequestedByUri.clear()
        hiddenRemoteQueueUris.clear()
        customOrderUntilMs = 0L
        _isPlaybackPaused.value = false
        if (isRealSpotify) {
            // Never display hardcoded demo songs when connected to a real Spotify account!
            _currentTrack.value = null
            _queue.value = emptyList()
        } else {
            _currentTrack.value = defaultDemoCurrent
            _queue.value = emptyList()
        }
    }

    /**
     * Wipes all in-app song request history and queue entries.
     * When [hideCurrentRemoteQueue] is true, any leftover test tracks still sitting
     * in Spotify's remote Up Next queue are also hidden from DJ-MS's view until requested fresh.
     */
    fun clearRequestHistory(hideCurrentRemoteQueue: Boolean = true) {
        if (hideCurrentRemoteQueue) {
            _queue.value.mapNotNull { it.spotifyUri }.forEach { uri ->
                hiddenRemoteQueueUris.add(uri)
            }
        } else {
            hiddenRemoteQueueUris.clear()
        }
        customOrderUntilMs = 0L
        guestRequestedByUri.clear()
        _queue.value = emptyList()
    }

    suspend fun syncWithSpotify(): SpotifySyncResult {
        val token = tokenProvider()
        if (token == null) {
            _isOfflineFallback.value = true
            return SpotifySyncResult.NotConnected
        }
        val result = apiClient.getQueueSnapshot(token)
        return result.fold(
            onSuccess = { (current, remoteQueue) ->
                _isOfflineFallback.value = false
                val activeRemoteUris = remoteQueue.mapNotNull { it.spotifyUri }.toSet()
                hiddenRemoteQueueUris.retainAll(activeRemoteUris)

                val taggedCurrent = current?.let { track ->
                    val requester = track.spotifyUri?.let { guestRequestedByUri[it] }
                    if (requester != null) track.copy(requestedBy = requester) else track
                }
                val taggedQueue = remoteQueue
                    .filter { track ->
                        val uri = track.spotifyUri
                        uri == null || uri !in hiddenRemoteQueueUris
                    }
                    .map { track ->
                        val requester = track.spotifyUri?.let { guestRequestedByUri[it] }
                        if (requester != null) track.copy(requestedBy = requester) else track
                    }
                _currentTrack.value = taggedCurrent
                // Keep guest DJ's freshly arranged mix order intact while they're arranging tracks
                if (System.currentTimeMillis() > customOrderUntilMs) {
                    _queue.value = taggedQueue
                }
                _lastSpotifyError.value = null
                SpotifySyncResult.Synced(taggedCurrent, _queue.value.size)
            },
            onFailure = { err ->
                _isOfflineFallback.value = true
                val msg = err.message ?: "Failed to sync with Spotify"
                _lastSpotifyError.value = msg
                SpotifySyncResult.Error(msg)
            }
        )
    }

    suspend fun searchTrack(query: String): TrackSearchResult {
        val trimmed = query.trim()
        if (trimmed.length < 2) return TrackSearchResult.NotFound

        val token = tokenProvider()
        if (!token.isNullOrBlank()) {
            val remoteResults = apiClient.searchTracks(token, trimmed, limit = 3).getOrNull()
            if (!remoteResults.isNullOrEmpty()) {
                val top = remoteResults.first()
                val qNorm = trimmed.lowercase(Locale.ROOT)
                val titleNorm = top.title.lowercase(Locale.ROOT)
                val artistNorm = top.artist.lowercase(Locale.ROOT)
                return if (titleNorm == qNorm || qNorm.contains(titleNorm) || (titleNorm.contains(qNorm) && qNorm.length >= 4)) {
                    TrackSearchResult.ExactMatch(top)
                } else if (artistNorm.contains(qNorm) || titleNorm.split(" ").any { qNorm.contains(it) && it.length > 2 }) {
                    TrackSearchResult.NeedsConfirmation(top)
                } else {
                    TrackSearchResult.NeedsConfirmation(top)
                }
            } else if (remoteResults != null) {
                return TrackSearchResult.NotFound
            }
        }

        return searchDemoCatalog(trimmed)
    }

    fun searchDemoCatalog(query: String): TrackSearchResult {
        val q = query.trim().lowercase(Locale.ROOT)
        if (q.length < 2) return TrackSearchResult.NotFound

        val exactMatch = demoCatalog.firstOrNull { (title, artist) ->
            val t = title.lowercase(Locale.ROOT)
            val a = artist.lowercase(Locale.ROOT)
            t == q || q == "$t $a" || q == "$t by $a" || (q.length >= 5 && t.contains(q))
        }
        if (exactMatch != null) {
            return TrackSearchResult.ExactMatch(
                QueueTrack(
                    id = UUID.randomUUID().toString().take(6),
                    title = exactMatch.first,
                    artist = exactMatch.second,
                    albumArtUrl = null,
                    requestedBy = "Search"
                )
            )
        }

        val qTokens = q.split(Regex("\\s+")).filter { it.length >= 3 }
        val fuzzyMatch = demoCatalog.firstOrNull { (title, artist) ->
            val combined = "${title.lowercase(Locale.ROOT)} ${artist.lowercase(Locale.ROOT)}"
            qTokens.any { token -> combined.contains(token) } || artist.lowercase(Locale.ROOT).contains(q)
        }
        if (fuzzyMatch != null) {
            return TrackSearchResult.NeedsConfirmation(
                QueueTrack(
                    id = UUID.randomUUID().toString().take(6),
                    title = fuzzyMatch.first,
                    artist = fuzzyMatch.second,
                    albumArtUrl = null,
                    requestedBy = "Search"
                )
            )
        }

        return TrackSearchResult.NotFound
    }

    suspend fun enqueueTrack(track: QueueTrack, requestedBy: String): Boolean {
        val queuedTrack = track.copy(
            id = track.id.ifBlank { UUID.randomUUID().toString().take(6) },
            requestedBy = requestedBy
        )

        val token = tokenProvider()
        if (!token.isNullOrBlank() && !track.spotifyUri.isNullOrBlank()) {
            hiddenRemoteQueueUris.remove(track.spotifyUri)
            guestRequestedByUri[track.spotifyUri] = requestedBy
            if (preferPhoneOutput()) {
                routePlaybackToThisPhone(preferStartPlayback = false)
            }
            val remoteAdd = apiClient.addToQueue(token, track.spotifyUri)
            remoteAdd.onFailure { _lastSpotifyError.value = it.message }
            if (remoteAdd.isSuccess) {
                _lastSpotifyError.value = null
            }
        }

        // Always add to DJ-MS queue list so the song is immediately visible & playable in-app!
        _queue.update { current ->
            if (current.any { it.id == queuedTrack.id }) {
                current
            } else {
                current + queuedTrack
            }
        }

        return true
    }

    /**
     * Immediately starts playing a specific track (e.g. kicking off the party with the
     * very first early guest request when no Welcoming Soundtrack is configured).
     */
    suspend fun playTrackNow(track: QueueTrack, requestedBy: String): Boolean {
        val tagged = track.copy(
            id = track.id.ifBlank { UUID.randomUUID().toString().take(6) },
            requestedBy = requestedBy
        )
        val token = tokenProvider()
        if (!token.isNullOrBlank() && !tagged.spotifyUri.isNullOrBlank()) {
            hiddenRemoteQueueUris.remove(tagged.spotifyUri)
            guestRequestedByUri[tagged.spotifyUri] = requestedBy
            val targetDeviceId = resolveTargetDeviceId(token)
            var res = apiClient.playTrackUris(token, listOf(tagged.spotifyUri), deviceId = targetDeviceId)
            if (!res.isSuccess && targetDeviceId != null) {
                apiClient.transferPlayback(token, targetDeviceId, play = true)
                delay(300L)
                res = apiClient.playTrackUris(token, listOf(tagged.spotifyUri), deviceId = targetDeviceId)
            }
            if (res.isSuccess) {
                _currentTrack.value = tagged
                _isPlaybackPaused.value = false
                _lastSpotifyError.value = null
                return true
            }
        }
        _currentTrack.value = tagged
        _isPlaybackPaused.value = false
        return true
    }

    fun addTrackToQueue(title: String, artist: String, requestedBy: String) {
        val newTrack = QueueTrack(
            id = UUID.randomUUID().toString().take(6),
            title = title,
            artist = artist,
            albumArtUrl = null,
            requestedBy = requestedBy
        )
        _queue.update { it + newTrack }
    }

    fun removeTrack(trackId: String) {
        _queue.update { list -> list.filter { it.id != trackId } }
    }

    fun playNext() {
        val currentQueue = _queue.value
        if (currentQueue.isNotEmpty()) {
            val next = currentQueue.first()
            _currentTrack.value = next
            _queue.update { it.drop(1) }
        }
    }

    /**
     * Reorders upcoming tracks in line so a guest DJ can arrange the mix order.
     */
    fun moveQueueTrack(fromIndex: Int, toIndex: Int) {
        val current = _queue.value.toMutableList()
        if (fromIndex !in current.indices || toIndex !in current.indices || fromIndex == toIndex) return
        val item = current.removeAt(fromIndex)
        current.add(toIndex, item)
        customOrderUntilMs = System.currentTimeMillis() + 30_000L
        _queue.value = current
    }

    /**
     * Immediately drops into a specific track from the queue, keeping the remaining
     * tracks lined up right after it in their current DJ order.
     */
    suspend fun playQueueTrackNow(trackId: String): Boolean {
        val currentQueue = _queue.value
        val chosenIndex = currentQueue.indexOfFirst { it.id == trackId }
        if (chosenIndex < 0) return false

        val chosen = currentQueue[chosenIndex]
        val remaining = currentQueue.filterIndexed { idx, _ -> idx != chosenIndex }

        val token = tokenProvider()
        if (!token.isNullOrBlank() && !chosen.spotifyUri.isNullOrBlank()) {
            val uris = buildList {
                add(chosen.spotifyUri)
                remaining.mapNotNull { it.spotifyUri }.forEach { add(it) }
            }
            val targetDeviceId = resolveTargetDeviceId(token)
            var result = apiClient.playTrackUris(token, uris, deviceId = targetDeviceId)
            if (!result.isSuccess && targetDeviceId != null) {
                apiClient.transferPlayback(token, targetDeviceId, play = true)
                delay(300L)
                result = apiClient.playTrackUris(token, uris, deviceId = targetDeviceId)
            }
            if (result.isSuccess) {
                customOrderUntilMs = 0L
                _currentTrack.value = chosen
                _queue.value = remaining
                _isPlaybackPaused.value = false
                _lastSpotifyError.value = null
                delay(450L)
                syncWithSpotify()
                return true
            } else {
                _lastSpotifyError.value = result.exceptionOrNull()?.message
                _currentTrack.value = chosen
                _queue.value = remaining
                _isPlaybackPaused.value = false
                return true
            }
        }

        // Demo mode fallback
        _currentTrack.value = chosen
        _queue.value = remaining
        _isPlaybackPaused.value = false
        return true
    }

    suspend fun skipToNextTrack(): Boolean {
        val token = tokenProvider()
        if (!token.isNullOrBlank()) {
            val ok = apiClient.skipToNext(token)
            if (ok) {
                customOrderUntilMs = 0L
                _isPlaybackPaused.value = false
                delay(450L)
                syncWithSpotify()
            }
            return ok
        }
        playNext()
        _isPlaybackPaused.value = false
        return true
    }

    suspend fun togglePlayPause(): Boolean {
        val token = tokenProvider()
        if (!token.isNullOrBlank()) {
            val state = apiClient.getPlaybackProgressAndState(token)
            val currentlyPlaying = state?.second ?: !_isPlaybackPaused.value
            val ok = if (currentlyPlaying) {
                apiClient.pausePlayback(token)
            } else {
                val targetDeviceId = resolveTargetDeviceId(token)
                var res = apiClient.resumePlayback(token, deviceId = targetDeviceId)
                if (!res && targetDeviceId != null) {
                    apiClient.transferPlayback(token, targetDeviceId, play = true)
                    delay(300L)
                    res = apiClient.resumePlayback(token, deviceId = targetDeviceId)
                }
                res
            }
            _isPlaybackPaused.value = currentlyPlaying
            return ok
        }
        _isPlaybackPaused.update { !it }
        return true
    }

    suspend fun rewindSeconds(seconds: Int = 10): Boolean {
        val token = tokenProvider() ?: return true
        val progressAndState = apiClient.getPlaybackProgressAndState(token) ?: return false
        val newPosition = (progressAndState.first - (seconds * 1000L)).coerceAtLeast(0L)
        return apiClient.seekToPosition(token, newPosition)
    }

    suspend fun fadeSpotifyVolume(ducked: Boolean) {
        val token = tokenProvider() ?: return
        if (ducked) {
            val currentVol = apiClient.getPlaybackVolumePercent(token) ?: return
            if (savedSpotifyVolume == null) {
                savedSpotifyVolume = currentVol
            }
            val targetVol = (currentVol * 0.2).toInt().coerceIn(5, 20)
            val steps = 6
            for (i in 1..steps) {
                val fraction = i.toFloat() / steps
                val nextVol = (currentVol + ((targetVol - currentVol) * fraction)).toInt().coerceIn(targetVol, currentVol)
                if (!apiClient.setPlaybackVolumePercent(token, nextVol)) return
                delay(150L)
            }
        } else {
            val restoreVol = savedSpotifyVolume ?: return
            savedSpotifyVolume = null
            val currentVol = apiClient.getPlaybackVolumePercent(token) ?: (restoreVol * 0.2).toInt()
            val steps = 6
            for (i in 1..steps) {
                val fraction = i.toFloat() / steps
                val nextVol = (currentVol + ((restoreVol - currentVol) * fraction)).toInt().coerceIn(0, 100)
                if (!apiClient.setPlaybackVolumePercent(token, nextVol)) return
                delay(150L)
            }
        }
    }

    /**
     * Smoothly fades remote Spotify Connect volume down to 0% over ~3.2s.
     * Returns the saved original volume percent so it can be restored after pausing,
     * or null if remote volume control is unavailable (e.g. Android on-device playback).
     */
    suspend fun fadeOutSpotifyConnect(durationMs: Long = 3_500L): Int? {
        val token = tokenProvider() ?: return null
        val startVol = savedSpotifyVolume ?: apiClient.getPlaybackVolumePercent(token)
        val currentVol = apiClient.getPlaybackVolumePercent(token) ?: startVol ?: return null
        if (currentVol <= 0) return startVol

        val curve = listOf(0.84f, 0.68f, 0.53f, 0.39f, 0.26f, 0.15f, 0.06f, 0.0f)
        val stepDelay = (durationMs / curve.size).coerceAtLeast(220L)
        for (fraction in curve) {
            val nextVol = (currentVol * fraction).toInt().coerceIn(0, 100)
            val ok = apiClient.setPlaybackVolumePercent(token, nextVol)
            if (!ok) {
                // Device disallows remote Spotify API volume (e.g. local Android player);
                // local AudioDuckingManager handles the smooth fade-out instead.
                return null
            }
            delay(stepDelay)
        }
        return startVol
    }

    suspend fun pausePlaybackAndClearState() {
        val token = tokenProvider()
        if (!token.isNullOrBlank()) {
            apiClient.pausePlayback(token)
        }
        savedSpotifyVolume = null
        _currentTrack.value = null
        _queue.value = emptyList()
        guestRequestedByUri.clear()
    }

    suspend fun restoreSpotifyConnectVolume(volumePercent: Int) {
        val token = tokenProvider() ?: return
        if (volumePercent > 0) {
            apiClient.setPlaybackVolumePercent(token, volumePercent)
        }
    }

    suspend fun getSpotifyVolumePercent(): Int? {
        val token = tokenProvider() ?: return null
        return apiClient.getPlaybackVolumePercent(token)
    }

    suspend fun setSpotifyVolumePercentDirect(volumePercent: Int): Boolean {
        val token = tokenProvider() ?: return false
        return apiClient.setPlaybackVolumePercent(token, volumePercent.coerceIn(0, 100))
    }

    /**
     * Smoothly glides remote Spotify Connect volume to [targetPercent] (e.g. 30% for Dinner Hour,
     * or swelling back up to full party volume when Dinner Hour finishes).
     * Returns the original volume percent before the fade, or null if remote volume is unavailable.
     */
    suspend fun fadeSpotifyToPercent(targetPercent: Int, durationMs: Long = 1_500L): Int? {
        val token = tokenProvider() ?: return null
        val startVol = apiClient.getPlaybackVolumePercent(token) ?: return null
        val clampedTarget = targetPercent.coerceIn(0, 100)
        if (startVol == clampedTarget) return startVol

        val steps = 6
        val stepDelay = (durationMs / steps).coerceAtLeast(140L)
        for (i in 1..steps) {
            val fraction = i.toFloat() / steps
            val nextVol = (startVol + ((clampedTarget - startVol) * fraction)).toInt().coerceIn(0, 100)
            if (!apiClient.setPlaybackVolumePercent(token, nextVol)) return null
            delay(stepDelay)
        }
        return startVol
    }

    suspend fun getAvailableDevices(): Result<List<SpotifyDeviceInfo>> {
        val token = tokenProvider() ?: return Result.success(emptyList())
        return apiClient.getAvailableDevices(token)
    }

    suspend fun getPlaybackTiming(): SpotifyPlaybackTiming? {
        val token = tokenProvider() ?: return null
        return apiClient.getPlaybackTiming(token)
    }

    suspend fun transferPlaybackToDevice(deviceId: String): Result<Unit> {
        val token = tokenProvider() ?: return Result.failure(IllegalStateException("Spotify not connected"))
        val res = apiClient.transferPlayback(token, deviceId, play = true)
        if (res.isSuccess) {
            delay(450L)
            syncWithSpotify()
        }
        return res
    }

    /**
     * Pauses playback if it is currently running on a Computer/PC so the PC stops playing
     * immediately while we hand off to the phone's headset.
     */
    suspend fun pauseIfPlayingOnComputer(): Boolean {
        val token = tokenProvider() ?: return false
        val devices = apiClient.getAvailableDevices(token).getOrNull().orEmpty()
        val pcActive = devices.any { it.isActive && it.type.equals("Computer", ignoreCase = true) }
        return if (pcActive) apiClient.pausePlayback(token) else false
    }

    /**
     * Explicitly finds this Android phone in Spotify Connect (never a PC/Computer) and transfers
     * playback to it so music plays directly through the phone's connected Bluetooth/wired headset.
     */
    suspend fun routePlaybackToThisPhone(
        deviceModelHint: String = "",
        preferStartPlayback: Boolean = true
    ): Result<String> {
        val token = tokenProvider() ?: return Result.failure(IllegalStateException("Spotify not connected"))
        val devices = apiClient.getAvailableDevices(token).getOrNull().orEmpty()
        val phoneDevice = findPhoneDevice(devices, deviceModelHint)
            ?: return Result.failure(
                IllegalStateException("PHONE_NOT_REGISTERED_YET")
            )

        if (!phoneDevice.isActive || preferStartPlayback) {
            val res = apiClient.transferPlayback(token, phoneDevice.id, play = preferStartPlayback)
            if (res.isFailure) return Result.failure(res.exceptionOrNull() ?: IllegalStateException("Transfer failed"))
            delay(350L)
            if (preferStartPlayback) {
                apiClient.resumePlayback(token, deviceId = phoneDevice.id)
                delay(250L)
            }
            syncWithSpotify()
        }
        return Result.success(phoneDevice.name)
    }

    private fun findPhoneDevice(
        devices: List<SpotifyDeviceInfo>,
        deviceModelHint: String = ""
    ): SpotifyDeviceInfo? {
        val modelHint = deviceModelHint.trim().ifBlank {
            runCatching { android.os.Build.MODEL.orEmpty() }.getOrDefault("")
        }
        return devices.firstOrNull { dev ->
            !dev.type.equals("Computer", ignoreCase = true) && (
                dev.type.equals("Smartphone", ignoreCase = true) ||
                    dev.type.equals("Phone", ignoreCase = true) ||
                    dev.type.equals("Mobile", ignoreCase = true) ||
                    (modelHint.length >= 3 && dev.name.contains(modelHint, ignoreCase = true)) ||
                    dev.name.contains("Galaxy", ignoreCase = true) ||
                    dev.name.contains("S25", ignoreCase = true) ||
                    dev.name.contains("Phone", ignoreCase = true) ||
                    dev.name.contains("Headset", ignoreCase = true)
                )
        }
    }

    suspend fun resolveTargetDeviceId(token: String): String? {
        val devicesResult = apiClient.getAvailableDevices(token)
        val devices = devicesResult.getOrNull().orEmpty()

        // 1. Prioritize Smartphone / Mobile / Headset connected device over Computer
        val smartphoneDevice = findPhoneDevice(devices)

        if (smartphoneDevice != null) {
            if (!smartphoneDevice.isActive) {
                apiClient.transferPlayback(token, smartphoneDevice.id, play = true)
                delay(300L)
            }
            return smartphoneDevice.id
        }

        // 2. Avoid computer if non-computer active device is present
        val activeNonComputer = devices.firstOrNull { it.isActive && !it.type.equals("Computer", ignoreCase = true) }
        if (activeNonComputer != null) return activeNonComputer.id

        val active = devices.firstOrNull { it.isActive }
        if (active != null && !active.type.equals("Computer", ignoreCase = true)) return active.id

        val candidate = devices.firstOrNull { !it.type.equals("Computer", ignoreCase = true) }
            ?: devices.firstOrNull()
            ?: return null

        apiClient.transferPlayback(token, candidate.id, play = true)
        delay(300L)
        return candidate.id
    }

    /**
     * Plays a host-chosen signature soundtrack (Welcoming or Wrap-Up) immediately on Spotify
     * (or in Demo mode) and returns the matched track for display & recap.
     */
    suspend fun playSoundtrackQuery(query: String, label: String): QueueTrack? {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return null

        val match = when (val result = searchTrack(trimmed)) {
            is TrackSearchResult.ExactMatch -> result.track
            is TrackSearchResult.NeedsConfirmation -> result.candidate
            TrackSearchResult.NotFound -> null
        } ?: return null

        val tagged = match.copy(requestedBy = label)
        val token = tokenProvider()
        if (!token.isNullOrBlank() && !tagged.spotifyUri.isNullOrBlank()) {
            val targetDeviceId = resolveTargetDeviceId(token)
            var res = apiClient.playTrackUris(token, listOf(tagged.spotifyUri), deviceId = targetDeviceId)
            if (!res.isSuccess && targetDeviceId != null) {
                apiClient.transferPlayback(token, targetDeviceId, play = true)
                delay(300L)
                res = apiClient.playTrackUris(token, listOf(tagged.spotifyUri), deviceId = targetDeviceId)
            }
            if (res.isSuccess) {
                _currentTrack.value = tagged
                _isPlaybackPaused.value = false
                return tagged
            }
        }

        // Demo mode or fallback
        _currentTrack.value = tagged
        _isPlaybackPaused.value = false
        return tagged
    }
}
