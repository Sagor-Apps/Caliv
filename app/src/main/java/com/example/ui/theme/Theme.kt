package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import com.example.domain.model.AccentColorOption
import com.example.domain.model.AppLanguage
import com.example.domain.model.ThemeMode

private val CalivShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp)
)

@Composable
fun CalivTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    accentColor: AccentColorOption = AccentColorOption.CORAL,
    language: AppLanguage = AppLanguage.EN,
    useBanglaDigits: Boolean = false,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val neuColors = remember(isDark, accentColor) {
        buildNeuColors(isDark = isDark, accentOption = accentColor)
    }
    val m3Scheme = remember(isDark, neuColors) {
        if (isDark) {
            darkColorScheme(
                primary = neuColors.accent,
                onPrimary = neuColors.accentText,
                secondary = neuColors.accentSecondary,
                background = neuColors.base,
                onBackground = neuColors.textPrimary,
                surface = neuColors.base,
                onSurface = neuColors.textPrimary,
                surfaceVariant = neuColors.surfaceInset,
                onSurfaceVariant = neuColors.textSecondary,
                error = neuColors.error,
                outline = neuColors.divider
            )
        } else {
            lightColorScheme(
                primary = neuColors.accent,
                onPrimary = neuColors.accentText,
                secondary = neuColors.accentSecondary,
                background = neuColors.base,
                onBackground = neuColors.textPrimary,
                surface = neuColors.base,
                onSurface = neuColors.textPrimary,
                surfaceVariant = neuColors.surfaceInset,
                onSurfaceVariant = neuColors.textSecondary,
                error = neuColors.error,
                outline = neuColors.divider
            )
        }
    }

    val typography = remember(language, useBanglaDigits) {
        buildCalivTypography(language, useBanglaDigits)
    }

    CompositionLocalProvider(LocalNeuColors provides neuColors) {
        MaterialTheme(
            colorScheme = m3Scheme,
            typography = typography,
            shapes = CalivShapes,
            content = content
        )
    }
}
