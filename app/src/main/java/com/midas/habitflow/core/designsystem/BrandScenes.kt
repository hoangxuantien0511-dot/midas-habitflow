package com.midas.habitflow.core.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp

fun DrawScope.drawBrandLandscape(
    sunCenter: Offset,
    sunRadius: Float,
    showSparkles: Boolean = true,
) {
    val w = size.width
    val h = size.height
    val r = sunRadius
    drawCircle(BrandAmber.copy(alpha = 0.18f), r * 1.5f, sunCenter)
    drawCircle(BrandAmber, r, sunCenter)
    for (dx in listOf(-.27f, .27f)) {
        drawCircle(BrandInk, r * .07f, sunCenter + Offset(r * dx, -r * .07f))
    }
    drawArc(
        BrandInk, 12f, 156f, false,
        sunCenter + Offset(-.2f * r, 0f), Size(.4f * r, .3f * r),
        style = Stroke(.055f * r, cap = StrokeCap.Round),
    )
    if (showSparkles) {
        for ((x, y) in listOf(.61f to .24f, .92f to .16f, .64f to .5f, .9f to .52f)) {
            val p = Offset(x * w, y * h)
            drawLine(BrandMint, p - Offset(0f, r * .14f), p + Offset(0f, r * .14f), 2.dp.toPx(), cap = StrokeCap.Round)
            drawLine(BrandMint, p - Offset(r * .12f, 0f), p + Offset(r * .12f, 0f), 2.dp.toPx(), cap = StrokeCap.Round)
        }
    }
    drawPath(Path().apply {
        moveTo(w * .4f, h)
        cubicTo(w * .6f, h, w * .72f, h * .44f, w, h * .54f)
        lineTo(w, h)
        close()
    }, BrandMint)
    drawPath(Path().apply {
        moveTo(w * .32f, h)
        cubicTo(w * .68f, h * .48f, w * .68f, h, w, h * .71f)
        lineTo(w, h)
        close()
    }, BrandFrontHill)
}

@Composable
fun OnboardingScene(
    step: Int,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .fillMaxWidth()
            .height(168.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(BrandGradient),
    ) {
        Canvas(Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            drawBrandLandscape(
                sunCenter = Offset(w * .78f, h * .36f),
                sunRadius = minOf(h * .22f, w * .095f),
            )
            when (step) {
                0 -> {
                    val baseX = w * .22f
                    val baseY = h * .70f
                    val topY = h * .30f
                    drawLine(Color.White, Offset(baseX, baseY), Offset(baseX, topY), strokeWidth = 4.dp.toPx(), cap = StrokeCap.Round)
                    val flag = Path().apply {
                        moveTo(baseX, topY)
                        lineTo(baseX + 40.dp.toPx(), topY + 12.dp.toPx())
                        lineTo(baseX, topY + 24.dp.toPx())
                        close()
                    }
                    drawPath(flag, BrandAmber)
                    drawCircle(Color.White.copy(alpha = .85f), radius = 4.dp.toPx(), center = Offset(baseX, baseY))
                }
                1 -> {
                    val tile = 32.dp.toPx()
                    val x = w * .13f
                    val colors = listOf(BrandMint, BrandAmber, Color.White)
                    listOf(.24f, .46f, .68f).forEachIndexed { index, y ->
                        val top = h * y
                        drawRoundRect(
                            color = Color.White.copy(alpha = .16f),
                            topLeft = Offset(x, top),
                            size = Size(tile, tile),
                            cornerRadius = CornerRadius(tile * .3f),
                        )
                        drawCircle(colors[index], radius = tile * .22f, center = Offset(x + tile * .5f, top + tile * .5f))
                    }
                }
                else -> {
                    val c = Offset(w * .22f, h * .40f)
                    val rr = minOf(h * .18f, w * .075f)
                    drawCircle(BrandAmber, rr, c)
                    drawCircle(Color.White.copy(alpha = .3f), rr * 1.35f, c, style = Stroke(2.dp.toPx()))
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
                    drawPath(star, BrandInk)
                    val base = c + Offset(0f, rr * .9f)
                    val ribbon = Path().apply {
                        moveTo(base.x - rr * .45f, base.y)
                        lineTo(base.x - rr * .55f, base.y + rr * .95f)
                        lineTo(base.x, base.y + rr * .68f)
                        lineTo(base.x + rr * .55f, base.y + rr * .95f)
                        lineTo(base.x + rr * .45f, base.y)
                        close()
                    }
                    drawPath(ribbon, BrandMint)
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
        drawCircle(BrandAmber, s * .10f, Offset(w * .82f, h * .22f))
        drawSparkle(Offset(w * .16f, h * .24f), s * .05f, habitColor("amber"))
        drawSparkle(Offset(w * .30f, h * .12f), s * .035f, BrandLeaf)
        drawOval(BrandMint, topLeft = Offset(w * .18f, h * .60f), size = Size(w * .64f, h * .20f))
        drawOval(BrandLeaf, topLeft = Offset(w * .12f, h * .68f), size = Size(w * .76f, h * .22f))
        drawLine(BrandLeaf, Offset(centerX, h * .72f), Offset(centerX, h * .40f), strokeWidth = s * .05f, cap = StrokeCap.Round)
        rotate(-32f, pivot = Offset(centerX, h * .50f)) {
            drawOval(Color(0xFF1FA36F), topLeft = Offset(centerX - s * .26f, h * .42f), size = Size(s * .24f, s * .13f))
        }
        rotate(32f, pivot = Offset(centerX, h * .42f)) {
            drawOval(BrandFrontHill, topLeft = Offset(centerX + s * .02f, h * .34f), size = Size(s * .24f, s * .13f))
        }
    }
}

private fun DrawScope.drawSparkle(center: Offset, radius: Float, color: Color) {
    drawLine(color, center - Offset(radius, 0f), center + Offset(radius, 0f), strokeWidth = radius * .55f, cap = StrokeCap.Round)
    drawLine(color, center - Offset(0f, radius), center + Offset(0f, radius), strokeWidth = radius * .55f, cap = StrokeCap.Round)
}
