package com.greeac.remote.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

object FluentColors {
    // Background & Translucency (Dark Mode Win11 Standard)
    val MicaBase = Color(0xFF202020)
    val MicaAlt = Color(0xFF1C1C1C)
    val AmbientBlobPrimary = Color(0x0A60CDFF)   // #60CDFF at ~4% opacity
    val AmbientBlobSecondary = Color(0x0A3B5998) // #3B5998 at ~4% opacity
    val AcrylicSurface = Color(0xB82C2C2C)       // rgba(44, 44, 44, 0.72)
    val AcrylicFlyout = Color(0xD9262626)        // rgba(38, 38, 38, 0.85)

    // Card & Control Layers (Layering over Mica)
    val CardDefault = Color(0x0DFFFFFF)          // rgba(255, 255, 255, 0.051)
    val CardHover = Color(0x13FFFFFF)            // rgba(255, 255, 255, 0.075)
    val CardPressed = Color(0x08FFFFFF)          // rgba(255, 255, 255, 0.032)
    val CardSecondary = Color(0x08FFFFFF)        // rgba(255, 255, 255, 0.03)
    val ControlFillRest = Color(0x0FFFFFFF)      // rgba(255, 255, 255, 0.06)
    val ControlFillActive = Color(0x12FFFFFF)    // rgba(255, 255, 255, 0.07)

    // Borders & Strokes (Fluent Elevation Strokes)
    val StrokeCard = Color(0x11FFFFFF)           // rgba(255, 255, 255, 0.065)
    val StrokeControl = Color(0x12FFFFFF)        // rgba(255, 255, 255, 0.07)
    val StrokeSurfaceTop = Color(0x17FFFFFF)     // rgba(255, 255, 255, 0.09)
    val StrokeControlBottom = Color(0x29FFFFFF)  // rgba(255, 255, 255, 0.16)
    val StrokeControlBottomPressed = Color(0x0DFFFFFF) // rgba(255, 255, 255, 0.05)
    val StrokeDivider = Color(0x14FFFFFF)        // rgba(255, 255, 255, 0.08)
    val StrokeKeycap = Color(0x1FFFFFFF)         // rgba(255, 255, 255, 0.12)
    val StrokeAccentBottom = Color(0x33000000)   // rgba(0, 0, 0, 0.20)

    // Typography & Iconography
    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xC7FFFFFF)        // rgba(255, 255, 255, 0.78)
    val TextTertiary = Color(0x8AFFFFFF)         // rgba(255, 255, 255, 0.54)
    val TextDisabled = Color(0x5CFFFFFF)         // rgba(255, 255, 255, 0.36)

    // Windows 11 Accent & Semantic Palette
    val AccentDefault = Color(0xFF60CDFF)
    val AccentHover = Color(0xFF72D4FF)
    val AccentPressed = Color(0xFF4CC2FF)
    val AccentTextOnFill = Color(0xFF000000)
    val AccentSubtleBg = Color(0x1F60CDFF)       // rgba(96, 205, 255, 0.12)

    // Semantic Status (Fluent Dark Status)
    val SemanticAgain = Color(0xFFFF99A4)
    val SemanticAgainBg = Color(0x1FFF99A4)
    val SemanticHard = Color(0xFFFCE100)
    val SemanticHardBg = Color(0x1FFCE100)
    val SemanticGood = Color(0xFF60CDFF)
    val SemanticGoodBg = Color(0x1F60CDFF)
    val SemanticEasy = Color(0xFF6CCB5F)
    val SemanticEasyBg = Color(0x1F6CCB5F)
}

object FluentGeometry {
    val RadiusWindow = 8.dp
    val RadiusCard = 8.dp
    val RadiusControl = 4.dp
    val RadiusPill = 999.dp
}

object FluentMotion {
    val FastSpringEasing = CubicBezierEasing(0.1f, 0.9f, 0.2f, 1.0f)
    const val DurationMs = 167
    const val PressScale = 0.97f
}
