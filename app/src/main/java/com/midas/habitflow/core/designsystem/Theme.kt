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

private val Pine = Color(0xFF104638)
private val Mint = Color(0xFFBCF5CA)
private val Ink = Color(0xFF16392E)
private val Amber = Color(0xFFFFCB63)

val HabitFlowLightColors = lightColorScheme(
    primary = Color(0xFF116348),
    onPrimary = Color.White,
    primaryContainer = Mint,
    onPrimaryContainer = Pine,
    secondary = Amber,
    onSecondary = Ink,
    secondaryContainer = Color(0xFFD5F0DB),
    onSecondaryContainer = Pine,
    tertiary = Mint,
    onTertiary = Pine,
    background = Color(0xFFF5F6F0),
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = Color(0xFFE5EEE6),
    onSurfaceVariant = Color(0xFF52645E),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF9FAF7),
    surfaceContainer = Color(0xFFF1F4EF),
    surfaceContainerHigh = Color(0xFFE9EFEA),
    surfaceContainerHighest = Color(0xFFE2EAE5),
)

val HabitFlowDarkColors = darkColorScheme(
    primary = Mint,
    onPrimary = Pine,
    primaryContainer = Color(0xFF104638),
    onPrimaryContainer = Mint,
    secondary = Amber,
    onSecondary = Ink,
    secondaryContainer = Color(0xFF1F4A3B),
    onSecondaryContainer = Mint,
    tertiary = Mint,
    onTertiary = Pine,
    background = Color(0xFF0F1916),
    onBackground = Color.White,
    surface = Color(0xFF1C2A24),
    onSurface = Color.White,
    surfaceVariant = Color(0xFF334B40),
    onSurfaceVariant = Color(0xFFC8D6CE),
    surfaceContainerLowest = Color(0xFF0B1412),
    surfaceContainerLow = Color(0xFF141F1B),
    surfaceContainer = Color(0xFF1A2722),
    surfaceContainerHigh = Color(0xFF22322B),
    surfaceContainerHighest = Color(0xFF2C4037),
)

val HabitFlowTypography = Typography(
    headlineLarge = TextStyle(
        fontWeight = FontWeight.ExtraBold,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.4).sp,
    ),
    headlineMedium = TextStyle(
        fontWeight = FontWeight.ExtraBold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.3).sp,
    ),
    titleLarge = TextStyle(fontWeight = FontWeight.ExtraBold, fontSize = 21.sp, lineHeight = 27.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 17.sp, lineHeight = 23.sp),
    titleSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 23.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 13.sp, lineHeight = 18.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 11.sp, lineHeight = 14.sp),
)

val HabitFlowShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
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
