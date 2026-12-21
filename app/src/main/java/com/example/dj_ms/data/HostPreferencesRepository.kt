package com.example.dj_ms.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.dj_ms.model.BarItem
import com.example.dj_ms.model.HostSettings
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.djDataStore by preferencesDataStore(name = "dj_ms_prefs")

data class StoredSpotifyAuth(
    val accessToken: String = "",
    val refreshToken: String = "",
    val expiresAtMs: Long = 0L,
    val accountName: String = "",
    val isDemoMode: Boolean = false
) {
    val hasValidSession: Boolean
        get() = isDemoMode || accessToken.isNotBlank()
}

class HostPreferencesRepository(private val context: Context) {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()
    private val barItemsAdapter = moshi.adapter<List<BarItem>>(
        Types.newParameterizedType(List::class.java, BarItem::class.java)
    )
    private val confirmedGuestsAdapter = moshi.adapter<List<String>>(
        Types.newParameterizedType(List::class.java, String::class.java)
    )
    private val guestProfilesAdapter = moshi.adapter<List<com.example.dj_ms.model.GuestProfile>>(
        Types.newParameterizedType(List::class.java, com.example.dj_ms.model.GuestProfile::class.java)
    )

    private object Keys {
        val PARTY_TITLE = stringPreferencesKey("party_title")
        val HOST_NAME = stringPreferencesKey("host_name")
        val HOST_PHONE = stringPreferencesKey("host_phone")
        val START_TIME = stringPreferencesKey("start_time")
        val END_TIME = stringPreferencesKey("end_time")
        val SPOTIFY_CLIENT_ID = stringPreferencesKey("spotify_client_id")
        val LIVE_SMS_ENABLED = booleanPreferencesKey("live_sms_enabled")
        val USE_CONTACTS_LOOKUP = booleanPreferencesKey("use_contacts_lookup")
        val ALLOW_GUEST_DJ_DECK = booleanPreferencesKey("allow_guest_dj_deck")
        val DINNER_ENABLED = booleanPreferencesKey("dinner_enabled")
        val DINNER_START_TIME = stringPreferencesKey("dinner_start_time")
        val DINNER_END_TIME = stringPreferencesKey("dinner_end_time")
        val DINNER_TRACK_QUERY = stringPreferencesKey("dinner_track_query")
        val DINNER_DURATION_MINUTES = intPreferencesKey("dinner_duration_minutes")
        val WELCOME_TRACK_QUERY = stringPreferencesKey("welcome_track_query")
        val WRAP_UP_TRACK_QUERY = stringPreferencesKey("wrap_up_track_query")
        val TONIGHT_MENU = stringPreferencesKey("tonight_menu")
        val SCHEDULED_SPEECHES = stringPreferencesKey("scheduled_speeches")
        val HOST_INTRODUCTION = stringPreferencesKey("host_introduction")
        val BAR_NAME = stringPreferencesKey("bar_name")
        val BAR_ITEMS_JSON = stringPreferencesKey("bar_items_json")
        val CONFIRMED_GUESTS_JSON = stringPreferencesKey("confirmed_guests_json")
        val CONFIRMED_GUEST_PROFILES_JSON = stringPreferencesKey("confirmed_guest_profiles_json")
        val BILLBOARD_SHOW_NOW_PLAYING = booleanPreferencesKey("billboard_show_now_playing")
        val BILLBOARD_SHOW_UP_NEXT = booleanPreferencesKey("billboard_show_up_next")
        val BILLBOARD_SHOW_MENU = booleanPreferencesKey("billboard_show_menu")
        val BILLBOARD_SHOW_SCHEDULE = booleanPreferencesKey("billboard_show_schedule")
        val BILLBOARD_SHOW_HOST_NUMBER = booleanPreferencesKey("billboard_show_host_number")
        val BILLBOARD_SHOW_SHOUTOUT = booleanPreferencesKey("billboard_show_shoutout")
        val BILLBOARD_SHOW_BAR = booleanPreferencesKey("billboard_show_bar")
        val BILLBOARD_ALLOW_WALK_UP_WISHES = booleanPreferencesKey("billboard_allow_walk_up_wishes")
        val BILLBOARD_SHOW_ATTENTION_SMS = booleanPreferencesKey("billboard_show_attention_sms")
        val BILLBOARD_SHOW_DRINK_TOAST = booleanPreferencesKey("billboard_show_drink_toast")
        val USE_RECORDED_VOICE_OVERRIDE = booleanPreferencesKey("use_recorded_voice_override")

        val SPOTIFY_ACCESS_TOKEN = stringPreferencesKey("spotify_access_token")
        val SPOTIFY_REFRESH_TOKEN = stringPreferencesKey("spotify_refresh_token")
        val SPOTIFY_EXPIRES_AT = longPreferencesKey("spotify_expires_at")
        val SPOTIFY_ACCOUNT_NAME = stringPreferencesKey("spotify_account_name")
        val SPOTIFY_DEMO_MODE = booleanPreferencesKey("spotify_demo_mode")

        val PKCE_VERIFIER = stringPreferencesKey("pkce_verifier")
        val PKCE_STATE = stringPreferencesKey("pkce_state")
        val LAST_BILLBOARD_HOST_ADDRESS = stringPreferencesKey("last_billboard_host_address")
    }

    val hostSettingsFlow: Flow<HostSettings> = context.djDataStore.data.map { prefs ->
        val defaults = HostSettings()
        val storedHostName = prefs[Keys.HOST_NAME]?.takeUnless { it == "Alex" }
        val storedHostPhone = prefs[Keys.HOST_PHONE]?.takeUnless { it == "+1 (555) 867-5309" }
        val parsedBarItems = prefs[Keys.BAR_ITEMS_JSON]?.let { jsonStr ->
            runCatching { barItemsAdapter.fromJson(jsonStr) }.getOrNull()
        } ?: defaults.barItems
        val parsedConfirmedGuests = prefs[Keys.CONFIRMED_GUESTS_JSON]?.let { jsonStr ->
            runCatching { confirmedGuestsAdapter.fromJson(jsonStr) }.getOrNull()
        } ?: defaults.confirmedGuests

        val parsedGuestProfiles = prefs[Keys.CONFIRMED_GUEST_PROFILES_JSON]?.let { jsonStr ->
            runCatching { guestProfilesAdapter.fromJson(jsonStr) }.getOrNull()
        } ?: parsedConfirmedGuests.map { guestStr ->
            val cleanName = guestStr.substringBefore("(").trim()
            val phoneMatch = Regex("\\((.*?)\\)").find(guestStr)?.groupValues?.get(1)?.trim().orEmpty()
            com.example.dj_ms.model.GuestProfile(
                id = if (phoneMatch.isNotBlank()) phoneMatch else "guest_${cleanName.lowercase(java.util.Locale.ROOT)}",
                name = cleanName,
                originalName = cleanName,
                phone = phoneMatch
            )
        }

        val syncedConfirmedGuests = parsedGuestProfiles.map {
            if (it.phone.isNotBlank()) "${it.name} (${it.phone})" else it.name
        }

        HostSettings(
            partyTitle = prefs[Keys.PARTY_TITLE] ?: defaults.partyTitle,
            hostName = storedHostName ?: defaults.hostName,
            hostPhoneNumber = storedHostPhone ?: defaults.hostPhoneNumber,
            startTime = prefs[Keys.START_TIME] ?: defaults.startTime,
            endTime = prefs[Keys.END_TIME] ?: defaults.endTime,
            spotifyClientId = prefs[Keys.SPOTIFY_CLIENT_ID]
                ?.ifBlank { defaults.spotifyClientId }
                ?: defaults.spotifyClientId,
            liveSmsEnabled = prefs[Keys.LIVE_SMS_ENABLED] ?: defaults.liveSmsEnabled,
            useContactsLookup = prefs[Keys.USE_CONTACTS_LOOKUP] ?: defaults.useContactsLookup,
            allowGuestDjDeck = prefs[Keys.ALLOW_GUEST_DJ_DECK] ?: defaults.allowGuestDjDeck,
            dinnerEnabled = prefs[Keys.DINNER_ENABLED] ?: ((prefs[Keys.DINNER_DURATION_MINUTES] ?: 0) > 0),
            dinnerStartTime = prefs[Keys.DINNER_START_TIME] ?: defaults.dinnerStartTime,
            dinnerEndTime = prefs[Keys.DINNER_END_TIME] ?: defaults.dinnerEndTime,
            dinnerTrackQuery = prefs[Keys.DINNER_TRACK_QUERY] ?: defaults.dinnerTrackQuery,
            dinnerDurationMinutes = prefs[Keys.DINNER_DURATION_MINUTES] ?: defaults.dinnerDurationMinutes,
            welcomeTrackQuery = prefs[Keys.WELCOME_TRACK_QUERY] ?: defaults.welcomeTrackQuery,
            wrapUpTrackQuery = prefs[Keys.WRAP_UP_TRACK_QUERY] ?: defaults.wrapUpTrackQuery,
            tonightMenu = prefs[Keys.TONIGHT_MENU] ?: defaults.tonightMenu,
            scheduledSpeeches = prefs[Keys.SCHEDULED_SPEECHES] ?: defaults.scheduledSpeeches,
            hostIntroduction = prefs[Keys.HOST_INTRODUCTION] ?: defaults.hostIntroduction,
            barName = prefs[Keys.BAR_NAME] ?: defaults.barName,
            barItems = parsedBarItems,
            confirmedGuests = syncedConfirmedGuests,
            confirmedGuestProfiles = parsedGuestProfiles,
            billboardShowNowPlaying = prefs[Keys.BILLBOARD_SHOW_NOW_PLAYING] ?: defaults.billboardShowNowPlaying,
            billboardShowUpNext = prefs[Keys.BILLBOARD_SHOW_UP_NEXT] ?: defaults.billboardShowUpNext,
            billboardShowMenu = prefs[Keys.BILLBOARD_SHOW_MENU] ?: defaults.billboardShowMenu,
            billboardShowSchedule = prefs[Keys.BILLBOARD_SHOW_SCHEDULE] ?: defaults.billboardShowSchedule,
            billboardShowHostNumber = prefs[Keys.BILLBOARD_SHOW_HOST_NUMBER] ?: defaults.billboardShowHostNumber,
            billboardShowShoutout = prefs[Keys.BILLBOARD_SHOW_SHOUTOUT] ?: defaults.billboardShowShoutout,
            billboardShowBar = prefs[Keys.BILLBOARD_SHOW_BAR] ?: defaults.billboardShowBar,
            billboardAllowWalkUpWishes = prefs[Keys.BILLBOARD_ALLOW_WALK_UP_WISHES] ?: defaults.billboardAllowWalkUpWishes,
            billboardShowAttentionSms = prefs[Keys.BILLBOARD_SHOW_ATTENTION_SMS] ?: defaults.billboardShowAttentionSms,
            billboardShowDrinkToast = prefs[Keys.BILLBOARD_SHOW_DRINK_TOAST] ?: defaults.billboardShowDrinkToast,
            useRecordedVoiceOverride = prefs[Keys.USE_RECORDED_VOICE_OVERRIDE] ?: defaults.useRecordedVoiceOverride
        )
    }

    val spotifyAuthFlow: Flow<StoredSpotifyAuth> = context.djDataStore.data.map { prefs ->
        StoredSpotifyAuth(
            accessToken = prefs[Keys.SPOTIFY_ACCESS_TOKEN] ?: "",
            refreshToken = prefs[Keys.SPOTIFY_REFRESH_TOKEN] ?: "",
            expiresAtMs = prefs[Keys.SPOTIFY_EXPIRES_AT] ?: 0L,
            accountName = prefs[Keys.SPOTIFY_ACCOUNT_NAME] ?: "",
            isDemoMode = prefs[Keys.SPOTIFY_DEMO_MODE] ?: false
        )
    }

    val lastBillboardHostAddressFlow: Flow<String> = context.djDataStore.data.map { prefs ->
        prefs[Keys.LAST_BILLBOARD_HOST_ADDRESS] ?: ""
    }

    suspend fun saveHostSettings(settings: HostSettings) {
        context.djDataStore.edit { prefs ->
            prefs[Keys.PARTY_TITLE] = settings.partyTitle
            prefs[Keys.HOST_NAME] = settings.hostName
            prefs[Keys.HOST_PHONE] = settings.hostPhoneNumber
            prefs[Keys.START_TIME] = settings.startTime
            prefs[Keys.END_TIME] = settings.endTime
            prefs[Keys.SPOTIFY_CLIENT_ID] = settings.spotifyClientId
            prefs[Keys.LIVE_SMS_ENABLED] = settings.liveSmsEnabled
            prefs[Keys.USE_CONTACTS_LOOKUP] = settings.useContactsLookup
            prefs[Keys.ALLOW_GUEST_DJ_DECK] = settings.allowGuestDjDeck
            prefs[Keys.DINNER_ENABLED] = settings.dinnerEnabled
            prefs[Keys.DINNER_START_TIME] = settings.dinnerStartTime
            prefs[Keys.DINNER_END_TIME] = settings.dinnerEndTime
            prefs[Keys.DINNER_TRACK_QUERY] = settings.dinnerTrackQuery
            prefs[Keys.DINNER_DURATION_MINUTES] = settings.dinnerDurationMinutes
            prefs[Keys.WELCOME_TRACK_QUERY] = settings.welcomeTrackQuery
            prefs[Keys.WRAP_UP_TRACK_QUERY] = settings.wrapUpTrackQuery
            prefs[Keys.TONIGHT_MENU] = settings.tonightMenu
            prefs[Keys.SCHEDULED_SPEECHES] = settings.scheduledSpeeches
            prefs[Keys.HOST_INTRODUCTION] = settings.hostIntroduction
            prefs[Keys.BAR_NAME] = settings.barName
            prefs[Keys.BAR_ITEMS_JSON] = runCatching { barItemsAdapter.toJson(settings.barItems) }.getOrDefault("[]")
            prefs[Keys.CONFIRMED_GUESTS_JSON] = runCatching { confirmedGuestsAdapter.toJson(settings.confirmedGuests) }.getOrDefault("[]")
            prefs[Keys.CONFIRMED_GUEST_PROFILES_JSON] = runCatching { guestProfilesAdapter.toJson(settings.confirmedGuestProfiles) }.getOrDefault("[]")
            prefs[Keys.BILLBOARD_SHOW_NOW_PLAYING] = settings.billboardShowNowPlaying
            prefs[Keys.BILLBOARD_SHOW_UP_NEXT] = settings.billboardShowUpNext
            prefs[Keys.BILLBOARD_SHOW_MENU] = settings.billboardShowMenu
            prefs[Keys.BILLBOARD_SHOW_SCHEDULE] = settings.billboardShowSchedule
            prefs[Keys.BILLBOARD_SHOW_HOST_NUMBER] = settings.billboardShowHostNumber
            prefs[Keys.BILLBOARD_SHOW_SHOUTOUT] = settings.billboardShowShoutout
            prefs[Keys.BILLBOARD_SHOW_BAR] = settings.billboardShowBar
            prefs[Keys.BILLBOARD_ALLOW_WALK_UP_WISHES] = settings.billboardAllowWalkUpWishes
            prefs[Keys.BILLBOARD_SHOW_ATTENTION_SMS] = settings.billboardShowAttentionSms
            prefs[Keys.BILLBOARD_SHOW_DRINK_TOAST] = settings.billboardShowDrinkToast
            prefs[Keys.USE_RECORDED_VOICE_OVERRIDE] = settings.useRecordedVoiceOverride
        }
    }

    suspend fun saveSpotifyAuth(auth: StoredSpotifyAuth) {
        context.djDataStore.edit { prefs ->
            prefs[Keys.SPOTIFY_ACCESS_TOKEN] = auth.accessToken
            prefs[Keys.SPOTIFY_REFRESH_TOKEN] = auth.refreshToken
            prefs[Keys.SPOTIFY_EXPIRES_AT] = auth.expiresAtMs
            prefs[Keys.SPOTIFY_ACCOUNT_NAME] = auth.accountName
            prefs[Keys.SPOTIFY_DEMO_MODE] = auth.isDemoMode
        }
    }

    suspend fun clearSpotifyAuth() {
        context.djDataStore.edit { prefs ->
            prefs.remove(Keys.SPOTIFY_ACCESS_TOKEN)
            prefs.remove(Keys.SPOTIFY_REFRESH_TOKEN)
            prefs.remove(Keys.SPOTIFY_EXPIRES_AT)
            prefs.remove(Keys.SPOTIFY_ACCOUNT_NAME)
            prefs.remove(Keys.SPOTIFY_DEMO_MODE)
            prefs.remove(Keys.PKCE_VERIFIER)
            prefs.remove(Keys.PKCE_STATE)
        }
    }

    suspend fun savePkceSession(verifier: String, state: String) {
        context.djDataStore.edit { prefs ->
            prefs[Keys.PKCE_VERIFIER] = verifier
            prefs[Keys.PKCE_STATE] = state
        }
    }

    suspend fun getPkceSession(): Pair<String, String> {
        val stringsApp = context.djDataStore.data.first()
        return (stringsApp[Keys.PKCE_VERIFIER] ?: "") to (stringsApp[Keys.PKCE_STATE] ?: "")
    }

    suspend fun saveLastBillboardHostAddress(address: String) {
        context.djDataStore.edit { prefs ->
            prefs[Keys.LAST_BILLBOARD_HOST_ADDRESS] = address
        }
    }
}
