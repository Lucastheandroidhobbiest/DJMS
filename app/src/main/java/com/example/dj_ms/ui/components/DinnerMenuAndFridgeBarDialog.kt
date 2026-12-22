package com.example.dj_ms.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dj_ms.model.BarItem
import com.example.dj_ms.model.BarOrderLog
import com.example.dj_ms.model.GuestLanguage
import com.example.dj_ms.model.GuestProfile
import com.example.dj_ms.model.HostSettings
import com.example.dj_ms.ui.strings.djStrings
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DinnerMenuAndFridgeBarDialog(
    hostSettings: HostSettings,
    dinnerRemainingSeconds: Long?,
    barOrders: List<BarOrderLog>,
    appLanguage: GuestLanguage,
    onDismiss: () -> Unit,
    onRecordFridgeOrder: (guestName: String, guestPhone: String, item: BarItem) -> Unit,
    onAddFridgeContribution: (itemName: String, quantity: Int, contributorName: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = remember(appLanguage) { djStrings(appLanguage) }
    val isDanish = appLanguage == GuestLanguage.DANISH

    var selectedGuestProfile by remember { mutableStateOf<GuestProfile?>(null) }
    var customGuestName by remember { mutableStateOf("") }
    var customGuestPhone by remember { mutableStateOf("") }

    var showGuestDropdown by remember { mutableStateOf(false) }
    var showAddContributionDialog by remember { mutableStateOf(false) }
    var newContribItemName by remember { mutableStateOf("") }
    var newContribQtyText by remember { mutableStateOf("6") }
    var newContribName by remember { mutableStateOf("") }

    var lastToastMessage by remember { mutableStateOf<String?>(null) }

    val activeGuestName = selectedGuestProfile?.name?.ifBlank { customGuestName }
        ?: customGuestName.ifBlank { if (isDanish) "Gæst" else "Guest" }
    val activeGuestPhone = selectedGuestProfile?.phone?.ifBlank { customGuestPhone }
        ?: customGuestPhone

    val formatTime: (Long?) -> String = { totalSecs ->
        if (totalSecs == null || totalSecs <= 0L) "00:00"
        else {
            val hours = totalSecs / 3600
            val mins = (totalSecs % 3600) / 60
            val secs = totalSecs % 60
            if (hours > 0) {
                String.format(Locale.getDefault(), "%02d:%02d:%02d", hours, mins, secs)
            } else {
                String.format(Locale.getDefault(), "%02d:%02d", mins, secs)
            }
        }
    }

    val isDinnerActive = dinnerRemainingSeconds != null && dinnerRemainingSeconds > 0L
    val isDinnerCompleted = dinnerRemainingSeconds == 0L || (dinnerRemainingSeconds == null && hostSettings.tonightMenu.isNotBlank())

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.RestaurantMenu,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isDanish) "Jeg Stoler På Dig Bar 🍺 & Menu" else "I Trust You Bar 🍺 & Menu",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black)
                    )
                }

                // Dinner Service Countdown Header
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isDinnerActive) Color(0xFFFFB300).copy(alpha = 0.18f) else Color(0xFF1DB954).copy(alpha = 0.18f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isDinnerActive) Icons.Rounded.Timer else Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = if (isDinnerActive) Color(0xFFFFB300) else Color(0xFF13823D),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isDinnerActive)
                                if (isDanish) "Middagsbetjening igang: ${formatTime(dinnerRemainingSeconds)} tilbage" else "Dinner Service Countdown: ${formatTime(dinnerRemainingSeconds)}"
                            else
                                if (isDanish) "🎉 Middagen er klar / servert! Velbekomme!" else "🎉 Dinner Service Ready! Bon Appétit!",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (isDinnerActive) Color(0xFFFFB300) else Color(0xFF13823D)
                        )
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (!lastToastMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF1DB954).copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, Color(0xFF1DB954)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = lastToastMessage.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF13823D),
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { lastToastMessage = null },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                // =============================================================
                // SECTION 1: LARGE PREPARED EVENING CULINARY MENU
                // =============================================================
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.MenuBook,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isDanish) "Aftenens Forberedte Menu" else "Prepared Evening Menu",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = hostSettings.tonightMenu.ifBlank {
                                    if (isDanish)
                                        "Forret: Rejecocktail med dild & citron\nHovedret: Langtidsstegt oksefilet med flødekartofler\nDessert: Hjemmelavet chokolademousse\nNatmad: Pølser & brød"
                                    else
                                        "Starter: Shrimp Cocktail with dill & lemon\nMain Course: Slow-roasted Tenderloin & Creamed Potatoes\nDessert: Homemade Chocolate Mousse\nNight Snack: Sausages & Fresh Bread"
                                },
                                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }

                // =============================================================
                // SECTION 2: FRIDGE BEVERAGE COLLECTION & SELF-SERVICE BAR
                // =============================================================
                Card(
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalBar,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isDanish) "Køleskab & Drikkevarer" else "Fridge & Beverages",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            TextButton(
                                onClick = { showAddContributionDialog = true },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isDanish) "+ Tilføj" else "+ Add",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        // Guest Name Picker / Input
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = if (isDanish) "Hvem henter fra køleskabet?" else "Who is collecting from the fridge?",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                            )

                            if (hostSettings.confirmedGuestProfiles.isNotEmpty()) {
                                Box {
                                    OutlinedButton(
                                        onClick = { showGuestDropdown = true },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = activeGuestName,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                            modifier = Modifier.weight(1f)
                                        )
                                        Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
                                    }

                                    DropdownMenu(
                                        expanded = showGuestDropdown,
                                        onDismissRequest = { showGuestDropdown = false }
                                    ) {
                                        hostSettings.confirmedGuestProfiles.forEach { profile ->
                                            DropdownMenuItem(
                                                text = { Text("${profile.name} (${profile.phone.ifBlank { "Gæst" }})") },
                                                onClick = {
                                                    selectedGuestProfile = profile
                                                    customGuestName = profile.name
                                                    customGuestPhone = profile.phone
                                                    showGuestDropdown = false
                                                }
                                            )
                                        }
                                    }
                                }
                            } else {
                                OutlinedTextField(
                                    value = customGuestName,
                                    onValueChange = { customGuestName = it },
                                    label = { Text(if (isDanish) "Dit Navn" else "Your Name") },
                                    leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                            }
                        }

                        // Drink Options Grid / Cards
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            hostSettings.barItems.forEach { barItem ->
                                Surface(
                                    onClick = {
                                        onRecordFridgeOrder(activeGuestName, activeGuestPhone, barItem)
                                        lastToastMessage = if (isDanish)
                                            "Kvittering: $activeGuestName hentede 1x ${barItem.name} fra køleskabet! 🍺✨"
                                        else
                                            "Receipt: $activeGuestName collected 1x ${barItem.name} from the fridge! 🍺✨"
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = Color(0xFF1DB954).copy(alpha = 0.2f),
                                                modifier = Modifier.size(38.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.LocalDrink,
                                                        contentDescription = null,
                                                        tint = Color(0xFF13823D),
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                            }
                                            val info = remember(barItem.name) {
                                                var raw = barItem.name.trim()
                                                var contrib: String? = null
                                                if (raw.contains("(fra ", ignoreCase = true) || raw.contains("(from ", ignoreCase = true)) {
                                                    contrib = raw.substringAfter("(").substringBefore(")").trim()
                                                    raw = raw.substringBefore("(").trim()
                                                }
                                                val keywords = listOf("alkoholfri", "alcoholfree", "alcohol-free", "0.0%", "0.0", "0%", "light", "zero", "diet", "max", "sukkerfri", "sugarfree")
                                                var variant: String? = null
                                                var brand = raw
                                                for (kw in keywords) {
                                                    val idx = raw.indexOf(kw, ignoreCase = true)
                                                    if (idx > 0) {
                                                        brand = raw.substring(0, idx).trim().trimEnd('-', '/', ',', ':')
                                                        variant = raw.substring(idx).trim()
                                                        break
                                                    }
                                                }
                                                Triple(brand.ifBlank { raw }, variant, contrib)
                                            }
                                            val (brandName, variantName, contributorNote) = info

                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = brandName,
                                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                                if (variantName != null) {
                                                    Text(
                                                        text = "⚡ $variantName",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = MaterialTheme.colorScheme.secondary,
                                                        maxLines = 1,
                                                        softWrap = false
                                                    )
                                                }
                                                if (contributorNote != null) {
                                                    Text(
                                                        text = "🎁 $contributorNote",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        maxLines = 1,
                                                        softWrap = false
                                                    )
                                                }
                                                if (barItem.stockCount != null) {
                                                    Text(
                                                        text = if (isDanish) "📦 ${barItem.stockCount} stk. på køl" else "📦 ${barItem.stockCount} in fridge",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                        color = Color(0xFFFFB300),
                                                        maxLines = 1,
                                                        softWrap = false
                                                    )
                                                }
                                            }
                                        }

                                        Button(
                                            onClick = {
                                                onRecordFridgeOrder(activeGuestName, activeGuestPhone, barItem)
                                                lastToastMessage = if (isDanish)
                                                    "Kvittering: $activeGuestName hentede 1x ${barItem.name} fra køleskabet! 🍺✨"
                                                else
                                                    "Receipt: $activeGuestName collected 1x ${barItem.name} from the fridge! 🍺✨"
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1DB954)),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                                        ) {
                                            Icon(Icons.Rounded.LocalDrink, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = if (isDanish) "Hent 🍺" else "Collect 🍺",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Recent Fridge Log Summary
                        if (barOrders.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = if (isDanish) "Seneste afhentninger fra køleskabet:" else "Recent fridge collections:",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    barOrders.take(3).forEach { order ->
                                        Text(
                                            text = "• ${order.guestName}: ${order.quantity}x ${order.itemName}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(s.close)
            }
        }
    )

    if (showAddContributionDialog) {
        AlertDialog(
            onDismissRequest = { showAddContributionDialog = false },
            title = { Text(if (isDanish) "Tilføj Drikkevarer til Køleskabet" else "Add Beverages to Fridge") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newContribItemName,
                        onValueChange = { newContribItemName = it },
                        label = { Text(if (isDanish) "Drikkevare Navn (f.eks. Tuborg / Pepsi Max)" else "Drink Name") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = newContribQtyText,
                        onValueChange = { newContribQtyText = it },
                        label = { Text(if (isDanish) "Antal (f.eks. 6 eller 12)" else "Quantity") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = newContribName,
                        onValueChange = { newContribName = it },
                        label = { Text(if (isDanish) "Dit Navn (Bidragsyder)" else "Contributor Name") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val qty = newContribQtyText.toIntOrNull()?.coerceAtLeast(1) ?: 6
                        if (newContribItemName.isNotBlank()) {
                            onAddFridgeContribution(newContribItemName, qty, newContribName.ifBlank { activeGuestName })
                            showAddContributionDialog = false
                            newContribItemName = ""
                        }
                    }
                ) {
                    Text(if (isDanish) "Gem i Køleskab" else "Save to Fridge")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddContributionDialog = false }) {
                    Text(if (isDanish) "Annuller" else "Cancel")
                }
            }
        )
    }
}
