package com.example.dj_ms.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.dj_ms.model.GuestLanguage
import com.example.dj_ms.ui.theme.Dj_MSTheme

@Composable
fun DanishFlag(
    modifier: Modifier = Modifier,
    width: Dp = 92.dp,
    height: Dp = 62.dp
) {
    Canvas(
        modifier = modifier
            .size(width = width, height = height)
            .clip(RoundedCornerShape(10.dp))
            .border(1.dp, Color.Black.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
    ) {
        val w = size.width
        val h = size.height
        val red = Color(0xFFC8102E)
        val crossThickness = h * 0.16f
        val verticalX = w * 0.34f
        val horizontalY = (h - crossThickness) / 2f

        drawRect(color = red, size = size)
        // Horizontal white bar
        drawRect(
            color = Color.White,
            topLeft = Offset(0f, horizontalY),
            size = Size(w, crossThickness)
        )
        // Vertical white Nordic bar
        drawRect(
            color = Color.White,
            topLeft = Offset(verticalX, 0f),
            size = Size(crossThickness, h)
        )
    }
}

@Composable
fun EnglishFlag(
    modifier: Modifier = Modifier,
    width: Dp = 92.dp,
    height: Dp = 62.dp
) {
    Canvas(
        modifier = modifier
            .size(width = width, height = height)
            .clip(RoundedCornerShape(10.dp))
            .border(1.dp, Color.Black.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
    ) {
        val w = size.width
        val h = size.height
        val navy = Color(0xFF012169)
        val red = Color(0xFFC8102E)

        drawRect(color = navy, size = size)

        // White diagonals
        val whiteDiagStroke = h * 0.19f
        drawLine(
            color = Color.White,
            start = Offset(0f, 0f),
            end = Offset(w, h),
            strokeWidth = whiteDiagStroke
        )
        drawLine(
            color = Color.White,
            start = Offset(w, 0f),
            end = Offset(0f, h),
            strokeWidth = whiteDiagStroke
        )

        // Red diagonals
        val redDiagStroke = h * 0.08f
        drawLine(
            color = red,
            start = Offset(0f, 0f),
            end = Offset(w, h),
            strokeWidth = redDiagStroke
        )
        drawLine(
            color = red,
            start = Offset(w, 0f),
            end = Offset(0f, h),
            strokeWidth = redDiagStroke
        )

        // White central cross
        val whiteCross = h * 0.30f
        drawRect(
            color = Color.White,
            topLeft = Offset(0f, (h - whiteCross) / 2f),
            size = Size(w, whiteCross)
        )
        drawRect(
            color = Color.White,
            topLeft = Offset((w - whiteCross) / 2f, 0f),
            size = Size(whiteCross, h)
        )

        // Red central St George cross
        val redCross = h * 0.18f
        drawRect(
            color = red,
            topLeft = Offset(0f, (h - redCross) / 2f),
            size = Size(w, redCross)
        )
        drawRect(
            color = red,
            topLeft = Offset((w - redCross) / 2f, 0f),
            size = Size(redCross, h)
        )
    }
}

@Composable
fun CompactFlagButton(
    language: GuestLanguage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FilledTonalIconButton(
        onClick = onClick,
        modifier = modifier
    ) {
        if (language == GuestLanguage.DANISH) {
            DanishFlag(width = 28.dp, height = 20.dp)
        } else {
            EnglishFlag(width = 28.dp, height = 20.dp)
        }
    }
}

@Composable
fun LanguageSelectionScreen(
    isPreparingNewParty: Boolean,
    onSelectLanguage: (GuestLanguage) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            DjMsLogo(
                size = 152.dp,
                isLive = false,
                showWordmark = true
            )

            Spacer(modifier = Modifier.height(28.dp))

            Text(
                text = if (isPreparingNewParty) {
                    "Ready for a New Party!\nKlar til en ny fest!"
                } else {
                    "Choose Language\nVælg sprog"
                },
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onBackground
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Tap a flag to set up DJ-MS • Tryk på et flag for at starte",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(28.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                FlagChoiceCard(
                    label = "Dansk",
                    sublabel = "Danish",
                    onClick = { onSelectLanguage(GuestLanguage.DANISH) },
                    modifier = Modifier.weight(1f)
                ) {
                    DanishFlag(width = 104.dp, height = 70.dp)
                }

                FlagChoiceCard(
                    label = "English",
                    sublabel = "Engelsk",
                    onClick = { onSelectLanguage(GuestLanguage.ENGLISH) },
                    modifier = Modifier.weight(1f)
                ) {
                    EnglishFlag(width = 104.dp, height = 70.dp)
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Guests can always text in both English & Danish — DJ-MS replies to each guest in their own language.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }
        }
    }
}

@Composable
private fun FlagChoiceCard(
    label: String,
    sublabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    flagContent: @Composable () -> Unit
) {
    ElevatedCard(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 22.dp, horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            flagContent()
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
                )
                Text(
                    text = sublabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Preview(showBackground = true, device = "id:pixel_6")
@Composable
private fun LanguageSelectionScreenPreview() {
    Dj_MSTheme {
        LanguageSelectionScreen(
            isPreparingNewParty = false,
            onSelectLanguage = {}
        )
    }
}
