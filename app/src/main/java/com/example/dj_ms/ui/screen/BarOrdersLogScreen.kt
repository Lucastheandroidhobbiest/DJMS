package com.example.dj_ms.ui.screen

/**
 * =============================================================================
 * 🏢 FILE ARCHITECTURE & PURPOSE: BarOrdersLogScreen.kt
 * =============================================================================
 * Role: Drink Orders Log, Beverage Collection Tracker & Event Log Screen
 * 
 * 🏬 APARTMENT COMPLEX VISUAL BREAKDOWN:
 * ├── 👑 PENTHOUSE (Top Bar): Header title, Back arrow navigation
 * ├── 📊 3rd FLOOR (Summary Cards): Total orders count, Beverage contributions
 * ├── 🍺 2nd FLOOR (Live Orders Deck): Order items list, Timestamp, Paid/Unpaid status toggles
 * └── ⚓ BASEMENT (Action Actions): Toggle paid status callback & data binding
 * =============================================================================
 */

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.dj_ms.model.BarOrderLog
import com.example.dj_ms.model.BeverageIntelligenceSnapshot
import com.example.dj_ms.model.EarlySongRequest
import com.example.dj_ms.model.GuestCommandType
import com.example.dj_ms.model.GuestLanguage
import com.example.dj_ms.model.GuestMessage
import com.example.dj_ms.ui.components.HostBeverageIntelligenceCard
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BarOrdersLogScreen(
    orders: List<BarOrderLog>,
    messages: List<GuestMessage> = emptyList(),
    earlyRequests: List<EarlySongRequest> = emptyList(),
    onTogglePaidStatus: (String) -> Unit = {},
    onBack: () -> Unit,
    appLanguage: GuestLanguage = GuestLanguage.ENGLISH,
    beverageIntelligence: BeverageIntelligenceSnapshot? = null,
    onTriggerHighDemandSpotlight: () -> Unit = {},
    onTriggerDrinkSpotlight: (String) -> Unit = {},
    onDismissSpotlight: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isDanish = appLanguage == GuestLanguage.DANISH
    var selectedViewTab by remember { mutableIntStateOf(0) } // 0 = Drinks, 1 = Song Requests, 2 = Guest Breakdown

    val totalItemsCount = orders.sumOf { it.quantity }
    val uniqueGuestsCount = (orders.map { it.guestName.substringBefore("(").trim() } +
            messages.map { it.guestName.substringBefore("(").trim() } +
            earlyRequests.map { it.guestName.substringBefore("(").trim() })
        .filter { it.isNotBlank() && !it.equals("Guest", true) && !it.equals("Gæst", true) }
        .distinct().size

    val songRequestsList = remember(messages, earlyRequests) {
        val earlyLogs = earlyRequests.map {
            Triple("Tidlig Ønske", it.guestName, "${it.track.title} — ${it.track.artist}")
        }
        val msgLogs = messages.filter {
            it.command.type == GuestCommandType.SONG_REQUEST || it.rawText.isNotBlank()
        }.map {
            val source = if (it.senderPhone.startsWith("kiosk:")) "💻 Tablet Kiosk" else "📱 SMS"
            Triple(source, it.guestName, it.rawText)
        }
        (earlyLogs + msgLogs)
    }

    val ordersByGuest = remember(orders, messages) {
        orders.groupBy { it.guestName.substringBefore("(").trim().ifBlank { if (isDanish) "Ukendt Gæst" else "Unknown Guest" } }
    }

    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isDanish) "📋 Festens Hændelseslog & Baren" else "📋 Party Event Log & Bar",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header Summary Card
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.ListAlt,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = if (isDanish) "Overblik over festens hændelser" else "Overview of Party Events",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        text = if (isDanish) "Sange valgt" else "Songs Chosen",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = "${songRequestsList.size} sange",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        text = if (isDanish) "Drikkevarer hentet" else "Drinks Taken",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Text(
                                        text = "$totalItemsCount stk.",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (beverageIntelligence != null) {
                item {
                    HostBeverageIntelligenceCard(
                        intelligence = beverageIntelligence,
                        appLanguage = appLanguage,
                        onTriggerHighDemandSpotlight = onTriggerHighDemandSpotlight,
                        onTriggerDrinkSpotlight = onTriggerDrinkSpotlight,
                        onDismissSpotlight = onDismissSpotlight
                    )
                }
            }

            // View Mode Filter Chips
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedViewTab == 0,
                        onClick = { selectedViewTab = 0 },
                        label = { Text(if (isDanish) "🍺 Drikkevarer" else "🍺 Drinks") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = selectedViewTab == 1,
                        onClick = { selectedViewTab = 1 },
                        label = { Text(if (isDanish) "🎵 Sang-log" else "🎵 Songs") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = selectedViewTab == 2,
                        onClick = { selectedViewTab = 2 },
                        label = { Text(if (isDanish) "👥 Gæsteoverblik" else "👥 Guests") },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (selectedViewTab == 0) {
                // Drinks Timeline
                if (orders.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (isDanish) "Ingen drikkevarer er registrerede hentet fra baren endnu." else "No drink orders recorded from the bar yet.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(18.dp)
                            )
                        }
                    }
                } else {
                    items(orders, key = { it.id }) { order ->
                        val timeStr = remember(order.timestampMs) { timeFormat.format(Date(order.timestampMs)) }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = timeStr,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = order.guestName.substringBefore("(").trim(),
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "${order.quantity}x ${order.itemName}",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = "${order.quantity} stk. 🍹",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            } else if (selectedViewTab == 1) {
                // Song Requests History
                if (songRequestsList.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (isDanish) "Ingen sange valgt endnu." else "No songs requested yet.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(18.dp)
                            )
                        }
                    }
                } else {
                    itemsIndexed(songRequestsList) { idx, (source, guest, songText) ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "${idx + 1}.",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = guest.substringBefore("(").trim(),
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = songText,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = source,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // Grouped by Guest Breakdown
                if (ordersByGuest.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (isDanish) "Ingen gæste-registreringer endnu." else "No guest entries yet.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(18.dp)
                            )
                        }
                    }
                } else {
                    items(ordersByGuest.keys.toList()) { guestName ->
                        val guestOrders = ordersByGuest[guestName].orEmpty()
                        val guestTotalQty = guestOrders.sumOf { it.quantity }
                        val itemCounts = guestOrders.groupBy { it.itemName }
                            .mapValues { entry -> entry.value.sumOf { it.quantity } }

                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Person,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = guestName,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                        )
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer
                                    ) {
                                        Text(
                                            text = "$guestTotalQty stk. i alt",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    itemCounts.forEach { (itemName, qty) ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "• $itemName",
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                            Text(
                                                text = "$qty stk.",
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.primary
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
}
