package com.tankwars2026.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tankwars2026.ui.theme.TacticalColors
import kotlin.math.sin

@Composable
fun MainMenuScreen(
    soundEnabled: Boolean,
    onQuickPlay: () -> Unit,
    onCustomMatch: () -> Unit,
    onToggleSound: () -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "menuAnim")
    val tracerProgress by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "tracer"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        // Live atmospheric tactical 2D backdrop
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Dusk sky gradient
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF070B16),
                        Color(0xFF14213D),
                        Color(0xFF3E3B63),
                        Color(0xFF8C4A3E)
                    )
                )
            )

            // Distant mountains
            val farPath = Path().apply {
                moveTo(0f, h)
                lineTo(0f, h * 0.66f)
                lineTo(w * 0.18f, h * 0.48f)
                lineTo(w * 0.36f, h * 0.61f)
                lineTo(w * 0.58f, h * 0.42f)
                lineTo(w * 0.78f, h * 0.58f)
                lineTo(w, h * 0.46f)
                lineTo(w, h)
                close()
            }
            drawPath(farPath, Color(0xFF141D30))

            // Foreground ridge
            val nearPath = Path().apply {
                moveTo(0f, h)
                lineTo(0f, h * 0.78f)
                lineTo(w * 0.22f, h * 0.70f)
                lineTo(w * 0.46f, h * 0.80f)
                lineTo(w * 0.74f, h * 0.69f)
                lineTo(w, h * 0.77f)
                lineTo(w, h)
                close()
            }
            drawPath(nearPath, Color(0xFF0B111E))

            // Animated ballistic tracer arc across the sky
            val startX = w * 0.16f
            val startY = h * 0.71f
            val endX = w * 0.84f
            val endY = h * 0.71f
            val arcPath = Path()
            val steps = 36
            for (i in 0..steps) {
                val t = (i.toFloat() / steps) * tracerProgress
                val px = startX + (endX - startX) * t
                val py = startY - sin(t * Math.PI).toFloat() * (h * 0.46f)
                if (i == 0) arcPath.moveTo(px, py) else arcPath.lineTo(px, py)
            }
            drawPath(
                path = arcPath,
                brush = Brush.horizontalGradient(
                    listOf(Color.Transparent, Color(0x88F59E0B), Color(0xFFFDE047))
                ),
                style = Stroke(width = 3.5f, cap = StrokeCap.Round)
            )
            val headX = startX + (endX - startX) * tracerProgress
            val headY = startY - sin(tracerProgress * Math.PI).toFloat() * (h * 0.46f)
            drawCircle(Color(0xFFFDE047), radius = 6f, center = Offset(headX, headY))
            drawCircle(Color(0x55F59E0B), radius = 16f, center = Offset(headX, headY))

            // Left tank silhouette
            val tx = w * 0.15f
            val ty = h * 0.72f
            drawLine(
                color = TacticalColors.AccentCyan,
                start = Offset(tx, ty - 8f),
                end = Offset(tx + 28f, ty - 26f),
                strokeWidth = 5f,
                cap = StrokeCap.Round
            )
            drawRoundRect(
                color = Color(0xFF1E293B),
                topLeft = Offset(tx - 24f, ty - 8f),
                size = androidx.compose.ui.geometry.Size(48f, 14f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(5f, 5f)
            )
        }

        // Sound toggle top-right
        IconButton(
            onClick = onToggleSound,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(16.dp)
                .background(TacticalColors.GlassPanel, RoundedCornerShape(12.dp))
        ) {
            Icon(
                imageVector = if (soundEnabled) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                contentDescription = "Toggle Sound",
                tint = TacticalColors.TextPrimary
            )
        }

        // Center Title & CTA Panel
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                color = Color(0x3338BDF8),
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, Color(0x6638BDF8))
            ) {
                Text(
                    text = "CLASSIC 1986 RULES • MODERN TACTICAL EDITION",
                    color = TacticalColors.AccentCyan,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 1.6.sp,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "TANK WARS",
                style = MaterialTheme.typography.displayLarge,
                color = TacticalColors.TextPrimary
            )
            Text(
                text = "FOREVER",
                fontSize = 26.sp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 8.sp,
                color = TacticalColors.AccentAmber
            )

            Spacer(modifier = Modifier.height(28.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Button(
                    onClick = onQuickPlay,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TacticalColors.AccentAmber,
                        contentColor = Color(0xFF1A0F02)
                    ),
                    modifier = Modifier.height(52.dp)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "QUICK BATTLE",
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.2.sp
                    )
                }

                OutlinedButton(
                    onClick = onCustomMatch,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.5.dp, TacticalColors.AccentCyan),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = TacticalColors.GlassPanel,
                        contentColor = TacticalColors.TextPrimary
                    ),
                    modifier = Modifier.height(52.dp)
                ) {
                    Icon(Icons.Default.Tune, contentDescription = null, tint = TacticalColors.AccentCyan)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "CUSTOM MATCH",
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    )
                }
            }
        }
    }
}
