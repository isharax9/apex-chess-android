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

object ApexColors {
    val Background = Color(0xFF0E1311)
    val Surface = Color(0xFF151C19)
    val SurfaceElevated = Color(0xFF1E2824)
    val SurfaceBright = Color(0xFF27342F)
    val Border = Color(0xFF2D3C36)

    val EmeraldPrimary = Color(0xFF4ADE80)
    val EmeraldDeep = Color(0xFF16A34A)
    val GoldAccent = Color(0xFFF59E0B)
    val TealBrilliant = Color(0xFF1BADA6)
    val SkyGreat = Color(0xFF5C8BB0)
    val CrimsonBlunder = Color(0xFFEF4444)

    val TextPrimary = Color(0xFFF1F5F9)
    val TextSecondary = Color(0xFF94A3B8)
    val TextMuted = Color(0xFF64748B)
}

private val ApexDarkColorScheme = darkColorScheme(
    primary = ApexColors.EmeraldPrimary,
    onPrimary = Color(0xFF052E16),
    primaryContainer = Color(0xFF14532D),
    onPrimaryContainer = Color(0xFFBBF7D0),
    secondary = ApexColors.GoldAccent,
    onSecondary = Color(0xFF271700),
    secondaryContainer = Color(0xFF452C05),
    onSecondaryContainer = Color(0xFFFDE68A),
    tertiary = ApexColors.TealBrilliant,
    background = ApexColors.Background,
    onBackground = ApexColors.TextPrimary,
    surface = ApexColors.Surface,
    onSurface = ApexColors.TextPrimary,
    surfaceVariant = ApexColors.SurfaceElevated,
    onSurfaceVariant = ApexColors.TextSecondary,
    outline = ApexColors.Border,
    error = ApexColors.CrimsonBlunder,
    onError = Color.White
)

private val ApexTypography = Typography(
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.5).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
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
