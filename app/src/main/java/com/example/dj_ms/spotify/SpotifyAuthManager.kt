package com.example.dj_ms.spotify

import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom

data class SpotifyTokenResult(
    val accessToken: String,
    val refreshToken: String,
    val expiresAtMs: Long
)

class SpotifyAuthManager(
    private val httpClient: OkHttpClient = OkHttpClient()
) {
    companion object {
        const val REDIRECT_URI = "djms://spotify-callback"
        private const val AUTH_ENDPOINT = "https://accounts.spotify.com/authorize"
        private const val TOKEN_ENDPOINT = "https://accounts.spotify.com/api/token"
        private const val SCOPES =
            "user-read-private user-read-playback-state user-modify-playback-state user-read-currently-playing playlist-read-private app-remote-control"
    }

    data class AuthLaunchRequest(
        val authUri: Uri,
        val codeVerifier: String,
        val state: String
    )

    fun createAuthorizationRequest(clientId: String): AuthLaunchRequest {
        val verifier = generateRandomUrlSafeString(64)
        val state = generateRandomUrlSafeString(16)
        val challenge = sha256Base64Url(verifier)

        val uri = Uri.parse(AUTH_ENDPOINT).buildUpon()
            .appendQueryParameter("client_id", clientId.trim())
            .appendQueryParameter("response_type", "code")
            .appendQueryParameter("redirect_uri", REDIRECT_URI)
            .appendQueryParameter("code_challenge_method", "S256")
            .appendQueryParameter("code_challenge", challenge)
            .appendQueryParameter("state", state)
            .appendQueryParameter("scope", SCOPES)
            .build()

        return AuthLaunchRequest(
            authUri = uri,
            codeVerifier = verifier,
            state = state
        )
    }

    suspend fun exchangeCodeForToken(
        clientId: String,
        code: String,
        codeVerifier: String
    ): Result<SpotifyTokenResult> = withContext(Dispatchers.IO) {
        runCatching {
            val body = FormBody.Builder()
                .add("client_id", clientId.trim())
                .add("grant_type", "authorization_code")
                .add("code", code)
                .add("redirect_uri", REDIRECT_URI)
                .add("code_verifier", codeVerifier)
                .build()

            val request = Request.Builder()
                .url(TOKEN_ENDPOINT)
                .post(body)
                .build()

            httpClient.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    error("Spotify token exchange failed (${response.code}): $raw")
                }
                val json = JSONObject(raw)
                val accessToken = json.getString("access_token")
                val refreshToken = json.optString("refresh_token", "")
                val expiresInSec = json.optLong("expires_in", 3600L)
                SpotifyTokenResult(
                    accessToken = accessToken,
                    refreshToken = refreshToken,
                    expiresAtMs = System.currentTimeMillis() + (expiresInSec - 60L).coerceAtLeast(60L) * 1000L
                )
            }
        }
    }

    suspend fun refreshAccessToken(
        clientId: String,
        refreshToken: String
    ): Result<SpotifyTokenResult> = withContext(Dispatchers.IO) {
        runCatching {
            val body = FormBody.Builder()
                .add("client_id", clientId.trim())
                .add("grant_type", "refresh_token")
                .add("refresh_token", refreshToken)
                .build()

            val request = Request.Builder()
                .url(TOKEN_ENDPOINT)
                .post(body)
                .build()

            httpClient.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    error("Spotify token refresh failed (${response.code}): $raw")
                }
                val json = JSONObject(raw)
                val accessToken = json.getString("access_token")
                val newRefresh = json.optString("refresh_token", "").ifBlank { refreshToken }
                val expiresInSec = json.optLong("expires_in", 3600L)
                SpotifyTokenResult(
                    accessToken = accessToken,
                    refreshToken = newRefresh,
                    expiresAtMs = System.currentTimeMillis() + (expiresInSec - 60L).coerceAtLeast(60L) * 1000L
                )
            }
        }
    }

    private fun generateRandomUrlSafeString(byteCount: Int): String {
        val bytes = ByteArray(byteCount)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }

    private fun sha256Base64Url(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.US_ASCII))
        return Base64.encodeToString(digest, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }
}
