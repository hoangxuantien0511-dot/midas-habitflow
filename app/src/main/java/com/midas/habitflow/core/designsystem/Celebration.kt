package com.midas.habitflow.core.designsystem

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate

private val ConfettiPalette = listOf(
    BrandAmber,
    BrandMint,
    BrandLeaf,
    Color(0xFFEE7358),
    Color(0xFF5B7CFA),
    Color(0xFFE56B9C),
)

@Composable
fun ConfettiBurst(trigger: Int, modifier: Modifier = Modifier) {
    if (trigger <= 0) return
    val progress = remember(trigger) { Animatable(0f) }
    LaunchedEffect(trigger) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(durationMillis = 1100, easing = LinearEasing))
    }
    Canvas(modifier) {
        val t = progress.value
        if (t <= 0f || t >= 1f) return@Canvas
        val origin = Offset(size.width / 2f, size.height * 0.32f)
        val unit = density
        repeat(32) { i ->
            val seed = i * 7919 + 104729
            val spread = ((seed % 201) - 100) / 100f
            val speed = 320f + ((seed / 7) % 280).toFloat()
            val vx = spread * speed * 1.15f * unit
            val vy = -(480f + ((seed / 13) % 320).toFloat()) * unit
            val gravity = 1500f * unit
            val x = origin.x + vx * t
            val y = origin.y + vy * t + 0.5f * gravity * t * t
            val alpha = (1f - t).coerceIn(0f, 1f)
            val color = ConfettiPalette[i % ConfettiPalette.size].copy(alpha = alpha)
            val pieceW = (9f + (seed % 9)) * unit
            val pieceH = (5f + (seed % 5)) * unit
            val angle = (seed % 360).toFloat() + t * 520f * (if (i % 2 == 0) 1f else -1f)
            rotate(angle, pivot = Offset(x, y)) {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(x - pieceW / 2f, y - pieceH / 2f),
                    size = Size(pieceW, pieceH),
                    cornerRadius = CornerRadius(2f * unit),
                )
            }
        }
    }
}
