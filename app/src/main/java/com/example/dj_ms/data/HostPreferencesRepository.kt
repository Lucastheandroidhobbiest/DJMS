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
        val BILLBOARD_THEME = stringPreferencesKey("billboard_theme")
        val BILLBOARD_DARK_MODE = booleanPreferencesKey("billboard_dark_mode")
        val IS_PRE_PARTY_PREPARATION_COMPLETE = booleanPreferencesKey("is_pre_party_preparation_complete")
        val VENUE_RULES_AND_GUIDANCE = stringPreferencesKey("venue_rules_and_guidance")
        val BILLBOARD_SHOW_VENUE_RULES = booleanPreferencesKey("billboard_show_venue_rules")
        val IS_BILLBOARD_ACTIVATED = booleanPreferencesKey("is_billboard_activated")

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

        val parsedGuestProfilesRaw = prefs[Keys.CONFIRMED_GUEST_PROFILES_JSON]?.let { jsonStr ->
            runCatching { guestProfilesAdapter.fromJson(jsonStr) }.getOrNull()
        }

        // Never allow an empty stored profiles list to wipe non-empty confirmedGuests
        val effectiveConfirmedGuests = when {
            parsedConfirmedGuests.isNotEmpty() -> parsedConfirmedGuests
            !parsedGuestProfilesRaw.isNullOrEmpty() -> parsedGuestProfilesRaw.map {
                if (it.phone.isNotBlank()) "${it.name} (${it.phone})" else it.name
            }
            else -> defaults.confirmedGuests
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
            confirmedGuests = effectiveConfirmedGuests,
            confirmedGuestProfiles = parsedGuestProfilesRaw.orEmpty(),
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
            useRecordedVoiceOverride = prefs[Keys.USE_RECORDED_VOICE_OVERRIDE] ?: defaults.useRecordedVoiceOverride,
            billboardTheme = prefs[Keys.BILLBOARD_THEME] ?: defaults.billboardTheme,
            billboardDarkMode = prefs[Keys.BILLBOARD_DARK_MODE] ?: defaults.billboardDarkMode,
            isPrePartyPreparationComplete = prefs[Keys.IS_PRE_PARTY_PREPARATION_COMPLETE] ?: defaults.isPrePartyPreparationComplete,
            venueRulesAndGuidance = prefs[Keys.VENUE_RULES_AND_GUIDANCE] ?: defaults.venueRulesAndGuidance,
            billboardShowVenueRules = prefs[Keys.BILLBOARD_SHOW_VENUE_RULES] ?: defaults.billboardShowVenueRules,
            isBillboardActivated = prefs[Keys.IS_BILLBOARD_ACTIVATED] ?: defaults.isBillboardActivated
        ).withSyncedGuestProfiles()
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
        val synced = settings.withSyncedGuestProfiles()
        context.djDataStore.edit { prefs ->
            prefs[Keys.PARTY_TITLE] = synced.partyTitle
            prefs[Keys.HOST_NAME] = synced.hostName
            prefs[Keys.HOST_PHONE] = synced.hostPhoneNumber
            prefs[Keys.START_TIME] = synced.startTime
            prefs[Keys.END_TIME] = synced.endTime
            prefs[Keys.SPOTIFY_CLIENT_ID] = synced.spotifyClientId
            prefs[Keys.LIVE_SMS_ENABLED] = synced.liveSmsEnabled
            prefs[Keys.USE_CONTACTS_LOOKUP] = synced.useContactsLookup
            prefs[Keys.ALLOW_GUEST_DJ_DECK] = synced.allowGuestDjDeck
            prefs[Keys.DINNER_ENABLED] = synced.dinnerEnabled
            prefs[Keys.DINNER_START_TIME] = synced.dinnerStartTime
            prefs[Keys.DINNER_END_TIME] = synced.dinnerEndTime
            prefs[Keys.DINNER_TRACK_QUERY] = synced.dinnerTrackQuery
            prefs[Keys.DINNER_DURATION_MINUTES] = synced.dinnerDurationMinutes
            prefs[Keys.WELCOME_TRACK_QUERY] = synced.welcomeTrackQuery
            prefs[Keys.WRAP_UP_TRACK_QUERY] = synced.wrapUpTrackQuery
            prefs[Keys.TONIGHT_MENU] = synced.tonightMenu
            prefs[Keys.SCHEDULED_SPEECHES] = synced.scheduledSpeeches
            prefs[Keys.HOST_INTRODUCTION] = synced.hostIntroduction
            prefs[Keys.BAR_NAME] = synced.barName
            prefs[Keys.BAR_ITEMS_JSON] = runCatching { barItemsAdapter.toJson(synced.barItems) }.getOrDefault("[]")
            prefs[Keys.CONFIRMED_GUESTS_JSON] = runCatching { confirmedGuestsAdapter.toJson(synced.confirmedGuests) }.getOrDefault("[]")
            prefs[Keys.CONFIRMED_GUEST_PROFILES_JSON] = runCatching { guestProfilesAdapter.toJson(synced.confirmedGuestProfiles) }.getOrDefault("[]")
            prefs[Keys.BILLBOARD_SHOW_NOW_PLAYING] = synced.billboardShowNowPlaying
            prefs[Keys.BILLBOARD_SHOW_UP_NEXT] = synced.billboardShowUpNext
            prefs[Keys.BILLBOARD_SHOW_MENU] = synced.billboardShowMenu
            prefs[Keys.BILLBOARD_SHOW_SCHEDULE] = synced.billboardShowSchedule
            prefs[Keys.BILLBOARD_SHOW_HOST_NUMBER] = synced.billboardShowHostNumber
            prefs[Keys.BILLBOARD_SHOW_SHOUTOUT] = synced.billboardShowShoutout
            prefs[Keys.BILLBOARD_SHOW_BAR] = synced.billboardShowBar
            prefs[Keys.BILLBOARD_ALLOW_WALK_UP_WISHES] = synced.billboardAllowWalkUpWishes
            prefs[Keys.BILLBOARD_SHOW_ATTENTION_SMS] = synced.billboardShowAttentionSms
            prefs[Keys.BILLBOARD_SHOW_DRINK_TOAST] = synced.billboardShowDrinkToast
            prefs[Keys.USE_RECORDED_VOICE_OVERRIDE] = synced.useRecordedVoiceOverride
            prefs[Keys.BILLBOARD_THEME] = synced.billboardTheme
            prefs[Keys.BILLBOARD_DARK_MODE] = synced.billboardDarkMode
            prefs[Keys.IS_PRE_PARTY_PREPARATION_COMPLETE] = synced.isPrePartyPreparationComplete
            prefs[Keys.VENUE_RULES_AND_GUIDANCE] = synced.venueRulesAndGuidance
            prefs[Keys.BILLBOARD_SHOW_VENUE_RULES] = synced.billboardShowVenueRules
            prefs[Keys.IS_BILLBOARD_ACTIVATED] = synced.isBillboardActivated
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
