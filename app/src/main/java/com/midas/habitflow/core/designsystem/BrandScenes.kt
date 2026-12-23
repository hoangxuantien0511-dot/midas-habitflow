package com.midas.habitflow.core.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp

private val SceneGradient: Brush = Brush.linearGradient(
    colors = listOf(Color(0xFF6D3BF5), Color(0xFF9B5CFF), Color(0xFFC06BFF)),
)

fun DrawScope.drawBrandLandscape(
    sunCenter: Offset,
    sunRadius: Float,
    showSparkles: Boolean = true,
    sparkleColor: Color = Color.White,
    outline: Color = BrandInk,
) {
    val w = size.width
    val h = size.height
    val r = sunRadius

    drawCircle(outline, r * 1.06f, sunCenter)
    drawCircle(BrandAmber, r, sunCenter)
    for (dx in listOf(-.27f, .27f)) {
        drawCircle(outline, r * .085f, sunCenter + Offset(r * dx, -r * .07f))
    }
    drawArc(
        outline, 12f, 156f, false,
        sunCenter + Offset(-.2f * r, 0f), Size(.4f * r, .3f * r),
        style = Stroke(.06f * r, cap = StrokeCap.Round),
    )
    if (showSparkles) {
        for ((x, y) in listOf(.61f to .24f, .92f to .16f, .64f to .5f, .9f to .52f)) {
            drawSparkleCross(Offset(x * w, y * h), r * .13f, sparkleColor, outline)
        }
    }
    val hillBack = Path().apply {
        moveTo(w * .4f, h)
        cubicTo(w * .6f, h, w * .72f, h * .44f, w, h * .54f)
        lineTo(w, h)
        close()
    }
    drawPath(hillBack, BrandMint)
    drawPath(hillBack, outline, style = Stroke(2.5.dp.toPx(), join = StrokeJoin.Round))
    val hillFront = Path().apply {
        moveTo(w * .32f, h)
        cubicTo(w * .68f, h * .48f, w * .68f, h, w, h * .71f)
        lineTo(w, h)
        close()
    }
    drawPath(hillFront, BrandFrontHill)
    drawPath(hillFront, outline, style = Stroke(2.5.dp.toPx(), join = StrokeJoin.Round))
}

private fun DrawScope.drawSparkleCross(center: Offset, radius: Float, color: Color, outline: Color) {
    drawLine(outline, center - Offset(0f, radius), center + Offset(0f, radius), radius * .62f, cap = StrokeCap.Round)
    drawLine(outline, center - Offset(radius, 0f), center + Offset(radius, 0f), radius * .62f, cap = StrokeCap.Round)
    drawLine(color, center - Offset(0f, radius), center + Offset(0f, radius), radius * .32f, cap = StrokeCap.Round)
    drawLine(color, center - Offset(radius, 0f), center + Offset(radius, 0f), radius * .32f, cap = StrokeCap.Round)
}

@Composable
fun OnboardingScene(
    step: Int,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(28.dp)
    val outline = MaterialTheme.colorScheme.outline
    Box(modifier.fillMaxWidth().height(176.dp)) {
        Box(
            Modifier
                .matchParentSize()
                .offset(x = 5.dp, y = 5.dp)
                .clip(shape)
                .background(outline),
        )
        Box(
            Modifier
                .fillMaxWidth()
                .height(176.dp)
                .clip(shape)
                .background(SceneGradient)
                .border(2.5.dp, outline, shape),
        ) {
            Canvas(Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height
                drawBrandLandscape(
                    sunCenter = Offset(w * .78f, h * .36f),
                    sunRadius = minOf(h * .22f, w * .095f),
                    sparkleColor = Color.White,
                )
                when (step) {
                    0 -> {
                        val baseX = w * .22f
                        val baseY = h * .70f
                        val topY = h * .30f
                        drawLine(Color.White, Offset(baseX, baseY), Offset(baseX, topY), strokeWidth = 5.dp.toPx(), cap = StrokeCap.Round)
                        val flag = Path().apply {
                            moveTo(baseX, topY)
                            lineTo(baseX + 44.dp.toPx(), topY + 13.dp.toPx())
                            lineTo(baseX, topY + 26.dp.toPx())
                            close()
                        }
                        drawPath(flag, BrandAmber)
                        drawPath(flag, outline, style = Stroke(2.5.dp.toPx(), join = StrokeJoin.Round))
                        drawCircle(outline, 6.dp.toPx(), Offset(baseX, baseY))
                        drawCircle(Color.White, 3.6.dp.toPx(), Offset(baseX, baseY))
                    }
                    1 -> {
                        val tile = 36.dp.toPx()
                        val x = w * .13f
                        val colors = listOf(BrutalLime, BrandAmber, Color.White)
                        listOf(.22f, .44f, .66f).forEachIndexed { index, y ->
                            val top = h * y
                            drawRoundRect(
                                color = Color.White,
                                topLeft = Offset(x, top),
                                size = Size(tile, tile),
                                cornerRadius = CornerRadius(tile * .3f),
                            )
                            drawRoundRect(
                                color = outline,
                                topLeft = Offset(x, top),
                                size = Size(tile, tile),
                                cornerRadius = CornerRadius(tile * .3f),
                                style = Stroke(2.5.dp.toPx()),
                            )
                            drawCircle(outline, tile * .25f, Offset(x + tile * .5f, top + tile * .5f))
                            drawCircle(colors[index], tile * .16f, Offset(x + tile * .5f, top + tile * .5f))
                        }
                    }
                    else -> {
                        val c = Offset(w * .22f, h * .40f)
                        val rr = minOf(h * .18f, w * .075f)
                        drawCircle(outline, rr * 1.12f, c)
                        drawCircle(BrandAmber, rr, c)
                        val star = Path().apply {
                            for (i in 0 until 10) {
                                val angle = Math.toRadians((-90 + i * 36).toDouble())
                                val radius = if (i % 2 == 0) rr * .62f else rr * .28f
                                val px = c.x + kotlin.math.cos(angle).toFloat() * radius
                                val py = c.y + kotlin.math.sin(angle).toFloat() * radius
                                if (i == 0) moveTo(px, py) else lineTo(px, py)
                            }
                            close()
                        }
                        drawPath(star, outline)
                        val base = c + Offset(0f, rr * .9f)
                        val ribbon = Path().apply {
                            moveTo(base.x - rr * .45f, base.y)
                            lineTo(base.x - rr * .55f, base.y + rr * .95f)
                            lineTo(base.x, base.y + rr * .68f)
                            lineTo(base.x + rr * .55f, base.y + rr * .95f)
                            lineTo(base.x + rr * .45f, base.y)
                            close()
                        }
                        drawPath(ribbon, BrutalLime)
                        drawPath(ribbon, outline, style = Stroke(2.5.dp.toPx(), join = StrokeJoin.Round))
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyStateScene(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val s = minOf(w, h)
        val centerX = w * .5f
        val outline = BrandInk
        val stroke = Stroke(2.5.dp.toPx(), join = StrokeJoin.Round)

        drawCircle(outline, s * .115f, Offset(w * .82f, h * .22f))
        drawCircle(BrandAmber, s * .10f, Offset(w * .82f, h * .22f))
        drawSparkle(Offset(w * .16f, h * .24f), s * .055f, habitColor("amber"))
        drawSparkle(Offset(w * .30f, h * .12f), s * .04f, BrutalLime)

        val backHill = androidx.compose.ui.geometry.Rect(Offset(w * .18f, h * .60f), Size(w * .64f, h * .20f))
        drawOval(BrandMint, topLeft = backHill.topLeft, size = backHill.size)
        drawOval(outline, topLeft = backHill.topLeft, size = backHill.size, style = stroke)
        val frontHill = androidx.compose.ui.geometry.Rect(Offset(w * .12f, h * .68f), Size(w * .76f, h * .22f))
        drawOval(BrandLeaf, topLeft = frontHill.topLeft, size = frontHill.size)
        drawOval(outline, topLeft = frontHill.topLeft, size = frontHill.size, style = stroke)

        drawLine(outline, Offset(centerX, h * .72f), Offset(centerX, h * .40f), strokeWidth = s * .07f, cap = StrokeCap.Round)
        drawLine(BrutalLime, Offset(centerX, h * .72f), Offset(centerX, h * .40f), strokeWidth = s * .035f, cap = StrokeCap.Round)
        rotate(-32f, pivot = Offset(centerX, h * .50f)) {
            val leaf = androidx.compose.ui.geometry.Rect(Offset(centerX - s * .26f, h * .42f), Size(s * .24f, s * .13f))
            drawOval(Color(0xFF22C55E), topLeft = leaf.topLeft, size = leaf.size)
            drawOval(outline, topLeft = leaf.topLeft, size = leaf.size, style = stroke)
        }
        rotate(32f, pivot = Offset(centerX, h * .42f)) {
            val leaf = androidx.compose.ui.geometry.Rect(Offset(centerX + s * .02f, h * .34f), Size(s * .24f, s * .13f))
            drawOval(BrandFrontHill, topLeft = leaf.topLeft, size = leaf.size)
            drawOval(outline, topLeft = leaf.topLeft, size = leaf.size, style = stroke)
        }
    }
}

private fun DrawScope.drawSparkle(center: Offset, radius: Float, color: Color) {
    drawLine(BrandInk, center - Offset(radius, 0f), center + Offset(radius, 0f), strokeWidth = radius * .8f, cap = StrokeCap.Round)
    drawLine(BrandInk, center - Offset(0f, radius), center + Offset(0f, radius), strokeWidth = radius * .8f, cap = StrokeCap.Round)
    drawLine(color, center - Offset(radius * .8f, 0f), center + Offset(radius * .8f, 0f), strokeWidth = radius * .45f, cap = StrokeCap.Round)
    drawLine(color, center - Offset(0f, radius * .8f), center + Offset(0f, radius * .8f), strokeWidth = radius * .45f, cap = StrokeCap.Round)
}
