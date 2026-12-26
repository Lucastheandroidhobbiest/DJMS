package com.example.dj_ms.audio

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.dj_ms.model.GuestLanguage
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.resume

interface DjVoiceSpeaker {
    val isSpeaking: StateFlow<Boolean>
    val lastSpokenText: StateFlow<String?>
    var isWifiLinked: Boolean
    suspend fun speak(text: String, language: GuestLanguage = GuestLanguage.DANISH, isManualTrigger: Boolean = false): Boolean
    suspend fun announceDinnerHourStart(
        hostName: String,
        partyTitle: String,
        durationMinutes: Int,
        language: GuestLanguage = GuestLanguage.DANISH,
        isManualTrigger: Boolean = false
    )
    suspend fun announcePartyIntro(
        hostName: String,
        hostPhoneNumber: String,
        partyTitle: String,
        language: GuestLanguage = GuestLanguage.DANISH,
        isManualTrigger: Boolean = false
    )
    suspend fun announcePrePartyWelcome(
        partyTitle: String,
        hostPhoneNumber: String = "",
        language: GuestLanguage = GuestLanguage.DANISH,
        isManualTrigger: Boolean = false
    )
    suspend fun announceGrandPartyOpening(
        language: GuestLanguage = GuestLanguage.DANISH,
        isManualTrigger: Boolean = false
    )
    suspend fun announceCommands(
        hostPhoneNumber: String,
        language: GuestLanguage = GuestLanguage.DANISH,
        isManualTrigger: Boolean = false
    )
    suspend fun announceSongQueued(
        guestName: String,
        trackTitle: String,
        trackArtist: String,
        language: GuestLanguage = GuestLanguage.DANISH,
        isReturningGuest: Boolean = false,
        isManualTrigger: Boolean = false
    )
    suspend fun announceLatestRequesters(
        requesters: List<String>,
        language: GuestLanguage = GuestLanguage.DANISH,
        isManualTrigger: Boolean = false
    )
    suspend fun announceLiveSpeechStart(guestName: String, language: GuestLanguage = GuestLanguage.DANISH, isManualTrigger: Boolean = false)
    suspend fun announceLiveSpeechEnd(guestName: String, language: GuestLanguage = GuestLanguage.DANISH, isManualTrigger: Boolean = false)
    suspend fun announceShoutout(
        guestName: String,
        message: String,
        language: GuestLanguage = GuestLanguage.DANISH,
        isManualTrigger: Boolean = false
    )
    suspend fun announcePartyOutro(
        hostName: String,
        partyTitle: String,
        language: GuestLanguage = GuestLanguage.DANISH,
        isManualTrigger: Boolean = false
    )
    suspend fun announcePopularBeverageSpotlight(
        calloutText: String,
        language: GuestLanguage = GuestLanguage.DANISH,
        isManualTrigger: Boolean = false
    ) {}
    fun shutdown()
}

class DjTtsManager(context: Context, val hostVoiceRecorder: HostVoiceRecorder = HostVoiceRecorder(context)) : DjVoiceSpeaker {
    private var textToSpeech: TextToSpeech? = null
    private val initializedDeferred = CompletableDeferred<Boolean>()
    private val speakMutex = Mutex()
    private val pendingUtterances = ConcurrentHashMap<String, CancellableContinuation<Boolean>>()

    override var isWifiLinked: Boolean = false

    private val danishLocale = Locale.forLanguageTag("da-DK")
    private val englishLocale = Locale.US
    var isDanishVoiceAvailable = false
        private set

    private val _isSpeaking = MutableStateFlow(false)
    override val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _lastSpokenText = MutableStateFlow<String?>(null)
    override val lastSpokenText: StateFlow<String?> = _lastSpokenText.asStateFlow()

    var isVoiceOverrideEnabled: Boolean = true

    private suspend fun playVoiceClipCategory(category: VoiceClipCategory): Boolean {
        if (!isVoiceOverrideEnabled || !hostVoiceRecorder.hasVoiceClip(category)) return false
        return suspendCancellableCoroutine { cont ->
            _isSpeaking.value = true
            _lastSpokenText.value = "[Host Voice Recording: ${category.name}]"
            cont.invokeOnCancellation {
                hostVoiceRecorder.stopPlayback()
                _isSpeaking.value = false
            }
            val success = hostVoiceRecorder.playVoiceClip(category) {
                _isSpeaking.value = false
                if (cont.isActive) cont.resume(true)
            }
            if (!success) {
                _isSpeaking.value = false
                if (cont.isActive) cont.resume(false)
            }
        }
    }

    init {
        textToSpeech = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val tts = textToSpeech
                if (tts != null) {
                    val speechAttrs = android.media.AudioAttributes.Builder()
                        .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                        .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                    tts.setAudioAttributes(speechAttrs)

                    val daAvail = tts.isLanguageAvailable(danishLocale)
                    isDanishVoiceAvailable = daAvail >= TextToSpeech.LANG_AVAILABLE

                    val initialLocale = if (isDanishVoiceAvailable) danishLocale else englishLocale
                    val langResult = tts.setLanguage(initialLocale)
                    if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                        Log.w("DjTtsManager", "Target locale not available, falling back to default locale")
                        tts.language = Locale.getDefault()
                    }
                    tts.setSpeechRate(1.02f)
                    tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {}

                        override fun onDone(utteranceId: String?) {
                            utteranceId?.let { id ->
                                pendingUtterances.remove(id)?.let { cont ->
                                    if (cont.isActive) cont.resume(true)
                                }
                            }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            utteranceId?.let { id ->
                                pendingUtterances.remove(id)?.let { cont ->
                                    if (cont.isActive) cont.resume(false)
                                }
                            }
                        }

                        override fun onError(utteranceId: String?, errorCode: Int) {
                            utteranceId?.let { id ->
                                pendingUtterances.remove(id)?.let { cont ->
                                    if (cont.isActive) cont.resume(false)
                                }
                            }
                        }
                    })
                }
                initializedDeferred.complete(true)
            } else {
                Log.e("DjTtsManager", "TTS initialization failed with status: $status")
                initializedDeferred.complete(false)
            }
        }
    }

    override suspend fun speak(text: String, language: GuestLanguage, isManualTrigger: Boolean): Boolean = speakMutex.withLock {
        if (!isWifiLinked && !isManualTrigger) {
            Log.i("DjTtsManager", "Devices not linked over Wi-Fi — TTS speech suppressed.")
            return@withLock false
        }
        _lastSpokenText.value = text
        val ready = withTimeoutOrNull(3_000L) { initializedDeferred.await() } ?: false
        val tts = textToSpeech
        if (!ready || tts == null) {
            return@withLock false
        }

        // Switch TTS voice locale when Danish is requested and available on device
        val targetLocale = if (language == GuestLanguage.DANISH && isDanishVoiceAvailable) {
            danishLocale
        } else {
            englishLocale
        }
        val setRes = tts.setLanguage(targetLocale)
        if (setRes == TextToSpeech.LANG_MISSING_DATA || setRes == TextToSpeech.LANG_NOT_SUPPORTED) {
            tts.language = Locale.getDefault()
        }

        _isSpeaking.value = true
        try {
            val completed = withTimeoutOrNull(45_000L) {
                suspendCancellableCoroutine<Boolean> { continuation ->
                    val utteranceId = UUID.randomUUID().toString()
                    pendingUtterances[utteranceId] = continuation

                    continuation.invokeOnCancellation {
                        pendingUtterances.remove(utteranceId)
                        tts.stop()
                    }

                    val result = tts.speak(text, TextToSpeech.QUEUE_ADD, null, utteranceId)
                    if (result == TextToSpeech.ERROR) {
                        pendingUtterances.remove(utteranceId)
                        if (continuation.isActive) continuation.resume(false)
                    }
                }
            }
            completed ?: false
        } finally {
            _isSpeaking.value = false
        }
    }

    override suspend fun announceDinnerHourStart(
        hostName: String,
        partyTitle: String,
        durationMinutes: Int,
        language: GuestLanguage,
        isManualTrigger: Boolean
    ) {
        if (playVoiceClipCategory(VoiceClipCategory.DINNER_INTRO)) return
        val cleanHost = hostName.ifBlank { if (language == GuestLanguage.DANISH) "værten" else "your host" }
        val text = if (language == GuestLanguage.DANISH) {
            buildString {
                append("Velkommen alle sammen")
                if (partyTitle.isNotBlank()) {
                    append(" til $partyTitle")
                }
                append(" hos $cleanHost. ")
                append("Vi starter stille og roligt med hyggelig middagsmusik i de næste $durationMinutes minutter, så I kan slappe af, spise og nyde selskabet. ")
                append("Når middagen er færdig, skruer DJ-MS op for musikken og skyder den helt store fest i gang!")
            }
        } else {
            buildString {
                append("Welcome everyone")
                if (partyTitle.isNotBlank()) {
                    append(" to $partyTitle")
                }
                append(" hosted by $cleanHost. ")
                append("We are kicking things off with low, cozy dinner music for the next $durationMinutes minutes so everyone can chill, eat, and catch up. ")
                append("Once dinner hour wraps up, DJ-MS will turn up the volume and launch the greater party time!")
            }
        }
        speak(text, language, isManualTrigger)
    }

    override suspend fun announcePartyIntro(
        hostName: String,
        hostPhoneNumber: String,
        partyTitle: String,
        language: GuestLanguage,
        isManualTrigger: Boolean
    ) {
        if (playVoiceClipCategory(VoiceClipCategory.PARTY_INTRO)) return
        val cleanHost = hostName.ifBlank { if (language == GuestLanguage.DANISH) "værten" else "your host" }
        val cleanPhone = hostPhoneNumber.ifBlank { if (language == GuestLanguage.DANISH) "værtens nummer" else "the host's number" }
        val introText = if (language == GuestLanguage.DANISH) {
            buildString {
                append("Hva' så alle sammen? Det her er jeres DJ-MS, der taler på vegne af $cleanHost")
                if (partyTitle.isNotBlank()) {
                    append(" til $partyTitle")
                }
                append(". Send en SMS til $cleanPhone på dansk eller engelsk, så sætter jeg din sang i kø lige efter det nummer, der spiller på Spotify. ")
                append("Vil du også dele et par ord med vennerne? Bare skriv til mig, så dæmper jeg musikken indtil du er færdig og giver besked. ")
                append("Her er nøglekommandoerne: ")
                append("Skriv sangens titel eller både sang og kunstner for at sætte den i kø. ")
                append("Skriv TAL eller SPEAK for at dæmpe musikken mens du taler, og skriv FÆRDIG eller DONE når du er færdig. ")
                append("Skriv HILSEN eller SHOUTOUT efterfulgt af din besked for at få den læst højt. ")
                append("Skriv KØ eller HJÆLP når som helst. ")
                append("Lad os få sat gang i festen!")
            }
        } else {
            buildString {
                append("Sup, everyone? This is your DJ-MS speaking on behalf of $cleanHost")
                if (partyTitle.isNotBlank()) {
                    append(" for $partyTitle")
                }
                append(". Give a text to $cleanPhone in English or Danish, and I will put your song in line right after the currently playing music on Spotify. ")
                append("Wanna share a few words with your fellas too? Just text me, and I will ensure to fade the music until you're finished, and let me know. ")
                append("Here are your key commands: ")
                append("Text the song title or song and artist to queue a track. ")
                append("Text SPEAK or TAL to fade the music while you share a few words, and text DONE or FÆRDIG when you're finished. ")
                append("Text SHOUTOUT or HILSEN followed by your message to have me read it aloud. ")
                append("Text QUEUE or KØ to check what's up next, or HELP anytime. ")
                append("Let's get this party started!")
            }
        }
        speak(introText, language, isManualTrigger)
    }

    override suspend fun announceCommands(hostPhoneNumber: String, language: GuestLanguage, isManualTrigger: Boolean) {
        if (playVoiceClipCategory(VoiceClipCategory.COMMANDS_GUIDE)) return
        val cleanPhone = hostPhoneNumber.ifBlank { if (language == GuestLanguage.DANISH) "værten" else "the host" }
        val text = if (language == GuestLanguage.DANISH) {
            "Hurtig påmindelse fra DJ-MS! Skriv til $cleanPhone på dansk eller engelsk: " +
                "Skriv sangens titel eller både sang og kunstner for at sætte musik i kø. " +
                "TAL eller SPEAK for at dæmpe musikken mens du deler et par ord, og derefter FÆRDIG. " +
                "HILSEN eller SHOUTOUT plus din besked for en live annoncering. " +
                "Eller skriv KØ eller HJÆLP når som helst!"
        } else {
            "Quick reminder from DJ-MS! Text $cleanPhone in English or Danish: " +
                "Text the song title or song and artist to queue music. " +
                "SPEAK or TAL to fade the music while you share a few words, then DONE or FÆRDIG when finished. " +
                "SHOUTOUT or HILSEN plus your message for a live announcement. " +
                "Or text QUEUE or HELP anytime!"
        }
        speak(text, language, isManualTrigger)
    }

    override suspend fun announcePrePartyWelcome(
        partyTitle: String,
        hostPhoneNumber: String,
        language: GuestLanguage,
        isManualTrigger: Boolean
    ) {
        val cleanTitle = partyTitle.ifBlank { if (language == GuestLanguage.DANISH) "festen" else "the party" }
        val text = if (language == GuestLanguage.DANISH) {
            "Velkommen til $cleanTitle. Hvis du ikke har mit nummer, kan du stadig nå at angive dit navn, ønske til en sang med eller uden kunstnernavn på tabletten her, før den store fest - og ellers finder du en ledig plads og forplanter dig på. Hvis du kommer i bil, så husk at registrere din bil på iPad'en ved indgangen — så kan du holde på parkeringspladsen i 24 timer og bare slappe af! Du kan også tilføje drikkevarer til deling med hele fællesskabet, hvis du vil og har det med, før du sætter dig. Jeg takker fordi du kommer! Du kan altid se det praktiske i løbet af festen, indslag som ønsket af andre, når jeg åbner for festligheden."
        } else {
            "Welcome to $cleanTitle. If you don't have my number, you can still enter your name and song request with or without artist name on the tablet here before the big party - and otherwise find an open seat and make yourself comfortable. If you arrived by car, please remember to register your vehicle on the iPad at the entrance so you can park for 24 hours and just relax! You can also add drinks to share with the whole community if you want and brought any before sitting down. Thank you for coming! You can always see practical details during the party, entries requested by others, when the host opens the festivities."
        }
        speak(text, language, isManualTrigger)
    }

    override suspend fun announceGrandPartyOpening(
        language: GuestLanguage,
        isManualTrigger: Boolean
    ) {
        val text = if (language == GuestLanguage.DANISH) {
            "Mine damer og herrer, piger og drenge! Velkommen til aftenens helt store fest! Skru op for musikken, og lad os få festen i gang!"
        } else {
            "Ladies and gentlemen, boys and girls! Welcome to the grand party of the evening! Turn up the music and let's get this party started!"
        }
        speak(text, language, isManualTrigger)
    }

    override suspend fun announceSongQueued(
        guestName: String,
        trackTitle: String,
        trackArtist: String,
        language: GuestLanguage,
        isReturningGuest: Boolean,
        isManualTrigger: Boolean
    ) {
        if (language == GuestLanguage.DANISH && isDanishVoiceAvailable) {
            val text = if (isReturningGuest) {
                "Velkommen tilbage $guestName! Endnu et fedt ønske i Spotify-køen: $trackTitle af $trackArtist."
            } else {
                "Første ønske fra $guestName! På vej i Spotify-køen: $trackTitle af $trackArtist."
            }
            speak(text, GuestLanguage.DANISH, isManualTrigger)
        } else {
            val text = if (isReturningGuest) {
                "Welcome back $guestName! Back in the Spotify queue with $trackTitle by $trackArtist."
            } else {
                "Shoutout to $guestName on their first wish! Coming up in the Spotify queue: $trackTitle by $trackArtist."
            }
            speak(text, GuestLanguage.ENGLISH, isManualTrigger)
        }
    }

    override suspend fun announceLatestRequesters(
        requesters: List<String>,
        language: GuestLanguage,
        isManualTrigger: Boolean
    ) {
        if (requesters.isEmpty()) {
            val emptyText = if (language == GuestLanguage.DANISH && isDanishVoiceAvailable) {
                "Ingen ønsker endnu! Send en SMS med din yndlingssang så sætter jeg den på!"
            } else {
                "No wishes in yet! Text your favorite track to get the queue rolling!"
            }
            speak(emptyText, language, isManualTrigger)
            return
        }

        val joined = if (requesters.size == 1) {
            requesters.first()
        } else {
            val connector = if (language == GuestLanguage.DANISH) " og " else " and "
            requesters.dropLast(1).joinToString(", ") + connector + requesters.last()
        }

        val text = if (language == GuestLanguage.DANISH && isDanishVoiceAvailable) {
            "Stort shoutout over højtaleren til de seneste ønsker fra $joined! Tak for at holde stemningen i top!"
        } else {
            "Big shoutout over the speaker to our latest wishes coming in from $joined! Keep those requests rolling!"
        }
        speak(text, language, isManualTrigger)
    }

    override suspend fun announceLiveSpeechStart(guestName: String, language: GuestLanguage, isManualTrigger: Boolean) {
        if (playVoiceClipCategory(VoiceClipCategory.MIC_SPEECH_START)) return
        if (language == GuestLanguage.DANISH && isDanishVoiceAvailable) {
            speak("Hør lige her alle sammen! $guestName vil gerne dele et par ord. Jeg dæmper musikken nu. Skriv FÆRDIG når du er klar igen!", GuestLanguage.DANISH, isManualTrigger)
        } else {
            speak("Hold up, everyone! $guestName wants to share a few words with you all. Fading the music now. Text DONE when you're finished!", GuestLanguage.ENGLISH, isManualTrigger)
        }
    }

    override suspend fun announceLiveSpeechEnd(guestName: String, language: GuestLanguage, isManualTrigger: Boolean) {
        if (playVoiceClipCategory(VoiceClipCategory.MIC_SPEECH_END)) return
        if (language == GuestLanguage.DANISH && isDanishVoiceAvailable) {
            speak("Giv en hånd til $guestName! Så skruer vi op for musikken igen!", GuestLanguage.DANISH, isManualTrigger)
        } else {
            speak("Give it up for $guestName! Bringing the music right back up!", GuestLanguage.ENGLISH, isManualTrigger)
        }
    }

    override suspend fun announceShoutout(guestName: String, message: String, language: GuestLanguage, isManualTrigger: Boolean) {
        if (language == GuestLanguage.DANISH && isDanishVoiceAvailable) {
            speak("Hilsen fra $guestName: $message! Lad os holde festen i gang!", GuestLanguage.DANISH, isManualTrigger)
        } else {
            speak("Yo! Shoutout from $guestName: $message. Let's keep the energy high!", GuestLanguage.ENGLISH, isManualTrigger)
        }
    }

    override suspend fun announcePartyOutro(hostName: String, partyTitle: String, language: GuestLanguage, isManualTrigger: Boolean) {
        if (playVoiceClipCategory(VoiceClipCategory.PARTY_OUTRO)) return
        val cleanHost = hostName.ifBlank { if (language == GuestLanguage.DANISH) "værten" else "your host" }
        val text = if (language == GuestLanguage.DANISH) {
            "Det var alt for $partyTitle! Det har været DJ-MS på vegne af $cleanHost. Tak for en fed fest i aften!"
        } else {
            "That's a wrap for $partyTitle! This has been DJ-MS on behalf of $cleanHost. Thanks for partying with us tonight!"
        }
        speak(text, language, isManualTrigger)
    }

    override suspend fun announcePopularBeverageSpotlight(
        calloutText: String,
        language: GuestLanguage,
        isManualTrigger: Boolean
    ) {
        if (calloutText.isBlank()) return
        speak(calloutText, language, isManualTrigger)
    }

    override fun shutdown() {
        pendingUtterances.values.forEach { cont ->
            if (cont.isActive) cont.resume(false)
        }
        pendingUtterances.clear()
        textToSpeech?.stop()
        textToSpeech?.shutdown()
        textToSpeech = null
    }
}
