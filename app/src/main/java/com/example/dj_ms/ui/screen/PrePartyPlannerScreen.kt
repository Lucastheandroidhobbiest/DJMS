package com.example.dj_ms.ui.screen

/**
 * =============================================================================
 * 🏢 FILE ARCHITECTURE & PURPOSE: PrePartyPlannerScreen.kt
 * =============================================================================
 * Role: Pre-Party Master Planner Hub
 * 
 * 🏬 APARTMENT COMPLEX VISUAL BREAKDOWN:
 * ├── 👑 PENTHOUSE (Top Bar): Planner title, Save & Ready button, Back navigation
 * ├── 🗓️ 3rd FLOOR (Schedule & Playlists): Event start/end, Dinner playlist, Outro track
 * ├── 🍽️ 2nd FLOOR (Menu & Speeches): Culinary menu, Scheduled speeches, Toilet guidance
 * ├── 🎨 1st FLOOR (Billboard Theme): Visual preset selector & Host recorded voice prompts
 * └── ⚓ BASEMENT (Data Binding): Save settings callbacks & StateFlow updates
 * =============================================================================
 */

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dj_ms.model.GuestLanguage
import com.example.dj_ms.model.HostSettings
import com.example.dj_ms.ui.screen.BillboardThemePreset
import com.example.dj_ms.ui.strings.djStrings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrePartyPlannerScreen(
    hostSettings: HostSettings,
    onUpdateSettings: (HostSettings) -> Unit,
    onNavigateBackToHome: () -> Unit,
    modifier: Modifier = Modifier,
    appLanguage: GuestLanguage = GuestLanguage.ENGLISH,
    onOpenGuestList: () -> Unit = {}
) {
    val isDanish = appLanguage == GuestLanguage.DANISH
    val s = remember(appLanguage) { djStrings(appLanguage) }
    val scrollState = rememberScrollState()

    var draftTitle by remember(hostSettings.partyTitle) { mutableStateOf(hostSettings.partyTitle) }
    var draftHostName by remember(hostSettings.hostName) { mutableStateOf(hostSettings.hostName) }
    var draftPhone by remember(hostSettings.hostPhoneNumber) { mutableStateOf(hostSettings.hostPhoneNumber) }
    var draftStartTime by remember(hostSettings.startTime) { mutableStateOf(hostSettings.startTime) }
    var draftEndTime by remember(hostSettings.endTime) { mutableStateOf(hostSettings.endTime) }

    var draftDinnerEnabled by remember(hostSettings.dinnerEnabled) { mutableStateOf(hostSettings.dinnerEnabled) }
    var draftDinnerStart by remember(hostSettings.dinnerStartTime) { mutableStateOf(hostSettings.dinnerStartTime) }
    var draftDinnerEnd by remember(hostSettings.dinnerEndTime) { mutableStateOf(hostSettings.dinnerEndTime) }

    var draftWelcomeTrack by remember(hostSettings.welcomeTrackQuery) { mutableStateOf(hostSettings.welcomeTrackQuery) }
    var draftDinnerTrack by remember(hostSettings.dinnerTrackQuery) { mutableStateOf(hostSettings.dinnerTrackQuery) }
    var draftWrapUpTrack by remember(hostSettings.wrapUpTrackQuery) { mutableStateOf(hostSettings.wrapUpTrackQuery) }

    var draftMenu by remember(hostSettings.tonightMenu) { mutableStateOf(hostSettings.tonightMenu) }
    var draftSpeeches by remember(hostSettings.scheduledSpeeches) { mutableStateOf(hostSettings.scheduledSpeeches) }
    var draftVoiceOverride by remember(hostSettings.useRecordedVoiceOverride) { mutableStateOf(hostSettings.useRecordedVoiceOverride) }
    var draftSelectedTheme by remember(hostSettings.billboardTheme) { mutableStateOf(hostSettings.billboardTheme) }
    var draftVenueRules by remember(hostSettings.venueRulesAndGuidance) { mutableStateOf(hostSettings.venueRulesAndGuidance) }

    fun saveChanges() {
        onUpdateSettings(
            hostSettings.copy(
                partyTitle = draftTitle,
                hostName = draftHostName,
                hostPhoneNumber = draftPhone,
                startTime = draftStartTime,
                endTime = draftEndTime,
                dinnerEnabled = draftDinnerEnabled,
                dinnerStartTime = draftDinnerStart,
                dinnerEndTime = draftDinnerEnd,
                welcomeTrackQuery = draftWelcomeTrack,
                dinnerTrackQuery = draftDinnerTrack,
                wrapUpTrackQuery = draftWrapUpTrack,
                tonightMenu = draftMenu,
                scheduledSpeeches = draftSpeeches,
                useRecordedVoiceOverride = draftVoiceOverride,
                billboardTheme = draftSelectedTheme,
                venueRulesAndGuidance = draftVenueRules,
                isPrePartyPreparationComplete = true
            )
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isDanish) "Planlæg Før-Fest Event" else "Plan Pre-Party Event",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                },
                navigationIcon = {
                    IconButton(onClick = {
                        saveChanges()
                        onNavigateBackToHome()
                    }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = if (isDanish) "Tilbage til Hjem" else "Back to Home"
                        )
                    }
                },
                actions = {
                    IconButton(onClick = {
                        saveChanges()
                        onNavigateBackToHome()
                    }) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = if (isDanish) "Gem & Klar" else "Save & Ready",
                            tint = Color(0xFF1DB954)
                        )
                    }
                }
            )
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Header Banner
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(46.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.EventAvailable,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isDanish) "Før-Fest Master Planlægger" else "Pre-Party Master Planner",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (isDanish)
                                "Forbered tidsplan, middagsmusik, taler, værtens stemme og billboard visual tema før feststart."
                            else
                                "Prepare schedule, dinner soundtracks, speeches, host voice prompts & billboard visual theme before party start.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            // Section 1: Schedule & Basic Info
            Card(
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isDanish) "1. Event Tidsplan & Vært-Info" else "1. Event Schedule & Host Info",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }

                    OutlinedTextField(
                        value = draftTitle,
                        onValueChange = { draftTitle = it },
                        label = { Text(if (isDanish) "Fest-Titel / Event Navn" else "Party Title / Event Name") },
                        leadingIcon = { Icon(Icons.Rounded.Celebration, contentDescription = null) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = draftHostName,
                            onValueChange = { draftHostName = it },
                            label = { Text(if (isDanish) "Værtens Navn" else "Host Name") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = draftPhone,
                            onValueChange = { draftPhone = it },
                            label = { Text(if (isDanish) "Værtens Tlf.nr." else "Host Phone Number") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = draftStartTime,
                            onValueChange = { draftStartTime = it },
                            label = { Text(if (isDanish) "Starttidspunkt (f.eks. 21:00)" else "Start Time (e.g. 21:00)") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = draftEndTime,
                            onValueChange = { draftEndTime = it },
                            label = { Text(if (isDanish) "Sluttidspunkt (f.eks. 02:00)" else "End Time (e.g. 02:00)") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = if (isDanish) "Middagstimer / Før-Fest Session" else "Dinner Hour / Pre-Party Session",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                            )
                            Text(
                                text = if (isDanish) "Afspiller middagsmusik og samler tidlige ønsker" else "Plays dinner playlist & collects early wishes",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = draftDinnerEnabled,
                            onCheckedChange = { draftDinnerEnabled = it }
                        )
                    }

                    AnimatedVisibility(visible = draftDinnerEnabled) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedTextField(
                                value = draftDinnerStart,
                                onValueChange = { draftDinnerStart = it },
                                label = { Text(if (isDanish) "Middagsstart (f.eks. 18:30)" else "Dinner Start (e.g. 18:30)") },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = draftDinnerEnd,
                                onValueChange = { draftDinnerEnd = it },
                                label = { Text(if (isDanish) "Middagsafslutning (f.eks. 20:30)" else "Dinner End (e.g. 20:30)") },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                        }
                    }
                }
            }

            // Section 2: Soundtracks & Playlists
            Card(
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.LibraryMusic,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isDanish) "2. Afspilningslister & Musik-Søgninger" else "2. Playlists & Soundtrack Queries",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }

                    OutlinedTextField(
                        value = draftWelcomeTrack,
                        onValueChange = { draftWelcomeTrack = it },
                        label = { Text(if (isDanish) "Velkomst-Soundtrack / Åbningsnummer" else "Welcome Soundtrack / Opening Track") },
                        placeholder = { Text("e.g. Daft Punk - One More Time") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = draftDinnerTrack,
                        onValueChange = { draftDinnerTrack = it },
                        label = { Text(if (isDanish) "Middags-Afspilningsliste / Lounge-Søgning" else "Dinner Playlist / Lounge Query") },
                        placeholder = { Text("e.g. Norah Jones - Come Away With Me") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = draftWrapUpTrack,
                        onValueChange = { draftWrapUpTrack = it },
                        label = { Text(if (isDanish) "Afslutnings-Soundtrack / Outro" else "Party Wrap-up / Outro Soundtrack") },
                        placeholder = { Text("e.g. Semisonic - Closing Time") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
            }

            // Section 3: Menu & Speeches
            Card(
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.RestaurantMenu,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isDanish) "3. Aftenens Menu & Taler" else "3. Culinary Menu & Speeches",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }

                    OutlinedTextField(
                        value = draftMenu,
                        onValueChange = { draftMenu = it },
                        label = { Text(if (isDanish) "Aftenens Menu (Vises på Billboard)" else "Tonight's Menu (Displayed on Billboard)") },
                        placeholder = { Text(if (isDanish) "Forret: Rejecocktail\nHovedret: Oksefilet & Kartofler\nDessert: Chokolademousse" else "Starter: Shrimp cocktail\nMain: Roast beef & potatoes\nDessert: Chocolate mousse") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        maxLines = 5
                    )

                    OutlinedTextField(
                        value = draftSpeeches,
                        onValueChange = { draftSpeeches = it },
                        label = { Text(if (isDanish) "Planlagte Taler & Annonceringer" else "Scheduled Speeches & Announcements") },
                        placeholder = { Text(if (isDanish) "20:00 Værtens velkomst\n21:30 Skål for brudeparret\n23:00 Natmad serveres" else "20:00 Host Welcome\n21:30 Toast to couple\n23:00 Midnight snack") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        maxLines = 5
                    )
                }
            }

            // Section 4: Practical Venue Rules & Toilet Guidance
            Card(
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Wc,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isDanish) "4. Praktisk Information & Toilet-Vejledning" else "4. Practical Venue Rules & Toilet Guidance",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }

                    OutlinedTextField(
                        value = draftVenueRules,
                        onValueChange = { draftVenueRules = it },
                        label = { Text(if (isDanish) "Praktiske Regler (Toilet-placering, rygning, bar-regler)" else "Venue Guidance (Toilet location, smoking, bar rules)") },
                        placeholder = { Text(if (isDanish) "Toiletter for enden af gangen til højre.\nRygning kun udendørs på terrassen.\nDrikkevarer via SMS eller i baren." else "Restrooms located down the hall to the right.\nOutdoor smoking area on terrace.\nDrinks & orders via SMS or bar.") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        maxLines = 6
                    )
                }
            }

            // Friendly Guest Privacy Info Card
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MarkChatUnread,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(24.dp)
                    )
                    Column {
                        Text(
                            text = if (isDanish) "Venlig Gæst-Information" else "Friendly Guest Data & Request Logging",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (isDanish)
                                "For at skabe den bedste feststemning, registrere dine ønsker og vise skåltaler, gemmer DJ-MS gæst-navne og beskeder under festen. Alt slettes selvfølgelig igen ved festens afslutning!"
                            else
                                "To deliver the best party vibe, track requests, and show shoutouts, DJ-MS logs guest names and text messages for the duration of the party. All data is automatically cleared when the party wraps up!",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            // Section 5: Billboard Theme
            Card(
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isDanish) "5. Billboard Visual Tema (Tablet-Skærm)" else "5. Billboard Visual Theme (Tablet Display)",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }

                    BillboardThemePreset.entries.forEach { preset ->
                        val isSelected = draftSelectedTheme.equals(preset.id, ignoreCase = true)
                        Surface(
                            onClick = { draftSelectedTheme = preset.id },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) preset.primaryAccent.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            border = BorderStroke(1.5.dp, if (isSelected) preset.primaryAccent else Color.Transparent),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = preset.title,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = preset.primaryAccent,
                                    modifier = Modifier.size(18.dp)
                                ) {}
                            }
                        }
                    }
                }
            }

            // Section 6: Voice Prompts
            Card(
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isDanish) "Naturlige Optagede Vært-Stemmeprompts" else "Natural Recorded Host Voice Prompts",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                        Switch(
                            checked = draftVoiceOverride,
                            onCheckedChange = { draftVoiceOverride = it }
                        )
                    }
                    Text(
                        text = if (isDanish)
                            "Når slået til, afspilles din egen optagede menneskestemme til fest-intro, middag og annonceringer i stedet for robot-TTS."
                        else
                            "When enabled, your own recorded human voice will play for party intro, dinner & announcements instead of synthetic TTS.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Finish & Return Button
            Button(
                onClick = {
                    saveChanges()
                    onNavigateBackToHome()
                },
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1DB954)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isDanish) "Færdiggør & Gem Før-Fest Plan" else "Finish & Save Pre-Party Plan",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
