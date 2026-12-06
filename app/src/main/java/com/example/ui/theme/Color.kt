package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Core DroidForge Premium Dark Palette (aligned with ZipForge reference screenshots)
val ForgeBgDeepNavy = Color(0xFF0B111C)
val ForgeBgAmoled = Color(0xFF04070C)
val ForgeBgCyberSteel = Color(0xFF0D1726)

val ForgeCardDark = Color(0xFF131B29)
val ForgeCardElevated = Color(0xFF182234)
val ForgeCardBorder = Color(0xFF1F2B3E)
val ForgeInputBorder = Color(0xFF2B3A4E)

val ForgeCyan = Color(0xFF38BDF8)
val ForgeCyanBright = Color(0xFF29B6F6)
val ForgeBlue = Color(0xFF2563EB)
val ForgeBlueDeep = Color(0xFF1D4ED8)

val ForgeEmeraldFill = Color(0xFF0E4D3B)
val ForgeEmeraldButton = Color(0xFF0E3E2E)
val ForgeEmeraldAccent = Color(0xFF34D399)
val ForgeTealBadgeBg = Color(0xFF103230)
val ForgeBlueBadgeBg = Color(0xFF162E45)
val ForgeAmberBadgeBg = Color(0xFF2E2716)

val ForgeAmber = Color(0xFFFBBF24)
val ForgeError = Color(0xFFF87171)
val ForgeErrorBg = Color(0xFF3B1820)

val ForgeTextPrimary = Color(0xFFF1F5F9)
val ForgeTextSecondary = Color(0xFF8E9BAE)
val ForgeTextMuted = Color(0xFF64748B)
val ForgeButtonDisabledBg = Color(0xFF1F2A3A)
val ForgeButtonDisabledText = Color(0xFF64748B)

val CyanBlueGradient = Brush.horizontalGradient(
    colors = listOf(ForgeCyan, ForgeBlue)
)

val SubtleHeaderGlow = Brush.verticalGradient(
    colors = listOf(
        Color(0x2238BDF8),
        Color(0x000B111C)
    )
)
