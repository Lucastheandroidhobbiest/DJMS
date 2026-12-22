package com.example.dj_ms.sms

import com.example.dj_ms.model.GuestCommand
import com.example.dj_ms.model.GuestCommandType
import com.example.dj_ms.model.GuestLanguage
import java.util.Locale

object GuestNameHelper {
    fun generateFunNickname(baseName: String, existingGuests: List<String>): String {
        val cleanBase = baseName.substringBefore("(").trim()
        if (cleanBase.isBlank()) return "Party Gæst"

        val existingClean = existingGuests.map { it.substringBefore("(").trim().lowercase(Locale.ROOT) }
        if (cleanBase.lowercase(Locale.ROOT) !in existingClean) {
            return cleanBase
        }

        val funTemplates = listOf(
            "$cleanBase 2.0",
            "$cleanBase #2",
            "Den Vilde $cleanBase",
            "Kaptajn $cleanBase",
            "DJ $cleanBase",
            "Super $cleanBase",
            "Party $cleanBase",
            "Kong $cleanBase",
            "$cleanBase The Legend",
            "Mester $cleanBase",
            "Champ $cleanBase",
            "$cleanBase 3.0"
        )

        for (candidate in funTemplates) {
            if (candidate.lowercase(Locale.ROOT) !in existingClean) {
                return candidate
            }
        }

        var index = 2
        while ("${cleanBase}_$index".lowercase(Locale.ROOT) in existingClean || "$cleanBase #$index".lowercase(Locale.ROOT) in existingClean) {
            index++
        }
        return "$cleanBase #$index"
    }
}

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

        // Conversational & polite question prefixes that wrap song requests
        private val POLITE_QUESTION_PREFIXES = listOf(
            // English
            "can you play ", "could you play ", "can you put on ", "could you put on ",
            "can i request ", "could i request ", "can we get ", "could we get ",
            "can you queue ", "could you queue ", "can we hear ", "could we hear ",
            "would you play ", "would you put on ", "please play ", "please put on ",
            "can u play ", "could u play ", "wanna hear ", "want to hear ",
            "can i have ", "could i have ", "can we have ", "could we have ",
            // Danish
            "kan du spille ", "kan du afspille ", "kan du sætte ", "kan du saette ",
            "kan i spille ", "kan i afspille ", "kan vi få ", "kan vi faa ",
            "må jeg ønske ", "maa jeg oenske ", "må vi ønske ", "maa vi oenske ",
            "vil du spille ", "vil du afspille ", "vil du sætte ", "vil du saette ",
            "hvad med ", "spil gerne "
        )

        private val POLITE_QUESTION_SUFFIXES = listOf(
            " please", " for us", " for me", " thanks", " thx", " tak", " gerne", " takk"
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

        private val PERSONAL_LATE_PHRASES = listOf(
            "sorry", "running late", "be late", "bit late", "little late", "i'm late", "im late",
            "late to", "late tonight", "on my way", "on our way", "omw", "stuck in traffic",
            "traffic", "delayed", "delay", "missed the bus", "missed the train",
            "undskyld", "beklager", "forsinket", "lidt sent", "kommer sent", "kommer senere",
            "på vej", "paa vej", "kø på motorvejen"
        )

        private val QUESTION_WORDS = setOf(
            "skal", "hvor", "hvad", "hvornår", "hvorfor", "hvem", "hvilken", "hvilke",
            "should", "where", "what", "who", "when", "why", "how"
        )

        private val PERSONAL_SINGLE_WORDS = setOf(
            "sorry", "omw", "delayed", "arriving", "sick",
            "undskyld", "beklager", "forsinket", "parkering", "syg"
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

        fun looksLikeQuestionOrLogistics(normalizedText: String): Boolean {
            val words = normalizedText.split(Regex("[^a-zæøå0-9']+")).filter { it.isNotBlank() }
            return words.any { it in QUESTION_WORDS } || normalizedText.endsWith("?")
        }

        fun looksLikeDjRelatedQuestion(normalizedText: String): Boolean {
            val words = normalizedText.lowercase(Locale.ROOT)
                .split(Regex("[^a-zæøå0-9']+"))
                .filter { it.isNotBlank() }
            return words.any { it in DJ_INTENT_HINT_WORDS }
        }

        private fun cleanPolitePayload(rawPayload: String): String {
            var text = rawPayload.trim().replace(Regex("[!.,?]+$"), "").trim()
            var changed = true
            while (changed) {
                changed = false
                val lower = text.lowercase(Locale.ROOT)
                for (suffix in POLITE_QUESTION_SUFFIXES) {
                    if (lower.endsWith(suffix)) {
                        text = text.dropLast(suffix.length).trim()
                        changed = true
                        break
                    }
                }
            }
            return text.replace(Regex("[!.,?]+$"), "").trim()
        }
    }

    fun detectLanguage(rawText: String, fallback: GuestLanguage = GuestLanguage.ENGLISH): Pair<GuestLanguage, Boolean> {
        val lower = rawText.lowercase(Locale.ROOT)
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

        val (detectedLang, explicit) = detectLanguage(trimmed, fallbackLanguage)

        // Check if message starts with a polite question wrapper (e.g. "Can you play Sweet Caroline?")
        val politePrefix = POLITE_QUESTION_PREFIXES.firstOrNull { normalized.startsWith(it) }
        if (politePrefix != null) {
            val rawPayload = trimmed.drop(politePrefix.length)
            val cleaned = cleanPolitePayload(rawPayload)
            if (cleaned.isNotBlank()) {
                val candidateText = cleaned.replace(Regex("^(a|an|en|et)\\s+", RegexOption.IGNORE_CASE), "").trim()
                val parsedCandidate = parseMessage(candidateText, fallbackLanguage = detectedLang)
                if (parsedCandidate.type in setOf(GuestCommandType.SHOUTOUT, GuestCommandType.SPEAK, GuestCommandType.DONE_SPEAKING, GuestCommandType.QUEUE_STATUS, GuestCommandType.HELP)) {
                    return parsedCandidate
                }
                return GuestCommand(GuestCommandType.SONG_REQUEST, cleaned, detectedLang, explicit)
            }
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
            normalized == "done" || normalized == "finished" || normalized == "im done" || normalized == "i'm done" || normalized == "all done" ->
                GuestCommand(GuestCommandType.DONE_SPEAKING, "Done speaking", GuestLanguage.ENGLISH, true)
            normalized == "færdig" || normalized == "faerdig" || normalized == "jeg er færdig" || normalized == "jeg er faerdig" ->
                GuestCommand(GuestCommandType.DONE_SPEAKING, "Færdig", GuestLanguage.DANISH, true)

            // SPEAK / FADE MUSIC
            normalized in DA_SPEAK_PHRASES ->
                GuestCommand(GuestCommandType.SPEAK, "Vil gerne tale", GuestLanguage.DANISH, true)
            normalized in EN_SPEAK_PHRASES ->
                GuestCommand(GuestCommandType.SPEAK, "Requesting the mic", GuestLanguage.ENGLISH, true)
            normalized.contains("speech") || normalized.contains("talk") || normalized.contains("speak") ||
                normalized.contains("mic") || normalized.contains("toast") ->
                GuestCommand(GuestCommandType.SPEAK, "Requesting the mic", GuestLanguage.ENGLISH, true)
            normalized.contains("tale") || normalized.contains("mikrofon") || normalized.contains("dæmp") || normalized.contains("daemp") ->
                GuestCommand(GuestCommandType.SPEAK, "Vil gerne tale", GuestLanguage.DANISH, true)

            // QUEUE STATUS
            normalized in DA_QUEUE_PHRASES ->
                GuestCommand(GuestCommandType.QUEUE_STATUS, "Kø-status", GuestLanguage.DANISH, true)
            normalized in EN_QUEUE_PHRASES ->
                GuestCommand(GuestCommandType.QUEUE_STATUS, "Queue status", GuestLanguage.ENGLISH, true)

            else -> {
                // Danish song request prefixes
                val daSongPrefix = DA_SONG_PREFIXES.firstOrNull { normalized.startsWith(it) }
                if (daSongPrefix != null) {
                    val rawPayload = trimmed.drop(daSongPrefix.length)
                    val payload = cleanPolitePayload(rawPayload)
                    return if (payload.isNotEmpty()) {
                        GuestCommand(GuestCommandType.SONG_REQUEST, payload, GuestLanguage.DANISH, true)
                    } else {
                        GuestCommand(GuestCommandType.UNCLEAR, trimmed, GuestLanguage.DANISH, true)
                    }
                }

                // English song request prefixes
                val enSongPrefix = EN_SONG_PREFIXES.firstOrNull { normalized.startsWith(it) }
                if (enSongPrefix != null) {
                    val rawPayload = trimmed.drop(enSongPrefix.length)
                    val payload = cleanPolitePayload(rawPayload)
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

                // Detect personal / late texts -> ignore & advise host
                if (looksLikePersonalOrLateMessage(normalized)) {
                    return GuestCommand(GuestCommandType.PERSONAL_MESSAGE, trimmed, detectedLang, explicit)
                }

                // Questions or logistics -> check if it's a song request ending with '?' (e.g. "Play Sweet Caroline?")
                if (looksLikeQuestionOrLogistics(normalized)) {
                    val words = normalized.split(Regex("[^a-zæøå0-9']+")).filter { it.isNotBlank() }
                    val hasInterrogative = words.any { it in QUESTION_WORDS }
                    if (!hasInterrogative && looksLikeDjRelatedQuestion(normalized)) {
                        val cleaned = cleanPolitePayload(trimmed)
                        if (cleaned.isNotBlank()) {
                            return GuestCommand(GuestCommandType.SONG_REQUEST, cleaned, detectedLang, explicit)
                        }
                    }
                    return GuestCommand(GuestCommandType.PERSONAL_MESSAGE, trimmed, detectedLang, explicit)
                }

                // General free-form text without prefix (song titles, artist names like "Kim Larsen", "Uptown Funk") -> direct SONG_REQUEST!
                GuestCommand(GuestCommandType.SONG_REQUEST, cleanPolitePayload(trimmed), detectedLang, explicit)
            }
        }
    }
}
