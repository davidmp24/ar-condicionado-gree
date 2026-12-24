package com.greeac.remote.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val FluentDarkColorScheme = darkColorScheme(
    primary = FluentColors.AccentDefault,
    onPrimary = FluentColors.AccentTextOnFill,
    secondary = FluentColors.AccentHover,
    onSecondary = FluentColors.AccentTextOnFill,
    background = FluentColors.MicaBase,
    onBackground = FluentColors.TextPrimary,
    surface = FluentColors.MicaAlt,
    onSurface = FluentColors.TextPrimary,
    surfaceVariant = FluentColors.AcrylicSurface,
    onSurfaceVariant = FluentColors.TextSecondary,
    error = FluentColors.SemanticAgain,
    onError = FluentColors.AccentTextOnFill,
    outline = FluentColors.StrokeCard
)

private val FluentTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 40.sp,
        lineHeight = 52.sp,
        color = FluentColors.TextPrimary
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
        lineHeight = 36.sp,
        color = FluentColors.TextPrimary
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 28.sp,
        color = FluentColors.TextPrimary
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = FluentColors.TextPrimary
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = FluentColors.TextPrimary
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        color = FluentColors.TextSecondary
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        color = FluentColors.TextSecondary
    )
)

@Composable
fun FluentAcTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = FluentDarkColorScheme,
        typography = FluentTypography,
        content = content
    )
}

@Composable
fun MicaAmbientBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(FluentColors.MicaBase)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val primaryCenter = Offset(size.width * 0.18f, size.height * 0.14f)
            val secondaryCenter = Offset(size.width * 0.86f, size.height * 0.78f)

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(FluentColors.AmbientBlobPrimary, Color.Transparent),
                    center = primaryCenter,
                    radius = size.minDimension * 0.85f
                ),
                radius = size.minDimension * 0.85f,
                center = primaryCenter
            )

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(FluentColors.AmbientBlobSecondary, Color.Transparent),
                    center = secondaryCenter,
                    radius = size.minDimension * 0.90f
                ),
                radius = size.minDimension * 0.90f,
                center = secondaryCenter
            )
        }
        content()
    }
}
