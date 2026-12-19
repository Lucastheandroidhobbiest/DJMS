package com.example.dj_ms.sms

import com.example.dj_ms.model.GuestCommand
import com.example.dj_ms.model.GuestCommandType
import com.example.dj_ms.model.GuestLanguage
import java.util.Locale

class GuestRequestManager {

    companion object {
        // English command sets
        private val EN_HELP_WORDS = setOf("help", "info", "commands", "menu")
        private val EN_YES_WORDS = setOf("yes", "y", "yeah", "yep", "yup", "sure", "confirm")
        private val EN_NO_WORDS = setOf("no", "n", "nope", "nah", "cancel", "nevermind", "nevemind")
        private val EN_SPEAK_PHRASES = setOf(
            "speak", "mic", "talk", "toast", "speech", "fade",
            "share words", "few words", "wanna speak", "want to speak", "can i speak"
        )
        private val EN_DONE_PHRASES = setOf(
            "done", "finished", "finish", "im done", "i'm done", "resume", "unfade",
            "back to music", "all done", "over"
        )
        private val EN_QUEUE_PHRASES = setOf("queue", "upnext", "up next", "lineup", "now playing", "next")
        private val EN_SONG_PREFIXES = listOf("play ", "request ", "queue ", "add ", "song ", "put on ")
        private val EN_SHOUTOUT_PREFIXES = listOf("shoutout ", "shout out ", "shout ", "say ", "announce ")

        // Danish command sets
        private val DA_HELP_WORDS = setOf("hjælp", "hjaelp", "kommandoer")
        private val DA_YES_WORDS = setOf("ja", "jep", "jeps", "jo", "gerne", "selvfølgelig", "selvfoelgelig", "klart", "fint")
        private val DA_NO_WORDS = setOf("nej", "næ", "næh", "nae", "naeh", "annuller", "glem det", "nej tak")
        private val DA_SPEAK_PHRASES = setOf(
            "tal", "tale", "mikrofon", "mik", "sig noget", "sige noget",
            "et par ord", "dele et par ord", "skål", "skaal",
            "dæmp", "daemp", "dæmp musikken", "daemp musikken", "hold tale"
        )
        private val DA_DONE_PHRASES = setOf(
            "færdig", "faerdig", "jeg er færdig", "jeg er faerdig",
            "fortsæt", "fortsaet", "skru op", "musik igen", "tilbage til musikken", "slut"
        )
        private val DA_QUEUE_PHRASES = setOf(
            "kø", "køen", "koe", "koen", "næste", "naeste",
            "hvad spiller", "hvad er næste", "spilleliste"
        )
        private val DA_SONG_PREFIXES = listOf(
            "spil ", "afspil ", "sæt på ", "saet paa ", "sæt ",
            "ønske ", "oenske ", "ønsk ", "onsk ", "sang ", "tilføj ", "tilfoej ", "kø "
        )
        private val DA_SHOUTOUT_PREFIXES = listOf(
            "hilsen ", "hils ", "råb ", "raab ", "sig ", "annoncer "
        )

        // Language-neutral tokens that preserve the guest's remembered language
        private val NEUTRAL_YES_WORDS = setOf("ok", "okay")
        private val NEUTRAL_NO_WORDS = setOf("stop")
        private val NEUTRAL_HELP_WORDS = setOf("?")

        // Vocabulary hints to detect Danish free-form text
        private val DANISH_HINT_WORDS = setOf(
            "hej", "hejsa", "halløj", "hvad", "hvordan", "hvorfor", "kan", "vil", "jeg", "mig",
            "noget", "sang", "musik", "musikken", "fest", "godt", "ikke", "gerne", "hils", "hilsen",
            "skål", "tak", "venner", "ord", "sætte", "spille", "hjælp", "må", "min", "mit",
            "til", "med", "på", "er", "det", "her", "tillykke", "fødselsdag", "ønske", "ønsker",
            "lige", "lidt", "skru", "dæmp", "færdig", "næste", "kø", "køen"
        )
        private val ENGLISH_HINT_WORDS = setOf(
            "hey", "hello", "what", "how", "can", "could", "would", "please", "song", "music",
            "party", "track", "play", "put", "speak", "talk", "words", "shoutout", "thanks",
            "want", "wanna", "like", "next", "queue", "help", "done", "finished",
            "sorry", "late", "traffic", "coming", "arriving", "minutes", "way", "bring"
        )

        // Personal / excuse / "sorry I'm late" / logistics phrases that DJ-MS must ignore
        // so the host can reply personally instead of triggering DJ bot prompts!
        private val PERSONAL_LATE_PHRASES = listOf(
            // English late / excuse / arrival / logistics
            "sorry", "running late", "be late", "bit late", "little late", "i'm late", "im late",
            "late to", "late tonight", "on my way", "on our way", "omw", "stuck in traffic",
            "traffic", "delayed", "delay", "missed the bus", "missed the train", "bus is",
            "train is", "parking", "where to park", "can't make it", "cant make it",
            "won't make it", "wont make it", "not feeling well", "feeling sick", "came down with",
            "be there in", "be there soon", "arriving", "almost there", "just outside",
            "at the door", "let me in", "ring the bell", "locked out", "what's the address",
            "whats the address", "which floor", "where are you", "should i bring", "can i bring",
            "need anything", "pick anything up", "call me", "see you soon", "heading over",
            "leaving now", "minutes late", "mins late", "min late", "minutes away", "min away",
            "excuse me", "apologies", "held up", "got held up", "work ran late",
            // Danish late / excuse / arrival / logistics
            "undskyld", "beklager", "forsinket", "lidt sent", "kommer sent", "kommer senere",
            "kommer lidt", "på vej", "paa vej", "trafik", "kø på motorvejen", "bussen", "toget",
            "parkering", "hvor kan jeg parkere", "kan desværre ikke", "kan desvaerre ikke",
            "når det ikke", "naar det ikke", "bliver nødt til", "syg", "dårlig mave",
            "er der om", "kommer om", "står udenfor", "staar udenfor", "ved døren",
            "luk mig ind", "adresse", "hvor bor", "hvor er i", "skal jeg tage", "tage noget med",
            "mangler i noget", "ring til mig", "ses snart", "kører nu", "koerer nu",
            "minutter", "kvarter", "halv time", "halvtimes tid"
        )

        private val PERSONAL_SINGLE_WORDS = setOf(
            "sorry", "omw", "traffic", "delayed", "parking", "arriving", "sick",
            "undskyld", "beklager", "forsinket", "trafik", "parkering", "bussen", "toget", "syg", "adresse"
        )

        private val DJ_INTENT_HINT_WORDS = setOf(
            "song", "music", "track", "play", "queue", "dj", "spotify", "beat", "playlist",
            "speak", "talk", "mic", "say", "words", "toast", "speech", "shoutout", "announce",
            "sang", "musik", "musikken", "spil", "spille", "sætte", "saette", "kø", "køen",
            "tal", "tale", "sig", "sige", "ord", "hils", "hilsen", "råb", "annoncer", "ønske", "ønsk"
        )

        fun looksLikePersonalOrLateMessage(normalizedText: String): Boolean {
            if (normalizedText.isBlank()) return false
            if (PERSONAL_LATE_PHRASES.any { phrase -> normalizedText.contains(phrase) }) {
                return true
            }
            val words = normalizedText.split(Regex("[^a-zæøå0-9']+")).filter { it.isNotBlank() }
            return words.any { it in PERSONAL_SINGLE_WORDS }
        }

        fun looksLikeDjRelatedQuestion(normalizedText: String): Boolean {
            val words = normalizedText.lowercase(Locale.ROOT)
                .split(Regex("[^a-zæøå0-9']+"))
                .filter { it.isNotBlank() }
            return words.any { it in DJ_INTENT_HINT_WORDS }
        }
    }

    fun detectLanguage(rawText: String, fallback: GuestLanguage = GuestLanguage.ENGLISH): Pair<GuestLanguage, Boolean> {
        val lower = rawText.lowercase(Locale.ROOT)
        // Unique Danish characters are a strong immediate signal
        if (lower.any { it == 'æ' || it == 'ø' || it == 'å' }) {
            return GuestLanguage.DANISH to true
        }

        val words = lower.split(Regex("[^a-zæøå0-9']+")).filter { it.isNotBlank() }
        val daScore = words.count { it in DANISH_HINT_WORDS }
        val enScore = words.count { it in ENGLISH_HINT_WORDS }

        return when {
            daScore > enScore -> GuestLanguage.DANISH to true
            enScore > daScore -> GuestLanguage.ENGLISH to true
            else -> fallback to false
        }
    }

    fun parseMessage(rawText: String, fallbackLanguage: GuestLanguage = GuestLanguage.ENGLISH): GuestCommand {
        val trimmed = rawText.trim()
        val normalized = trimmed
            .lowercase(Locale.ROOT)
            .replace(Regex("[!.,?]+$"), "")
            .trim()

        if (trimmed == "?") {
            return GuestCommand(GuestCommandType.HELP, "Help requested", fallbackLanguage, isLanguageExplicit = false)
        }

        if (normalized.isEmpty()) {
            return GuestCommand(GuestCommandType.UNCLEAR, "", fallbackLanguage, isLanguageExplicit = false)
        }

        return when {
            // HELP
            normalized in DA_HELP_WORDS ->
                GuestCommand(GuestCommandType.HELP, "Help requested", GuestLanguage.DANISH, true)
            normalized in EN_HELP_WORDS ->
                GuestCommand(GuestCommandType.HELP, "Help requested", GuestLanguage.ENGLISH, true)
            normalized in NEUTRAL_HELP_WORDS ->
                GuestCommand(GuestCommandType.HELP, "Help requested", fallbackLanguage, false)

            // YES / NO
            normalized in DA_YES_WORDS ->
                GuestCommand(GuestCommandType.YES, "Ja", GuestLanguage.DANISH, true)
            normalized in EN_YES_WORDS ->
                GuestCommand(GuestCommandType.YES, "Yes", GuestLanguage.ENGLISH, true)
            normalized in NEUTRAL_YES_WORDS ->
                GuestCommand(GuestCommandType.YES, "OK", fallbackLanguage, false)

            normalized in DA_NO_WORDS ->
                GuestCommand(GuestCommandType.NO, "Nej", GuestLanguage.DANISH, true)
            normalized in EN_NO_WORDS ->
                GuestCommand(GuestCommandType.NO, "No", GuestLanguage.ENGLISH, true)
            normalized in NEUTRAL_NO_WORDS ->
                GuestCommand(GuestCommandType.NO, "Stop", fallbackLanguage, false)

            // DONE SPEAKING
            normalized in DA_DONE_PHRASES ->
                GuestCommand(GuestCommandType.DONE_SPEAKING, "Færdig", GuestLanguage.DANISH, true)
            normalized in EN_DONE_PHRASES ->
                GuestCommand(GuestCommandType.DONE_SPEAKING, "Done speaking", GuestLanguage.ENGLISH, true)

            // SPEAK / FADE MUSIC
            normalized in DA_SPEAK_PHRASES ->
                GuestCommand(GuestCommandType.SPEAK, "Vil gerne tale", GuestLanguage.DANISH, true)
            normalized in EN_SPEAK_PHRASES ->
                GuestCommand(GuestCommandType.SPEAK, "Requesting the mic", GuestLanguage.ENGLISH, true)

            // QUEUE STATUS
            normalized in DA_QUEUE_PHRASES ->
                GuestCommand(GuestCommandType.QUEUE_STATUS, "Kø-status", GuestLanguage.DANISH, true)
            normalized in EN_QUEUE_PHRASES ->
                GuestCommand(GuestCommandType.QUEUE_STATUS, "Queue status", GuestLanguage.ENGLISH, true)

            else -> {
                // Danish song request prefixes
                val daSongPrefix = DA_SONG_PREFIXES.firstOrNull { normalized.startsWith(it) }
                if (daSongPrefix != null) {
                    val payload = trimmed.drop(daSongPrefix.length).trim()
                    return if (payload.isNotEmpty()) {
                        GuestCommand(GuestCommandType.SONG_REQUEST, payload, GuestLanguage.DANISH, true)
                    } else {
                        GuestCommand(GuestCommandType.UNCLEAR, trimmed, GuestLanguage.DANISH, true)
                    }
                }

                // English song request prefixes
                val enSongPrefix = EN_SONG_PREFIXES.firstOrNull { normalized.startsWith(it) }
                if (enSongPrefix != null) {
                    val payload = trimmed.drop(enSongPrefix.length).trim()
                    return if (payload.isNotEmpty()) {
                        GuestCommand(GuestCommandType.SONG_REQUEST, payload, GuestLanguage.ENGLISH, true)
                    } else {
                        GuestCommand(GuestCommandType.UNCLEAR, trimmed, GuestLanguage.ENGLISH, true)
                    }
                }

                // Danish shoutout prefixes
                val daShoutPrefix = DA_SHOUTOUT_PREFIXES.firstOrNull { normalized.startsWith(it) }
                if (daShoutPrefix != null) {
                    val payload = trimmed.drop(daShoutPrefix.length).trim()
                    return if (payload.isNotEmpty()) {
                        GuestCommand(GuestCommandType.SHOUTOUT, payload, GuestLanguage.DANISH, true)
                    } else {
                        GuestCommand(GuestCommandType.UNCLEAR, trimmed, GuestLanguage.DANISH, true)
                    }
                }

                // Natural Danish birthday greeting -> direct shoutout!
                if (normalized.startsWith("tillykke ")) {
                    return GuestCommand(GuestCommandType.SHOUTOUT, trimmed, GuestLanguage.DANISH, true)
                }

                // English shoutout prefixes
                val enShoutPrefix = EN_SHOUTOUT_PREFIXES.firstOrNull { normalized.startsWith(it) }
                if (enShoutPrefix != null) {
                    val payload = trimmed.drop(enShoutPrefix.length).trim()
                    return if (payload.isNotEmpty()) {
                        GuestCommand(GuestCommandType.SHOUTOUT, payload, GuestLanguage.ENGLISH, true)
                    } else {
                        GuestCommand(GuestCommandType.UNCLEAR, trimmed, GuestLanguage.ENGLISH, true)
                    }
                }

                // Detect personal / "sorry I'm late" / logistics texts -> DJ-MS ignores them
                // and advises the host to reply personally!
                val (detectedLang, explicit) = detectLanguage(trimmed, fallbackLanguage)
                if (looksLikePersonalOrLateMessage(normalized)) {
                    return GuestCommand(GuestCommandType.PERSONAL_MESSAGE, trimmed, detectedLang, explicit)
                }

                // If message is a number (e.g. "1", "2", "3") or request number ("ønskenummer")
                if (trimmed.matches(Regex("^[0-9]+$")) || normalized.startsWith("nr ") || normalized.startsWith("nummer ")) {
                    return GuestCommand(GuestCommandType.SONG_REQUEST, trimmed, detectedLang, explicit)
                }

                // Unrecognized message -> detect language so DJ-MS can handle appropriately
                GuestCommand(GuestCommandType.UNCLEAR, trimmed, detectedLang, explicit)
            }
        }
    }
}
