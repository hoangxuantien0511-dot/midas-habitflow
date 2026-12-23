package com.midas.habitflow.core.designsystem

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

private val Ink = Color(0xFF17150F)

val HabitFlowLightColors = lightColorScheme(
    primary = Color(0xFF6D3BF5),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD9FF7A),
    onPrimaryContainer = Ink,
    secondary = Color(0xFFFFC93C),
    onSecondary = Ink,
    secondaryContainer = Color(0xFFFFE7A3),
    onSecondaryContainer = Ink,
    tertiary = Color(0xFFFF6B4A),
    onTertiary = Ink,
    tertiaryContainer = Color(0xFFFFD3C7),
    onTertiaryContainer = Ink,
    background = Color(0xFFFFF4DC),
    onBackground = Ink,
    surface = Color(0xFFFFFDF6),
    onSurface = Ink,
    surfaceVariant = Color(0xFFF0E4C8),
    onSurfaceVariant = Color(0xFF5E5546),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFFFAEE),
    surfaceContainer = Color(0xFFFBF1DA),
    surfaceContainerHigh = Color(0xFFF5E8CC),
    surfaceContainerHighest = Color(0xFFEEDFBE),
    outline = Ink,
    outlineVariant = Ink,
    error = Color(0xFFD92D20),
    onError = Color.White,
)

val HabitFlowDarkColors = darkColorScheme(
    primary = Color(0xFFD4FF66),
    onPrimary = Ink,
    primaryContainer = Color(0xFF33421A),
    onPrimaryContainer = Color(0xFFE9FFB8),
    secondary = Color(0xFFFFC93C),
    onSecondary = Ink,
    secondaryContainer = Color(0xFF4A3B12),
    onSecondaryContainer = Color(0xFFFFE7A3),
    tertiary = Color(0xFFFF7A5C),
    onTertiary = Ink,
    tertiaryContainer = Color(0xFF4E2318),
    onTertiaryContainer = Color(0xFFFFD3C7),
    background = Color(0xFF0F0E0B),
    onBackground = Color(0xFFFFF7E6),
    surface = Color(0xFF221F19),
    onSurface = Color(0xFFFFF7E6),
    surfaceVariant = Color(0xFF302C24),
    onSurfaceVariant = Color(0xFFCFC4AE),
    surfaceContainerLowest = Color(0xFF0B0A08),
    surfaceContainerLow = Color(0xFF191712),
    surfaceContainer = Color(0xFF221F19),
    surfaceContainerHigh = Color(0xFF2B2821),
    surfaceContainerHighest = Color(0xFF35312A),
    outline = Color(0xFF060605),
    outlineVariant = Color(0xFF060605),
    error = Color(0xFFFF6B5E),
    onError = Ink,
)

val HabitFlowTypography = Typography(
    headlineLarge = TextStyle(
        fontWeight = FontWeight.Black,
        fontSize = 38.sp,
        lineHeight = 42.sp,
        letterSpacing = (-1).sp,
    ),
    headlineMedium = TextStyle(
        fontWeight = FontWeight.Black,
        fontSize = 32.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.8).sp,
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.ExtraBold,
        fontSize = 23.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.3).sp,
    ),
    titleMedium = TextStyle(fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, lineHeight = 23.sp),
    titleSmall = TextStyle(fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 23.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.4.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.3.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.Bold, fontSize = 11.sp, lineHeight = 14.sp),
)

val HabitFlowShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

@Composable
fun HabitFlowTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) HabitFlowDarkColors else HabitFlowLightColors,
        typography = HabitFlowTypography,
        shapes = HabitFlowShapes,
        content = content,
    )
}
