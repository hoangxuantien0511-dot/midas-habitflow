package com.midas.habitflow.core.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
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

val BrutalInk = Color(0xFF17150F)
val BrutalLime = Color(0xFFC6FF3D)
val BrutalViolet = Color(0xFF7C4DFF)
val BrutalCoral = Color(0xFFFF6B4A)
val BrutalSun = Color(0xFFFFC93C)
val BrutalSky = Color(0xFF5AD1F5)
val BrutalPink = Color(0xFFFF8FB1)

/**
 * Sticker-style card: thick outline, hard offset shadow, zero elevation blur.
 */
@Composable
fun BrutalCard(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.surface,
    shape: Shape = RoundedCornerShape(24.dp),
    borderColor: Color = MaterialTheme.colorScheme.outline,
    borderWidth: Dp = 2.5.dp,
    shadowColor: Color = MaterialTheme.colorScheme.outline,
    shadowOffset: Dp = 4.dp,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier = modifier) {
        Box(
            Modifier
                .matchParentSize()
                .offset(x = shadowOffset, y = shadowOffset)
                .clip(shape)
                .background(shadowColor),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(color)
                .border(borderWidth, borderColor, shape)
                .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
                .padding(contentPadding),
            content = content,
        )
    }
}

@Composable
fun BrutalButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = BrutalLime,
    contentColor: Color = BrutalInk,
    shape: Shape = RoundedCornerShape(18.dp),
    enabled: Boolean = true,
    shadowOffset: Dp = 4.dp,
    horizontalPadding: Dp = 20.dp,
    verticalPadding: Dp = 12.dp,
    content: @Composable RowScope.() -> Unit,
) {
    val outline = MaterialTheme.colorScheme.outline
    Box(modifier = modifier.alpha(if (enabled) 1f else 0.4f), propagateMinConstraints = true) {
        Box(
            Modifier
                .matchParentSize()
                .offset(x = shadowOffset, y = shadowOffset)
                .clip(shape)
                .background(outline),
        )
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            Row(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(shape)
                    .background(containerColor)
                    .border(2.5.dp, outline, shape)
                    .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                    .padding(horizontal = horizontalPadding, vertical = verticalPadding),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                content = content,
            )
        }
    }
}

@Composable
fun BrutalOutlineButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    BrutalButton(
        onClick = onClick,
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(16.dp),
        shadowOffset = 3.dp,
        horizontalPadding = 16.dp,
        content = content,
    )
}

@Composable
fun Sticker(
    text: String,
    modifier: Modifier = Modifier,
    background: Color = BrutalLime,
    contentColor: Color = BrutalInk,
    rotation: Float = -4f,
) {
    Box(modifier = modifier.graphicsLayer { rotationZ = rotation }) {
        Box(
            Modifier
                .matchParentSize()
                .offset(x = 2.dp, y = 2.dp)
                .clip(CircleShape)
                .background(BrutalInk),
        )
        Text(
            text = text.uppercase(),
            color = contentColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.8.sp,
            modifier = Modifier
                .clip(CircleShape)
                .background(background)
                .border(2.dp, BrutalInk, CircleShape)
                .padding(horizontal = 10.dp, vertical = 5.dp),
        )
    }
}

@Composable
fun StarburstBadge(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = BrutalSun,
    size: Dp = 62.dp,
    rotation: Float = 8f,
) {
    Box(
        modifier = modifier.size(size).graphicsLayer { rotationZ = rotation },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.matchParentSize()) {
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val outer = this.size.minDimension / 2f - 1.dp.toPx()
            val inner = outer * 0.68f
            val spikes = 12
            val path = Path()
            for (i in 0 until spikes * 2) {
                val radius = if (i % 2 == 0) outer else inner
                val angle = Math.toRadians((-90 + i * (180.0 / spikes)).toDouble())
                val x = cx + kotlin.math.cos(angle).toFloat() * radius
                val y = cy + kotlin.math.sin(angle).toFloat() * radius
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            drawPath(path, color)
            drawPath(path, BrutalInk, style = Stroke(2.dp.toPx(), join = StrokeJoin.Round))
        }
        Text(
            text = text.uppercase(),
            color = BrutalInk,
            fontSize = 12.sp,
            lineHeight = 12.sp,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun Sparkle(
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
        drawPath(path, BrutalInk, style = Stroke(7f * s, join = StrokeJoin.Round))
    }
}

@Composable
fun BrutalChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = BrutalLime,
) {
    val outline = MaterialTheme.colorScheme.outline
    Box(modifier = modifier) {
        if (selected) {
            Box(
                Modifier
                    .matchParentSize()
                    .offset(x = 3.dp, y = 3.dp)
                    .clip(CircleShape)
                    .background(outline),
            )
        }
        Row(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(CircleShape)
                .background(if (selected) accent else MaterialTheme.colorScheme.surface)
                .border(2.dp, outline, CircleShape)
                .clickable(role = Role.Button, onClick = onClick)
                .semantics { this.selected = selected }
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (selected) {
                Icon(
                    Icons.Default.Check,
                    contentDescription = null,
                    tint = BrutalInk,
                    modifier = Modifier.size(16.dp),
                )
            }
            Text(
                text = label,
                color = if (selected) BrutalInk else MaterialTheme.colorScheme.onSurface,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}
