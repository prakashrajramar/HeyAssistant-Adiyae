package com.heyassistant.ai.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.heyassistant.ai.domain.model.AssistantState
import com.heyassistant.ai.presentation.theme.CosmicPurple
import com.heyassistant.ai.presentation.theme.ElectricBlue
import com.heyassistant.ai.presentation.theme.ErrorRose
import com.heyassistant.ai.presentation.theme.NeonCyan
import com.heyassistant.ai.presentation.theme.ObsidianBlack
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Large animated circular AI voice orb with reactive gradient rings and state-driven motion.
 */
@Composable
fun VoiceOrb(
    state: AssistantState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 176.dp
) {
    val infiniteTransition = rememberInfiniteTransition(label = "voice_orb")

    val rotationAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (state) {
                    is AssistantState.Processing -> 2200
                    is AssistantState.Listening -> 4200
                    is AssistantState.Speaking -> 3400
                    else -> 9000
                },
                easing = LinearEasing
            )
        ),
        label = "orb_rotation"
    )

    val breathingPulse by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_pulse"
    )

    val audioLevel = (state as? AssistantState.Listening)?.audioLevelNormalized ?: 0f
    val smoothAudio by animateFloatAsState(
        targetValue = when (state) {
            is AssistantState.Listening -> 0.25f + (audioLevel * 0.75f)
            is AssistantState.Speaking -> 0.55f
            is AssistantState.Processing -> 0.4f
            else -> 0.1f
        },
        animationSpec = tween(140),
        label = "audio_level"
    )

    val primaryColor by animateColorAsState(
        targetValue = when (state) {
            is AssistantState.Error -> ErrorRose
            is AssistantState.Listening -> NeonCyan
            is AssistantState.Processing -> CosmicPurple
            is AssistantState.Speaking -> ElectricBlue
            AssistantState.Idle -> NeonCyan
        },
        animationSpec = tween(350),
        label = "orb_primary"
    )

    val secondaryColor by animateColorAsState(
        targetValue = when (state) {
            is AssistantState.Error -> Color(0xFFFF9F43)
            is AssistantState.Listening -> ElectricBlue
            is AssistantState.Processing -> NeonCyan
            is AssistantState.Speaking -> CosmicPurple
            AssistantState.Idle -> CosmicPurple
        },
        animationSpec = tween(350),
        label = "orb_secondary"
    )

    val stateLabel = when (state) {
        AssistantState.Idle -> "Hey Assistant idle. Tap orb to talk."
        is AssistantState.Listening -> "Listening to your voice."
        is AssistantState.Processing -> "Thinking about your request."
        is AssistantState.Speaking -> "Speaking response."
        is AssistantState.Error -> "Assistant error. Tap to retry."
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .semantics { contentDescription = stateLabel }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val baseRadius = this.size.minDimension * 0.30f

            // Outer ambient glow
            val outerGlowRadius = baseRadius * (1.42f + smoothAudio * 0.30f) * breathingPulse
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = 0.26f),
                        secondaryColor.copy(alpha = 0.10f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = outerGlowRadius
                ),
                radius = outerGlowRadius,
                center = center
            )

            // Reactive harmonic rings
            val ringCount = 3
            for (i in 0 until ringCount) {
                val ringRadius = baseRadius * (1.06f + i * 0.15f + smoothAudio * (0.09f * (i + 1)))
                val ringAlpha = (0.45f - i * 0.12f).coerceAtLeast(0.10f)
                rotate(degrees = rotationAngle * if (i % 2 == 0) 1f else -0.7f, pivot = center) {
                    drawCircle(
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                primaryColor.copy(alpha = ringAlpha),
                                secondaryColor.copy(alpha = ringAlpha * 0.7f),
                                ElectricBlue.copy(alpha = ringAlpha * 0.4f),
                                primaryColor.copy(alpha = ringAlpha)
                            ),
                            center = center
                        ),
                        radius = ringRadius,
                        center = center,
                        style = Stroke(width = (3.5f - i * 0.8f).dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }

            // Processing / Listening orbital nodes
            if (state is AssistantState.Processing || state is AssistantState.Listening || state is AssistantState.Speaking) {
                val orbitRadius = baseRadius * 1.24f
                for (dot in 0 until 6) {
                    val angleRad = ((rotationAngle + dot * 60f) * PI / 180.0)
                    val dx = center.x + (orbitRadius * cos(angleRad)).toFloat()
                    val dy = center.y + (orbitRadius * sin(angleRad)).toFloat()
                    drawCircle(
                        color = if (dot % 2 == 0) primaryColor else secondaryColor,
                        radius = (2.5f + smoothAudio * 2.5f).dp.toPx(),
                        center = Offset(dx, dy)
                    )
                }
            }

            // Core gradient sphere
            val coreRadius = baseRadius * (0.94f + smoothAudio * 0.12f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = 0.92f),
                        ElectricBlue.copy(alpha = 0.88f),
                        secondaryColor.copy(alpha = 0.92f),
                        ObsidianBlack.copy(alpha = 0.95f)
                    ),
                    center = Offset(center.x - coreRadius * 0.25f, center.y - coreRadius * 0.25f),
                    radius = coreRadius * 1.4f
                ),
                radius = coreRadius,
                center = center
            )
        }
    }
}
