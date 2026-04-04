package com.project1.auramax_zenith.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val AppColorScheme = darkColorScheme(
    primary = ElectricCyan,
    secondary = NeonPurple,
    tertiary = White,
    background = DeepBlack,
    surface = DeepBlackLighter,
    onPrimary = DeepBlack,
    onSecondary = DeepBlack,
    onTertiary = DeepBlack,
    onBackground = White,
    onSurface = White
)

@Composable
fun AuraMaxZenithTheme(
    content: @Composable () -> Unit
) {
    // We enforce Dark Mode and the custom color palette across the entire app
    MaterialTheme(
        colorScheme = AppColorScheme,
        typography = Typography,
        content = content
    )
}