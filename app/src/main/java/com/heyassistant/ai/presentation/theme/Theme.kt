package com.heyassistant.ai.presentation.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val HeyAssistantColorScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = ObsidianBlack,
    primaryContainer = NavyCard,
    onPrimaryContainer = TextPrimary,
    secondary = CosmicPurple,
    onSecondary = TextPrimary,
    secondaryContainer = NavySurface,
    onSecondaryContainer = SoftLavender,
    tertiary = ElectricBlue,
    onTertiary = TextPrimary,
    background = DeepNavy,
    onBackground = TextPrimary,
    surface = NavySurface,
    onSurface = TextPrimary,
    surfaceVariant = NavyCard,
    onSurfaceVariant = TextSecondary,
    outline = NavyBorder,
    error = ErrorRose,
    onError = ObsidianBlack
)

@Composable
fun HeyAssistantTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = HeyAssistantColorScheme,
        typography = HeyAssistantTypography,
        content = content
    )
}
