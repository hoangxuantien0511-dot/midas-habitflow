package com.midas.habitflow.core.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.midas.habitflow.core.i18n.LocalStrings
import com.midas.habitflow.core.i18n.t
import com.midas.habitflow.core.i18n.LocalStrings
import com.midas.habitflow.core.i18n.t
import com.midas.habitflow.core.i18n.tr
import com.midas.habitflow.domain.model.HabitAppearance

fun habitColor(colorKey: String?): Color = when (colorKey) {
    "forest" -> Color(0xFF22C55E)
    "sky" -> Color(0xFF38BDF8)
    "amber" -> Color(0xFFFFC233)
    "coral" -> Color(0xFFFF6B4A)
    "violet" -> Color(0xFF8B5CF6)
    "rose" -> Color(0xFFFF7AB8)
    "teal" -> Color(0xFF14C8B8)
    "indigo" -> Color(0xFF5B7CFA)
    else -> Color(0xFF3FA36C)
}

fun bentoHabitPastel(colorKey: String?): Color = when (colorKey) {
    "forest", "teal" -> BentoMint
    "sky" -> BentoSky
    "amber" -> BentoButter
    "coral" -> BentoPeach
    "violet", "indigo" -> BentoLilac
    "rose" -> BentoRose
    else -> BentoPeach
}

fun habitCategoryLabel(iconKey: String?): String = when (iconKey) {
    "water" -> "Hydration"
    "walk" -> "Movement"
    "book" -> "Learning"
    "stretch" -> "Mobility"
    "journal" -> "Mindset"
    "no_phone" -> "Focus"
    "sun" -> "Morning"
    "heart" -> "Wellbeing"
    "bolt" -> "Energy"
    "leaf" -> "Growth"
    "bed" -> "Sleep"
    else -> "Habit"
}

@Composable
fun HabitIconBadge(
    iconKey: String?,
    colorKey: String?,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    backing: Color? = null,
) {
    val accent = habitColor(colorKey)
    val shape = RoundedCornerShape(size * 0.32f)
    val glyphTint = if (accent.luminance() > 0.42f) BentoInk else Color.White
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(backing ?: accent),
        contentAlignment = Alignment.Center,
    ) {
        if (backing != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(size * 0.08f)
                    .clip(RoundedCornerShape(size * 0.24f))
                    .background(accent),
                contentAlignment = Alignment.Center,
            ) {
                HabitGlyph(
                    iconKey = iconKey,
                    tint = glyphTint,
                    modifier = Modifier.size(size * 0.46f),
                )
            }
        } else {
            HabitGlyph(
                iconKey = iconKey,
                tint = glyphTint,
                modifier = Modifier.size(size * 0.54f),
            )
        }
    }
}

@Composable
fun HabitGlyph(
    iconKey: String?,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier) {
        val s = size.minDimension / 100f
        val stroke = Stroke(width = 8f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (iconKey) {
            "water" -> {
                val drop = Path().apply {
                    moveTo(50f * s, 8f * s)
                    cubicTo(50f * s, 8f * s, 16f * s, 46f * s, 16f * s, 64f * s)
                    cubicTo(16f * s, 83f * s, 31f * s, 94f * s, 50f * s, 94f * s)
                    cubicTo(69f * s, 94f * s, 84f * s, 83f * s, 84f * s, 64f * s)
                    cubicTo(84f * s, 46f * s, 50f * s, 8f * s, 50f * s, 8f * s)
                    close()
                }
                drawPath(drop, tint)
            }
            "walk" -> {
                rotate(-16f, pivot = Offset(34f * s, 32f * s)) {
                    drawOval(tint, topLeft = Offset(22f * s, 12f * s), size = Size(28f * s, 38f * s))
                    drawOval(tint, topLeft = Offset(27f * s, 56f * s), size = Size(24f * s, 14f * s))
                }
                rotate(16f, pivot = Offset(66f * s, 64f * s)) {
                    drawOval(tint, topLeft = Offset(52f * s, 44f * s), size = Size(28f * s, 38f * s))
                    drawOval(tint, topLeft = Offset(51f * s, 88f * s), size = Size(24f * s, 12f * s))
                }
            }
            "book" -> {
                val book = Path().apply {
                    moveTo(50f * s, 28f * s)
                    cubicTo(40f * s, 19f * s, 26f * s, 17f * s, 10f * s, 21f * s)
                    lineTo(10f * s, 79f * s)
                    cubicTo(26f * s, 75f * s, 40f * s, 77f * s, 50f * s, 86f * s)
                    cubicTo(60f * s, 77f * s, 74f * s, 75f * s, 90f * s, 79f * s)
                    lineTo(90f * s, 21f * s)
                    cubicTo(74f * s, 17f * s, 60f * s, 19f * s, 50f * s, 28f * s)
                    close()
                }
                drawPath(book, tint, style = stroke)
                drawLine(tint, Offset(50f * s, 30f * s), Offset(50f * s, 84f * s), strokeWidth = 7f * s, cap = StrokeCap.Round)
            }
            "stretch" -> {
                val pulse = Path().apply {
                    moveTo(8f * s, 52f * s)
                    lineTo(30f * s, 52f * s)
                    lineTo(42f * s, 22f * s)
                    lineTo(58f * s, 80f * s)
                    lineTo(70f * s, 48f * s)
                    lineTo(92f * s, 48f * s)
                }
                drawPath(pulse, tint, style = Stroke(width = 9f * s, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            "journal" -> {
                drawRoundRect(
                    tint,
                    topLeft = Offset(20f * s, 10f * s),
                    size = Size(60f * s, 80f * s),
                    cornerRadius = CornerRadius(10f * s),
                    style = stroke,
                )
                drawLine(tint, Offset(34f * s, 34f * s), Offset(66f * s, 34f * s), strokeWidth = 7f * s, cap = StrokeCap.Round)
                drawLine(tint, Offset(34f * s, 52f * s), Offset(66f * s, 52f * s), strokeWidth = 7f * s, cap = StrokeCap.Round)
                drawLine(tint, Offset(34f * s, 70f * s), Offset(54f * s, 70f * s), strokeWidth = 7f * s, cap = StrokeCap.Round)
            }
            "no_phone" -> {
                drawRoundRect(
                    tint,
                    topLeft = Offset(28f * s, 8f * s),
                    size = Size(44f * s, 84f * s),
                    cornerRadius = CornerRadius(9f * s),
                    style = stroke,
                )
                drawLine(tint, Offset(14f * s, 86f * s), Offset(86f * s, 14f * s), strokeWidth = 9f * s, cap = StrokeCap.Round)
            }
            "sun" -> {
                drawCircle(tint, radius = 19f * s, center = Offset(50f * s, 50f * s))
                for (i in 0 until 8) {
                    val angle = Math.toRadians((i * 45).toDouble())
                    val dx = kotlin.math.cos(angle).toFloat()
                    val dy = kotlin.math.sin(angle).toFloat()
                    drawLine(
                        tint,
                        Offset((50f + dx * 31f) * s, (50f + dy * 31f) * s),
                        Offset((50f + dx * 43f) * s, (50f + dy * 43f) * s),
                        strokeWidth = 8f * s,
                        cap = StrokeCap.Round,
                    )
                }
            }
            "heart" -> {
                val heart = Path().apply {
                    moveTo(50f * s, 86f * s)
                    cubicTo(20f * s, 64f * s, 10f * s, 46f * s, 10f * s, 32f * s)
                    cubicTo(10f * s, 18f * s, 22f * s, 10f * s, 34f * s, 10f * s)
                    cubicTo(42f * s, 10f * s, 48f * s, 14f * s, 50f * s, 20f * s)
                    cubicTo(52f * s, 14f * s, 58f * s, 10f * s, 66f * s, 10f * s)
                    cubicTo(78f * s, 10f * s, 90f * s, 18f * s, 90f * s, 32f * s)
                    cubicTo(90f * s, 46f * s, 80f * s, 64f * s, 50f * s, 86f * s)
                    close()
                }
                drawPath(heart, tint)
            }
            "bolt" -> {
                val bolt = Path().apply {
                    moveTo(56f * s, 6f * s)
                    lineTo(24f * s, 56f * s)
                    lineTo(46f * s, 56f * s)
                    lineTo(40f * s, 94f * s)
                    lineTo(76f * s, 42f * s)
                    lineTo(54f * s, 42f * s)
                    close()
                }
                drawPath(bolt, tint)
            }
            "leaf" -> {
                val leaf = Path().apply {
                    moveTo(18f * s, 84f * s)
                    cubicTo(16f * s, 44f * s, 42f * s, 16f * s, 88f * s, 12f * s)
                    cubicTo(86f * s, 58f * s, 58f * s, 86f * s, 18f * s, 84f * s)
                    close()
                }
                drawPath(leaf, tint, style = stroke)
                drawLine(tint, Offset(22f * s, 80f * s), Offset(60f * s, 42f * s), strokeWidth = 7f * s, cap = StrokeCap.Round)
            }
            "bed" -> {
                drawRoundRect(tint, topLeft = Offset(8f * s, 24f * s), size = Size(10f * s, 60f * s), cornerRadius = CornerRadius(5f * s))
                drawRoundRect(tint, topLeft = Offset(16f * s, 52f * s), size = Size(76f * s, 22f * s), cornerRadius = CornerRadius(8f * s))
                drawRoundRect(tint, topLeft = Offset(22f * s, 40f * s), size = Size(28f * s, 16f * s), cornerRadius = CornerRadius(7f * s))
                drawRoundRect(tint, topLeft = Offset(84f * s, 72f * s), size = Size(9f * s, 14f * s), cornerRadius = CornerRadius(4f * s))
                drawRoundRect(tint, topLeft = Offset(16f * s, 62f * s), size = Size(9f * s, 24f * s), cornerRadius = CornerRadius(4f * s))
            }
            else -> {
                val spark = Path().apply {
                    moveTo(50f * s, 6f * s)
                    quadraticBezierTo(57f * s, 43f * s, 94f * s, 50f * s)
                    quadraticBezierTo(57f * s, 57f * s, 50f * s, 94f * s)
                    quadraticBezierTo(43f * s, 57f * s, 6f * s, 50f * s)
                    quadraticBezierTo(43f * s, 43f * s, 50f * s, 6f * s)
                    close()
                }
                drawPath(spark, tint)
                drawCircle(tint, radius = 6f * s, center = Offset(82f * s, 18f * s))
            }
        }
    }
}

fun DrawScope.drawGlobeGlyph(tint: Color) {
    val s = size.minDimension / 100f
    drawCircle(tint, radius = 40f * s, center = Offset(50f * s, 50f * s), style = Stroke(width = 9f * s, cap = StrokeCap.Round))
    drawOval(tint, topLeft = Offset(32f * s, 10f * s), size = Size(36f * s, 80f * s), style = Stroke(width = 8f * s))
    drawLine(tint, Offset(10f * s, 50f * s), Offset(90f * s, 50f * s), strokeWidth = 8f * s, cap = StrokeCap.Round)
}

@Composable
fun GlobeGlyph(
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier) { drawGlobeGlyph(tint) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HabitAppearancePicker(
    iconKey: String,
    colorKey: String,
    onIconSelected: (String) -> Unit,
    onColorSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val strings = LocalStrings.current
    Column(modifier) {
        Text(tr("Icon"), style = MaterialTheme.typography.labelLarge, color = scheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            HabitAppearance.ICON_KEYS.forEach { key ->
                val isSelected = key == iconKey
                Surface(
                    onClick = { onIconSelected(key) },
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSelected) BentoButter else scheme.surfaceVariant,
                    modifier = Modifier
                        .size(48.dp)
                        .semantics {
                            contentDescription = strings.t("Icon {0}", key)
                            selected = isSelected
                        },
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        HabitGlyph(
                            iconKey = key,
                            tint = if (isSelected) BentoInk else scheme.onSurfaceVariant,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(tr("Color"), style = MaterialTheme.typography.labelLarge, color = scheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            HabitAppearance.COLOR_KEYS.forEach { key ->
                val isSelected = key == colorKey
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { onColorSelected(key) }
                        .semantics {
                            contentDescription = strings.t("Color {0}", key)
                            selected = isSelected
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(habitColor(key))
                            .then(
                                if (isSelected) Modifier.border(2.5.dp, scheme.onSurface, CircleShape) else Modifier,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isSelected) {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = null,
                                tint = if (habitColor(key).luminance() > 0.42f) BentoInk else Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
