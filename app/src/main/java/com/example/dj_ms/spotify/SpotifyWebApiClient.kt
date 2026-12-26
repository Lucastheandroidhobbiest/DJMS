package com.example.dj_ms.spotify

import android.util.Log
import com.example.dj_ms.model.QueueTrack
import com.example.dj_ms.model.SpotifyDeviceInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

data class SpotifyPlaybackTiming(
    val progressMs: Long,
    val durationMs: Long,
    val isPlaying: Boolean,
    val trackUri: String?
)

class SpotifyWebApiClient(
    private val httpClient: OkHttpClient = OkHttpClient()
) {
    companion object {
        private const val BASE_URL = "https://api.spotify.com/v1"
        private const val TAG = "SpotifyWebApiClient"
    }

    suspend fun getCurrentUserDisplayName(accessToken: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder()
                .url("$BASE_URL/me")
                .header("Authorization", "Bearer $accessToken")
                .get()
                .build()

            httpClient.newCall(request).execute().use { response ->
                val raw = response.body.string()
                if (!response.isSuccessful) {
                    error("Failed to fetch Spotify profile (${response.code})")
                }
                val json = JSONObject(raw)
                json.optString("display_name").ifBlank { json.optString("id", "Spotify Host") }
            }
        }
    }

    suspend fun getCurrentlyPlaying(accessToken: String): Result<QueueTrack?> = withContext(Dispatchers.IO) {
        runCatching {
            val url = "$BASE_URL/me/player/currently-playing".toHttpUrl().newBuilder()
                .addQueryParameter("additional_types", "track,episode")
                .build()

            val request = Request.Builder()
                .url(url)
                .header("Authorization", "Bearer $accessToken")
                .get()
                .build()

            httpClient.newCall(request).execute().use { response ->
                Log.d(TAG, "GET /me/player/currently-playing -> HTTP ${response.code}")
                if (response.code == 204) {
                    return@runCatching null
                }
                val raw = response.body.string()
                if (!response.isSuccessful) {
                    error("Currently playing failed (${response.code})")
                }
                if (raw.isBlank()) return@runCatching null
                val json = JSONObject(raw)
                val item = json.optJSONObject("item") ?: return@runCatching null
                parseTrack(item, "Spotify")
            }
        }
    }

    suspend fun getQueueSnapshot(accessToken: String): Result<Pair<QueueTrack?, List<QueueTrack>>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val request = Request.Builder()
                    .url("$BASE_URL/me/player/queue")
                    .header("Authorization", "Bearer $accessToken")
                    .get()
                    .build()

                var currentFromQueue: QueueTrack? = null
                var remoteQueue: List<QueueTrack> = emptyList()
                var queueEndpointFailed: String? = null

                httpClient.newCall(request).execute().use { response ->
                    Log.d(TAG, "GET /me/player/queue -> HTTP ${response.code}")
                    if (response.code == 204) {
                        currentFromQueue = null
                        remoteQueue = emptyList()
                    } else {
                        val raw = response.body.string()
                        if (!response.isSuccessful) {
                            queueEndpointFailed = "Queue request failed (${response.code})"
                        } else if (raw.isNotBlank()) {
                            val json = JSONObject(raw)
                            currentFromQueue = json.optJSONObject("currently_playing")?.let {
                                parseTrack(it, "Spotify")
                            }
                            val queueArray = json.optJSONArray("queue")
                            remoteQueue = buildList {
                                if (queueArray != null) {
                                    val maxItems = minOf(queueArray.length(), 15)
                                    for (i in 0 until maxItems) {
                                        val item = queueArray.optJSONObject(i) ?: continue
                                        parseTrack(item, "Spotify Queue")?.let { add(it) }
                                    }
                                }
                            }
                        }
                    }
                }

                // Always cross-check /me/player/currently-playing if queue returned null or errored
                val resolvedCurrent = currentFromQueue ?: getCurrentlyPlaying(accessToken).getOrNull()

                if (resolvedCurrent == null && remoteQueue.isEmpty() && queueEndpointFailed != null) {
                    error(queueEndpointFailed)
                }

                Log.d(
                    TAG,
                    "Resolved Spotify state -> current='${resolvedCurrent?.title}', queueSize=${remoteQueue.size}"
                )
                resolvedCurrent to remoteQueue
            }
        }

    suspend fun searchTracks(
        accessToken: String,
        query: String,
        limit: Int = 3
    ): Result<List<QueueTrack>> = withContext(Dispatchers.IO) {
        runCatching {
            val url = "$BASE_URL/search".toHttpUrl().newBuilder()
                .addQueryParameter("q", query)
                .addQueryParameter("type", "track")
                .addQueryParameter("limit", limit.toString())
                .build()

            val request = Request.Builder()
                .url(url)
                .header("Authorization", "Bearer $accessToken")
                .get()
                .build()

            httpClient.newCall(request).execute().use { response ->
                val raw = response.body.string()
                if (!response.isSuccessful) {
                    error("Spotify search failed (${response.code})")
                }
                val json = JSONObject(raw)
                val items = json.optJSONObject("tracks")?.optJSONArray("items")
                buildList {
                    if (items != null) {
                        for (i in 0 until items.length()) {
                            val item = items.optJSONObject(i) ?: continue
                            parseTrack(item, "Search")?.let { add(it) }
                        }
                    }
                }
            }
        }
    }

    suspend fun addToQueue(accessToken: String, trackUri: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val url = "$BASE_URL/me/player/queue".toHttpUrl().newBuilder()
                .addQueryParameter("uri", trackUri)
                .build()

            val request = Request.Builder()
                .url(url)
                .header("Authorization", "Bearer $accessToken")
                .post(ByteArray(0).toRequestBody(null))
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val raw = response.body.string()
                    error("Spotify queue add failed (${response.code}): $raw")
                }
            }
        }
    }

    suspend fun getPlaybackVolumePercent(accessToken: String): Int? = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder()
                .url("$BASE_URL/me/player")
                .header("Authorization", "Bearer $accessToken")
                .get()
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@runCatching null
                val raw = response.body.string()
                if (raw.isBlank()) return@runCatching null
                val device = JSONObject(raw).optJSONObject("device") ?: return@runCatching null
                if (device.has("volume_percent") && !device.isNull("volume_percent")) {
                    device.optInt("volume_percent", -1).takeIf { it in 0..100 }
                } else {
                    null
                }
            }
        }.getOrNull()
    }

    suspend fun setPlaybackVolumePercent(accessToken: String, volumePercent: Int): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                val clamped = volumePercent.coerceIn(0, 100)
                val url = "$BASE_URL/me/player/volume".toHttpUrl().newBuilder()
                    .addQueryParameter("volume_percent", clamped.toString())
                    .build()

                val request = Request.Builder()
                    .url(url)
                    .header("Authorization", "Bearer $accessToken")
                    .put(ByteArray(0).toRequestBody(null))
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    Log.d(TAG, "PUT /me/player/volume ($clamped%) -> HTTP ${response.code}")
                    response.isSuccessful || response.code == 204
                }
            }.getOrDefault(false)
        }

    suspend fun pausePlayback(accessToken: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder()
                .url("$BASE_URL/me/player/pause")
                .header("Authorization", "Bearer $accessToken")
                .put(ByteArray(0).toRequestBody(null))
                .build()

            httpClient.newCall(request).execute().use { response ->
                Log.d(TAG, "PUT /me/player/pause -> HTTP ${response.code}")
                response.isSuccessful || response.code == 204
            }
        }.getOrDefault(false)
    }

    suspend fun resumePlayback(accessToken: String, deviceId: String? = null): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val urlBuilder = "$BASE_URL/me/player/play".toHttpUrl().newBuilder()
            if (!deviceId.isNullOrBlank()) {
                urlBuilder.addQueryParameter("device_id", deviceId)
            }
            val request = Request.Builder()
                .url(urlBuilder.build())
                .header("Authorization", "Bearer $accessToken")
                .put(ByteArray(0).toRequestBody(null))
                .build()

            httpClient.newCall(request).execute().use { response ->
                Log.d(TAG, "PUT /me/player/play (device=$deviceId) -> HTTP ${response.code}")
                response.isSuccessful || response.code == 204
            }
        }.getOrDefault(false)
    }

    suspend fun playTrackUris(accessToken: String, uris: List<String>, deviceId: String? = null): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                require(uris.isNotEmpty()) { "No track URIs provided" }
                val urlBuilder = "$BASE_URL/me/player/play".toHttpUrl().newBuilder()
                if (!deviceId.isNullOrBlank()) {
                    urlBuilder.addQueryParameter("device_id", deviceId)
                }
                val bodyJson = JSONObject().apply {
                    put("uris", JSONArray(uris))
                }
                val mediaType = "application/json; charset=utf-8".toMediaType()
                val request = Request.Builder()
                    .url(urlBuilder.build())
                    .header("Authorization", "Bearer $accessToken")
                    .put(bodyJson.toString().toRequestBody(mediaType))
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    Log.d(TAG, "PUT /me/player/play (uris=${uris.size}, device=$deviceId) -> HTTP ${response.code}")
                    if (!response.isSuccessful && response.code != 204) {
                        val raw = response.body.string()
                        error("Spotify play failed (${response.code}): $raw")
                    }
                }
            }
        }

    suspend fun skipToNext(accessToken: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder()
                .url("$BASE_URL/me/player/next")
                .header("Authorization", "Bearer $accessToken")
                .post(ByteArray(0).toRequestBody(null))
                .build()

            httpClient.newCall(request).execute().use { response ->
                Log.d(TAG, "POST /me/player/next -> HTTP ${response.code}")
                response.isSuccessful || response.code == 204
            }
        }.getOrDefault(false)
    }

    suspend fun getPlaybackProgressAndState(accessToken: String): Pair<Long, Boolean>? =
        withContext(Dispatchers.IO) {
            runCatching {
                val request = Request.Builder()
                    .url("$BASE_URL/me/player")
                    .header("Authorization", "Bearer $accessToken")
                    .get()
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful || response.code == 204) return@runCatching null
                    val raw = response.body.string()
                    if (raw.isBlank()) return@runCatching null
                    val json = JSONObject(raw)
                    val progress = json.optLong("progress_ms", 0L)
                    val isPlaying = json.optBoolean("is_playing", false)
                    progress to isPlaying
                }
            }.getOrNull()
        }

    suspend fun getPlaybackTiming(accessToken: String): SpotifyPlaybackTiming? =
        withContext(Dispatchers.IO) {
            runCatching {
                val request = Request.Builder()
                    .url("$BASE_URL/me/player")
                    .header("Authorization", "Bearer $accessToken")
                    .get()
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful || response.code == 204) return@runCatching null
                    val raw = response.body.string()
                    if (raw.isBlank()) return@runCatching null
                    val json = JSONObject(raw)
                    val progress = json.optLong("progress_ms", 0L)
                    val isPlaying = json.optBoolean("is_playing", false)
                    val item = json.optJSONObject("item")
                    val duration = item?.optLong("duration_ms", 0L) ?: 0L
                    val trackUri = item?.optString("uri", "")?.takeIf { it.isNotBlank() }
                    SpotifyPlaybackTiming(
                        progressMs = progress,
                        durationMs = duration,
                        isPlaying = isPlaying,
                        trackUri = trackUri
                    )
                }
            }.getOrNull()
        }

    suspend fun seekToPosition(accessToken: String, positionMs: Long): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                val clamped = positionMs.coerceAtLeast(0L)
                val url = "$BASE_URL/me/player/seek".toHttpUrl().newBuilder()
                    .addQueryParameter("position_ms", clamped.toString())
                    .build()

                val request = Request.Builder()
                    .url(url)
                    .header("Authorization", "Bearer $accessToken")
                    .put(ByteArray(0).toRequestBody(null))
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    Log.d(TAG, "PUT /me/player/seek ($clamped ms) -> HTTP ${response.code}")
                    response.isSuccessful || response.code == 204
                }
            }.getOrDefault(false)
        }

    suspend fun getAvailableDevices(accessToken: String): Result<List<SpotifyDeviceInfo>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val request = Request.Builder()
                    .url("$BASE_URL/me/player/devices")
                    .header("Authorization", "Bearer $accessToken")
                    .get()
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    val raw = response.body.string()
                    Log.d(TAG, "GET /me/player/devices -> HTTP ${response.code}")
                    if (!response.isSuccessful) {
                        error("Failed to list Spotify devices (${response.code})")
                    }
                    val arr = JSONObject(raw).optJSONArray("devices") ?: JSONArray()
                    val devices = buildList {
                        for (i in 0 until arr.length()) {
                            val d = arr.optJSONObject(i) ?: continue
                            val id = d.optString("id", "")
                            if (id.isBlank()) continue
                            val vol = if (d.has("volume_percent") && !d.isNull("volume_percent")) {
                                d.optInt("volume_percent", -1).takeIf { it in 0..100 }
                            } else {
                                null
                            }
                            add(
                                SpotifyDeviceInfo(
                                    id = id,
                                    name = d.optString("name", "Spotify Device"),
                                    type = d.optString("type", "Speaker"),
                                    isActive = d.optBoolean("is_active", false),
                                    volumePercent = vol,
                                    supportsVolume = d.optBoolean("supports_volume", vol != null)
                                )
                            )
                        }
                    }
                    Log.d(
                        TAG,
                        "Available Spotify devices (${devices.size}): " +
                            devices.joinToString { "${it.name}[${it.type}, active=${it.isActive}]" }
                    )
                    devices
                }
            }
        }

    suspend fun transferPlayback(
        accessToken: String,
        deviceId: String,
        play: Boolean = true
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val bodyJson = JSONObject().apply {
                put("device_ids", JSONArray().put(deviceId))
                put("play", play)
            }
            val mediaType = "application/json; charset=utf-8".toMediaType()
            val request = Request.Builder()
                .url("$BASE_URL/me/player")
                .header("Authorization", "Bearer $accessToken")
                .put(bodyJson.toString().toRequestBody(mediaType))
                .build()

            httpClient.newCall(request).execute().use { response ->
                Log.d(TAG, "PUT /me/player (transfer to $deviceId) -> HTTP ${response.code}")
                if (!response.isSuccessful && response.code != 204) {
                    val raw = response.body.string()
                    error("Failed to switch Spotify speaker (${response.code}): $raw")
                }
            }
        }
    }

    private fun parseTrack(item: JSONObject, requestedBy: String): QueueTrack? {
        val title = item.optString("name", "")
        if (title.isBlank()) return null
        val id = item.optString("id", title.hashCode().toString())
        val uri = item.optString("uri", "").ifBlank { null }
        val durationMs = item.optLong("duration_ms", 210_000L)

        // Handles both tracks ("artists") and podcast episodes ("show.name")
        val artistsArr = item.optJSONArray("artists")
        val artistNames = buildList {
            if (artistsArr != null) {
                for (i in 0 until artistsArr.length()) {
                    val name = artistsArr.optJSONObject(i)?.optString("name", "").orEmpty()
                    if (name.isNotBlank()) add(name)
                }
            }
        }.joinToString(", ").ifBlank {
            item.optJSONObject("show")?.optString("name", "").orEmpty().ifBlank { "Unknown Artist" }
        }

        val imagesArr = item.optJSONObject("album")?.optJSONArray("images")
            ?: item.optJSONArray("images")
        val albumArt = if (imagesArr != null && imagesArr.length() > 0) {
            imagesArr.optJSONObject(0)?.optString("url", "").orEmpty().ifBlank { null }
        } else {
            null
        }

        return QueueTrack(
            id = id,
            title = title,
            artist = artistNames,
            albumArtUrl = albumArt,
            requestedBy = requestedBy,
            spotifyUri = uri,
            durationMs = durationMs
        )
    }
}
