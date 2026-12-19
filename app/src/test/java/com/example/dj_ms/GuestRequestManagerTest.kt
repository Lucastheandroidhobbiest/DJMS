package com.example.dj_ms

import com.example.dj_ms.model.GuestCommandType
import com.example.dj_ms.model.GuestLanguage
import com.example.dj_ms.sms.GuestRequestManager
import org.junit.Assert.assertEquals
import org.junit.Test

class GuestRequestManagerTest {

    private val manager = GuestRequestManager()

    @Test
    fun testParseHelpCommandEnglishAndDanish() {
        val en = manager.parseMessage("help")
        assertEquals(GuestCommandType.HELP, en.type)
        assertEquals(GuestLanguage.ENGLISH, en.language)

        val da = manager.parseMessage("HJÆLP")
        assertEquals(GuestCommandType.HELP, da.type)
        assertEquals(GuestLanguage.DANISH, da.language)
    }

    @Test
    fun testParseYesNoCommandsEnglishAndDanish() {
        assertEquals(GuestCommandType.YES, manager.parseMessage("YES").type)
        assertEquals(GuestCommandType.YES, manager.parseMessage("yep!").type)
        assertEquals(GuestCommandType.NO, manager.parseMessage("No").type)
        assertEquals(GuestCommandType.NO, manager.parseMessage("nope").type)

        val daYes = manager.parseMessage("JA!")
        assertEquals(GuestCommandType.YES, daYes.type)
        assertEquals(GuestLanguage.DANISH, daYes.language)

        val daNo = manager.parseMessage("nej tak")
        assertEquals(GuestCommandType.NO, daNo.type)
        assertEquals(GuestLanguage.DANISH, daNo.language)
    }

    @Test
    fun testParseSongRequestCommandsEnglishAndDanish() {
        val req = manager.parseMessage("request Blinding Lights")
        assertEquals(GuestCommandType.SONG_REQUEST, req.type)
        assertEquals("Blinding Lights", req.payload)
        assertEquals(GuestLanguage.ENGLISH, req.language)

        val play = manager.parseMessage("PLAY Uptown Funk")
        assertEquals(GuestCommandType.SONG_REQUEST, play.type)
        assertEquals("Uptown Funk", play.payload)

        val daSpil = manager.parseMessage("SPIL Kim Larsen Papirsklip")
        assertEquals(GuestCommandType.SONG_REQUEST, daSpil.type)
        assertEquals("Kim Larsen Papirsklip", daSpil.payload)
        assertEquals(GuestLanguage.DANISH, daSpil.language)

        val daOensk = manager.parseMessage("ønsk Blinding Lights")
        assertEquals(GuestCommandType.SONG_REQUEST, daOensk.type)
        assertEquals("Blinding Lights", daOensk.payload)
        assertEquals(GuestLanguage.DANISH, daOensk.language)
    }

    @Test
    fun testPoliteAndConversationalQuestionSongRequests() {
        val q1 = manager.parseMessage("Can you play Sweet Caroline?")
        assertEquals(GuestCommandType.SONG_REQUEST, q1.type)
        assertEquals("Sweet Caroline", q1.payload)

        val q2 = manager.parseMessage("Could you put on ABBA for us?")
        assertEquals(GuestCommandType.SONG_REQUEST, q2.type)
        assertEquals("ABBA", q2.payload)

        val q3 = manager.parseMessage("Play Kim Larsen?")
        assertEquals(GuestCommandType.SONG_REQUEST, q3.type)
        assertEquals("Kim Larsen", q3.payload)

        val daQ1 = manager.parseMessage("Kan du spille Papirsklip af Kim Larsen?")
        assertEquals(GuestCommandType.SONG_REQUEST, daQ1.type)
        assertEquals("Papirsklip af Kim Larsen", daQ1.payload)
        assertEquals(GuestLanguage.DANISH, daQ1.language)

        val daQ2 = manager.parseMessage("Må jeg ønske Dancing Queen?")
        assertEquals(GuestCommandType.SONG_REQUEST, daQ2.type)
        assertEquals("Dancing Queen", daQ2.payload)
    }

    @Test
    fun testParseSpeakAndDoneCommandsEnglishAndDanish() {
        assertEquals(GuestCommandType.SPEAK, manager.parseMessage("SPEAK").type)
        assertEquals(GuestCommandType.SPEAK, manager.parseMessage("mic").type)
        assertEquals(GuestCommandType.DONE_SPEAKING, manager.parseMessage("DONE").type)
        assertEquals(GuestCommandType.DONE_SPEAKING, manager.parseMessage("I'm done!").type)

        val daSpeak = manager.parseMessage("TAL")
        assertEquals(GuestCommandType.SPEAK, daSpeak.type)
        assertEquals(GuestLanguage.DANISH, daSpeak.language)

        val daDone = manager.parseMessage("jeg er færdig!")
        assertEquals(GuestCommandType.DONE_SPEAKING, daDone.type)
        assertEquals(GuestLanguage.DANISH, daDone.language)
    }

    @Test
    fun testParseShoutoutAndQueueCommandsEnglishAndDanish() {
        val shout = manager.parseMessage("shoutout Happy Birthday Alex!")
        assertEquals(GuestCommandType.SHOUTOUT, shout.type)
        assertEquals("Happy Birthday Alex!", shout.payload)

        val daShout = manager.parseMessage("HILSEN Skål alle sammen!")
        assertEquals(GuestCommandType.SHOUTOUT, daShout.type)
        assertEquals("Skål alle sammen!", daShout.payload)
        assertEquals(GuestLanguage.DANISH, daShout.language)

        assertEquals(GuestCommandType.QUEUE_STATUS, manager.parseMessage("queue").type)

        val daQueue = manager.parseMessage("køen")
        assertEquals(GuestCommandType.QUEUE_STATUS, daQueue.type)
        assertEquals(GuestLanguage.DANISH, daQueue.language)
    }

    @Test
    fun testSongNumberRequestParsesAsSongRequest() {
        val numReq = manager.parseMessage("1")
        assertEquals(GuestCommandType.SONG_REQUEST, numReq.type)
        assertEquals("1", numReq.payload)

        val nrReq = manager.parseMessage("nr 2")
        assertEquals(GuestCommandType.SONG_REQUEST, nrReq.type)
        assertEquals("nr 2", nrReq.payload)
    }

    @Test
    fun testPersonalAndRunningLateMessagesAreIgnoredAsPersonalMessage() {
        val enLate = manager.parseMessage("Sorry I'm running 15 min late, stuck in traffic!")
        assertEquals(GuestCommandType.PERSONAL_MESSAGE, enLate.type)
        assertEquals(GuestLanguage.ENGLISH, enLate.language)

        val daLate = manager.parseMessage("Undskyld jeg bliver lidt forsinket, bussen er forsinket")
        assertEquals(GuestCommandType.PERSONAL_MESSAGE, daLate.type)
        assertEquals(GuestLanguage.DANISH, daLate.language)

        val omw = manager.parseMessage("On my way! Where can I park?")
        assertEquals(GuestCommandType.PERSONAL_MESSAGE, omw.type)
    }

    @Test
    fun testMultiSuffixPoliteTrimming() {
        val req1 = manager.parseMessage("Can you play Sweet Caroline for us please?")
        assertEquals(GuestCommandType.SONG_REQUEST, req1.type)
        assertEquals("Sweet Caroline", req1.payload)

        val req2 = manager.parseMessage("Kan du spille Papirsklip tak gerne?")
        assertEquals(GuestCommandType.SONG_REQUEST, req2.type)
        assertEquals("Papirsklip", req2.payload)
        assertEquals(GuestLanguage.DANISH, req2.language)
    }

    @Test
    fun testPoliteShoutoutAndCommandParsing() {
        val daShout = manager.parseMessage("Hvad med en hilsen til Sarah?")
        assertEquals(GuestCommandType.SHOUTOUT, daShout.type)
        assertEquals("til Sarah", daShout.payload)
        assertEquals(GuestLanguage.DANISH, daShout.language)

        val enShout = manager.parseMessage("Can you play a shoutout for Alex?")
        assertEquals(GuestCommandType.SHOUTOUT, enShout.type)
        assertEquals("for Alex", enShout.payload)
        assertEquals(GuestLanguage.ENGLISH, enShout.language)
    }

    @Test
    fun testInterrogativeQuestionsNotMisclassifiedAsSongRequests() {
        val q1 = manager.parseMessage("Where is the DJ?")
        assertEquals(GuestCommandType.PERSONAL_MESSAGE, q1.type)

        val q2 = manager.parseMessage("What song is playing next?")
        assertEquals(GuestCommandType.PERSONAL_MESSAGE, q2.type)

        val q3 = manager.parseMessage("Hvornår slutter musikken?")
        assertEquals(GuestCommandType.PERSONAL_MESSAGE, q3.type)

        val song1 = manager.parseMessage("Sweet Caroline?")
        assertEquals(GuestCommandType.SONG_REQUEST, song1.type)
        assertEquals("Sweet Caroline", song1.payload)

        val song2 = manager.parseMessage("Play Dancing Queen?")
        assertEquals(GuestCommandType.SONG_REQUEST, song2.type)
        assertEquals("Dancing Queen", song2.payload)
    }
}
