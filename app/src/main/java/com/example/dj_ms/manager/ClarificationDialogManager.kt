package com.example.dj_ms.manager

import com.example.dj_ms.audio.AudioFader
import com.example.dj_ms.audio.DjVoiceSpeaker
import com.example.dj_ms.model.ActiveSpeaker
import com.example.dj_ms.model.EarlySongRequest
import com.example.dj_ms.model.GuestCommand
import com.example.dj_ms.model.GuestCommandType
import com.example.dj_ms.model.GuestLanguage
import com.example.dj_ms.model.GuestMessage
import com.example.dj_ms.model.HostReplyAdvisory
import com.example.dj_ms.model.PartyRecap
import com.example.dj_ms.model.QueueTrack
import com.example.dj_ms.model.RecapShoutout
import com.example.dj_ms.model.RecapTrack
import com.example.dj_ms.model.RequestStatus
import com.example.dj_ms.sms.GuestRequestManager
import com.example.dj_ms.spotify.SpotifyQueueManager
import com.example.dj_ms.spotify.TrackSearchResult
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface ClarificationState {
    data class AwaitingSongConfirmation(val candidate: QueueTrack) : ClarificationState
    data object AwaitingRetrySongConfirm : ClarificationState
    data object AwaitingSongTitle : ClarificationState
    data class AwaitingIntentSong(val originalText: String) : ClarificationState
    data object AwaitingIntentSpeak : ClarificationState
    data object AwaitingIntentShoutout : ClarificationState
    data object AwaitingShoutoutMessage : ClarificationState
}

class ClarificationDialogManager(
    private val ttsManager: DjVoiceSpeaker,
    private val audioFader: AudioFader,
    private val spotifyQueueManager: SpotifyQueueManager,
    private val externalScope: CoroutineScope
) {
    companion object {
        const val DUCK_REASON_ANNOUNCEMENT = "dj_announcement"
        const val DUCK_REASON_GUEST_SPEECH = "guest_speech"
    }

    private val _messages = MutableStateFlow<List<GuestMessage>>(emptyList())
    val messages: StateFlow<List<GuestMessage>> = _messages.asStateFlow()

    private val _activeSpeaker = MutableStateFlow<ActiveSpeaker?>(null)
    val activeSpeaker: StateFlow<ActiveSpeaker?> = _activeSpeaker.asStateFlow()

    private val _hostReplyAdvisories = MutableStateFlow<List<HostReplyAdvisory>>(emptyList())
    val hostReplyAdvisories: StateFlow<List<HostReplyAdvisory>> = _hostReplyAdvisories.asStateFlow()

    private val _earlyRequests = MutableStateFlow<List<EarlySongRequest>>(emptyList())
    val earlyRequests: StateFlow<List<EarlySongRequest>> = _earlyRequests.asStateFlow()

    private val pendingStates = mutableMapOf<String, ClarificationState>()
    private val guestLanguages = mutableMapOf<String, GuestLanguage>()
    private val senderWishCounts = mutableMapOf<String, Int>()
    private val senderDisplayNames = mutableMapOf<String, String>()
    private val requestedTracksHistory = mutableListOf<RecapTrack>()
    private val shoutoutsHistory = mutableListOf<RecapShoutout>()
    private val micSpeakersHistory = linkedSetOf<String>()
    private val latestRequesters = mutableListOf<Pair<String, String>>() // senderPhone to spokenLabel

    fun getLanguageForSender(senderPhone: String): GuestLanguage {
        return guestLanguages[senderPhone] ?: GuestLanguage.ENGLISH
    }

    fun hasKnownLanguage(senderPhone: String): Boolean {
        return guestLanguages.containsKey(senderPhone)
    }

    private fun isReturningSender(senderPhone: String): Boolean {
        return (senderWishCounts[senderPhone] ?: 0) > 0
    }

    private fun recordSenderWish(senderPhone: String, guestName: String, lang: GuestLanguage): Int {
        val nextCount = (senderWishCounts[senderPhone] ?: 0) + 1
        senderWishCounts[senderPhone] = nextCount
        val spokenLabel = formatSpokenCallerLabel(senderPhone, guestName, lang)
        senderDisplayNames[senderPhone] = spokenLabel
        latestRequesters.removeAll { it.first == senderPhone }
        latestRequesters.add(0, senderPhone to spokenLabel)
        if (latestRequesters.size > 10) {
            latestRequesters.removeAt(latestRequesters.lastIndex)
        }
        return nextCount
    }

    fun getLatestRequesterCallouts(limit: Int = 5): List<String> {
        return latestRequesters.take(limit).map { it.second }
    }

    fun dismissHostAdvisory(advisoryId: String) {
        _hostReplyAdvisories.update { list -> list.filterNot { it.id == advisoryId } }
    }

    /**
     * Pushes all pre-party / dinner-hour song wishes straight into Spotify as soon as
     * Greater Party Time starts. If no Welcoming Soundtrack is playing, starts the very
     * first early request immediately and queues the rest right behind it!
     */
    suspend fun flushEarlyRequestsIntoLiveQueue(
        hasWelcomingSoundtrack: Boolean,
        onSendSmsReply: ((phone: String, replyText: String) -> Unit)? = null
    ): Int {
        val pending = _earlyRequests.value
        if (pending.isEmpty()) return 0
        _earlyRequests.value = emptyList()

        pending.forEachIndexed { index, early ->
            if (index == 0 && !hasWelcomingSoundtrack) {
                spotifyQueueManager.playTrackNow(early.track, early.guestName)
            } else {
                spotifyQueueManager.enqueueTrack(early.track, early.guestName)
            }
            if (onSendSmsReply != null && early.senderPhone.isNotBlank() && !early.senderPhone.startsWith("kiosk:")) {
                val lang = getLanguageForSender(early.senderPhone)
                val reply = if (lang == GuestLanguage.DANISH) {
                    "Hej ${early.guestName}! Den planlagte fest er nu startet! Din sang '${early.track.title}' af ${early.track.artist} er sat i køen nu! 🎶"
                } else {
                    "Hi ${early.guestName}! The scheduled party has begun! Your song '${early.track.title}' by ${early.track.artist} is now queued for playback! 🎶"
                }
                onSendSmsReply(early.senderPhone, reply)
            }
        }
        return pending.size
    }

    suspend fun overrideEarlyRequest(
        early: EarlySongRequest,
        playNow: Boolean = true,
        onSendSmsReply: ((phone: String, replyText: String) -> Unit)? = null
    ) {
        _earlyRequests.update { list -> list.filterNot { it.senderPhone == early.senderPhone && it.track.id == early.track.id } }
        if (playNow) {
            spotifyQueueManager.playTrackNow(early.track, early.guestName)
        } else {
            spotifyQueueManager.enqueueTrack(early.track, early.guestName)
        }
        if (onSendSmsReply != null && early.senderPhone.isNotBlank() && !early.senderPhone.startsWith("kiosk:")) {
            val lang = getLanguageForSender(early.senderPhone)
            val reply = if (lang == GuestLanguage.DANISH) {
                "Hej ${early.guestName}! Værten har valgt at afspille dit ønske '${early.track.title}' af ${early.track.artist} med det samme! 🎶"
            } else {
                "Hi ${early.guestName}! The host has immediately overridden to play your song '${early.track.title}' by ${early.track.artist} right now! 🎶"
            }
            onSendSmsReply(early.senderPhone, reply)
        }
    }

    fun buildPartyRecap(
        partyTitle: String,
        hostName: String,
        startTimeLabel: String,
        endTimeLabel: String,
        dinnerSoundtrack: String? = null,
        welcomeSoundtrack: String?,
        wrapUpSoundtrack: String?
    ): PartyRecap {
        val topEntry = senderWishCounts.maxByOrNull { it.value }
        val topName = topEntry?.let { senderDisplayNames[it.key] ?: it.key }
        return PartyRecap(
            partyTitle = partyTitle,
            hostName = hostName,
            startTimeLabel = startTimeLabel,
            endTimeLabel = endTimeLabel,
            dinnerSoundtrack = dinnerSoundtrack?.takeIf { it.isNotBlank() },
            welcomeSoundtrack = welcomeSoundtrack?.takeIf { it.isNotBlank() },
            wrapUpSoundtrack = wrapUpSoundtrack?.takeIf { it.isNotBlank() },
            requestedTracks = requestedTracksHistory.toList(),
            shoutouts = shoutoutsHistory.toList(),
            micSpeakers = micSpeakersHistory.toList(),
            totalWishesCount = senderWishCounts.values.sum(),
            uniqueGuestsCount = senderWishCounts.size,
            topRequesterName = topName,
            topRequesterCount = topEntry?.value ?: 0
        )
    }

    private fun formatSpokenCallerLabel(senderPhone: String, guestName: String, lang: GuestLanguage): String {
        val trimmedName = guestName.trim()
        val isGenericGuest = trimmedName.isBlank() ||
            trimmedName.equals("Guest", ignoreCase = true) ||
            trimmedName.equals("Gæst", ignoreCase = true) ||
            trimmedName.equals("Party Guest", ignoreCase = true) ||
            trimmedName.startsWith("Guest ", ignoreCase = true)

        if (!isGenericGuest) return trimmedName

        if (!senderPhone.startsWith("kiosk:")) {
            val digits = senderPhone.filter { it.isDigit() }
            if (digits.length >= 4) {
                val last4 = digits.takeLast(4).toCharArray().joinToString(" ")
                return if (lang == GuestLanguage.DANISH) {
                    "nummeret der slutter på $last4"
                } else {
                    "the number ending in $last4"
                }
            }
        }
        return if (lang == GuestLanguage.DANISH) "en festgæst" else "a party guest"
    }

    private fun formatRecapSenderLabel(senderPhone: String, guestName: String): String {
        if (senderPhone.startsWith("kiosk:")) return "$guestName (In-App)"
        val digits = senderPhone.filter { it.isDigit() }
        return if (digits.length >= 4) {
            "$guestName (••${digits.takeLast(4)})"
        } else {
            guestName
        }
    }

    private fun resolveLanguage(senderPhone: String, command: GuestCommand): GuestLanguage {
        val resolved = if (command.isLanguageExplicit) {
            command.language
        } else {
            guestLanguages[senderPhone] ?: command.language
        }
        guestLanguages[senderPhone] = resolved
        return resolved
    }

    fun handleIncomingMessage(
        senderPhone: String,
        guestName: String,
        rawText: String,
        command: GuestCommand,
        onSendSmsReply: (phone: String, replyText: String) -> Unit,
        isPrePartyOrDinner: Boolean = false,
        isRealSms: Boolean = false,
        partyEndsInMinutes: Int? = null,
        isPartyWrappingUp: Boolean = false
    ) {
        externalScope.launch {
            processIncomingMessage(
                senderPhone = senderPhone,
                guestName = guestName,
                rawText = rawText,
                command = command,
                onSendSmsReply = onSendSmsReply,
                isPrePartyOrDinner = isPrePartyOrDinner,
                isRealSms = isRealSms,
                partyEndsInMinutes = partyEndsInMinutes,
                isPartyWrappingUp = isPartyWrappingUp
            )
        }
    }

    suspend fun processIncomingMessage(
        senderPhone: String,
        guestName: String,
        rawText: String,
        command: GuestCommand,
        onSendSmsReply: (phone: String, replyText: String) -> Unit,
        isPrePartyOrDinner: Boolean = false,
        isRealSms: Boolean = false,
        partyEndsInMinutes: Int? = null,
        isPartyWrappingUp: Boolean = false
    ) {
        val messageId = UUID.randomUUID().toString().take(10)
        val lang = resolveLanguage(senderPhone, command)
        val resolvedCommand = command.copy(language = lang)

        // 1. Allow DONE_SPEAKING at any moment for the active speaker (Kiosk or SMS!)
        if (resolvedCommand.type == GuestCommandType.DONE_SPEAKING) {
            handleDoneSpeaking(messageId, senderPhone, guestName, rawText, resolvedCommand, lang, onSendSmsReply)
            return
        }

        // 2. Allow SPEAK / mic request at any moment (Kiosk or SMS!)
        if (resolvedCommand.type == GuestCommandType.SPEAK) {
            handleStartSpeaking(
                messageId = messageId,
                senderPhone = senderPhone,
                guestName = guestName,
                rawText = rawText,
                command = resolvedCommand,
                lang = lang,
                onSendSmsReply = onSendSmsReply,
                partyEndsInMinutes = partyEndsInMinutes,
                isPartyWrappingUp = isPartyWrappingUp
            )
            return
        }

        // 3. Allow SHOUTOUT at any moment (Kiosk or SMS!)
        if (resolvedCommand.type == GuestCommandType.SHOUTOUT) {
            handleShoutout(
                messageId, senderPhone, guestName, rawText, resolvedCommand, resolvedCommand.payload, lang, onSendSmsReply
            )
            return
        }

        // 4. Allow HELP at any time
        if (resolvedCommand.type == GuestCommandType.HELP) {
            pendingStates.remove(senderPhone)
            val reply = if (lang == GuestLanguage.DANISH) {
                "DJ-MS Kommandoer:\n" +
                    "• SPIL <sang> — sæt en sang i kø på Spotify\n" +
                    "• TAL — dæmp musikken mens du siger et par ord\n" +
                    "• FÆRDIG — skru op for musikken igen\n" +
                    "• HILSEN <besked> — DJ-MS læser den højt live\n" +
                    "• KØ — se hvad der spiller & kommer næste gang"
            } else {
                "DJ-MS Commands:\n" +
                    "• PLAY <song> — queue a track on Spotify\n" +
                    "• SPEAK — fade the music while you talk\n" +
                    "• DONE — bring the music back up\n" +
                    "• SHOUTOUT <msg> — DJ-MS reads it aloud\n" +
                    "• QUEUE — see what's playing & up next"
            }
            onSendSmsReply(senderPhone, reply)
            addMessageLog(messageId, senderPhone, guestName, rawText, resolvedCommand, RequestStatus.COMPLETED, reply)
            return
        }

        // 5. Handle Kiosk direct song requests
        if (senderPhone.startsWith("kiosk:") && resolvedCommand.type == GuestCommandType.SONG_REQUEST) {
            val query = resolvedCommand.payload.ifBlank { rawText.trim() }
            val searchResult = spotifyQueueManager.searchTrack(query)
            val track = when (searchResult) {
                is TrackSearchResult.ExactMatch -> searchResult.track
                is TrackSearchResult.NeedsConfirmation -> searchResult.candidate
                is TrackSearchResult.NotFound -> {
                    QueueTrack(
                        id = UUID.randomUUID().toString(),
                        title = query,
                        artist = "Party Guest Request",
                        albumArtUrl = null,
                        requestedBy = guestName
                    )
                }
            }
            enqueueAndAnnounce(
                messageId = messageId,
                senderPhone = senderPhone,
                guestName = guestName,
                rawText = rawText,
                command = resolvedCommand,
                track = track,
                lang = lang,
                onSendSmsReply = onSendSmsReply,
                isPrePartyOrDinner = isPrePartyOrDinner,
                partyEndsInMinutes = partyEndsInMinutes,
                isPartyWrappingUp = isPartyWrappingUp
            )
            return
        }

        // Personal / "sorry I'm late" / excuse texts -> DJ-MS ignores completely (no SMS auto-reply,
        // no TTS interruption) and advises the host to reply personally!
        if (resolvedCommand.type == GuestCommandType.PERSONAL_MESSAGE) {
            recordHostReplyAdvisory(messageId, senderPhone, guestName, rawText, lang)
            val reply = if (lang == GuestLanguage.DANISH) {
                "Tak for din besked! Værten er informeret. Skriv gerne et sangønske direkte til mig, hvis du vil have musik på!"
            } else {
                "Thanks for your message! Host has been notified. Feel free to text a song request anytime!"
            }
            onSendSmsReply(senderPhone, reply)
            addMessageLog(
                id = messageId,
                phone = senderPhone,
                name = guestName,
                text = rawText,
                command = resolvedCommand,
                status = RequestStatus.HOST_REPLY_NEEDED,
                reply = reply
            )
            return
        }

        // Check if this guest is currently mid-clarification for song requests
        val currentState = pendingStates[senderPhone]
        if (currentState != null) {
            handleClarificationStep(
                state = currentState,
                messageId = messageId,
                senderPhone = senderPhone,
                guestName = guestName,
                rawText = rawText,
                command = resolvedCommand,
                lang = lang,
                onSendSmsReply = onSendSmsReply,
                isPrePartyOrDinner = isPrePartyOrDinner,
                partyEndsInMinutes = partyEndsInMinutes,
                isPartyWrappingUp = isPartyWrappingUp
            )
            return
        }

        when (resolvedCommand.type) {
            GuestCommandType.SONG_REQUEST -> {
                handleSongSearch(
                    messageId = messageId,
                    senderPhone = senderPhone,
                    guestName = guestName,
                    rawText = rawText,
                    command = resolvedCommand,
                    query = resolvedCommand.payload,
                    lang = lang,
                    onSendSmsReply = onSendSmsReply,
                    isPrePartyOrDinner = isPrePartyOrDinner,
                    partyEndsInMinutes = partyEndsInMinutes,
                    isPartyWrappingUp = isPartyWrappingUp
                )
            }

            GuestCommandType.QUEUE_STATUS -> {
                val now = spotifyQueueManager.currentTrack.value
                val upcoming = spotifyQueueManager.queue.value.take(3)
                val reply = if (lang == GuestLanguage.DANISH) {
                    val nowLine = now?.let { "Spiller nu: ${it.title} - ${it.artist}" } ?: "Intet spiller lige nu"
                    val nextLine = if (upcoming.isEmpty()) {
                        "Køen er tom — skriv SPIL <sang> for at komme på!"
                    } else {
                        "Næste i køen: " + upcoming.mapIndexed { idx, t -> "${idx + 1}. ${t.title} (${t.artist})" }.joinToString(", ")
                    }
                    "$nowLine\n$nextLine"
                } else {
                    val nowLine = now?.let { "Now: ${it.title} - ${it.artist}" } ?: "Nothing playing right now"
                    val nextLine = if (upcoming.isEmpty()) {
                        "Queue is empty — text PLAY <song> to be up next!"
                    } else {
                        "Up next: " + upcoming.mapIndexed { idx, t -> "${idx + 1}. ${t.title} (${t.artist})" }.joinToString(", ")
                    }
                    "$nowLine\n$nextLine"
                }
                onSendSmsReply(senderPhone, reply)
                addMessageLog(messageId, senderPhone, guestName, rawText, resolvedCommand, RequestStatus.COMPLETED, reply)
            }

            GuestCommandType.YES, GuestCommandType.NO -> {
                val speaker = _activeSpeaker.value
                if (speaker != null && speaker.phone == senderPhone) {
                    val reply = if (lang == GuestLanguage.DANISH) {
                        "Musikken er stadig dæmpet for dig! Skriv FÆRDIG når du er klar til at skrue op igen."
                    } else {
                        "Music is still faded for you! Text DONE whenever you're finished speaking."
                    }
                    onSendSmsReply(senderPhone, reply)
                    addMessageLog(messageId, senderPhone, guestName, rawText, resolvedCommand, RequestStatus.SPEAKING, reply)
                } else if (isPrePartyOrDinner) {
                    // Before greater party begins, ignore stray YES/NO and advise host instead of spamming!
                    recordHostReplyAdvisory(messageId, senderPhone, guestName, rawText, lang)
                    addMessageLog(messageId, senderPhone, guestName, rawText, resolvedCommand, RequestStatus.HOST_REPLY_NEEDED, null)
                } else {
                    pendingStates[senderPhone] = ClarificationState.AwaitingIntentSong("")
                    val reply = if (lang == GuestLanguage.DANISH) {
                        "Hej $guestName! Ville du ønske en sang på Spotify? Svar JA eller NEJ."
                    } else {
                        "Hey $guestName! Did you want to request a song on Spotify? Reply YES or NO."
                    }
                    onSendSmsReply(senderPhone, reply)
                    addMessageLog(messageId, senderPhone, guestName, rawText, resolvedCommand, RequestStatus.CLARIFYING, reply)
                }
            }

            GuestCommandType.UNCLEAR -> {
                // If this doesn't look like a song request / DJ inquiry during pre-party/dinner OR via real SMS,
                // do NOT auto-reply with bot prompts — advise the host to reply personally!
                val looksDjRelated = GuestRequestManager.looksLikeDjRelatedQuestion(rawText)
                if (isPrePartyOrDinner || (isRealSms && !looksDjRelated)) {
                    recordHostReplyAdvisory(messageId, senderPhone, guestName, rawText, lang)
                    addMessageLog(messageId, senderPhone, guestName, rawText, resolvedCommand, RequestStatus.HOST_REPLY_NEEDED, null)
                } else {
                    val returning = isReturningSender(senderPhone)
                    pendingStates[senderPhone] = ClarificationState.AwaitingIntentSong(rawText.trim())
                    val preview = rawText.trim().take(40)
                    val greeting = if (lang == GuestLanguage.DANISH) {
                        if (returning) "Velkommen tilbage, $guestName!" else "Velkommen til festen, $guestName!"
                    } else {
                        if (returning) "Welcome back, $guestName!" else "Welcome to the party, $guestName!"
                    }
                    val reply = if (lang == GuestLanguage.DANISH) {
                        "$greeting Jeg fangede ikke lige en kommando i \"$preview\". Ville du ønske en sang? Svar JA eller NEJ."
                    } else {
                        "$greeting I didn't catch a command in \"$preview\". Did you want to request a song? Reply YES or NO."
                    }
                    onSendSmsReply(senderPhone, reply)
                    addMessageLog(messageId, senderPhone, guestName, rawText, resolvedCommand, RequestStatus.CLARIFYING, reply)
                }
            }

            GuestCommandType.HELP, GuestCommandType.DONE_SPEAKING, GuestCommandType.SPEAK, GuestCommandType.SHOUTOUT, GuestCommandType.PERSONAL_MESSAGE -> {
                // Handled above
            }
        }
    }

    private fun recordHostReplyAdvisory(
        id: String,
        senderPhone: String,
        guestName: String,
        rawText: String,
        lang: GuestLanguage
    ) {
        val displayGuest = formatSpokenCallerLabel(senderPhone, guestName, lang)
        val advisory = HostReplyAdvisory(
            id = id,
            senderPhone = senderPhone,
            guestName = if (guestName.isNotBlank() && !guestName.equals("Guest", true) && !guestName.equals("Gæst", true)) {
                guestName
            } else {
                displayGuest
            },
            messageText = rawText.trim(),
            language = lang
        )
        _hostReplyAdvisories.update { listOf(advisory) + it.take(14) }
    }

    private suspend fun handleClarificationStep(
        state: ClarificationState,
        messageId: String,
        senderPhone: String,
        guestName: String,
        rawText: String,
        command: GuestCommand,
        lang: GuestLanguage,
        onSendSmsReply: (phone: String, replyText: String) -> Unit,
        isPrePartyOrDinner: Boolean = false,
        partyEndsInMinutes: Int? = null,
        isPartyWrappingUp: Boolean = false
    ) {
        when (state) {
            is ClarificationState.AwaitingSongConfirmation -> {
                when (command.type) {
                    GuestCommandType.YES -> {
                        pendingStates.remove(senderPhone)
                        enqueueAndAnnounce(
                            messageId, senderPhone, guestName, rawText, command, state.candidate, lang, onSendSmsReply, isPrePartyOrDinner, partyEndsInMinutes, isPartyWrappingUp
                        )
                    }
                    GuestCommandType.NO -> {
                        pendingStates[senderPhone] = ClarificationState.AwaitingRetrySongConfirm
                        val reply = if (lang == GuestLanguage.DANISH) {
                            "Helt fint! Vil du prøve et andet sangnavn? Svar JA eller NEJ."
                        } else {
                            "No worries! Would you like to try a different song name? Reply YES or NO."
                        }
                        onSendSmsReply(senderPhone, reply)
                        addMessageLog(messageId, senderPhone, guestName, rawText, command, RequestStatus.CLARIFYING, reply)
                    }
                    else -> {
                        val reply = if (lang == GuestLanguage.DANISH) {
                            "Tjekker lige — skal jeg sætte '${state.candidate.title}' af ${state.candidate.artist} i kø? Svar venligst JA eller NEJ."
                        } else {
                            "Just checking — did you want me to queue '${state.candidate.title}' by ${state.candidate.artist}? Please reply YES or NO."
                        }
                        onSendSmsReply(senderPhone, reply)
                        addMessageLog(messageId, senderPhone, guestName, rawText, command, RequestStatus.CLARIFYING, reply)
                    }
                }
            }

            is ClarificationState.AwaitingRetrySongConfirm -> {
                when (command.type) {
                    GuestCommandType.YES -> {
                        pendingStates[senderPhone] = ClarificationState.AwaitingSongTitle
                        val reply = if (lang == GuestLanguage.DANISH) {
                            "Fedt! Skriv titlen på sangen (og gerne kunstneren)."
                        } else {
                            "Awesome! Reply with the song title (and artist if you know it)."
                        }
                        onSendSmsReply(senderPhone, reply)
                        addMessageLog(messageId, senderPhone, guestName, rawText, command, RequestStatus.CLARIFYING, reply)
                    }
                    GuestCommandType.NO -> {
                        pendingStates[senderPhone] = ClarificationState.AwaitingIntentSpeak
                        val reply = if (lang == GuestLanguage.DANISH) {
                            "Modtaget! Ville du i stedet dele et par ord med de andre (så dæmper jeg musikken)? Svar JA eller NEJ."
                        } else {
                            "Got it! Did you want to share a few words with everyone (I'll fade the music)? Reply YES or NO."
                        }
                        onSendSmsReply(senderPhone, reply)
                        addMessageLog(messageId, senderPhone, guestName, rawText, command, RequestStatus.CLARIFYING, reply)
                    }
                    else -> {
                        pendingStates.remove(senderPhone)
                        val query = if (command.type == GuestCommandType.SONG_REQUEST) command.payload else rawText.trim()
                        handleSongSearch(messageId, senderPhone, guestName, rawText, command, query, lang, onSendSmsReply, isPrePartyOrDinner, partyEndsInMinutes, isPartyWrappingUp)
                    }
                }
            }

            is ClarificationState.AwaitingSongTitle -> {
                pendingStates.remove(senderPhone)
                if (command.type == GuestCommandType.NO) {
                    val reply = if (lang == GuestLanguage.DANISH) {
                        "Ingen problem! Skriv HJÆLP når som helst for at se kommandoer."
                    } else {
                        "No problem! Text HELP anytime if you need commands."
                    }
                    onSendSmsReply(senderPhone, reply)
                    addMessageLog(messageId, senderPhone, guestName, rawText, command, RequestStatus.REJECTED, reply)
                } else {
                    val query = if (command.type == GuestCommandType.SONG_REQUEST) command.payload else rawText.trim()
                    handleSongSearch(messageId, senderPhone, guestName, rawText, command, query, lang, onSendSmsReply, isPrePartyOrDinner, partyEndsInMinutes, isPartyWrappingUp)
                }
            }

            is ClarificationState.AwaitingIntentSong -> {
                when (command.type) {
                    GuestCommandType.YES -> {
                        pendingStates.remove(senderPhone)
                        val candidateSearch = if (state.originalText.length >= 3) {
                            spotifyQueueManager.searchTrack(state.originalText)
                        } else {
                            TrackSearchResult.NotFound
                        }

                        when (candidateSearch) {
                            is TrackSearchResult.ExactMatch -> {
                                enqueueAndAnnounce(
                                    messageId, senderPhone, guestName, rawText, command, candidateSearch.track, lang, onSendSmsReply, isPrePartyOrDinner, partyEndsInMinutes, isPartyWrappingUp
                                )
                            }
                            is TrackSearchResult.NeedsConfirmation -> {
                                pendingStates[senderPhone] = ClarificationState.AwaitingSongConfirmation(candidateSearch.candidate)
                                val reply = if (lang == GuestLanguage.DANISH) {
                                    "Jeg fandt '${candidateSearch.candidate.title}' af ${candidateSearch.candidate.artist}. Skal jeg sætte den i kø? Svar JA eller NEJ."
                                } else {
                                    "Found '${candidateSearch.candidate.title}' by ${candidateSearch.candidate.artist}. Queue this one? Reply YES or NO."
                                }
                                onSendSmsReply(senderPhone, reply)
                                addMessageLog(messageId, senderPhone, guestName, rawText, command, RequestStatus.CLARIFYING, reply)
                            }
                            TrackSearchResult.NotFound -> {
                                pendingStates[senderPhone] = ClarificationState.AwaitingSongTitle
                                val reply = if (lang == GuestLanguage.DANISH) {
                                    "Fedt! Hvad hedder sangen (og gerne kunstneren)?"
                                } else {
                                    "Sweet! What's the song name (and artist if you know it)?"
                                }
                                onSendSmsReply(senderPhone, reply)
                                addMessageLog(messageId, senderPhone, guestName, rawText, command, RequestStatus.CLARIFYING, reply)
                            }
                        }
                    }
                    GuestCommandType.NO -> {
                        pendingStates[senderPhone] = ClarificationState.AwaitingIntentSpeak
                        val reply = if (lang == GuestLanguage.DANISH) {
                            "Helt fint! Ville du dele et par ord med de andre (så dæmper jeg musikken indtil du er færdig)? Svar JA eller NEJ."
                        } else {
                            "Got it! Did you want to share a few words with everyone (I'll fade the music until you're done)? Reply YES or NO."
                        }
                        onSendSmsReply(senderPhone, reply)
                        addMessageLog(messageId, senderPhone, guestName, rawText, command, RequestStatus.CLARIFYING, reply)
                    }
                    GuestCommandType.SONG_REQUEST -> {
                        pendingStates.remove(senderPhone)
                        handleSongSearch(messageId, senderPhone, guestName, rawText, command, command.payload, lang, onSendSmsReply, isPrePartyOrDinner, partyEndsInMinutes, isPartyWrappingUp)
                    }
                    else -> {
                        val reply = if (lang == GuestLanguage.DANISH) {
                            "Svar venligst JA hvis du vil ønske en sang, eller NEJ for andre muligheder."
                        } else {
                            "Please reply YES if you want to request a song, or NO for other options."
                        }
                        onSendSmsReply(senderPhone, reply)
                        addMessageLog(messageId, senderPhone, guestName, rawText, command, RequestStatus.CLARIFYING, reply)
                    }
                }
            }

            is ClarificationState.AwaitingIntentSpeak -> {
                when (command.type) {
                    GuestCommandType.YES -> {
                        pendingStates.remove(senderPhone)
                        handleStartSpeaking(messageId, senderPhone, guestName, rawText, command, lang, onSendSmsReply, partyEndsInMinutes, isPartyWrappingUp)
                    }
                    GuestCommandType.NO -> {
                        pendingStates[senderPhone] = ClarificationState.AwaitingIntentShoutout
                        val reply = if (lang == GuestLanguage.DANISH) {
                            "Ingen problem! Skal DJ-MS i stedet læse en hurtig hilsen højt for dig? Svar JA eller NEJ."
                        } else {
                            "No worries! Would you like DJ-MS to read a quick shoutout aloud instead? Reply YES or NO."
                        }
                        onSendSmsReply(senderPhone, reply)
                        addMessageLog(messageId, senderPhone, guestName, rawText, command, RequestStatus.CLARIFYING, reply)
                    }
                    else -> {
                        val reply = if (lang == GuestLanguage.DANISH) {
                            "Svar venligst JA for at dæmpe musikken så du kan tale, eller NEJ."
                        } else {
                            "Please reply YES to fade the music so you can speak, or NO."
                        }
                        onSendSmsReply(senderPhone, reply)
                        addMessageLog(messageId, senderPhone, guestName, rawText, command, RequestStatus.CLARIFYING, reply)
                    }
                }
            }

            is ClarificationState.AwaitingIntentShoutout -> {
                when (command.type) {
                    GuestCommandType.YES -> {
                        pendingStates[senderPhone] = ClarificationState.AwaitingShoutoutMessage
                        val reply = if (lang == GuestLanguage.DANISH) {
                            "Stærkt! Skriv den hilsen du gerne vil have DJ-MS til at annoncere."
                        } else {
                            "Awesome! Text me the shoutout message you want DJ-MS to announce."
                        }
                        onSendSmsReply(senderPhone, reply)
                        addMessageLog(messageId, senderPhone, guestName, rawText, command, RequestStatus.CLARIFYING, reply)
                    }
                    GuestCommandType.NO -> {
                        pendingStates.remove(senderPhone)
                        val reply = if (lang == GuestLanguage.DANISH) {
                            "Helt i orden! Skriv SPIL <sang>, TAL, HILSEN <besked>, KØ eller HJÆLP når som helst. God fest!"
                        } else {
                            "All good! Text PLAY <song>, SPEAK, SHOUTOUT <msg>, QUEUE, or HELP anytime. Enjoy the party!"
                        }
                        onSendSmsReply(senderPhone, reply)
                        addMessageLog(messageId, senderPhone, guestName, rawText, command, RequestStatus.REJECTED, reply)
                    }
                    else -> {
                        val reply = if (lang == GuestLanguage.DANISH) {
                            "Svar venligst JA for at sende en hilsen, eller NEJ for at annullere."
                        } else {
                            "Please reply YES to send a shoutout, or NO to cancel."
                        }
                        onSendSmsReply(senderPhone, reply)
                        addMessageLog(messageId, senderPhone, guestName, rawText, command, RequestStatus.CLARIFYING, reply)
                    }
                }
            }

            is ClarificationState.AwaitingShoutoutMessage -> {
                pendingStates.remove(senderPhone)
                if (command.type == GuestCommandType.NO) {
                    val reply = if (lang == GuestLanguage.DANISH) {
                        "Annulleret! Skriv HJÆLP når som helst."
                    } else {
                        "Cancelled! Text HELP anytime."
                    }
                    onSendSmsReply(senderPhone, reply)
                    addMessageLog(messageId, senderPhone, guestName, rawText, command, RequestStatus.REJECTED, reply)
                } else {
                    val text = if (command.type == GuestCommandType.SHOUTOUT) command.payload else rawText.trim()
                    handleShoutout(messageId, senderPhone, guestName, rawText, command, text, lang, onSendSmsReply)
                }
            }
        }
    }

    private suspend fun handleSongSearch(
        messageId: String,
        senderPhone: String,
        guestName: String,
        rawText: String,
        command: GuestCommand,
        query: String,
        lang: GuestLanguage,
        onSendSmsReply: (phone: String, replyText: String) -> Unit,
        isPrePartyOrDinner: Boolean = false,
        partyEndsInMinutes: Int? = null,
        isPartyWrappingUp: Boolean = false
    ) {
        val isUiOrHostRequest = senderPhone.startsWith("kiosk:") || senderPhone.startsWith("host:") || senderPhone == "Host"

        when (val result = spotifyQueueManager.searchTrack(query)) {
            is TrackSearchResult.ExactMatch -> {
                enqueueAndAnnounce(
                    messageId = messageId,
                    senderPhone = senderPhone,
                    guestName = guestName,
                    rawText = rawText,
                    command = command,
                    track = result.track,
                    lang = lang,
                    onSendSmsReply = onSendSmsReply,
                    isPrePartyOrDinner = isPrePartyOrDinner,
                    partyEndsInMinutes = partyEndsInMinutes,
                    isPartyWrappingUp = isPartyWrappingUp
                )
            }
            is TrackSearchResult.NeedsConfirmation -> {
                if (isPrePartyOrDinner || isUiOrHostRequest) {
                    enqueueAndAnnounce(
                        messageId = messageId,
                        senderPhone = senderPhone,
                        guestName = guestName,
                        rawText = rawText,
                        command = command,
                        track = result.candidate,
                        lang = lang,
                        onSendSmsReply = onSendSmsReply,
                        isPrePartyOrDinner = isPrePartyOrDinner,
                        partyEndsInMinutes = partyEndsInMinutes,
                        isPartyWrappingUp = isPartyWrappingUp
                    )
                } else {
                    pendingStates[senderPhone] = ClarificationState.AwaitingSongConfirmation(result.candidate)
                    val reply = if (lang == GuestLanguage.DANISH) {
                        "Mente du '${result.candidate.title}' af ${result.candidate.artist}? Svar JA eller NEJ."
                    } else {
                        "Did you mean '${result.candidate.title}' by ${result.candidate.artist}? Reply YES or NO."
                    }
                    onSendSmsReply(senderPhone, reply)
                    addMessageLog(messageId, senderPhone, guestName, rawText, command, RequestStatus.CLARIFYING, reply)
                }
            }
            TrackSearchResult.NotFound -> {
                val formattedTitle = query.trim().replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString() }
                val fallbackTrack = QueueTrack(
                    id = UUID.randomUUID().toString().take(6),
                    title = formattedTitle,
                    artist = if (lang == GuestLanguage.DANISH) "Ønsket Sang" else "Requested Track",
                    albumArtUrl = null,
                    requestedBy = guestName
                )
                enqueueAndAnnounce(
                    messageId = messageId,
                    senderPhone = senderPhone,
                    guestName = guestName,
                    rawText = rawText,
                    command = command,
                    track = fallbackTrack,
                    lang = lang,
                    onSendSmsReply = onSendSmsReply,
                    isPrePartyOrDinner = isPrePartyOrDinner,
                    partyEndsInMinutes = partyEndsInMinutes,
                    isPartyWrappingUp = isPartyWrappingUp
                )
            }
        }
    }

    private suspend fun enqueueAndAnnounce(
        messageId: String,
        senderPhone: String,
        guestName: String,
        rawText: String,
        command: GuestCommand,
        track: QueueTrack,
        lang: GuestLanguage,
        onSendSmsReply: (phone: String, replyText: String) -> Unit,
        isPrePartyOrDinner: Boolean = false,
        partyEndsInMinutes: Int? = null,
        isPartyWrappingUp: Boolean = false
    ) {
        val returning = isReturningSender(senderPhone)
        val wishCount = recordSenderWish(senderPhone, guestName, lang)
        val spokenCaller = formatSpokenCallerLabel(senderPhone, guestName, lang)

        requestedTracksHistory.add(
            RecapTrack(
                title = track.title,
                artist = track.artist,
                requestedBy = guestName,
                senderDisplay = formatRecapSenderLabel(senderPhone, guestName)
            )
        )

        val isRepeatWish = requestedTracksHistory.count { it.title.equals(track.title, ignoreCase = true) } > 1

        if (isPrePartyOrDinner) {
            val earlyTrack = track.copy(requestedBy = guestName)
            _earlyRequests.update { it + EarlySongRequest(earlyTrack, senderPhone, guestName) }
            val linePos = _earlyRequests.value.size
            val reply = if (lang == GuestLanguage.DANISH) {
                val greet = if (returning) {
                    "Velkommen tilbage, $guestName (ønske #$wishCount)!"
                } else {
                    "Velkommen til festen, $guestName!"
                }
                val wishNote = if (isRepeatWish) {
                    "Mange tak for dit genønske! '${track.title}' af ${track.artist} er gemt igen (#$linePos i køen) — din opbakning til sangen er registrerede!"
                } else {
                    "Mange tak for dit ønske! '${track.title}' af ${track.artist} er gemt (#$linePos i køen) og afspilles så snart den planlagte fest starter, eller hvis værten afspiller den før!"
                }
                "$greet $wishNote 🎶"
            } else {
                val greet = if (returning) {
                    "Welcome back, $guestName (wish #$wishCount)!"
                } else {
                    "Welcome to the party, $guestName!"
                }
                val wishNote = if (isRepeatWish) {
                    "Thanks for your repeat wish! '${track.title}' by ${track.artist} is saved again (#$linePos in line) — your vote for this track is logged!"
                } else {
                    "Thanks for your wish! '${track.title}' by ${track.artist} is saved (#$linePos in line) and will be played as soon as the scheduled party begins, or if the host immediately overrides!"
                }
                "$greet $wishNote 🎶"
            }
            onSendSmsReply(senderPhone, reply)
            addMessageLog(messageId, senderPhone, guestName, rawText, command, RequestStatus.QUEUED, reply)
            return
        }

        spotifyQueueManager.enqueueTrack(track, guestName)
        val position = spotifyQueueManager.queue.value.size
        val wrapUpNote = buildWrapUpNoticeForSong(lang, partyEndsInMinutes, isPartyWrappingUp)
        val baseReply = if (lang == GuestLanguage.DANISH) {
            val greet = if (returning) {
                "Velkommen tilbage, $guestName (ønske #$wishCount)!"
            } else {
                "Velkommen til festen, $guestName!"
            }
            val wishText = if (isRepeatWish) {
                "Modtaget! Dit genønske af '${track.title}' af ${track.artist} er føjet til Spotify-køen igen (#$position i køen) — din opbakning til sangen er registrerede!"
            } else {
                "Modtaget! Lagde '${track.title}' af ${track.artist} i Spotify-køen (#$position i køen)!"
            }
            "$greet $wishText"
        } else {
            val greet = if (returning) {
                "Welcome back, $guestName (wish #$wishCount)!"
            } else {
                "Welcome to the party, $guestName!"
            }
            val wishText = if (isRepeatWish) {
                "Received! Your repeat wish for '${track.title}' by ${track.artist} has been added to the Spotify queue again (#$position in line) — your vote for this track is logged!"
            } else {
                "Received! Added '${track.title}' by ${track.artist} to the Spotify queue (#$position in line)!"
            }
            "$greet $wishText"
        }
        val reply = if (wrapUpNote != null) "$baseReply $wrapUpNote" else baseReply
        onSendSmsReply(senderPhone, reply)
        addMessageLog(messageId, senderPhone, guestName, rawText, command, RequestStatus.QUEUED, reply)

        speakWithDucking {
            ttsManager.announceSongQueued(spokenCaller, track.title, track.artist, lang, isReturningGuest = returning)
        }
    }

    private fun buildWrapUpNoticeForSong(
        lang: GuestLanguage,
        partyEndsInMinutes: Int?,
        isPartyWrappingUp: Boolean
    ): String? {
        if (!isPartyWrappingUp && (partyEndsInMinutes == null || partyEndsInMinutes > 15)) return null
        return if (lang == GuestLanguage.DANISH) {
            if (isPartyWrappingUp || (partyEndsInMinutes != null && partyEndsInMinutes <= 5)) {
                "(Bemærk: Festen er ved at runde af nu, så vi når måske kun de sidste toner!)"
            } else {
                "(Bemærk: Festen slutter om ca. $partyEndsInMinutes min — vi når så mange ønsker som muligt!)"
            }
        } else {
            if (isPartyWrappingUp || (partyEndsInMinutes != null && partyEndsInMinutes <= 5)) {
                "(Heads up: The party is wrapping up right now, so we may only fit the final moments!)"
            } else {
                "(Heads up: The party wraps up in ~$partyEndsInMinutes min — we'll fit as many wishes as we can!)"
            }
        }
    }

    private suspend fun handleStartSpeaking(
        messageId: String,
        senderPhone: String,
        guestName: String,
        rawText: String,
        command: GuestCommand,
        lang: GuestLanguage,
        onSendSmsReply: (phone: String, replyText: String) -> Unit,
        partyEndsInMinutes: Int? = null,
        isPartyWrappingUp: Boolean = false
    ) {
        val existingSpeaker = _activeSpeaker.value
        if (existingSpeaker != null && existingSpeaker.phone != senderPhone) {
            val reply = if (lang == GuestLanguage.DANISH) {
                "${existingSpeaker.guestName} har lige nu mikrofonen! Giv det et øjeblik og skriv TAL igen om lidt."
            } else {
                "${existingSpeaker.guestName} currently has the mic! Give it a moment and text SPEAK again shortly."
            }
            onSendSmsReply(senderPhone, reply)
            addMessageLog(messageId, senderPhone, guestName, rawText, command, RequestStatus.PENDING, reply)
            return
        }

        val returning = isReturningSender(senderPhone)
        recordSenderWish(senderPhone, guestName, lang)
        micSpeakersHistory.add(guestName)
        val spokenCaller = formatSpokenCallerLabel(senderPhone, guestName, lang)

        _activeSpeaker.value = ActiveSpeaker(phone = senderPhone, guestName = guestName, language = lang)
        audioFader.acquireDuck(DUCK_REASON_GUEST_SPEECH)

        val wrapUpWarning = if (isPartyWrappingUp || (partyEndsInMinutes != null && partyEndsInMinutes <= 20)) {
            if (lang == GuestLanguage.DANISH) {
                if (isPartyWrappingUp || (partyEndsInMinutes != null && partyEndsInMinutes <= 5)) {
                    " Bemærk: Festen runder af lige om lidt — hold den kort og sød!"
                } else {
                    " Bemærk: Festen slutter om ca. $partyEndsInMinutes min — så vi passer på tiden!"
                }
            } else {
                if (isPartyWrappingUp || (partyEndsInMinutes != null && partyEndsInMinutes <= 5)) {
                    " Heads up: The party is wrapping up very soon — keep it short & sweet!"
                } else {
                    " Heads up: The party wraps up in ~$partyEndsInMinutes min — keeping an eye on the clock!"
                }
            }
        } else {
            ""
        }

        val reply = if (lang == GuestLanguage.DANISH) {
            val greet = if (returning) "Velkommen tilbage, $guestName!" else "Velkommen, $guestName!"
            "$greet Ordet er dit! Musikken er dæmpet — skriv FÆRDIG når du er klar til at skrue op igen.$wrapUpWarning"
        } else {
            val greet = if (returning) "Welcome back, $guestName!" else "Welcome, $guestName!"
            "$greet You've got the floor! Music is faded — text DONE when you're finished so I can bring it back up.$wrapUpWarning"
        }
        onSendSmsReply(senderPhone, reply)
        addMessageLog(messageId, senderPhone, guestName, rawText, command, RequestStatus.SPEAKING, reply)

        speakWithDucking {
            ttsManager.announceLiveSpeechStart(spokenCaller, lang)
        }
    }

    private suspend fun handleDoneSpeaking(
        messageId: String,
        senderPhone: String,
        guestName: String,
        rawText: String,
        command: GuestCommand,
        lang: GuestLanguage,
        onSendSmsReply: (phone: String, replyText: String) -> Unit
    ) {
        val currentSpeaker = _activeSpeaker.value
        if (currentSpeaker == null) {
            val reply = if (lang == GuestLanguage.DANISH) {
                "Musikken spiller allerede på fuld kraft! Skriv SPIL <sang> eller TAL når som helst."
            } else {
                "The music is already up and running! Text PLAY <song> or SPEAK anytime."
            }
            onSendSmsReply(senderPhone, reply)
            addMessageLog(messageId, senderPhone, guestName, rawText, command, RequestStatus.COMPLETED, reply)
            return
        }

        val speakerName = currentSpeaker.guestName
        _activeSpeaker.value = null
        val reply = if (lang == GuestLanguage.DANISH) {
            "Stærkt sagt, $speakerName! Jeg skruer op for musikken igen!"
        } else {
            "Awesome words, $speakerName! Bringing the music right back up!"
        }
        onSendSmsReply(senderPhone, reply)
        addMessageLog(messageId, senderPhone, guestName, rawText, command, RequestStatus.COMPLETED, reply)

        speakWithDucking {
            ttsManager.announceLiveSpeechEnd(speakerName, lang)
        }
        audioFader.releaseDuck(DUCK_REASON_GUEST_SPEECH)
    }

    suspend fun hostResumeMusic() {
        val currentSpeaker = _activeSpeaker.value ?: return
        _activeSpeaker.value = null
        speakWithDucking {
            ttsManager.announceLiveSpeechEnd(currentSpeaker.guestName, currentSpeaker.language)
        }
        audioFader.releaseDuck(DUCK_REASON_GUEST_SPEECH)
    }

    private suspend fun handleShoutout(
        messageId: String,
        senderPhone: String,
        guestName: String,
        rawText: String,
        command: GuestCommand,
        shoutoutText: String,
        lang: GuestLanguage,
        onSendSmsReply: (phone: String, replyText: String) -> Unit
    ) {
        val returning = isReturningSender(senderPhone)
        recordSenderWish(senderPhone, guestName, lang)
        shoutoutsHistory.add(RecapShoutout(guestName = guestName, message = shoutoutText))
        val spokenCaller = formatSpokenCallerLabel(senderPhone, guestName, lang)

        val reply = if (lang == GuestLanguage.DANISH) {
            val greet = if (returning) "Velkommen tilbage, $guestName!" else "Velkommen til festen, $guestName!"
            "$greet Hilsen modtaget! DJ-MS annoncerer den live nu."
        } else {
            val greet = if (returning) "Welcome back, $guestName!" else "Welcome to the party, $guestName!"
            "$greet Shoutout locked in! DJ-MS is announcing it live right now."
        }
        onSendSmsReply(senderPhone, reply)
        addMessageLog(messageId, senderPhone, guestName, rawText, command, RequestStatus.APPROVED, reply)

        speakWithDucking {
            ttsManager.announceShoutout(spokenCaller, shoutoutText, lang)
        }
    }

    private suspend fun speakWithDucking(block: suspend () -> Unit) {
        audioFader.acquireDuck(DUCK_REASON_ANNOUNCEMENT)
        try {
            block()
        } finally {
            audioFader.releaseDuck(DUCK_REASON_ANNOUNCEMENT)
        }
    }

    fun clearSession(clearMessageHistory: Boolean = false, clearEarlyRequests: Boolean = true) {
        pendingStates.clear()
        _activeSpeaker.value = null
        audioFader.releaseDuck(DUCK_REASON_GUEST_SPEECH)
        if (clearEarlyRequests) {
            guestLanguages.clear()
            senderWishCounts.clear()
            senderDisplayNames.clear()
            requestedTracksHistory.clear()
            shoutoutsHistory.clear()
            micSpeakersHistory.clear()
            latestRequesters.clear()
            _earlyRequests.value = emptyList()
            _hostReplyAdvisories.value = emptyList()
        }
        if (clearMessageHistory) {
            _messages.value = emptyList()
        }
    }

    private fun addMessageLog(
        id: String,
        phone: String,
        name: String,
        text: String,
        command: GuestCommand,
        status: RequestStatus,
        reply: String?
    ) {
        val msg = GuestMessage(
            id = id,
            senderPhone = phone,
            guestName = name,
            rawText = text,
            timestamp = System.currentTimeMillis(),
            command = command,
            status = status,
            replyLog = reply
        )
        _messages.update { listOf(msg) + it }
    }
}
