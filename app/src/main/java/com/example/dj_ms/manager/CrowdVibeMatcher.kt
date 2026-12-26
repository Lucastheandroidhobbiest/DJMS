package com.example.dj_ms.manager

/**
 * =============================================================================
 * 🏢 FILE ARCHITECTURE & PURPOSE: CrowdVibeMatcher.kt
 * =============================================================================
 * Role: Offline-First AI-Driven Crowd Vibe Matching & Transition Engine
 *
 * 🏬 APARTMENT COMPLEX VISUAL BREAKDOWN:
 * ├── 👑 PENTHOUSE (analyzeCrowdVibe): Computes live CrowdVibeSnapshot from party telemetry
 * ├── 🧠 3rd FLOOR (Mood & Energy Classifier): Maps Danish & international tracks to CrowdMood
 * ├── 🎛️ 2nd FLOOR (Transition Scorer): Scores BPM proximity, mood cohesion & repeat-wish boost
 * └── ⚓ BASEMENT (Curated Catalog): Offline-ready bilingual catalog across all 6 party moods
 * =============================================================================
 */

import com.example.dj_ms.model.CrowdMood
import com.example.dj_ms.model.CrowdVibeSnapshot
import com.example.dj_ms.model.EarlySongRequest
import com.example.dj_ms.model.GuestCommandType
import com.example.dj_ms.model.GuestMessage
import com.example.dj_ms.model.PartyPhase
import com.example.dj_ms.model.QueueTrack
import com.example.dj_ms.model.VibeTrackRecommendation
import com.example.dj_ms.model.VibeTrend
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

class CrowdVibeMatcher {

    private data class CatalogSeed(
        val id: String,
        val title: String,
        val artist: String,
        val mood: CrowdMood,
        val bpm: Int,
        val energy: Int,
        val isDanishFavorite: Boolean = false
    )

    private val curatedCatalog: List<CatalogSeed> = listOf(
        // Dinner Lounge & Acoustic
        CatalogSeed("vibe_norah", "Come Away With Me", "Norah Jones", CrowdMood.DINNER_LOUNGE, 82, 28),
        CatalogSeed("vibe_mayer", "Gravity", "John Mayer", CrowdMood.DINNER_LOUNGE, 88, 34),
        CatalogSeed("vibe_bridges", "Smooth Sailin'", "Leon Bridges", CrowdMood.DINNER_LOUNGE, 96, 44),
        CatalogSeed("vibe_gulddreng_acoustic", "Kom Tilbage Nu", "Danseorkestret", CrowdMood.DINNER_LOUNGE, 98, 46, isDanishFavorite = true),
        CatalogSeed("vibe_sade", "Smooth Operator", "Sade", CrowdMood.DINNER_LOUNGE, 100, 42),
        CatalogSeed("vibe_rasmus_lounge", "Øde Ø", "Rasmus Seebach", CrowdMood.DINNER_LOUNGE, 96, 48, isDanishFavorite = true),

        // Feel-Good Pop & Disco Groove
        CatalogSeed("vibe_get_lucky", "Get Lucky", "Daft Punk ft. Pharrell Williams", CrowdMood.WARM_UP_GROOVE, 116, 70),
        CatalogSeed("vibe_levitating", "Levitating", "Dua Lipa", CrowdMood.WARM_UP_GROOVE, 103, 74),
        CatalogSeed("vibe_dont_start_now", "Don't Start Now", "Dua Lipa", CrowdMood.WARM_UP_GROOVE, 124, 78),
        CatalogSeed("vibe_uptown_funk", "Uptown Funk", "Mark Ronson ft. Bruno Mars", CrowdMood.WARM_UP_GROOVE, 115, 80),
        CatalogSeed("vibe_espresso", "Espresso", "Sabrina Carpenter", CrowdMood.WARM_UP_GROOVE, 104, 68),
        CatalogSeed("vibe_flowers", "Flowers", "Miley Cyrus", CrowdMood.WARM_UP_GROOVE, 118, 66),
        CatalogSeed("vibe_as_it_was", "As It Was", "Harry Styles", CrowdMood.WARM_UP_GROOVE, 122, 68),
        CatalogSeed("vibe_odbjerg", "Føler Mig Selv 100", "Andreas Odbjerg", CrowdMood.WARM_UP_GROOVE, 118, 74, isDanishFavorite = true),
        CatalogSeed("vibe_drew", "45 Fahrenheit Girl", "Drew Sycamore", CrowdMood.WARM_UP_GROOVE, 116, 72, isDanishFavorite = true),

        // Sing-Along & Classics (Danish & International)
        CatalogSeed("vibe_papirsklip", "Papirsklip", "Kim Larsen", CrowdMood.SING_ALONG_CLASSIC, 114, 70, isDanishFavorite = true),
        CatalogSeed("vibe_midt_om_natten", "Midt Om Natten", "Kim Larsen", CrowdMood.SING_ALONG_CLASSIC, 122, 76, isDanishFavorite = true),
        CatalogSeed("vibe_malaga", "Malaga", "Thomas Helmig", CrowdMood.SING_ALONG_CLASSIC, 118, 76, isDanishFavorite = true),
        CatalogSeed("vibe_tobias_stor_mand", "Stor Mand", "Tobias Rahim & Andreas Odbjerg", CrowdMood.SING_ALONG_CLASSIC, 120, 82, isDanishFavorite = true),
        CatalogSeed("vibe_brightside", "Mr. Brightside", "The Killers", CrowdMood.SING_ALONG_CLASSIC, 124, 86),
        CatalogSeed("vibe_dancing_queen", "Dancing Queen", "ABBA", CrowdMood.SING_ALONG_CLASSIC, 101, 74),
        CatalogSeed("vibe_gimme_gimme", "Gimme! Gimme! Gimme!", "ABBA", CrowdMood.SING_ALONG_CLASSIC, 120, 82),
        CatalogSeed("vibe_seebach_natteravn", "Natteravn", "Rasmus Seebach", CrowdMood.SING_ALONG_CLASSIC, 122, 80, isDanishFavorite = true),
        CatalogSeed("vibe_cruel_summer", "Cruel Summer", "Taylor Swift", CrowdMood.SING_ALONG_CLASSIC, 120, 78),

        // Hip-Hop, R&B & Bounce
        CatalogSeed("vibe_yeah", "Yeah!", "Usher ft. Lil Jon & Ludacris", CrowdMood.HIP_HOP_RNB, 105, 86),
        CatalogSeed("vibe_24k_magic", "24K Magic", "Bruno Mars", CrowdMood.HIP_HOP_RNB, 107, 82),
        CatalogSeed("vibe_not_like_us", "Not Like Us", "Kendrick Lamar", CrowdMood.HIP_HOP_RNB, 101, 84),
        CatalogSeed("vibe_starboy", "Starboy", "The Weeknd ft. Daft Punk", CrowdMood.HIP_HOP_RNB, 93, 74),
        CatalogSeed("vibe_kidd", "Kysset Med Jamel", "Kidd", CrowdMood.HIP_HOP_RNB, 106, 78, isDanishFavorite = true),
        CatalogSeed("vibe_gilli", "C'est La Vie", "Gilli ft. MellemFingaMuzik", CrowdMood.HIP_HOP_RNB, 104, 80, isDanishFavorite = true),

        // Dancefloor & Club Peak
        CatalogSeed("vibe_levels", "Levels", "Avicii", CrowdMood.DANCEFLOOR_PEAK, 126, 94),
        CatalogSeed("vibe_wake_me_up", "Wake Me Up", "Avicii", CrowdMood.DANCEFLOOR_PEAK, 124, 88),
        CatalogSeed("vibe_one_more_time", "One More Time", "Daft Punk", CrowdMood.DANCEFLOOR_PEAK, 123, 92),
        CatalogSeed("vibe_titanium", "Titanium", "David Guetta ft. Sia", CrowdMood.DANCEFLOOR_PEAK, 126, 92),
        CatalogSeed("vibe_blinding_lights", "Blinding Lights", "The Weeknd", CrowdMood.DANCEFLOOR_PEAK, 128, 90),
        CatalogSeed("vibe_medina", "Kun For Mig", "Medina", CrowdMood.DANCEFLOOR_PEAK, 125, 88, isDanishFavorite = true),
        CatalogSeed("vibe_nik_jay", "Boing!", "Nik & Jay", CrowdMood.DANCEFLOOR_PEAK, 124, 90, isDanishFavorite = true),
        CatalogSeed("vibe_calvin", "Feel So Close", "Calvin Harris", CrowdMood.DANCEFLOOR_PEAK, 128, 93),

        // Late-Night Cool-Down & Closing
        CatalogSeed("vibe_closing_time", "Closing Time", "Semisonic", CrowdMood.COOL_DOWN_OUTRO, 92, 48),
        CatalogSeed("vibe_purple_rain", "Purple Rain", "Prince", CrowdMood.COOL_DOWN_OUTRO, 84, 44),
        CatalogSeed("vibe_wonderwall", "Wonderwall", "Oasis", CrowdMood.COOL_DOWN_OUTRO, 88, 52),
        CatalogSeed("vibe_om_lidt", "Om Lidt", "Kim Larsen", CrowdMood.COOL_DOWN_OUTRO, 82, 36, isDanishFavorite = true),
        CatalogSeed("vibe_let_it_be", "Let It Be", "The Beatles", CrowdMood.COOL_DOWN_OUTRO, 76, 38)
    )

    fun analyzeCrowdVibe(
        currentTrack: QueueTrack?,
        queue: List<QueueTrack>,
        messages: List<GuestMessage>,
        earlyRequests: List<EarlySongRequest> = emptyList(),
        partyPhase: PartyPhase? = null,
        maxRecommendations: Int = 3
    ): CrowdVibeSnapshot {
        val moodWeights = mutableMapOf<CrowdMood, Double>().withDefault { 0.0 }
        val artistCounts = mutableMapOf<String, Int>()
        val normalizedWishCounts = mutableMapOf<String, Int>()
        var danishSignals = 0.0
        var totalSignals = 0.0
        var weightedEnergySum = 0.0
        var weightedEnergyDenom = 0.0

        fun recordSignal(text: String, artistHint: String?, weight: Double) {
            val cleaned = text.trim()
            if (cleaned.isBlank()) return
            val classified = classifyMood(cleaned)
            moodWeights[classified] = moodWeights.getValue(classified) + weight
            weightedEnergySum += classified.targetEnergy * weight
            weightedEnergyDenom += weight
            totalSignals += weight

            if (isDanishArtistOrTitle(cleaned)) {
                danishSignals += weight
            }
            val artist = artistHint?.trim().orEmpty()
            if (artist.isNotBlank() && !artist.equals("Demo Playlist", ignoreCase = true)) {
                artistCounts[artist] = (artistCounts[artist] ?: 0) + 1
            }
        }

        // 1. Apply gentle phase prior so recommendations always match the moment in the evening
        when (partyPhase) {
            PartyPhase.DINNER_HOUR -> {
                moodWeights[CrowdMood.DINNER_LOUNGE] = moodWeights.getValue(CrowdMood.DINNER_LOUNGE) + 3.5
                moodWeights[CrowdMood.WARM_UP_GROOVE] = moodWeights.getValue(CrowdMood.WARM_UP_GROOVE) + 1.0
            }
            PartyPhase.WRAPPING_UP -> {
                moodWeights[CrowdMood.COOL_DOWN_OUTRO] = moodWeights.getValue(CrowdMood.COOL_DOWN_OUTRO) + 4.0
                moodWeights[CrowdMood.SING_ALONG_CLASSIC] = moodWeights.getValue(CrowdMood.SING_ALONG_CLASSIC) + 1.0
            }
            PartyPhase.PARTY_LIVE -> {
                moodWeights[CrowdMood.WARM_UP_GROOVE] = moodWeights.getValue(CrowdMood.WARM_UP_GROOVE) + 0.8
            }
            null -> {
                moodWeights[CrowdMood.WARM_UP_GROOVE] = moodWeights.getValue(CrowdMood.WARM_UP_GROOVE) + 1.2
            }
        }

        // 2. Analyze current track (strong anchor for smooth DJ transition)
        val currentTrackMood = currentTrack?.let { track ->
            val combined = "${track.title} ${track.artist}"
            recordSignal(combined, track.artist, weight = 2.4)
            classifyMood(combined)
        }
        val rawAnchorBpm = currentTrack?.let { estimateTrackBpm("${it.title} ${it.artist}") }
            ?: when (partyPhase) {
                PartyPhase.DINNER_HOUR -> CrowdMood.DINNER_LOUNGE.targetBpm
                PartyPhase.WRAPPING_UP -> CrowdMood.COOL_DOWN_OUTRO.targetBpm
                else -> CrowdMood.WARM_UP_GROOVE.targetBpm
            }
        val anchorBpm = when (partyPhase) {
            PartyPhase.DINNER_HOUR -> ((rawAnchorBpm * 0.35) + (CrowdMood.DINNER_LOUNGE.targetBpm * 0.65)).roundToInt()
            PartyPhase.WRAPPING_UP -> ((rawAnchorBpm * 0.30) + (CrowdMood.COOL_DOWN_OUTRO.targetBpm * 0.70)).roundToInt()
            else -> rawAnchorBpm
        }

        // 3. Analyze queued tracks
        queue.forEachIndexed { idx, track ->
            val recencyWeight = if (idx < 3) 1.6 else 1.1
            recordSignal("${track.title} ${track.artist}", track.artist, weight = recencyWeight)
        }

        // 4. Analyze early pre-party wishes
        earlyRequests.forEach { early ->
            val key = normalizeKey("${early.track.title} ${early.track.artist}")
            normalizedWishCounts[key] = (normalizedWishCounts[key] ?: 0) + 1
            recordSignal("${early.track.title} ${early.track.artist}", early.track.artist, weight = 1.4)
        }

        // 5. Analyze incoming song request messages (newest first -> higher weight, repeat wishes get hype boost!)
        val songMessages = messages.filter { it.command.type == GuestCommandType.SONG_REQUEST }
        songMessages.forEachIndexed { idx, msg ->
            val payload = msg.command.payload.ifBlank { msg.rawText }.trim()
            val key = normalizeKey(payload)
            if (key.isNotBlank()) {
                val previousCount = normalizedWishCounts[key] ?: 0
                normalizedWishCounts[key] = previousCount + 1
                val repeatBoost = if (previousCount >= 1) 1.5 else 0.0
                val recencyWeight = (1.8 - (idx * 0.12)).coerceAtLeast(0.7)
                recordSignal(payload, artistHint = null, weight = recencyWeight + repeatBoost)
            }
        }

        val repeatWishCount = normalizedWishCounts.values.sumOf { count -> (count - 1).coerceAtLeast(0) }
        val totalAnalyzedWishes = songMessages.size + earlyRequests.size

        val dominantMood = moodWeights.maxByOrNull { it.value }?.key ?: CrowdMood.WARM_UP_GROOVE
        val rawEnergy = if (weightedEnergyDenom > 0.0) {
            (weightedEnergySum / weightedEnergyDenom).roundToInt()
        } else {
            dominantMood.targetEnergy
        }
        val phaseAdjustedEnergy = when (partyPhase) {
            PartyPhase.DINNER_HOUR -> ((rawEnergy * 0.35) + (CrowdMood.DINNER_LOUNGE.targetEnergy * 0.65)).roundToInt()
            PartyPhase.WRAPPING_UP -> ((rawEnergy * 0.30) + (CrowdMood.COOL_DOWN_OUTRO.targetEnergy * 0.70)).roundToInt()
            else -> rawEnergy
        }
        val repeatHypeBonus = (repeatWishCount * 3).coerceAtMost(10)
        val computedEnergy = (phaseAdjustedEnergy + repeatHypeBonus).coerceIn(22, 98)

        val energyTrend = when {
            partyPhase == PartyPhase.WRAPPING_UP -> VibeTrend.COOLING
            partyPhase == PartyPhase.DINNER_HOUR -> VibeTrend.STEADY
            currentTrackMood != null && dominantMood.targetEnergy - currentTrackMood.targetEnergy >= 8 -> VibeTrend.RISING
            repeatWishCount >= 2 && computedEnergy >= 72 -> VibeTrend.RISING
            currentTrackMood != null && currentTrackMood.targetEnergy - dominantMood.targetEnergy >= 10 -> VibeTrend.COOLING
            else -> VibeTrend.STEADY
        }

        val danishAffinity = if (totalSignals > 0.0) danishSignals / totalSignals else 0.0

        // Exclude tracks already playing or queued so recommendations stay fresh
        val activeKeys = buildSet {
            currentTrack?.let { add(normalizeKey(it.title)) }
            queue.forEach { add(normalizeKey(it.title)) }
            earlyRequests.forEach { add(normalizeKey(it.track.title)) }
        }

        val scoredRecommendations = curatedCatalog
            .filter { seed -> normalizeKey(seed.title) !in activeKeys }
            .map { seed ->
                val moodScore = computeMoodCompatibility(seed.mood, dominantMood, partyPhase)
                val bpmDiff = abs(seed.bpm - anchorBpm)
                val bpmScore = (24 - (bpmDiff * 0.85)).coerceIn(0.0, 24.0)
                val energyDiff = abs(seed.energy - computedEnergy)
                val energyScore = (16 - (energyDiff * 0.35)).coerceIn(0.0, 16.0)
                val danishBonus = if (seed.isDanishFavorite && danishAffinity >= 0.22) 10.0
                else if (seed.isDanishFavorite && totalAnalyzedWishes == 0) 3.0
                else 0.0

                val finalScore = (moodScore + bpmScore + energyScore + danishBonus).roundToInt().coerceIn(58, 99)

                val (hintDa, hintEn) = buildTransitionHint(
                    seed = seed,
                    dominantMood = dominantMood,
                    bpmDiff = bpmDiff,
                    repeatWishCount = repeatWishCount,
                    partyPhase = partyPhase
                )

                VibeTrackRecommendation(
                    id = seed.id,
                    title = seed.title,
                    artist = seed.artist,
                    mood = seed.mood,
                    bpmEstimate = seed.bpm,
                    energyPercent = seed.energy,
                    matchScore = finalScore,
                    transitionHintDa = hintDa,
                    transitionHintEn = hintEn,
                    isDanishFavorite = seed.isDanishFavorite
                )
            }
            .sortedWith(
                compareByDescending<VibeTrackRecommendation> { it.matchScore }
                    .thenBy { abs(it.bpmEstimate - anchorBpm) }
            )
            .take(maxRecommendations)

        val topArtists = artistCounts.entries
            .sortedByDescending { it.value }
            .map { it.key }
            .take(3)

        val (headlineDa, headlineEn) = buildHeadline(dominantMood, partyPhase)
        val (summaryDa, summaryEn) = buildSummary(
            dominantMood = dominantMood,
            totalAnalyzedWishes = totalAnalyzedWishes,
            repeatWishCount = repeatWishCount,
            danishAffinity = danishAffinity,
            partyPhase = partyPhase
        )

        return CrowdVibeSnapshot(
            dominantMood = dominantMood,
            energyPercent = computedEnergy,
            energyTrend = energyTrend,
            headlineDa = headlineDa,
            headlineEn = headlineEn,
            summaryDa = summaryDa,
            summaryEn = summaryEn,
            topArtists = topArtists,
            repeatWishCount = repeatWishCount,
            totalAnalyzedWishes = totalAnalyzedWishes,
            recommendations = scoredRecommendations
        )
    }

    internal fun classifyMood(queryOrTrack: String): CrowdMood {
        val norm = queryOrTrack.lowercase(Locale.ROOT)
        return when {
            matchesAny(norm, DINNER_KEYWORDS) -> CrowdMood.DINNER_LOUNGE
            matchesAny(norm, OUTRO_KEYWORDS) -> CrowdMood.COOL_DOWN_OUTRO
            matchesAny(norm, DANCE_KEYWORDS) -> CrowdMood.DANCEFLOOR_PEAK
            matchesAny(norm, HIPHOP_KEYWORDS) -> CrowdMood.HIP_HOP_RNB
            matchesAny(norm, SINGALONG_KEYWORDS) -> CrowdMood.SING_ALONG_CLASSIC
            matchesAny(norm, GROOVE_KEYWORDS) -> CrowdMood.WARM_UP_GROOVE
            else -> CrowdMood.WARM_UP_GROOVE
        }
    }

    private fun estimateTrackBpm(trackText: String): Int {
        val norm = trackText.lowercase(Locale.ROOT)
        curatedCatalog.firstOrNull { seed ->
            norm.contains(seed.title.lowercase(Locale.ROOT))
        }?.let { return it.bpm }
        return classifyMood(trackText).targetBpm
    }

    private fun computeMoodCompatibility(
        candidate: CrowdMood,
        dominant: CrowdMood,
        partyPhase: PartyPhase?
    ): Double {
        if (partyPhase == PartyPhase.DINNER_HOUR) {
            return when (candidate) {
                CrowdMood.DINNER_LOUNGE -> 58.0
                CrowdMood.WARM_UP_GROOVE -> 44.0
                CrowdMood.COOL_DOWN_OUTRO -> 38.0
                else -> 16.0
            }
        }
        if (partyPhase == PartyPhase.WRAPPING_UP) {
            return when (candidate) {
                CrowdMood.COOL_DOWN_OUTRO -> 58.0
                CrowdMood.SING_ALONG_CLASSIC -> 44.0
                CrowdMood.DINNER_LOUNGE -> 40.0
                else -> 18.0
            }
        }
        if (candidate == dominant) return 58.0
        val neighborPairs = setOf(
            CrowdMood.WARM_UP_GROOVE to CrowdMood.DANCEFLOOR_PEAK,
            CrowdMood.WARM_UP_GROOVE to CrowdMood.SING_ALONG_CLASSIC,
            CrowdMood.SING_ALONG_CLASSIC to CrowdMood.DANCEFLOOR_PEAK,
            CrowdMood.HIP_HOP_RNB to CrowdMood.WARM_UP_GROOVE,
            CrowdMood.HIP_HOP_RNB to CrowdMood.DANCEFLOOR_PEAK,
            CrowdMood.DINNER_LOUNGE to CrowdMood.WARM_UP_GROOVE,
            CrowdMood.COOL_DOWN_OUTRO to CrowdMood.SING_ALONG_CLASSIC
        )
        val isNeighbor = (candidate to dominant) in neighborPairs || (dominant to candidate) in neighborPairs
        return if (isNeighbor) 42.0 else 24.0
    }

    private fun buildTransitionHint(
        seed: CatalogSeed,
        dominantMood: CrowdMood,
        bpmDiff: Int,
        repeatWishCount: Int,
        partyPhase: PartyPhase?
    ): Pair<String, String> {
        val smoothBpmDa = if (bpmDiff <= 6) "Tæt BPM-match (~${seed.bpm} BPM)" else "Blød overgang (~${seed.bpm} BPM)"
        val smoothBpmEn = if (bpmDiff <= 6) "Tight BPM match (~${seed.bpm} BPM)" else "Smooth transition (~${seed.bpm} BPM)"

        return when {
            partyPhase == PartyPhase.DINNER_HOUR ->
                "$smoothBpmDa • Rolig middagsstemning uden at overdøve snakken" to
                    "$smoothBpmEn • Relaxed dinner vibe that keeps conversation easy"
            partyPhase == PartyPhase.WRAPPING_UP ->
                "$smoothBpmDa • Varm afslutning der runder aftenen smukt af" to
                    "$smoothBpmEn • Warm closing vibe to wrap up the night smoothly"
            seed.isDanishFavorite && dominantMood == CrowdMood.SING_ALONG_CLASSIC ->
                "$smoothBpmDa • Dansk fællessang-hit der samler hele rummet" to
                    "$smoothBpmEn • Danish sing-along favorite that brings everyone together"
            repeatWishCount >= 1 && seed.mood == dominantMood ->
                "$smoothBpmDa • Matcher publikums gentagne favorit-vibe" to
                    "$smoothBpmEn • Rides the crowd's repeat-wish momentum"
            else ->
                "$smoothBpmDa • Passer direkte ind i ${seed.mood.labelDa.lowercase(Locale.ROOT)}" to
                    "$smoothBpmEn • Fits right into ${seed.mood.labelEn.lowercase(Locale.ROOT)}"
        }
    }

    private fun buildHeadline(mood: CrowdMood, phase: PartyPhase?): Pair<String, String> = when (phase) {
        PartyPhase.DINNER_HOUR ->
            "${CrowdMood.DINNER_LOUNGE.emoji} Middagsflow & Hygge" to "${CrowdMood.DINNER_LOUNGE.emoji} Dinner Groove & Warmth"
        PartyPhase.WRAPPING_UP ->
            "${CrowdMood.COOL_DOWN_OUTRO.emoji} Blød Fest-Afrunding" to "${CrowdMood.COOL_DOWN_OUTRO.emoji} Smooth Party Wrap-Up"
        else ->
            "${mood.emoji} ${mood.labelDa}" to "${mood.emoji} ${mood.labelEn}"
    }

    private fun buildSummary(
        dominantMood: CrowdMood,
        totalAnalyzedWishes: Int,
        repeatWishCount: Int,
        danishAffinity: Double,
        partyPhase: PartyPhase?
    ): Pair<String, String> {
        if (partyPhase == PartyPhase.DINNER_HOUR) {
            return "Middagen er i gang — forslagene holder tempoet behageligt indtil festen skydes i gang." to
                "Dinner hour is active — suggestions keep the tempo cozy until party kickoff."
        }
        if (partyPhase == PartyPhase.WRAPPING_UP) {
            return "Aftenen lakker mod enden — AI foreslår varme klassikere til en god afrunding." to
                "Wrapping up the night — AI picks warm classics for a memorable finale."
        }
        if (totalAnalyzedWishes == 0) {
            return "Klar med overgange ud fra det nuværende spor og festfasen. Opdateres live ved gæsteønsker." to
                "Suggesting smooth transitions from the active track & party phase. Adapts live to guest wishes."
        }
        val repeatNoteDa = if (repeatWishCount > 0) " inkl. $repeatWishCount gentagne ønsker" else ""
        val repeatNoteEn = if (repeatWishCount > 0) " incl. $repeatWishCount repeat wishes" else ""
        val dkNoteDa = if (danishAffinity >= 0.25) " med stærk dansk feststemning" else ""
        val dkNoteEn = if (danishAffinity >= 0.25) " with strong Danish party energy" else ""

        return "Baseret på $totalAnalyzedWishes gæsteønsker$repeatNoteDa — rummet hælder mod ${dominantMood.labelDa.lowercase(Locale.ROOT)}$dkNoteDa." to
            "Based on $totalAnalyzedWishes guest wishes$repeatNoteEn — the room leans toward ${dominantMood.labelEn.lowercase(Locale.ROOT)}$dkNoteEn."
    }

    private fun isDanishArtistOrTitle(text: String): Boolean {
        val norm = text.lowercase(Locale.ROOT)
        return matchesAny(norm, DANISH_MARKERS)
    }

    private fun normalizeKey(text: String): String =
        text.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9æøå]"), "")

    private fun matchesAny(text: String, keywords: List<String>): Boolean =
        keywords.any { text.contains(it) }

    companion object {
        private val DINNER_KEYWORDS = listOf(
            "norah jones", "john mayer", "leon bridges", "sade", "jazz", "acoustic", "akustisk",
            "lounge", "bossa", "chill", "dinner", "middag", "piano", "frank sinatra", "michael bublé",
            "danseorkestret", "øde ø", "mads langer"
        )
        private val OUTRO_KEYWORDS = listOf(
            "closing time", "semisonic", "purple rain", "wonderwall", "om lidt", "let it be",
            "goodnight", "godnat", "afslutning", "outro", "ballad", "slow dance", "fix you"
        )
        private val DANCE_KEYWORDS = listOf(
            "avicii", "levels", "wake me up", "david guetta", "titanium", "calvin harris",
            "one more time", "blinding lights", "medina", "kun for mig", "nik & jay", "nik og jay",
            "boing", "edm", "house", "techno", "club", "rave", "martin garrix", "tiesto", "kygo",
            "swedish house mafia", "kato", "italobrothers"
        )
        private val HIPHOP_KEYWORDS = listOf(
            "kendrick", "not like us", "usher", "yeah!", "lil jon", "drake", "snoop", "eminem",
            "50 cent", "kanye", "rihanna", "beyonce", "24k magic", "starboy", "hip hop", "hip-hop",
            "rap", "r&b", "rnb", "gilli", "kesi", "kidd", "benny jamz", "branco", "suspekt"
        )
        private val SINGALONG_KEYWORDS = listOf(
            "kim larsen", "papirsklip", "midt om natten", "thomas helmig", "malaga", "shu-bi-dua",
            "shubidua", "tv-2", "rasmus seebach", "natteravn", "tobias rahim", "stor mand",
            "abba", "dancing queen", "gimme", "queen", "bohemian", "mr. brightside", "killers",
            "taylor swift", "cruel summer", "bon jovi", "sweet caroline", "sing along", "fællessang",
            "gasolin", "john mogensen", "burhan g", "gnags"
        )
        private val GROOVE_KEYWORDS = listOf(
            "daft punk", "get lucky", "dua lipa", "levitating", "don't start now", "uptown funk",
            "bruno mars", "mark ronson", "sabrina carpenter", "espresso", "miley cyrus", "flowers",
            "harry styles", "as it was", "andreas odbjerg", "drew sycamore", "disco", "funk", "pop",
            "groove", "the weeknd", "pharrell", "justin timberlake"
        )
        private val DANISH_MARKERS = listOf(
            "kim larsen", "papirsklip", "midt om natten", "om lidt", "thomas helmig", "malaga",
            "rasmus seebach", "natteravn", "øde ø", "tobias rahim", "stor mand", "andreas odbjerg",
            "medina", "kun for mig", "nik & jay", "nik og jay", "shu-bi-dua", "shubidua", "tv-2",
            "gasolin", "burhan g", "gilli", "kesi", "kidd", "suspekt", "drew sycamore", "danseorkestret",
            "john mogensen", "mads langer", "kato", "æ", "ø", "å"
        )
    }
}
