package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val CombatDarkColorScheme = darkColorScheme(
    primary = CombatColors.CyanNeon,
    onPrimary = CombatColors.DeepSpace,
    secondary = CombatColors.AmberGold,
    onSecondary = CombatColors.DeepSpace,
    tertiary = CombatColors.PurpleCareer,
    onTertiary = Color.White,
    background = CombatColors.DeepSpace,
    onBackground = CombatColors.SlateText,
    surface = CombatColors.CockpitBg,
    onSurface = CombatColors.SlateText,
    surfaceVariant = CombatColors.PanelCard,
    onSurfaceVariant = CombatColors.SlateMuted,
    error = CombatColors.RoseAlert,
    onError = Color.White,
    outline = CombatColors.BorderLight
)

@Composable
fun CombatRoadTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CombatDarkColorScheme,
        typography = CombatRoadTypography,
        content = content
    )
}
