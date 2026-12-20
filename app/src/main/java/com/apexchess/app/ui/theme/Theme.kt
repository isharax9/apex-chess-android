package com.apexchess.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Matte-dark, low-distraction chess chrome palette so the chessboard remains
 * the brightest, highest-contrast focal point on screen.
 */
object ApexColors {
    // Core matte dark chrome
    val Background = Color(0xFF302E2B)          // Main scaffold surface
    val Surface = Color(0xFF262421)             // Bottom bars, sheets, cards
    val SurfaceElevated = Color(0xFF2B2926)     // Subtle elevated cards/banners
    val SurfaceBright = Color(0xFF3C3A36)       // Interactive pills / toggles / hover
    val Border = Color(0xFF403D39)              // Subtle matte hairline divider

    // Brand & semantic accents
    val EmeraldPrimary = Color(0xFF81B64C)      // Classic matte chess green CTA
    val EmeraldDeep = Color(0xFF629924)         // Pressed / strong green accent
    val GoldAccent = Color(0xFFF0A500)          // Coach / crown / warning amber
    val TealBrilliant = Color(0xFF1BADA6)       // Brilliant move badge
    val SkyGreat = Color(0xFF5C8BB0)            // Great move / hint accent
    val CrimsonBlunder = Color(0xFFCA3431)      // Blunder / check / resign

    // Typography ink
    val TextPrimary = Color(0xFFECEBE8)         // Soft off-white (never harsh #FFFFFF)
    val TextSecondary = Color(0xFFA8A6A1)       // Muted warm stone
    val TextMuted = Color(0xFF7D7B76)           // Subtle metadata & inactive icons

    // Eval bar neutral tones (no harsh pure black/white)
    val EvalBarWhite = Color(0xFFEAE9E6)
    val EvalBarBlack = Color(0xFF403D39)
}

object ApexTextStyles {
    val TabularClock = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
        lineHeight = 18.sp,
        fontFeatureSettings = "tnum"
    )

    val TabularEval = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 9.sp,
        lineHeight = 11.sp,
        fontFeatureSettings = "tnum"
    )

    val TabularMove = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 16.sp,
        fontFeatureSettings = "tnum"
    )

    val TabularStat = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 22.sp,
        fontFeatureSettings = "tnum"
    )
}

private val ApexDarkColorScheme = darkColorScheme(
    primary = ApexColors.EmeraldPrimary,
    onPrimary = Color(0xFF1A240E),
    primaryContainer = Color(0xFF3E5227),
    onPrimaryContainer = Color(0xFFE2F4CD),
    secondary = ApexColors.GoldAccent,
    onSecondary = Color(0xFF231800),
    secondaryContainer = Color(0xFF4A3714),
    onSecondaryContainer = Color(0xFFFDE6B0),
    tertiary = ApexColors.TealBrilliant,
    background = ApexColors.Background,
    onBackground = ApexColors.TextPrimary,
    surface = ApexColors.Surface,
    onSurface = ApexColors.TextPrimary,
    surfaceVariant = ApexColors.SurfaceElevated,
    onSurfaceVariant = ApexColors.TextSecondary,
    outline = ApexColors.Border,
    error = ApexColors.CrimsonBlunder,
    onError = Color(0xFFECEBE8)
)

private val ApexTypography = Typography(
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 23.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.4).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 19.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 19.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 17.sp,
        fontFeatureSettings = "tnum"
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontFeatureSettings = "tnum"
    )
)

@Composable
fun ApexChessTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ApexDarkColorScheme,
        typography = ApexTypography,
        content = content
    )
}
