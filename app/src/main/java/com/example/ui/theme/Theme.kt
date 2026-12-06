package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.model.AppThemeStyle

@Immutable
data class ForgeExtendedColors(
    val background: Color,
    val cardSurface: Color,
    val cardElevated: Color,
    val cardBorder: Color,
    val inputBorder: Color,
    val cyanAccent: Color,
    val blueAccent: Color,
    val emeraldFill: Color,
    val emeraldButton: Color,
    val emeraldAccent: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color
)

val LocalForgeColors = staticCompositionLocalOf {
    ForgeExtendedColors(
        background = ForgeBgDeepNavy,
        cardSurface = ForgeCardDark,
        cardElevated = ForgeCardElevated,
        cardBorder = ForgeCardBorder,
        inputBorder = ForgeInputBorder,
        cyanAccent = ForgeCyan,
        blueAccent = ForgeBlue,
        emeraldFill = ForgeEmeraldFill,
        emeraldButton = ForgeEmeraldButton,
        emeraldAccent = ForgeEmeraldAccent,
        textPrimary = ForgeTextPrimary,
        textSecondary = ForgeTextSecondary,
        textMuted = ForgeTextMuted
    )
}

private val DroidForgeShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun DroidForgeTheme(
    themeStyle: AppThemeStyle = AppThemeStyle.DEEP_NAVY,
    content: @Composable () -> Unit
) {
    val bgColor = when (themeStyle) {
        AppThemeStyle.DEEP_NAVY -> ForgeBgDeepNavy
        AppThemeStyle.AMOLED_DARK -> ForgeBgAmoled
        AppThemeStyle.CYBER_BLUE -> ForgeBgCyberSteel
    }
    val surfaceColor = when (themeStyle) {
        AppThemeStyle.DEEP_NAVY -> ForgeCardDark
        AppThemeStyle.AMOLED_DARK -> Color(0xFF0D1117)
        AppThemeStyle.CYBER_BLUE -> Color(0xFF142033)
    }

    val colorScheme = darkColorScheme(
        primary = ForgeCyan,
        onPrimary = Color(0xFF06131E),
        primaryContainer = ForgeBlueBadgeBg,
        onPrimaryContainer = ForgeCyan,
        secondary = ForgeEmeraldAccent,
        onSecondary = Color(0xFF052018),
        secondaryContainer = ForgeEmeraldFill,
        onSecondaryContainer = ForgeTextPrimary,
        tertiary = ForgeBlue,
        background = bgColor,
        onBackground = ForgeTextPrimary,
        surface = surfaceColor,
        onSurface = ForgeTextPrimary,
        surfaceVariant = ForgeCardElevated,
        onSurfaceVariant = ForgeTextSecondary,
        outline = ForgeInputBorder,
        outlineVariant = ForgeCardBorder,
        error = ForgeError,
        onError = Color(0xFF28080D)
    )

    val extended = ForgeExtendedColors(
        background = bgColor,
        cardSurface = surfaceColor,
        cardElevated = ForgeCardElevated,
        cardBorder = ForgeCardBorder,
        inputBorder = ForgeInputBorder,
        cyanAccent = ForgeCyan,
        blueAccent = ForgeBlue,
        emeraldFill = ForgeEmeraldFill,
        emeraldButton = ForgeEmeraldButton,
        emeraldAccent = ForgeEmeraldAccent,
        textPrimary = ForgeTextPrimary,
        textSecondary = ForgeTextSecondary,
        textMuted = ForgeTextMuted
    )

    CompositionLocalProvider(LocalForgeColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = DroidForgeTypography,
            shapes = DroidForgeShapes,
            content = content
        )
    }
}
