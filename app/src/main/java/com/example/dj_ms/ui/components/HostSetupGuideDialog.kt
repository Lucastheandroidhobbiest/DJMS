package com.example.dj_ms.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.dj_ms.model.GuestLanguage
import com.example.dj_ms.ui.strings.djStrings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HostSetupGuideDialog(
    isSpotifyConnected: Boolean,
    localOutputName: String,
    isPartyDetailsReady: Boolean,
    isBillboardHosting: Boolean,
    billboardAddress: String,
    appLanguage: GuestLanguage,
    onOpenSetup: () -> Unit,
    onOpenSpeakers: () -> Unit,
    onOpenBillboardLink: () -> Unit,
    onDismiss: () -> Unit
) {
    BasicAlertDialog(onDismissRequest = onDismiss) {
        HostSetupGuideCard(
            isSpotifyConnected = isSpotifyConnected,
            localOutputName = localOutputName,
            isPartyDetailsReady = isPartyDetailsReady,
            isBillboardHosting = isBillboardHosting,
            billboardAddress = billboardAddress,
            appLanguage = appLanguage,
            onOpenSetup = {
                onDismiss()
                onOpenSetup()
            },
            onOpenSpeakers = {
                onDismiss()
                onOpenSpeakers()
            },
            onOpenBillboardLink = {
                onDismiss()
                onOpenBillboardLink()
            },
            onDismiss = onDismiss
        )
    }
}

@Composable
fun HostSetupGuideCard(
    isSpotifyConnected: Boolean,
    localOutputName: String,
    isPartyDetailsReady: Boolean,
    isBillboardHosting: Boolean,
    billboardAddress: String,
    appLanguage: GuestLanguage,
    onOpenSetup: () -> Unit,
    onOpenSpeakers: () -> Unit,
    onOpenBillboardLink: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = remember(appLanguage) { djStrings(appLanguage) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = AlertDialogDefaults.containerColor,
        tonalElevation = AlertDialogDefaults.TonalElevation
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = s.guideTitle,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
                    )
                    Text(
                        text = s.guideSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GuideStepCard(
                    icon = Icons.Rounded.MusicNote,
                    title = s.guideStep1Title,
                    description = s.guideStep1Desc,
                    isDone = isSpotifyConnected,
                    readyLabel = s.guideReadyBadge,
                    actionLabel = s.hostSetup,
                    onAction = onOpenSetup
                )

                GuideStepCard(
                    icon = Icons.Rounded.SpeakerGroup,
                    title = s.guideStep2Title,
                    description = "${s.guideStep2Desc}\n(${localOutputName})",
                    isDone = false,
                    readyLabel = s.guideReadyBadge,
                    actionLabel = s.speakersButton,
                    onAction = onOpenSpeakers
                )

                GuideStepCard(
                    icon = Icons.Rounded.Tune,
                    title = s.guideStep3Title,
                    description = s.guideStep3Desc,
                    isDone = isPartyDetailsReady,
                    readyLabel = s.guideReadyBadge,
                    actionLabel = s.hostSetup,
                    onAction = onOpenSetup
                )

                GuideStepCard(
                    icon = Icons.Rounded.Tv,
                    title = s.guideStep4Title,
                    description = if (isBillboardHosting && billboardAddress.isNotBlank()) {
                        "${s.guideStep4Desc}\n(${s.billboardHostBroadcasting}: $billboardAddress)"
                    } else {
                        s.guideStep4Desc
                    },
                    isDone = isBillboardHosting,
                    readyLabel = s.guideReadyBadge,
                    actionLabel = s.billboardButton,
                    onAction = onOpenBillboardLink
                )

                GuideStepCard(
                    icon = Icons.Rounded.Celebration,
                    title = s.guideStep5Title,
                    description = s.guideStep5Desc,
                    isDone = false,
                    readyLabel = s.guideReadyBadge,
                    actionLabel = null,
                    onAction = null
                )

                // Helpful tip card for other hosts using the app
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lightbulb,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = s.guideTipTitle,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Text(
                                text = s.guideTipBody,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(s.close, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun GuideStepCard(
    icon: ImageVector,
    title: String,
    description: String,
    isDone: Boolean,
    readyLabel: String,
    actionLabel: String?,
    onAction: (() -> Unit)?
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isDone) {
            Color(0xFF1DB954).copy(alpha = 0.10f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        },
        border = if (isDone) {
            BorderStroke(1.dp, Color(0xFF1DB954).copy(alpha = 0.5f))
        } else {
            null
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (isDone) Icons.Rounded.CheckCircle else icon,
                        contentDescription = null,
                        tint = if (isDone) Color(0xFF13823D) else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }
                if (isDone) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFF1DB954)
                    ) {
                        Text(
                            text = readyLabel,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White
                        )
                    }
                }
            }

            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (actionLabel != null && onAction != null) {
                FilledTonalButton(
                    onClick = onAction,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.height(34.dp)
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}
