package com.example.dj_ms.ui.components

/**
 * =============================================================================
 * 🏢 FILE ARCHITECTURE & PURPOSE: PopularBeverageSpotlightUi.kt
 * =============================================================================
 * Role: Animated Tablet Milestone Overlay & Host AI Beverage Intelligence Card
 *
 * 🏬 APARTMENT COMPLEX VISUAL BREAKDOWN:
 * ├── 👑 PENTHOUSE (PopularBeverageMilestoneOverlay): Pulsing animated tablet announcement banner
 * ├── 🧠 2nd FLOOR (HostBeverageIntelligenceCard): High-Demand Prediction ping & active countdown
 * └── 📊 1st FLOOR (Drink Leaderboard): Live breakdown of what everyone has taken + 1-tap callout
 * =============================================================================
 */

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.dj_ms.model.BeverageIntelligenceSnapshot
import com.example.dj_ms.model.BeverageSpotlightSource
import com.example.dj_ms.model.GuestLanguage
import com.example.dj_ms.model.PopularBeverageSpotlight
import kotlinx.coroutines.delay
import java.util.Locale

import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp

@Composable
fun PopularBeverageMilestoneOverlay(
    spotlight: PopularBeverageSpotlight?,
    appLanguage: GuestLanguage,
    onReserveFromTablet: (PopularBeverageSpotlight) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDanish = appLanguage == GuestLanguage.DANISH
    var dismissedMilestoneId by remember { mutableStateOf<String?>(null) }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(spotlight?.milestoneId) {
        if (spotlight != null) {
            while (true) {
                nowMs = System.currentTimeMillis()
                if (spotlight.isExpired(nowMs)) break
                delay(1_000L)
            }
        }
    }

    val isVisible = spotlight != null &&
        !spotlight.isExpired(nowMs) &&
        dismissedMilestoneId != spotlight.milestoneId

    val pulseTransition = rememberInfiniteTransition(label = "beverage_milestone_pulse")
    val iconScale by pulseTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(720, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "milestone_icon_scale"
    )
    val ringExpand by pulseTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1_800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "milestone_ring_expand"
    )
    val glowAlpha by pulseTransition.animateFloat(
        initialValue = 0.50f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "milestone_glow_alpha"
    )

    AnimatedVisibility(
        visible = isVisible,
        enter = fadeIn(tween(380)) + scaleIn(initialScale = 0.90f, animationSpec = tween(380)),
        exit = fadeOut(tween(260)) + scaleOut(targetScale = 0.94f, animationSpec = tween(260)),
        modifier = modifier.fillMaxSize()
    ) {
        spotlight?.let { active ->
            val secsLeft = active.remainingSeconds(nowMs)
            val timerStr = formatSpotlightCountdown(secsLeft)
            val limited = active.limitedOfferAmount.coerceAtLeast(1)
            val sourceBadge = when (active.source) {
                BeverageSpotlightSource.HIGH_DEMAND_GUEST_CONTRIBUTION.name ->
                    if (isDanish) {
                        active.contributorName?.let { "🎁 AI'S BEDSTE BUD • GÆSTEBIDRAG FRA ${it.uppercase(Locale.getDefault())}" }
                            ?: "🎁 AI'S BEDSTE BUD • GÆSTEBIDRAG"
                    } else {
                        active.contributorName?.let { "🎁 AI'S BEST GUESS • GUEST PICK BY ${it.uppercase(Locale.getDefault())}" }
                            ?: "🎁 AI'S BEST GUESS • GUEST CONTRIBUTION"
                    }
                BeverageSpotlightSource.HIGH_DEMAND_HOST_STASH.name ->
                    if (isDanish) "🧠 AI'S BEDSTE BUD • KØLESKABS-SPOTLIGHT" else "🧠 AI'S BEST GUESS • FRIDGE SPOTLIGHT"
                else ->
                    if (isDanish) "🔥 MEST POPULÆRE MILESTONE" else "🔥 MOST POPULAR MILESTONE"
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF3A163E),
                                Color(0xFF1A0D24),
                                Color(0xFF070810)
                            )
                        )
                    )
                    .windowInsetsPadding(WindowInsets.safeDrawing),
                contentAlignment = Alignment.Center
            ) {
                // Full-screen animated celebration pulse rings & sparkle dots
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val maxRadius = size.minDimension * 0.72f
                    val ring1Radius = maxRadius * ringExpand
                    val ring2Radius = maxRadius * ((ringExpand + 0.5f) % 1f)

                    drawCircle(
                        color = Color(0xFFFFB300).copy(alpha = (1f - ringExpand) * 0.28f),
                        radius = ring1Radius,
                        center = center,
                        style = Stroke(width = 6f)
                    )
                    drawCircle(
                        color = Color(0xFFFF2E93).copy(alpha = (1f - ((ringExpand + 0.5f) % 1f)) * 0.24f),
                        radius = ring2Radius,
                        center = center,
                        style = Stroke(width = 5f)
                    )
                }

                // Full-screen spotlight stage card filling the tablet nicely
                Surface(
                    shape = RoundedCornerShape(32.dp),
                    color = Color(0xFF130B1E).copy(alpha = 0.88f),
                    border = BorderStroke(
                        width = 2.5.dp,
                        brush = Brush.linearGradient(
                            listOf(
                                Color(0xFFFFB300).copy(alpha = glowAlpha),
                                Color(0xFFFF2E93).copy(alpha = glowAlpha),
                                Color(0xFF00E5FF).copy(alpha = glowAlpha * 0.85f)
                            )
                        )
                    ),
                    shadowElevation = 20.dp,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 28.dp, vertical = 20.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 32.dp, vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Top Status Pills Row (Milestone badge + Live Timer + Limited Batch + Stash)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0xFFFF2E93).copy(alpha = 0.28f),
                                border = BorderStroke(1.dp, Color(0xFFFF2E93).copy(alpha = 0.6f))
                            ) {
                                Text(
                                    text = sourceBadge,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color(0xFFFFC1E3),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                )
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color(0xFFFFB300).copy(alpha = 0.24f),
                                    border = BorderStroke(1.dp, Color(0xFFFFB300).copy(alpha = 0.65f))
                                ) {
                                    Text(
                                        text = "⏱ $timerStr",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                                        color = Color(0xFFFFD54F),
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                    )
                                }
                                active.remainingStock?.let { left ->
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = Color(0xFF1DB954).copy(alpha = 0.22f),
                                        border = BorderStroke(1.dp, Color(0xFF1DB954).copy(alpha = 0.55f))
                                    ) {
                                        Text(
                                            text = if (isDanish) "📦 $left på køl" else "📦 $left in fridge",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = Color(0xFF69F0AE),
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Center Hero Milestone Announcement
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFFFFB300).copy(alpha = 0.22f),
                                border = BorderStroke(2.dp, Color(0xFFFFD54F).copy(alpha = glowAlpha)),
                                modifier = Modifier
                                    .size(76.dp)
                                    .scale(iconScale)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocalBar,
                                        contentDescription = null,
                                        tint = Color(0xFFFFD54F),
                                        modifier = Modifier.size(42.dp)
                                    )
                                }
                            }

                            Text(
                                text = if (isDanish) {
                                    "FESTGÆSTER! I SER UD TIL AT ELSKE"
                                } else {
                                    "PARTYGOERS! YOU SEEM TO LOVE"
                                },
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 2.sp
                                ),
                                color = Color(0xFFFFD54F),
                                textAlign = TextAlign.Center
                            )

                            Text(
                                text = active.itemName.uppercase(Locale.getDefault()),
                                style = MaterialTheme.typography.displayMedium.copy(
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.5.sp
                                ),
                                color = Color.White,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color(0xFFFFB300).copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, Color(0xFFFFB300).copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = if (isDanish) {
                                        "🥂 Lad os skåle med $limited stk.! Hent den i køleskabet lige nu!"
                                    } else {
                                        "🥂 Let there be toasts with $limited cold drinks! Grab yours from the fridge right now!"
                                    },
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color(0xFFFFE082),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                                )
                            }

                            Text(
                                text = if (isDanish) {
                                    "Husk at vælge dit navn på tabletten for at reservere — begrænset mulighed!"
                                } else {
                                    "Beware: pick your name on the tablet to reserve this limited opportunity!"
                                },
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                color = Color.White.copy(alpha = 0.85f),
                                textAlign = TextAlign.Center
                            )
                        }

                        // Bottom Full-Width Action Bar
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = { onReserveFromTablet(active) },
                                shape = RoundedCornerShape(20.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFFFB300),
                                    contentColor = Color.Black
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(62.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalBar,
                                    contentDescription = null,
                                    modifier = Modifier.size(26.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = if (isDanish) "Vælg Dit Navn & Reserver Nu 🍹" else "Pick Your Name & Reserve Now 🍹",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.Black,
                                        color = Color.Black
                                    ),
                                    maxLines = 1
                                )
                            }

                            OutlinedButton(
                                onClick = { dismissedMilestoneId = active.milestoneId },
                                shape = RoundedCornerShape(20.dp),
                                border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.4f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                modifier = Modifier.height(62.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isDanish) "Skjul" else "Hide",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HostBeverageIntelligenceCard(
    intelligence: BeverageIntelligenceSnapshot,
    appLanguage: GuestLanguage,
    onTriggerHighDemandSpotlight: () -> Unit,
    onTriggerDrinkSpotlight: (String) -> Unit,
    onDismissSpotlight: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDanish = appLanguage == GuestLanguage.DANISH
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(intelligence.activeSpotlight?.milestoneId) {
        if (intelligence.activeSpotlight != null) {
            while (true) {
                nowMs = System.currentTimeMillis()
                if (intelligence.activeSpotlight.isExpired(nowMs)) break
                delay(1_000L)
            }
        }
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        border = BorderStroke(1.dp, Color(0xFFFFB300).copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFFFFB300).copy(alpha = 0.2f),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = Color(0xFFFFB300),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isDanish) "AI Drikkevare-Indsigt & High-Demand" else "AI Beverage Insight & High-Demand",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isDanish) {
                            "Analyserer køleskabsbeholdning, gæstebidrag & popularitet"
                        } else {
                            "Analyzes fridge stash, guest contributions & live popularity"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Active Limited-Time Spotlight Status
            val active = intelligence.activeSpotlight?.takeUnless { it.isExpired(nowMs) }
            if (active != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFFFB300).copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, Color(0xFFFFB300).copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isDanish) active.headlineDa else active.headlineEn,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "⏱ ${formatSpotlightCountdown(active.remainingSeconds(nowMs))} " +
                                    (active.remainingStock?.let {
                                        if (isDanish) "• $it stk. tilbage" else "• $it left"
                                    } ?: ""),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFFFFB300)
                            )
                        }
                        TextButton(onClick = onDismissSpotlight) {
                            Text(
                                text = if (isDanish) "Stop" else "End",
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Stage-1 High-Demand Prediction Ping Card
            intelligence.highDemandPrediction?.let { pred ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = pred.displayTitle,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = "${pred.confidenceScore}%",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = if (isDanish) pred.reasonDa else pred.reasonEn,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        FilledTonalButton(
                            onClick = onTriggerHighDemandSpotlight,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Rounded.Campaign, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isDanish) "Annoncer" else "Callout",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            // Live Popularity Leaderboard ("What everyone has taken")
            if (intelligence.leaderboard.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Text(
                    text = if (isDanish) "🏆 Mest populære — hvad gæsterne har taget" else "🏆 Most Popular — What Guests Have Taken",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    intelligence.leaderboard.take(4).forEachIndexed { idx, stat ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${idx + 1}. ${stat.itemName} • ${stat.totalTaken} stk.",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val takersLabel = if (stat.takers.isNotEmpty()) {
                                        stat.takers.joinToString(", ")
                                    } else {
                                        if (isDanish) "Gæster" else "Guests"
                                    }
                                    val stockPart = stat.remainingStock?.let {
                                        if (isDanish) " • $it tilbage" else " • $it left"
                                    }.orEmpty()
                                    Text(
                                        text = "$takersLabel$stockPart",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                if (stat.remainingStock == null || stat.remainingStock > 0) {
                                    IconButton(
                                        onClick = { onTriggerDrinkSpotlight(stat.itemName) },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Campaign,
                                            contentDescription = if (isDanish) "Annoncer drik" else "Spotlight drink",
                                            tint = Color(0xFFFFB300),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatSpotlightCountdown(remainingSeconds: Long): String {
    val total = remainingSeconds.coerceAtLeast(0L)
    val mins = total / 60
    val secs = total % 60
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}
