package com.heyassistant.ai.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.heyassistant.ai.domain.model.AssistantState
import com.heyassistant.ai.presentation.theme.CosmicPurple
import com.heyassistant.ai.presentation.theme.ElectricBlue
import com.heyassistant.ai.presentation.theme.ErrorRose
import com.heyassistant.ai.presentation.theme.NeonCyan
import com.heyassistant.ai.presentation.theme.ObsidianBlack
import com.heyassistant.ai.presentation.theme.TextPrimary

@Composable
fun MicButton(
    state: AssistantState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isListening = state is AssistantState.Listening
    val isSpeaking = state is AssistantState.Speaking
    val isProcessing = state is AssistantState.Processing

    val pulseTransition = rememberInfiniteTransition(label = "mic_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isListening) 1.14f else 1.03f,
        animationSpec = infiniteRepeatable(
            animation = tween(750),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mic_scale"
    )

    val buttonScale by animateFloatAsState(
        targetValue = if (isListening) pulseScale else 1f,
        animationSpec = tween(200),
        label = "button_scale"
    )

    val startColor by animateColorAsState(
        targetValue = when {
            isListening -> NeonCyan
            isSpeaking -> ErrorRose
            else -> ElectricBlue
        },
        label = "mic_start_color"
    )
    val endColor by animateColorAsState(
        targetValue = when {
            isListening -> ElectricBlue
            isSpeaking -> CosmicPurple
            else -> CosmicPurple
        },
        label = "mic_end_color"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(64.dp)
            .scale(buttonScale)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(startColor, endColor)))
            .clickable(enabled = !isProcessing, onClick = onClick)
    ) {
        when {
            isProcessing -> CircularProgressIndicator(
                color = TextPrimary,
                strokeWidth = 2.5.dp,
                modifier = Modifier.size(26.dp)
            )
            isListening -> Icon(
                imageVector = Icons.Rounded.GraphicEq,
                contentDescription = "Listening, tap to stop",
                tint = ObsidianBlack,
                modifier = Modifier.size(30.dp)
            )
            isSpeaking -> Icon(
                imageVector = Icons.Rounded.Stop,
                contentDescription = "Stop speaking",
                tint = Color.White,
                modifier = Modifier.size(28.dp)
            )
            else -> Icon(
                imageVector = Icons.Rounded.Mic,
                contentDescription = "Tap to speak",
                tint = Color.White,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}
