package com.example.dj_ms.ui.components

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import androidx.core.net.toUri
import androidx.compose.ui.platform.LocalContext
import kotlin.math.roundToInt
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.dj_ms.model.GuestLanguage
import com.example.dj_ms.model.LocalAudioOutputInfo
import com.example.dj_ms.model.LocalOutputType
import com.example.dj_ms.model.SpotifyDeviceInfo
import com.example.dj_ms.ui.strings.djStrings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpeakerOutputDialog(
    localOutput: LocalAudioOutputInfo,
    spotifyDevices: List<SpotifyDeviceInfo>,
    isLoadingDevices: Boolean,
    appLanguage: GuestLanguage,
    onRefresh: () -> Unit,
    onSelectSpotifyDevice: (String) -> Unit,
    onOpenBluetoothSettings: () -> Unit,
    onDismiss: () -> Unit,
    onRouteMusicToHeadset: () -> Unit = {}
) {
    LaunchedEffect(Unit) {
        onRefresh()
    }

    BasicAlertDialog(onDismissRequest = onDismiss) {
        SpeakerOutputDialogCard(
            localOutput = localOutput,
            spotifyDevices = spotifyDevices,
            isLoadingDevices = isLoadingDevices,
            appLanguage = appLanguage,
            onRefresh = onRefresh,
            onSelectSpotifyDevice = onSelectSpotifyDevice,
            onOpenBluetoothSettings = onOpenBluetoothSettings,
            onDismiss = onDismiss,
            onRouteMusicToHeadset = onRouteMusicToHeadset
        )
    }
}

@Composable
fun SpeakerOutputDialogCard(
    localOutput: LocalAudioOutputInfo,
    spotifyDevices: List<SpotifyDeviceInfo>,
    isLoadingDevices: Boolean,
    appLanguage: GuestLanguage,
    onRefresh: () -> Unit,
    onSelectSpotifyDevice: (String) -> Unit,
    onOpenBluetoothSettings: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    onRouteMusicToHeadset: () -> Unit = {}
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
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.SpeakerGroup,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = s.speakersSheetTitle,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onRefresh, enabled = !isLoadingDevices) {
                    if (isLoadingDevices) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.Rounded.Refresh, contentDescription = s.refreshLabel)
                    }
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Local Bluetooth / USB / Device Audio Output
                Text(
                    text = s.localOutputSection,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = localOutputIcon(localOutput.type),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = localOutput.name,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = localOutputBadge(localOutput.type),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                                )
                            }
                        }

                        // Headset Protection Banner for quiet testing during development
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.HeadsetMic,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (appLanguage == GuestLanguage.DANISH) {
                                        "🎧 Headset Lyd-Beskyttelse: Lyd (TTS, stemme og musik) dirigeres til dit headset under test og udvikling!"
                                    } else {
                                        "🎧 Headset Audio Protection: Audio (TTS, voice and music) routes to your headset for quiet dev testing!"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }

                        val context = LocalContext.current
                        Button(
                            onClick = onRouteMusicToHeadset,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1DB954)),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Headphones, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color.White)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (appLanguage == GuestLanguage.DANISH) {
                                    "Spil musik i mit Headset 🎧"
                                } else {
                                    "Play Music in My Headset 🎧"
                                },
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White
                            )
                        }

                        FilledTonalButton(
                            onClick = {
                                runCatching {
                                    val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                                    val maxVol = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                                    val target = (0.85f * maxVol).roundToInt().coerceIn(1, maxVol)
                                    am.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Headset, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (appLanguage == GuestLanguage.DANISH) "Headset Lyd-Boost (85%) 🔊" else "Headset Volume Boost (85%) 🔊",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    val pm = context.packageManager
                                    val intent = pm.getLaunchIntentForPackage("com.spotify.music")
                                        ?: Intent(Intent.ACTION_VIEW, "https://open.spotify.com".toUri())
                                    context.startActivity(intent)
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.MusicNote, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color(0xFF1DB954))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (appLanguage == GuestLanguage.DANISH) "Åbn / Start Spotify App 🎵" else "Open Spotify App 🎵",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }

                        FilledTonalButton(
                            onClick = onOpenBluetoothSettings,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.BluetoothAudio, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(s.openBluetoothSettings)
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                // 2. Spotify Connect & Cast Devices
                Text(
                    text = s.spotifySpeakersSection,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color(0xFF1DB954)
                )

                if (spotifyDevices.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = s.noSpotifySpeakersFound,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                } else {
                    spotifyDevices.forEach { device ->
                        ElevatedCard(
                            onClick = { onSelectSpotifyDevice(device.id) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.elevatedCardColors(
                                containerColor = if (device.isActive) {
                                    Color(0xFF1DB954).copy(alpha = 0.16f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                }
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = spotifyDeviceIcon(device.type),
                                    contentDescription = null,
                                    tint = if (device.isActive) Color(0xFF1DB954) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(26.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = device.name,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val volLabel = device.volumePercent?.let { " • $it%" } ?: ""
                                    Text(
                                        text = "${device.type}$volLabel",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (device.isActive) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color(0xFF1DB954)
                                    ) {
                                        Text(
                                            text = s.activeSpeakerBadge,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) {
                    Text(s.close)
                }
            }
        }
    }
}

private fun localOutputIcon(type: LocalOutputType): ImageVector = when (type) {
    LocalOutputType.BLUETOOTH -> Icons.Rounded.BluetoothAudio
    LocalOutputType.USB -> Icons.Rounded.Usb
    LocalOutputType.WIRED_HEADSET -> Icons.Rounded.Headphones
    LocalOutputType.PHONE_SPEAKER -> Icons.Rounded.Speaker
}

private fun localOutputBadge(type: LocalOutputType): String = when (type) {
    LocalOutputType.BLUETOOTH -> "Bluetooth Audio (Music + DJ-MS Voice)"
    LocalOutputType.USB -> "USB Speaker / DAC (Music + DJ-MS Voice)"
    LocalOutputType.WIRED_HEADSET -> "AUX / Wired Output (Music + DJ-MS Voice)"
    LocalOutputType.PHONE_SPEAKER -> "Built-in Speaker (Music + DJ-MS Voice)"
}

private fun spotifyDeviceIcon(type: String): ImageVector = when (type.lowercase()) {
    "computer" -> Icons.Rounded.Computer
    "smartphone" -> Icons.Rounded.Smartphone
    "tablet" -> Icons.Rounded.TabletAndroid
    "tv" -> Icons.Rounded.Tv
    "castvideo", "castaudio" -> Icons.Rounded.CastConnected
    else -> Icons.Rounded.Speaker
}
