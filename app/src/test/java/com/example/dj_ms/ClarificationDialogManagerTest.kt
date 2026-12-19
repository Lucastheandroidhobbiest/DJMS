package com.example.dj_ms

import com.example.dj_ms.audio.AudioFader
import com.example.dj_ms.audio.DjVoiceSpeaker
import com.example.dj_ms.manager.ClarificationDialogManager
import com.example.dj_ms.model.GuestLanguage
import com.example.dj_ms.model.RequestStatus
import com.example.dj_ms.sms.GuestRequestManager
import com.example.dj_ms.spotify.SpotifyQueueManager
import com.example.dj_ms.viewmodel.DjPartyViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakeVoiceSpeaker : DjVoiceSpeaker {
    private val _isSpeaking = MutableStateFlow(false)
    override val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _lastSpokenText = MutableStateFlow<String?>(null)
    override val lastSpokenText: StateFlow<String?> = _lastSpokenText.asStateFlow()

    val spokenHistory = mutableListOf<String>()

    override suspend fun speak(text: String, language: GuestLanguage): Boolean {
        _lastSpokenText.value = text
        spokenHistory.add(text)
        return true
    }

    override suspend fun announceDinnerHourStart(
        hostName: String,
        partyTitle: String,
        durationMinutes: Int,
        language: GuestLanguage
    ) {
        speak("Dinner hour for $hostName ($durationMinutes min)", language)
    }

    override suspend fun announcePartyIntro(
        hostName: String,
        hostPhoneNumber: String,
        partyTitle: String,
        language: GuestLanguage
    ) {
        speak("Intro for $hostName at $hostPhoneNumber", language)
    }

    override suspend fun announceCommands(hostPhoneNumber: String, language: GuestLanguage) {
        speak("Commands for $hostPhoneNumber", language)
    }

    override suspend fun announceSongQueued(
        guestName: String,
        trackTitle: String,
        trackArtist: String,
        language: GuestLanguage,
        isReturningGuest: Boolean
    ) {
        val tag = if (isReturningGuest) "Returning" else "First"
        speak("$tag: Queued $trackTitle by $trackArtist for $guestName", language)
    }

    override suspend fun announceLatestRequesters(
        requesters: List<String>,
        language: GuestLanguage
    ) {
        speak("Latest requesters: ${requesters.joinToString(", ")}", language)
    }

    override suspend fun announceLiveSpeechStart(guestName: String, language: GuestLanguage) {
        speak("Live speech start for $guestName", language)
    }

    override suspend fun announceLiveSpeechEnd(guestName: String, language: GuestLanguage) {
        speak("Live speech end for $guestName", language)
    }

    override suspend fun announceShoutout(guestName: String, message: String, language: GuestLanguage) {
        speak("Shoutout from $guestName: $message", language)
    }

    override suspend fun announcePartyOutro(hostName: String, partyTitle: String, language: GuestLanguage) {
        speak("Outro for $hostName", language)
    }

    override fun shutdown() {}
}

private class FakeAudioFader : AudioFader {
    private val reasons = mutableSetOf<String>()
    private val _isDucked = MutableStateFlow(false)
    override val isDucked: StateFlow<Boolean> = _isDucked.asStateFlow()

    override fun acquireDuck(reason: String) {
        reasons.add(reason)
        _isDucked.value = reasons.isNotEmpty()
    }

    override fun releaseDuck(reason: String) {
        reasons.remove(reason)
        _isDucked.value = reasons.isNotEmpty()
    }

    override fun releaseAll() {
        reasons.clear()
        _isDucked.value = false
    }
}

class ClarificationDialogManagerTest {

    @Test
    fun testExactSongRequestQueuesImmediately() = runTest {
        val speaker = FakeVoiceSpeaker()
        val fader = FakeAudioFader()
        val queueManager = SpotifyQueueManager()
        val parser = GuestRequestManager()
        val dialog = ClarificationDialogManager(speaker, fader, queueManager, this)

        val initialSize = queueManager.queue.value.size
        var lastReply = ""

        dialog.processIncomingMessage(
            senderPhone = "+15550001",
            guestName = "Sarah",
            rawText = "PLAY Uptown Funk",
            command = parser.parseMessage("PLAY Uptown Funk"),
            onSendSmsReply = { _, reply -> lastReply = reply }
        )

        assertEquals(initialSize + 1, queueManager.queue.value.size)
        assertTrue(lastReply.contains("Uptown Funk"))
        assertFalse(fader.isDucked.value)
        assertTrue(speaker.spokenHistory.any { it.contains("Uptown Funk") })
    }

    @Test
    fun testFuzzySongRequestTriggersYesNoConfirmation() = runTest {
        val speaker = FakeVoiceSpeaker()
        val fader = FakeAudioFader()
        val queueManager = SpotifyQueueManager()
        val parser = GuestRequestManager()
        val dialog = ClarificationDialogManager(speaker, fader, queueManager, this)

        val initialSize = queueManager.queue.value.size
        var lastReply = ""

        dialog.processIncomingMessage(
            senderPhone = "+15550002",
            guestName = "Mike",
            rawText = "PLAY Daft",
            command = parser.parseMessage("PLAY Daft"),
            onSendSmsReply = { _, reply -> lastReply = reply }
        )

        assertEquals(initialSize, queueManager.queue.value.size)
        assertTrue(lastReply.contains("Did you mean"))
        assertTrue(lastReply.contains("YES or NO"))
        assertEquals(RequestStatus.CLARIFYING, dialog.messages.value.first().status)

        dialog.processIncomingMessage(
            senderPhone = "+15550002",
            guestName = "Mike",
            rawText = "YES",
            command = parser.parseMessage("YES"),
            onSendSmsReply = { _, reply -> lastReply = reply }
        )

        assertEquals(initialSize + 1, queueManager.queue.value.size)
        assertEquals(RequestStatus.QUEUED, dialog.messages.value.first().status)
        assertTrue(lastReply.contains("Spotify queue"))
    }

    @Test
    fun testSpeakKeepsMusicFadedUntilDone() = runTest {
        val speaker = FakeVoiceSpeaker()
        val fader = FakeAudioFader()
        val queueManager = SpotifyQueueManager()
        val parser = GuestRequestManager()
        val dialog = ClarificationDialogManager(speaker, fader, queueManager, this)

        var lastReply = ""
        dialog.processIncomingMessage(
            senderPhone = "+15550003",
            guestName = "Elena",
            rawText = "SPEAK",
            command = parser.parseMessage("SPEAK"),
            onSendSmsReply = { _, reply -> lastReply = reply }
        )

        assertTrue(fader.isDucked.value)
        assertNotNull(dialog.activeSpeaker.value)
        assertEquals("Elena", dialog.activeSpeaker.value?.guestName)
        assertTrue(lastReply.contains("DONE"))

        dialog.processIncomingMessage(
            senderPhone = "+15550003",
            guestName = "Elena",
            rawText = "DONE",
            command = parser.parseMessage("DONE"),
            onSendSmsReply = { _, reply -> lastReply = reply }
        )

        assertFalse(fader.isDucked.value)
        assertNull(dialog.activeSpeaker.value)
        assertTrue(lastReply.contains("music right back up"))
    }

    @Test
    fun testUnclearTextRunsMultiStepYesNoFunnelToSpeakMode() = runTest {
        val speaker = FakeVoiceSpeaker()
        val fader = FakeAudioFader()
        val queueManager = SpotifyQueueManager()
        val parser = GuestRequestManager()
        val dialog = ClarificationDialogManager(speaker, fader, queueManager, this)

        var lastReply = ""
        dialog.processIncomingMessage(
            senderPhone = "+15550004",
            guestName = "Chris",
            rawText = "hey yo can I say something",
            command = parser.parseMessage("hey yo can I say something"),
            onSendSmsReply = { _, reply -> lastReply = reply }
        )
        assertTrue(lastReply.contains("request a song"))

        dialog.processIncomingMessage(
            senderPhone = "+15550004",
            guestName = "Chris",
            rawText = "NO",
            command = parser.parseMessage("NO"),
            onSendSmsReply = { _, reply -> lastReply = reply }
        )
        assertTrue(lastReply.contains("share a few words"))

        dialog.processIncomingMessage(
            senderPhone = "+15550004",
            guestName = "Chris",
            rawText = "YES",
            command = parser.parseMessage("YES"),
            onSendSmsReply = { _, reply -> lastReply = reply }
        )
        assertTrue(fader.isDucked.value)
        assertEquals("Chris", dialog.activeSpeaker.value?.guestName)
    }

    @Test
    fun testDanishAndEnglishGuestsReceiveRepliesInTheirOwnLanguage() = runTest {
        val speaker = FakeVoiceSpeaker()
        val fader = FakeAudioFader()
        val queueManager = SpotifyQueueManager()
        val parser = GuestRequestManager()
        val dialog = ClarificationDialogManager(speaker, fader, queueManager, this)

        val repliesByNumber = mutableMapOf<String, String>()

        // Danish guest sends an unclear Danish message -> gets Danish JA/NEJ reply
        val daPhone = "+4560560201"
        dialog.processIncomingMessage(
            senderPhone = daPhone,
            guestName = "Mads",
            rawText = "hej kan du sætte noget på?",
            command = parser.parseMessage("hej kan du sætte noget på?", dialog.getLanguageForSender(daPhone)),
            onSendSmsReply = { phone, reply -> repliesByNumber[phone] = reply }
        )
        assertTrue(repliesByNumber[daPhone]!!.contains("Ville du ønske en sang? Svar JA eller NEJ"))

        // English guest at the exact same time gets English reply
        val enPhone = "+4560560202"
        dialog.processIncomingMessage(
            senderPhone = enPhone,
            guestName = "Emma",
            rawText = "PLAY Uptown Funk",
            command = parser.parseMessage("PLAY Uptown Funk", dialog.getLanguageForSender(enPhone)),
            onSendSmsReply = { phone, reply -> repliesByNumber[phone] = reply }
        )
        assertTrue(repliesByNumber[enPhone]!!.contains("Added 'Uptown Funk'"))

        // Danish guest replies neutral "ok" -> remembered as Danish, asks for song title in Danish!
        dialog.processIncomingMessage(
            senderPhone = daPhone,
            guestName = "Mads",
            rawText = "ok",
            command = parser.parseMessage("ok", dialog.getLanguageForSender(daPhone)),
            onSendSmsReply = { phone, reply -> repliesByNumber[phone] = reply }
        )
        assertTrue(repliesByNumber[daPhone]!!.contains("Hvad hedder sangen"))

        // Danish guest sends English song name "Blinding Lights" -> queued and replied in Danish!
        dialog.processIncomingMessage(
            senderPhone = daPhone,
            guestName = "Mads",
            rawText = "Blinding Lights",
            command = parser.parseMessage("Blinding Lights", dialog.getLanguageForSender(daPhone)),
            onSendSmsReply = { phone, reply -> repliesByNumber[phone] = reply }
        )
        assertTrue(repliesByNumber[daPhone]!!.contains("Modtaget! Lagde 'Blinding Lights'"))
    }

    @Test
    fun testOvernightPartyDurationFormatting() {
        assertEquals("5h party window", DjPartyViewModel.formatDurationLabel("21:00", "02:00"))
        assertEquals("3h 30m party window", DjPartyViewModel.formatDurationLabel("19:30", "23:00"))
    }

    @Test
    fun testScheduledWindowDetection() {
        val lateNight = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, 23)
            set(java.util.Calendar.MINUTE, 30)
        }
        val afterMidnight = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, 1)
            set(java.util.Calendar.MINUTE, 15)
        }
        val afternoon = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, 15)
            set(java.util.Calendar.MINUTE, 0)
        }

        assertTrue(DjPartyViewModel.isTimeInWindow("21:00", "02:00", lateNight))
        assertTrue(DjPartyViewModel.isTimeInWindow("21:00", "02:00", afterMidnight))
        assertFalse(DjPartyViewModel.isTimeInWindow("21:00", "02:00", afternoon))
    }

    @Test
    fun testStartsCleanAndClearRequestHistoryWipesQueueAndLogs() = runTest {
        val speaker = FakeVoiceSpeaker()
        val fader = FakeAudioFader()
        val queueManager = SpotifyQueueManager()
        val parser = GuestRequestManager()
        val dialog = ClarificationDialogManager(speaker, fader, queueManager, this)

        // App starts completely clean with zero preloaded songs or message history
        assertTrue(queueManager.queue.value.isEmpty())
        assertNull(queueManager.currentTrack.value)
        assertTrue(dialog.messages.value.isEmpty())

        // Request a song during testing
        dialog.processIncomingMessage(
            senderPhone = "kiosk:tester",
            guestName = "Tester",
            rawText = "PLAY Uptown Funk",
            command = parser.parseMessage("PLAY Uptown Funk"),
            onSendSmsReply = { _, _ -> }
        )
        assertEquals(1, queueManager.queue.value.size)
        assertEquals(1, dialog.messages.value.size)

        // Clear request history -> both queue and message history are completely clean
        dialog.clearSession(clearMessageHistory = true)
        queueManager.clearRequestHistory(hideCurrentRemoteQueue = true)
        assertTrue(queueManager.queue.value.isEmpty())
        assertTrue(dialog.messages.value.isEmpty())
    }

    @Test
    fun testContactNamePersonalizationAndDjQueueMixing() = runTest {
        val speaker = FakeVoiceSpeaker()
        val fader = FakeAudioFader()
        val queueManager = SpotifyQueueManager()
        val parser = GuestRequestManager()
        val dialog = ClarificationDialogManager(speaker, fader, queueManager, this)

        var replyText = ""
        dialog.processIncomingMessage(
            senderPhone = "+4512345678",
            guestName = "Party Mads",
            rawText = "SPIL Uptown Funk",
            command = parser.parseMessage("SPIL Uptown Funk"),
            onSendSmsReply = { _, reply -> replyText = reply }
        )
        assertTrue(replyText.contains("Party Mads"))

        // Add two more tracks so guest DJ can reorder and drop straight into one
        queueManager.addTrackToQueue("Boogie Woogie", "Party Band", "Emil")
        queueManager.addTrackToQueue("Levels", "Avicii", "Sofie")
        assertEquals(3, queueManager.queue.value.size)

        // Move "Levels" (index 2) up to index 0
        queueManager.moveQueueTrack(2, 0)
        assertEquals("Levels", queueManager.queue.value.first().title)

        // Pick "Boogie Woogie" from the line and drop right into it
        val boogieId = queueManager.queue.value.first { it.title == "Boogie Woogie" }.id
        assertTrue(queueManager.playQueueTrackNow(boogieId))
        assertEquals("Boogie Woogie", queueManager.currentTrack.value?.title)
        assertEquals(2, queueManager.queue.value.size)
        assertEquals("Levels", queueManager.queue.value.first().title)
    }

    @Test
    fun testNewVsReturningGreetingsSpeakerCalloutsAndPartyRecap() = runTest {
        val speaker = FakeVoiceSpeaker()
        val fader = FakeAudioFader()
        val queueManager = SpotifyQueueManager()
        val parser = GuestRequestManager()
        val dialog = ClarificationDialogManager(speaker, fader, queueManager, this)

        val replies = mutableListOf<String>()

        // 1. First-time number with unknown contact name -> warm first-time greeting + spoken last 4 digits
        dialog.processIncomingMessage(
            senderPhone = "+4560560207",
            guestName = "Guest",
            rawText = "PLAY Uptown Funk",
            command = parser.parseMessage("PLAY Uptown Funk"),
            onSendSmsReply = { _, reply -> replies.add(reply) }
        )
        assertTrue(replies.last().contains("Welcome to the party"))
        assertTrue(speaker.spokenHistory.last().contains("0 2 0 7"))

        // 2. Same number texts a second time -> recognized as returning guest!
        dialog.processIncomingMessage(
            senderPhone = "+4560560207",
            guestName = "Guest",
            rawText = "PLAY Levels",
            command = parser.parseMessage("PLAY Levels"),
            onSendSmsReply = { _, reply -> replies.add(reply) }
        )
        assertTrue(replies.last().contains("Welcome back"))
        assertTrue(replies.last().contains("wish #2"))

        // 3. Danish contact sends a shoutout -> first-time Danish greeting + tracked in recap
        dialog.processIncomingMessage(
            senderPhone = "+4511223344",
            guestName = "Sofie",
            rawText = "HILSEN God jul venner!",
            command = parser.parseMessage("HILSEN God jul venner!"),
            onSendSmsReply = { _, reply -> replies.add(reply) }
        )
        assertTrue(replies.last().contains("Velkommen til festen, Sofie!"))

        // 4. Latest requesters for speaker callout include both latest senders
        val callouts = dialog.getLatestRequesterCallouts(5)
        assertEquals(2, callouts.size)
        assertEquals("Sofie", callouts[0])
        assertTrue(callouts[1].contains("0 2 0 7"))

        // 5. Event Recap captures soundtracks (including Dinner Hour), tracks, guests, shoutouts, and top requester
        val recap = dialog.buildPartyRecap(
            partyTitle = "Christmas Bash",
            hostName = "Lucas",
            startTimeLabel = "21:00",
            endTimeLabel = "02:00",
            dinnerSoundtrack = "Come Away With Me — Norah Jones",
            welcomeSoundtrack = "Levels — Avicii",
            wrapUpSoundtrack = "Closing Time — Semisonic"
        )
        assertEquals(2, recap.requestedTracks.size)
        assertEquals(2, recap.uniqueGuestsCount)
        assertEquals(3, recap.totalWishesCount)
        assertEquals(1, recap.shoutouts.size)
        assertEquals("Come Away With Me — Norah Jones", recap.dinnerSoundtrack)
        assertEquals("Levels — Avicii", recap.welcomeSoundtrack)
        assertEquals("Closing Time — Semisonic", recap.wrapUpSoundtrack)
        assertEquals(2, recap.topRequesterCount)
    }

    @Test
    fun testLateArrivalTextsAreIgnoredAndAdvisedToHostWhileEarlyRequestsKickOffParty() = runTest {
        val speaker = FakeVoiceSpeaker()
        val fader = FakeAudioFader()
        val queueManager = SpotifyQueueManager()
        val parser = GuestRequestManager()
        val dialog = ClarificationDialogManager(speaker, fader, queueManager, this)

        val sentSmsReplies = mutableListOf<Pair<String, String>>()

        // 1. Guest texts "Sorry I'm late" -> DJ-MS ignores (NO SMS reply, NO TTS) & advises host!
        dialog.processIncomingMessage(
            senderPhone = "+4599887766",
            guestName = "Jonas",
            rawText = "Sorry I'm running 15 min late!",
            command = parser.parseMessage("Sorry I'm running 15 min late!"),
            onSendSmsReply = { p, r -> sentSmsReplies.add(p to r) },
            isPrePartyOrDinner = true,
            isRealSms = true
        )
        assertTrue(sentSmsReplies.isNotEmpty())
        assertTrue(speaker.spokenHistory.isEmpty())
        assertEquals(1, dialog.hostReplyAdvisories.value.size)
        assertEquals("Jonas", dialog.hostReplyAdvisories.value.first().guestName)
        assertEquals(RequestStatus.HOST_REPLY_NEEDED, dialog.messages.value.first().status)

        // 2. Non-song question before party ("Should I bring extra chairs?") -> acknowledged & advised to host!
        dialog.processIncomingMessage(
            senderPhone = "+4511112222",
            guestName = "Freja",
            rawText = "Skal jeg tage ekstra stole med?",
            command = parser.parseMessage("Skal jeg tage ekstra stole med?"),
            onSendSmsReply = { p, r -> sentSmsReplies.add(p to r) },
            isPrePartyOrDinner = true,
            isRealSms = true
        )
        assertTrue(sentSmsReplies.isNotEmpty())
        assertEquals(2, dialog.hostReplyAdvisories.value.size)

        // 3. Early song requests BEFORE the greater party begins -> lined up silently (no loud TTS)!
        dialog.processIncomingMessage(
            senderPhone = "+4533334444",
            guestName = "Emil",
            rawText = "PLAY Uptown Funk",
            command = parser.parseMessage("PLAY Uptown Funk"),
            onSendSmsReply = { p, r -> sentSmsReplies.add(p to r) },
            isPrePartyOrDinner = true,
            isRealSms = true
        )
        dialog.processIncomingMessage(
            senderPhone = "+4555556666",
            guestName = "Sofie",
            rawText = "SPIL Levels",
            command = parser.parseMessage("SPIL Levels"),
            onSendSmsReply = { p, r -> sentSmsReplies.add(p to r) },
            isPrePartyOrDinner = true,
            isRealSms = true
        )
        assertEquals(2, dialog.earlyRequests.value.size)
        assertEquals(4, sentSmsReplies.size)
        assertTrue(speaker.spokenHistory.isEmpty())

        // 4. Greater Party Time begins -> early requests flush right into live playback & queue!
        val flushed = dialog.flushEarlyRequestsIntoLiveQueue(hasWelcomingSoundtrack = false)
        assertEquals(2, flushed)
        assertTrue(dialog.earlyRequests.value.isEmpty())
        assertEquals("Uptown Funk", queueManager.currentTrack.value?.title)
        assertEquals(1, queueManager.queue.value.size)
        assertEquals("Levels", queueManager.queue.value.first().title)

        // 5. Planned dinner start/end window helper formats cleanly
        assertEquals("18:30 – 20:30 (2h)", DjPartyViewModel.formatDinnerWindowLabel("18:30", "20:30"))
        assertEquals("19:00 – 20:30 (1h 30m)", DjPartyViewModel.formatDinnerWindowLabel("19:00", "20:30"))
    }

    @Test
    fun speechRequestWhenPartyWrappingUpSoonWarnsGuest() = runTest {
        val speaker = FakeVoiceSpeaker()
        val fader = FakeAudioFader()
        val queueManager = SpotifyQueueManager()
        val dialog = ClarificationDialogManager(speaker, fader, queueManager, this)
        val parser = GuestRequestManager()
        val replies = mutableListOf<Pair<String, String>>()

        dialog.processIncomingMessage(
            senderPhone = "+4577889900",
            guestName = "Sofie",
            rawText = "TAL",
            command = parser.parseMessage("TAL", GuestLanguage.DANISH),
            onSendSmsReply = { p, r -> replies.add(p to r) },
            partyEndsInMinutes = 10,
            isPartyWrappingUp = false
        )

        assertEquals(1, replies.size)
        assertTrue(
            "Reply should warn guest that party ends in ~10 min, got: ${replies.first().second}",
            replies.first().second.contains("10 min")
        )
        assertEquals("Sofie", dialog.activeSpeaker.value?.guestName)
    }
}
