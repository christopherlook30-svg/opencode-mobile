package com.christopherlook.opencodemobile.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val DarkColors = darkColorScheme(
    primary = Color(0xFF8B7CFF),
    onPrimary = Color(0xFF150033),
    primaryContainer = Color(0xFF2C1E63),
    onPrimaryContainer = Color(0xFFE8E1FF),
    secondary = Color(0xFF4FD1C5),
    onSecondary = Color(0xFF00201D),
    secondaryContainer = Color(0xFF123B38),
    onSecondaryContainer = Color(0xFFC9FFF9),
    background = Color(0xFF0B0B10),
    onBackground = Color(0xFFEDEDF4),
    surface = Color(0xFF14141C),
    onSurface = Color(0xFFEDEDF4),
    surfaceVariant = Color(0xFF1E1E2A),
    onSurfaceVariant = Color(0xFFB4B4C8),
    outline = Color(0xFF3A3A4E),
    outlineVariant = Color(0xFF2A2A3A),
    error = Color(0xFFFF7B7B),
    onError = Color(0xFF3A0000),
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF5B45E0),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE8E2FF),
    onPrimaryContainer = Color(0xFF1D0060),
    secondary = Color(0xFF0E9384),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFC9FFF9),
    onSecondaryContainer = Color(0xFF00201D),
    background = Color(0xFFF7F6FB),
    onBackground = Color(0xFF16151D),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF16151D),
    surfaceVariant = Color(0xFFECEAF4),
    onSurfaceVariant = Color(0xFF55526B),
    outline = Color(0xFFCFCBE0),
    outlineVariant = Color(0xFFE2DEEC),
    error = Color(0xFFB3261E),
)

private val AppTypography = Typography(
    headlineMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.5).sp,
    ),
    titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    titleSmall = TextStyle(fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 21.sp),
    bodySmall = TextStyle(fontSize = 13.sp, lineHeight = 19.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.Medium, fontSize = 14.sp),
    labelMedium = TextStyle(fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontSize = 11.sp, lineHeight = 15.sp),
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun OpenCodeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
