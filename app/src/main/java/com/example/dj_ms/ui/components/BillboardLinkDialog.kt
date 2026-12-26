package com.example.dj_ms.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.dj_ms.model.GuestLanguage
import com.example.dj_ms.sync.BillboardHostServerState
import com.example.dj_ms.sync.DiscoveredBillboardHost
import com.example.dj_ms.ui.strings.djStrings

@Composable
fun BillboardLinkDialog(
    hostServerState: BillboardHostServerState,
    discoveredHosts: List<DiscoveredBillboardHost>,
    isDiscovering: Boolean,
    lastHostAddress: String,
    appLanguage: GuestLanguage,
    onToggleHostBroadcast: (Boolean) -> Unit,
    onStartDiscovery: () -> Unit,
    onStopDiscovery: () -> Unit,
    onConnectToHost: (String) -> Unit,
    onOpenLocalBillboard: () -> Unit,
    onDismiss: () -> Unit,
    onOpenDeviceWizard: () -> Unit = {}
) {
    // Automatically scan local Wi-Fi for a Host Phone while this dialog is open
    DisposableEffect(Unit) {
        onStartDiscovery()
        onDispose {
            onStopDiscovery()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            val isWide = maxWidth >= 680.dp
            BillboardLinkDialogCard(
                hostServerState = hostServerState,
                discoveredHosts = discoveredHosts,
                isDiscovering = isDiscovering,
                lastHostAddress = lastHostAddress,
                appLanguage = appLanguage,
                onToggleHostBroadcast = onToggleHostBroadcast,
                onRefreshDiscovery = {
                    onStopDiscovery()
                    onStartDiscovery()
                },
                onConnectToHost = onConnectToHost,
                onOpenLocalBillboard = onOpenLocalBillboard,
                onDismiss = onDismiss,
                modifier = Modifier.widthIn(max = if (isWide) 880.dp else 560.dp),
                onOpenDeviceWizard = onOpenDeviceWizard
            )
        }
    }
}

@Composable
fun BillboardLinkDialogCard(
    hostServerState: BillboardHostServerState,
    discoveredHosts: List<DiscoveredBillboardHost>,
    isDiscovering: Boolean,
    lastHostAddress: String,
    appLanguage: GuestLanguage,
    onToggleHostBroadcast: (Boolean) -> Unit,
    onRefreshDiscovery: () -> Unit,
    onConnectToHost: (String) -> Unit,
    onOpenLocalBillboard: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenDeviceWizard: () -> Unit = {}
) {
    val s = remember(appLanguage) { djStrings(appLanguage) }
    var manualAddress by remember(lastHostAddress) { mutableStateOf(lastHostAddress) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = Color(0xFF14141F),
        contentColor = Color.White,
        border = BorderStroke(1.dp, Color(0xFF2B2B3E)),
        tonalElevation = 8.dp
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val isWideCard = maxWidth >= 660.dp

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(if (isWideCard) 20.dp else 24.dp),
                verticalArrangement = Arrangement.spacedBy(if (isWideCard) 12.dp else 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tv,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = s.billboardLinkDialogTitle,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    TextButton(onClick = onDismiss) {
                        Text(s.close)
                    }
                }

                if (isWideCard) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        // Left Column: Setup Wizard + Host Broadcast + Standalone Preview
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            FilledTonalButton(
                                onClick = onOpenDeviceWizard,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Devices,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = s.wizardButtonTitle,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            BillboardHostSectionCard(
                                hostServerState = hostServerState,
                                s = s,
                                onToggleHostBroadcast = onToggleHostBroadcast
                            )

                            OutlinedButton(
                                onClick = onOpenLocalBillboard,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Fullscreen,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = s.billboardStandaloneCta,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Right Column: Connect as Tablet Billboard (Discovery + Manual IP + Connect)
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            BillboardTabletSectionContent(
                                discoveredHosts = discoveredHosts,
                                isDiscovering = isDiscovering,
                                manualAddress = manualAddress,
                                onManualAddressChange = { manualAddress = it },
                                s = s,
                                onRefreshDiscovery = onRefreshDiscovery,
                                onConnectToHost = onConnectToHost
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        FilledTonalButton(
                            onClick = onOpenDeviceWizard,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Devices,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = s.wizardButtonTitle,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        BillboardHostSectionCard(
                            hostServerState = hostServerState,
                            s = s,
                            onToggleHostBroadcast = onToggleHostBroadcast
                        )

                        HorizontalDivider()

                        BillboardTabletSectionContent(
                            discoveredHosts = discoveredHosts,
                            isDiscovering = isDiscovering,
                            manualAddress = manualAddress,
                            onManualAddressChange = { manualAddress = it },
                            s = s,
                            onRefreshDiscovery = onRefreshDiscovery,
                            onConnectToHost = onConnectToHost
                        )

                        HorizontalDivider()

                        OutlinedButton(
                            onClick = onOpenLocalBillboard,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Fullscreen,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = s.billboardStandaloneCta,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BillboardHostSectionCard(
    hostServerState: BillboardHostServerState,
    s: com.example.dj_ms.ui.strings.DjStrings,
    onToggleHostBroadcast: (Boolean) -> Unit
) {

                // =============================================================
                // 1. HOST PHONE MODE: Broadcast live party details to a Tablet
                // =============================================================
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (hostServerState.isHosting) {
                        Color(0xFF1DB954).copy(alpha = 0.12f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    },
                    border = if (hostServerState.isHosting) {
                        BorderStroke(1.dp, Color(0xFF1DB954).copy(alpha = 0.6f))
                    } else {
                        null
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WifiTethering,
                                    contentDescription = null,
                                    tint = if (hostServerState.isHosting) {
                                        Color(0xFF13823D)
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    }
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = s.billboardHostSectionTitle,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                            Switch(
                                checked = hostServerState.isHosting,
                                onCheckedChange = onToggleHostBroadcast
                            )
                        }

                        Text(
                            text = s.billboardHostSectionSub,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (hostServerState.isHosting) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color(0xFF1DB954),
                                    modifier = Modifier.size(9.dp)
                                ) {}
                                Text(
                                    text = "${s.billboardHostBroadcasting} • ${s.billboardHostConnectedCount(hostServerState.connectedClients)}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFF13823D)
                                )
                            }

                            Text(
                                text = s.billboardHostAddressHint,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = hostServerState.hostAddress.ifBlank { "..." },
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        } else if (!hostServerState.errorMessage.isNullOrBlank()) {
                            Text(
                                text = hostServerState.errorMessage,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

@Composable
private fun BillboardTabletSectionContent(
    discoveredHosts: List<DiscoveredBillboardHost>,
    isDiscovering: Boolean,
    manualAddress: String,
    onManualAddressChange: (String) -> Unit,
    s: com.example.dj_ms.ui.strings.DjStrings,
    onRefreshDiscovery: () -> Unit,
    onConnectToHost: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.TabletAndroid,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = s.billboardTabletSectionTitle,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
            }
            IconButton(
                onClick = onRefreshDiscovery,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = s.refreshLabel,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Text(
            text = s.billboardTabletSectionSub,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (discoveredHosts.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                discoveredHosts.take(2).forEach { host ->
                    Surface(
                        onClick = { onConnectToHost(host.addressWithPort) },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Smartphone,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = host.serviceName,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = host.addressWithPort,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = FontFamily.Monospace
                                        ),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isDiscovering) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp
                    )
                }
                Text(
                    text = if (isDiscovering) s.billboardScanningHosts else s.billboardNoHostsFound,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        OutlinedTextField(
            value = manualAddress,
            onValueChange = onManualAddressChange,
            label = { Text(s.billboardManualIpLabel, color = Color.LightGray) },
            placeholder = { Text("192.168.1.42:8765", color = Color.Gray) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedBorderColor = Color(0xFF1DB954),
                unfocusedBorderColor = Color(0xFF3E3E54),
                focusedContainerColor = Color(0xFF1C1C2A),
                unfocusedContainerColor = Color(0xFF1C1C2A)
            ),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        )

        Button(
            onClick = { onConnectToHost(manualAddress) },
            enabled = manualAddress.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.CastConnected,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = s.billboardConnectAndOpen,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
