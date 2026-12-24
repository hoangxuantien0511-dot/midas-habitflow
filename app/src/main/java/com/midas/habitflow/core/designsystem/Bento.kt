package com.midas.habitflow.core.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.midas.habitflow.core.i18n.LocalStrings
import com.midas.habitflow.core.i18n.tr

val BentoInk = Color(0xFF17150F)
val BentoPaper = Color(0xFFFAF7F0)
val BentoButter = Color(0xFFFBE08B)
val BentoLilac = Color(0xFFCFC4F7)
val BentoPeach = Color(0xFFF9C6B0)
val BentoMint = Color(0xFFBFE8C6)
val BentoSky = Color(0xFFC4E1F7)
val BentoRose = Color(0xFFF6B8C8)

/**
 * Flat editorial card: solid color block, rounded corners, no border, no shadow.
 */
@Composable
fun BentoCard(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.surface,
    shape: Shape = RoundedCornerShape(28.dp),
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(color)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(contentPadding),
        content = content,
    )
}

/**
 * Pill button. Defaults to the ink pill with light text in light mode and butter pill in dark mode.
 */
@Composable
fun BentoButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary,
    shape: Shape = CircleShape,
    enabled: Boolean = true,
    minHeight: Dp = 52.dp,
    horizontalPadding: Dp = 22.dp,
    verticalPadding: Dp = 14.dp,
    content: @Composable RowScope.() -> Unit,
) {
    CompositionLocalProvider(LocalContentColor provides contentColor) {
        Row(
            modifier = modifier
                .alpha(if (enabled) 1f else 0.38f)
                .heightIn(min = minHeight)
                .clip(shape)
                .background(containerColor)
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                .padding(horizontal = horizontalPadding, vertical = verticalPadding),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

@Composable
fun BentoSoftButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    BentoButton(
        onClick = onClick,
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurface,
        horizontalPadding = 18.dp,
        verticalPadding = 12.dp,
        content = content,
    )
}

/**
 * Small rotated pastel label, the bento "sticker" accent.
 */
@Composable
fun BentoBadge(
    text: String,
    modifier: Modifier = Modifier,
    background: Color = BentoButter,
    rotation: Float = -3f,
) {
    val strings = LocalStrings.current
    Text(
        text = strings.lookup(text).uppercase(strings.locale),
        color = BentoInk,
        fontSize = 10.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 0.8.sp,
        modifier = modifier
            .graphicsLayer { rotationZ = rotation }
            .clip(CircleShape)
            .background(background)
            .padding(horizontal = 10.dp, vertical = 5.dp),
    )
}

/**
 * Soft scalloped stamp used for celebratory notes (no outline, pastel fill).
 */
@Composable
fun BentoStamp(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = BentoMint,
    size: Dp = 64.dp,
    rotation: Float = 8f,
) {
    val strings = LocalStrings.current
    val localized = strings.lookup(text)
    val multiline = localized.contains('\n')
    Box(
        modifier = modifier.size(size).graphicsLayer { rotationZ = rotation },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.matchParentSize()) {
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val outer = this.size.minDimension / 2f
            val inner = outer * 0.86f
            val lobes = 18
            val path = Path()
            for (i in 0 until lobes * 2) {
                val radius = if (i % 2 == 0) outer else inner
                val angle = Math.toRadians((-90 + i * (180.0 / lobes)).toDouble())
                val x = cx + kotlin.math.cos(angle).toFloat() * radius
                val y = cy + kotlin.math.sin(angle).toFloat() * radius
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            drawPath(path, color)
        }
        Text(
            text = localized.uppercase(strings.locale),
            color = BentoInk,
            fontSize = if (multiline) 9.sp else 11.sp,
            lineHeight = if (multiline) 10.sp else 12.sp,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center,
            letterSpacing = 0.4.sp,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
    }
}

@Composable
fun BentoSparkle(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier) {
        val s = size.minDimension / 100f
        val path = Path().apply {
            moveTo(50f * s, 4f * s)
            quadraticBezierTo(58f * s, 42f * s, 96f * s, 50f * s)
            quadraticBezierTo(58f * s, 58f * s, 50f * s, 96f * s)
            quadraticBezierTo(42f * s, 58f * s, 4f * s, 50f * s)
            quadraticBezierTo(42f * s, 42f * s, 50f * s, 4f * s)
            close()
        }
        drawPath(path, color)
    }
}

@Composable
fun BentoChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = BentoButter,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(CircleShape)
            .background(if (selected) accent else scheme.surfaceVariant)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (selected) {
            Icon(
                Icons.Default.Check,
                contentDescription = null,
                tint = BentoInk,
                modifier = Modifier.size(16.dp),
            )
        }
        Text(
            text = tr(label),
            color = if (selected) BentoInk else scheme.onSurface,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}
