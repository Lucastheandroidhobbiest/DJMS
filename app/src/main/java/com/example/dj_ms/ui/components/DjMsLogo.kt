package com.example.dj_ms.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dj_ms.ui.theme.Dj_MSTheme
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun DjMsLogo(
    modifier: Modifier = Modifier,
    size: Dp = 156.dp,
    isLive: Boolean = false,
    showWordmark: Boolean = true,
    wordmarkColor: Color = MaterialTheme.colorScheme.onBackground
) {
    val transition = rememberInfiniteTransition(label = "djms_logo_anim")
    val spinDegrees by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isLive) 4200 else 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "vinyl_spin"
    )
    val wavePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isLive) 1200 else 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "eq_wave"
    )

    val neonCyan = Color(0xFF00E5FF)
    val neonMagenta = Color(0xFFFF2E93)
    val neonViolet = Color(0xFF7C4DFF)
    val spotifyGreen = Color(0xFF1DB954)
    val vinylDark = Color(0xFF14121D)
    val vinylRim = Color(0xFF272338)

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(size)
        ) {
            Canvas(modifier = Modifier.size(size)) {
                val canvasSize = this.size.minDimension
                val center = Offset(this.size.width / 2f, this.size.height / 2f)
                val outerRadius = canvasSize * 0.48f

                // Outer neon halo glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            (if (isLive) spotifyGreen else neonViolet).copy(alpha = 0.45f),
                            neonMagenta.copy(alpha = 0.22f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = canvasSize * 0.52f
                    ),
                    radius = canvasSize * 0.52f,
                    center = center
                )

                // Neon outer ring
                drawCircle(
                    brush = Brush.sweepGradient(
                        colors = listOf(neonCyan, neonViolet, neonMagenta, spotifyGreen, neonCyan),
                        center = center
                    ),
                    radius = outerRadius,
                    center = center,
                    style = Stroke(width = canvasSize * 0.032f)
                )

                // Spinning vinyl disc + grooves + sheen
                rotate(degrees = spinDegrees, pivot = center) {
                    val discRadius = outerRadius * 0.92f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(vinylRim, vinylDark, Color(0xFF0B0A11)),
                            center = center,
                            radius = discRadius
                        ),
                        radius = discRadius,
                        center = center
                    )

                    // Subtle vinyl record grooves
                    val grooveFractions = listOf(0.82f, 0.72f, 0.62f, 0.52f)
                    grooveFractions.forEachIndexed { idx, frac ->
                        drawCircle(
                            color = Color.White.copy(alpha = if (idx % 2 == 0) 0.09f else 0.05f),
                            radius = discRadius * frac,
                            center = center,
                            style = Stroke(width = canvasSize * 0.008f)
                        )
                    }

                    // Diagonal glossy light reflection arc on vinyl
                    drawArc(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.20f),
                                Color.Transparent
                            )
                        ),
                        startAngle = -55f,
                        sweepAngle = 42f,
                        useCenter = false,
                        topLeft = Offset(center.x - discRadius * 0.78f, center.y - discRadius * 0.78f),
                        size = Size(discRadius * 1.56f, discRadius * 1.56f),
                        style = Stroke(width = canvasSize * 0.06f, cap = StrokeCap.Round)
                    )
                    drawArc(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                neonCyan.copy(alpha = 0.22f),
                                Color.Transparent
                            )
                        ),
                        startAngle = 125f,
                        sweepAngle = 40f,
                        useCenter = false,
                        topLeft = Offset(center.x - discRadius * 0.78f, center.y - discRadius * 0.78f),
                        size = Size(discRadius * 1.56f, discRadius * 1.56f),
                        style = Stroke(width = canvasSize * 0.05f, cap = StrokeCap.Round)
                    )
                }

                // Center label disc with vibrant gradient
                val labelRadius = outerRadius * 0.44f
                drawCircle(
                    brush = Brush.linearGradient(
                        colors = if (isLive) {
                            listOf(spotifyGreen, neonCyan, neonViolet)
                        } else {
                            listOf(neonViolet, neonMagenta, neonCyan)
                        },
                        start = Offset(center.x - labelRadius, center.y - labelRadius),
                        end = Offset(center.x + labelRadius, center.y + labelRadius)
                    ),
                    radius = labelRadius,
                    center = center
                )

                // Animated 5-bar equalizer icon in the center of the vinyl label
                val barCount = 5
                val barWidth = labelRadius * 0.16f
                val barSpacing = labelRadius * 0.11f
                val totalWidth = barCount * barWidth + (barCount - 1) * barSpacing
                val startX = center.x - totalWidth / 2f
                val baseHeights = listOf(0.45f, 0.85f, 1.0f, 0.75f, 0.50f)

                for (i in 0 until barCount) {
                    val pulse = if (isLive) {
                        0.55f + 0.45f * ((sin(wavePhase + i * 1.15f) + 1f) / 2f)
                    } else {
                        0.75f + 0.25f * ((sin(wavePhase + i * 0.9f) + 1f) / 2f)
                    }
                    val maxBarHeight = labelRadius * 1.05f
                    val h = maxBarHeight * baseHeights[i] * pulse
                    val x = startX + i * (barWidth + barSpacing)
                    val y = center.y - h / 2f

                    drawRoundRect(
                        color = Color.White,
                        topLeft = Offset(x, y),
                        size = Size(barWidth, h),
                        cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                    )
                }

                // Stylized turntable tonearm on top-right edge
                val pivot = Offset(center.x + outerRadius * 0.78f, center.y - outerRadius * 0.66f)
                val tip = Offset(center.x + outerRadius * 0.42f, center.y + outerRadius * 0.22f)
                drawLine(
                    color = Color.White.copy(alpha = 0.85f),
                    start = pivot,
                    end = tip,
                    strokeWidth = canvasSize * 0.025f,
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = neonCyan,
                    radius = canvasSize * 0.045f,
                    center = pivot
                )
                drawCircle(
                    color = vinylDark,
                    radius = canvasSize * 0.02f,
                    center = pivot
                )
            }
        }

        if (showWordmark) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "DJ-MS",
                style = MaterialTheme.typography.displaySmall.copy(
                    fontWeight = FontWeight.Black,
                    letterSpacing = 4.sp
                ),
                color = wordmarkColor
            )
            Text(
                text = "YOUR DIGITAL PARTY DJ",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 2.5.sp
                ),
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun DjMsLogoPreview() {
    Dj_MSTheme {
        DjMsLogo(isLive = true)
    }
}
