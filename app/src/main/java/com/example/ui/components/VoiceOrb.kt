package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.AssistantState
import com.example.ui.theme.Indigo400
import com.example.ui.theme.Indigo500
import com.example.ui.theme.Pink400
import com.example.ui.theme.Purple400
import com.example.ui.theme.Purple500
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate800
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun VoiceOrb(
    state: AssistantState,
    amplitude: Float,
    modifier: Modifier = Modifier,
    orbSize: Dp = 200.dp,
    onClick: () -> Unit = {}
) {
    val infiniteTransition = rememberInfiniteTransition(label = "orb_transition")

    // Breathing pulse
    val breathingPulse by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    // Waveform phase animation
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wavePhase"
    )

    // Rotation for vortex / orbit nodes
    val rotationAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(8000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )

    // Dynamic color gradients based on state
    val (coreColors, accentGlow) = when (state) {
        AssistantState.LISTENING -> listOf(
            Indigo400,
            Color(0xFF38BDF8),
            Purple400
        ) to Color(0x6638BDF8)

        AssistantState.SPEAKING -> listOf(
            Indigo500,
            Purple500,
            Pink400,
            Color(0xFFFB7185)
        ) to Color(0x66EC4899)

        AssistantState.PROCESSING -> listOf(
            Indigo500,
            Purple400,
            Color(0xFFA855F7)
        ) to Color(0x66818CF8)

        AssistantState.ERROR -> listOf(
            Color(0xFFF43F5E),
            Color(0xFFFB7185)
        ) to Color(0x66F43F5E)

        AssistantState.IDLE -> listOf(
            Indigo500,
            Purple500,
            Pink400
        ) to Color(0x446366F1)
    }

    val dynamicScale = when (state) {
        AssistantState.LISTENING -> 1f + (amplitude * 0.7f)
        AssistantState.SPEAKING -> breathingPulse * 1.08f + (amplitude * 0.4f)
        AssistantState.PROCESSING -> breathingPulse * 1.04f
        else -> breathingPulse
    }

    Box(
        modifier = modifier
            .size(orbSize)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2, size.height / 2)
            val maxRadius = size.minDimension / 2
            val baseRadius = maxRadius * 0.55f * dynamicScale

            // 1. Concentric structural rings (Elegant Dark signature)
            drawCircle(
                color = Slate800.copy(alpha = 0.35f * breathingPulse),
                radius = maxRadius * 0.95f,
                center = center,
                style = Stroke(width = 1.5f)
            )

            drawCircle(
                color = Slate700.copy(alpha = 0.45f),
                radius = maxRadius * 0.80f,
                center = center,
                style = Stroke(width = 1.5f)
            )

            // 2. Outer acoustic ripples when active
            if (state == AssistantState.SPEAKING || state == AssistantState.LISTENING) {
                for (i in 1..3) {
                    val rippleRadius = baseRadius + (i * 16f * (1f + amplitude * 1.2f))
                    drawCircle(
                        color = accentGlow.copy(alpha = (0.35f / i)),
                        radius = rippleRadius,
                        center = center,
                        style = Stroke(width = 2f)
                    )
                }
            }

            // 3. Radial ambient glow aura (Indigo -> Purple -> Pink)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        coreColors.first().copy(alpha = 0.35f),
                        coreColors.getOrElse(1) { coreColors.first() }.copy(alpha = 0.15f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = baseRadius * 1.6f
                ),
                radius = baseRadius * 1.6f,
                center = center
            )

            // 4. Glowing core orb
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = coreColors + coreColors.first(),
                    center = center
                ),
                radius = baseRadius,
                center = center
            )

            // 5. Inner soft lighting
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.35f), Color.Transparent),
                    center = Offset(center.x - baseRadius * 0.25f, center.y - baseRadius * 0.25f),
                    radius = baseRadius * 0.75f
                ),
                radius = baseRadius * 0.7f,
                center = Offset(center.x - baseRadius * 0.25f, center.y - baseRadius * 0.25f)
            )

            // 6. Orbiting energetic nodes
            val numParticles = 4
            for (i in 0 until numParticles) {
                val rad = Math.toRadians((rotationAngle + (i * 360f / numParticles)).toDouble())
                val orbitRadius = baseRadius * 0.95f
                val px = center.x + (orbitRadius * cos(rad)).toFloat()
                val py = center.y + (orbitRadius * sin(rad)).toFloat()
                drawCircle(
                    color = coreColors.getOrElse(i % coreColors.size) { Color.White }.copy(alpha = 0.85f),
                    radius = 3.5f + (amplitude * 5f),
                    center = Offset(px, py)
                )
            }

            // 7. Central Audio Equalizer Bars (5 vertical rounded bars from Design HTML)
            val barWidth = 4.5f.dp.toPx()
            val barSpacing = 4.5f.dp.toPx()
            val barColors = listOf(
                Indigo400,
                Purple400,
                Color.White,
                Purple400,
                Indigo400
            )
            val baseHeights = listOf(0.40f, 0.70f, 1.00f, 0.70f, 0.40f)
            val totalBarWidth = (5 * barWidth) + (4 * barSpacing)
            val startX = center.x - (totalBarWidth / 2f)

            for (i in 0 until 5) {
                val waveOffset = sin(wavePhase + (i * 0.8f)) * 0.25f
                val activityMultiplier = when (state) {
                    AssistantState.LISTENING -> (0.35f + amplitude * 1.4f + waveOffset).coerceIn(0.2f, 1.3f)
                    AssistantState.SPEAKING -> (0.50f + amplitude * 1.2f + waveOffset).coerceIn(0.25f, 1.3f)
                    AssistantState.PROCESSING -> (0.45f + waveOffset).coerceIn(0.2f, 1.0f)
                    else -> (0.30f + waveOffset * 0.4f).coerceIn(0.15f, 0.6f)
                }
                val barHeight = (baseRadius * 0.85f) * baseHeights[i] * activityMultiplier
                val x = startX + (i * (barWidth + barSpacing))
                val y = center.y - (barHeight / 2f)

                drawRoundRect(
                    color = barColors[i],
                    topLeft = Offset(x, y),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                )
            }
        }
    }
}

