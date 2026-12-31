package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.domain.model.AccentColorOption

@Immutable
data class NeuColors(
    val isDark: Boolean,
    val base: Color,
    val surfaceElevated: Color,
    val surfaceInset: Color,
    val lightShadow: Color,
    val darkShadow: Color,
    val accent: Color,
    val accentPressed: Color,
    val accentSecondary: Color,
    val accentText: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val divider: Color,
    val error: Color,
    val success: Color
)

@Immutable
data class AccentPaletteSpec(
    val lightPrimary: Color,
    val lightPressed: Color,
    val lightSecondary: Color,
    val darkPrimary: Color,
    val darkPressed: Color,
    val darkSecondary: Color
)

fun accentPaletteSpec(option: AccentColorOption): AccentPaletteSpec = when (option) {
    AccentColorOption.CORAL -> AccentPaletteSpec(
        lightPrimary = Color(0xFFE86A42),
        lightPressed = Color(0xFFD45832),
        lightSecondary = Color(0xFF3B6694),
        darkPrimary = Color(0xFFF07850),
        darkPressed = Color(0xFFD8633C),
        darkSecondary = Color(0xFF6BA0D6)
    )
    AccentColorOption.BLUE -> AccentPaletteSpec(
        lightPrimary = Color(0xFF2F6FED),
        lightPressed = Color(0xFF2158CC),
        lightSecondary = Color(0xFF0E7C7B),
        darkPrimary = Color(0xFF558EFF),
        darkPressed = Color(0xFF3C74E8),
        darkSecondary = Color(0xFF52D1C6)
    )
    AccentColorOption.EMERALD -> AccentPaletteSpec(
        lightPrimary = Color(0xFF148A62),
        lightPressed = Color(0xFF0E6F4E),
        lightSecondary = Color(0xFF3B6694),
        darkPrimary = Color(0xFF26AD7C),
        darkPressed = Color(0xFF1D9267),
        darkSecondary = Color(0xFF6BA0D6)
    )
    AccentColorOption.INDIGO -> AccentPaletteSpec(
        lightPrimary = Color(0xFF5E54E8),
        lightPressed = Color(0xFF483FC9),
        lightSecondary = Color(0xFF0E7C7B),
        darkPrimary = Color(0xFF7F78FF),
        darkPressed = Color(0xFF655EE8),
        darkSecondary = Color(0xFF52D1C6)
    )
    AccentColorOption.ROSE -> AccentPaletteSpec(
        lightPrimary = Color(0xFFD94467),
        lightPressed = Color(0xFFBA3152),
        lightSecondary = Color(0xFF3B6694),
        darkPrimary = Color(0xFFEE6483),
        darkPressed = Color(0xFFD44D6B),
        darkSecondary = Color(0xFF74A8DD)
    )
    AccentColorOption.AMBER -> AccentPaletteSpec(
        lightPrimary = Color(0xFFC96810),
        lightPressed = Color(0xFFAA5509),
        lightSecondary = Color(0xFF355F8A),
        darkPrimary = Color(0xFFE58529),
        darkPressed = Color(0xFFC96E1A),
        darkSecondary = Color(0xFF73A9DE)
    )
}

val LightNeuColors = NeuColors(
    isDark = false,
    base = Color(0xFFE9EDF3),
    surfaceElevated = Color(0xFFF1F5FA),
    surfaceInset = Color(0xFFDCE2EC),
    lightShadow = Color(0xFFFFFFFF),
    darkShadow = Color(0xFFBFC8D6),
    accent = Color(0xFFE86A42),
    accentPressed = Color(0xFFD45832),
    accentSecondary = Color(0xFF3B6694),
    accentText = Color(0xFFFFFFFF),
    textPrimary = Color(0xFF1A2230),
    textSecondary = Color(0xFF586477),
    divider = Color(0xFFCFD7E4),
    error = Color(0xFFD9383A),
    success = Color(0xFF1C8C58)
)

val DarkNeuColors = NeuColors(
    isDark = true,
    base = Color(0xFF1D222B),
    surfaceElevated = Color(0xFF242A35),
    surfaceInset = Color(0xFF151920),
    lightShadow = Color(0xFF323A49),
    darkShadow = Color(0xFF0E1117),
    accent = Color(0xFFF07850),
    accentPressed = Color(0xFFD8633C),
    accentSecondary = Color(0xFF6BA0D6),
    accentText = Color(0xFFFFFFFF),
    textPrimary = Color(0xFFF0F4F9),
    textSecondary = Color(0xFF98A4B8),
    divider = Color(0xFF2E3644),
    error = Color(0xFFFF6B6D),
    success = Color(0xFF3FD08F)
)

fun buildNeuColors(isDark: Boolean, accentOption: AccentColorOption): NeuColors {
    val spec = accentPaletteSpec(accentOption)
    val base = if (isDark) DarkNeuColors else LightNeuColors
    return base.copy(
        accent = if (isDark) spec.darkPrimary else spec.lightPrimary,
        accentPressed = if (isDark) spec.darkPressed else spec.lightPressed,
        accentSecondary = if (isDark) spec.darkSecondary else spec.lightSecondary
    )
}

val LocalNeuColors = staticCompositionLocalOf { LightNeuColors }
