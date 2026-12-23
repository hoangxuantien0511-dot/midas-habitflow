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

val HabitFlowLightColors = lightColorScheme(
    primary = BentoInk,
    onPrimary = Color.White,
    primaryContainer = BentoButter,
    onPrimaryContainer = BentoInk,
    secondary = BentoLilac,
    onSecondary = BentoInk,
    secondaryContainer = BentoPeach,
    onSecondaryContainer = BentoInk,
    tertiary = BentoMint,
    onTertiary = BentoInk,
    tertiaryContainer = BentoSky,
    onTertiaryContainer = BentoInk,
    background = BentoPaper,
    onBackground = BentoInk,
    surface = Color.White,
    onSurface = BentoInk,
    surfaceVariant = Color(0xFFF1ECE2),
    onSurfaceVariant = Color(0xFF6F685C),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFDFBF6),
    surfaceContainer = Color(0xFFF5F1E8),
    surfaceContainerHigh = Color(0xFFEEE8DC),
    surfaceContainerHighest = Color(0xFFE7E0D2),
    outline = Color(0xFFB9B1A3),
    outlineVariant = Color(0xFFE2DBCF),
    error = Color(0xFFD92D20),
    onError = Color.White,
)

val HabitFlowDarkColors = darkColorScheme(
    primary = BentoButter,
    onPrimary = BentoInk,
    primaryContainer = Color(0xFF3D3520),
    onPrimaryContainer = Color(0xFFFBE9B8),
    secondary = BentoLilac,
    onSecondary = BentoInk,
    secondaryContainer = Color(0xFF33304A),
    onSecondaryContainer = Color(0xFFE3DCFB),
    tertiary = BentoMint,
    onTertiary = BentoInk,
    tertiaryContainer = Color(0xFF22382A),
    onTertiaryContainer = Color(0xFFCFF1D4),
    background = Color(0xFF141310),
    onBackground = Color(0xFFF5F0E6),
    surface = Color(0xFF201E1A),
    onSurface = Color(0xFFF5F0E6),
    surfaceVariant = Color(0xFF2C2924),
    onSurfaceVariant = Color(0xFFB8B0A2),
    surfaceContainerLowest = Color(0xFF0E0D0B),
    surfaceContainerLow = Color(0xFF1A1815),
    surfaceContainer = Color(0xFF21201C),
    surfaceContainerHigh = Color(0xFF2A2823),
    surfaceContainerHighest = Color(0xFF34312B),
    outline = Color(0xFF5B564C),
    outlineVariant = Color(0xFF3A362F),
    error = Color(0xFFFF6B5E),
    onError = BentoInk,
)

val HabitFlowTypography = Typography(
    headlineLarge = TextStyle(
        fontWeight = FontWeight.Black,
        fontSize = 40.sp,
        lineHeight = 42.sp,
        letterSpacing = (-1.5).sp,
    ),
    headlineMedium = TextStyle(
        fontWeight = FontWeight.Black,
        fontSize = 32.sp,
        lineHeight = 36.sp,
        letterSpacing = (-1).sp,
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.ExtraBold,
        fontSize = 24.sp,
        lineHeight = 29.sp,
        letterSpacing = (-0.5).sp,
    ),
    titleMedium = TextStyle(fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, lineHeight = 23.sp),
    titleSmall = TextStyle(fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.5.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.4.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.Bold, fontSize = 11.sp, lineHeight = 14.sp),
)

val HabitFlowShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp),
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
