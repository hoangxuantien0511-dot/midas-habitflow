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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp

private val SceneSun = Color(0xFFF6C97B)
private val SceneHillBack = Color(0xFFA9DDB6)
private val SceneHillFront = Color(0xFF8CC9A0)
private val SceneFlag = Color(0xFFF08D7A)
private val SceneLeaf = Color(0xFF7DBF8E)

fun DrawScope.drawBrandLandscape(
    sunCenter: Offset,
    sunRadius: Float,
    showSparkles: Boolean = true,
    outline: Color = BentoInk,
) {
    val w = size.width
    val h = size.height
    val r = sunRadius

    drawCircle(SceneSun, radius = r, center = sunCenter)
    drawCircle(outline, radius = r, center = sunCenter, style = Stroke(2.dp.toPx()))
    for (dx in listOf(-.27f, .27f)) {
        drawCircle(outline, radius = r * .085f, center = sunCenter + Offset(r * dx, -r * .07f))
    }
    drawArc(
        outline, 12f, 156f, false,
        sunCenter + Offset(-.2f * r, 0f), Size(.4f * r, .3f * r),
        style = Stroke(.07f * r, cap = StrokeCap.Round),
    )
    if (showSparkles) {
        for ((x, y) in listOf(.61f to .24f, .92f to .16f, .64f to .5f, .9f to .52f)) {
            drawSparkleCross(Offset(x * w, y * h), r * .16f, outline)
        }
    }
    val hillBack = Path().apply {
        moveTo(w * .4f, h)
        cubicTo(w * .6f, h, w * .72f, h * .44f, w, h * .54f)
        lineTo(w, h)
        close()
    }
    drawPath(hillBack, SceneHillBack)
    drawPath(hillBack, outline, style = Stroke(2.dp.toPx(), join = StrokeJoin.Round))
    val hillFront = Path().apply {
        moveTo(w * .32f, h)
        cubicTo(w * .68f, h * .48f, w * .68f, h, w, h * .71f)
        lineTo(w, h)
        close()
    }
    drawPath(hillFront, SceneHillFront)
    drawPath(hillFront, outline, style = Stroke(2.dp.toPx(), join = StrokeJoin.Round))
}

private fun DrawScope.drawSparkleCross(center: Offset, radius: Float, color: Color) {
    drawLine(color, center - Offset(0f, radius), center + Offset(0f, radius), radius * .22f, cap = StrokeCap.Round)
    drawLine(color, center - Offset(radius, 0f), center + Offset(radius, 0f), radius * .22f, cap = StrokeCap.Round)
}

@Composable
fun OnboardingScene(
    step: Int,
    modifier: Modifier = Modifier,
) {
    val background = when (step) {
        0 -> BentoButter
        1 -> BentoMint
        else -> BentoLilac
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(184.dp)
            .clip(RoundedCornerShape(30.dp))
            .background(background),
    ) {
        Canvas(Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            drawBrandLandscape(
                sunCenter = Offset(w * .80f, h * .34f),
                sunRadius = minOf(h * .20f, w * .085f),
            )
            when (step) {
                0 -> {
                    val baseX = w * .22f
                    val baseY = h * .70f
                    val topY = h * .28f
                    drawLine(BentoInk, Offset(baseX, baseY), Offset(baseX, topY), strokeWidth = 4.5.dp.toPx(), cap = StrokeCap.Round)
                    val flag = Path().apply {
                        moveTo(baseX, topY)
                        lineTo(baseX + 46.dp.toPx(), topY + 14.dp.toPx())
                        lineTo(baseX, topY + 28.dp.toPx())
                        close()
                    }
                    drawPath(flag, SceneFlag)
                    drawPath(flag, BentoInk, style = Stroke(2.dp.toPx(), join = StrokeJoin.Round))
                    drawCircle(BentoInk, 7.dp.toPx(), Offset(baseX, baseY))
                    drawCircle(Color.White, 3.dp.toPx(), Offset(baseX, baseY))
                }
                1 -> {
                    val tile = 40.dp.toPx()
                    val x = w * .12f
                    val colors = listOf(BentoPeach, BentoButter, BentoSky)
                    listOf(.16f, .40f, .64f).forEachIndexed { index, y ->
                        val top = h * y
                        drawRoundRect(
                            color = Color.White,
                            topLeft = Offset(x, top),
                            size = Size(tile, tile),
                            cornerRadius = CornerRadius(tile * .32f),
                        )
                        val c = Offset(x + tile * .5f, top + tile * .5f)
                        drawCircle(colors[index], tile * .27f, c)
                        val sw = 2.6.dp.toPx()
                        drawLine(BentoInk, c + Offset(-tile * .11f, tile * .01f), c + Offset(-tile * .02f, tile * .10f), sw, cap = StrokeCap.Round)
                        drawLine(BentoInk, c + Offset(-tile * .02f, tile * .10f), c + Offset(tile * .13f, -tile * .10f), sw, cap = StrokeCap.Round)
                    }
                }
                else -> {
                    val c = Offset(w * .22f, h * .40f)
                    val rr = minOf(h * .18f, w * .075f)
                    drawCircle(BentoButter, rr, c)
                    drawCircle(BentoInk, rr, c, style = Stroke(2.dp.toPx()))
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
                    drawPath(star, BentoInk)
                    val base = c + Offset(0f, rr * .9f)
                    val ribbon = Path().apply {
                        moveTo(base.x - rr * .45f, base.y)
                        lineTo(base.x - rr * .55f, base.y + rr * .95f)
                        lineTo(base.x, base.y + rr * .68f)
                        lineTo(base.x + rr * .55f, base.y + rr * .95f)
                        lineTo(base.x + rr * .45f, base.y)
                        close()
                    }
                    drawPath(ribbon, SceneFlag)
                    drawPath(ribbon, BentoInk, style = Stroke(2.dp.toPx(), join = StrokeJoin.Round))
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
        val stroke = Stroke(2.dp.toPx(), join = StrokeJoin.Round)

        drawCircle(SceneSun, s * .10f, Offset(w * .82f, h * .22f))
        drawSparkleCross(Offset(w * .16f, h * .24f), s * .10f, BentoInk)
        drawSparkleCross(Offset(w * .31f, h * .11f), s * .07f, BentoInk)

        val backHill = androidx.compose.ui.geometry.Rect(Offset(w * .18f, h * .60f), Size(w * .64f, h * .20f))
        drawOval(BentoMint, topLeft = backHill.topLeft, size = backHill.size)
        drawOval(BentoInk, topLeft = backHill.topLeft, size = backHill.size, style = stroke)
        val frontHill = androidx.compose.ui.geometry.Rect(Offset(w * .12f, h * .68f), Size(w * .76f, h * .22f))
        drawOval(SceneHillFront, topLeft = frontHill.topLeft, size = frontHill.size)
        drawOval(BentoInk, topLeft = frontHill.topLeft, size = frontHill.size, style = stroke)

        drawLine(BentoInk, Offset(centerX, h * .72f), Offset(centerX, h * .40f), strokeWidth = s * .05f, cap = StrokeCap.Round)
        rotate(-32f, pivot = Offset(centerX, h * .50f)) {
            val leaf = androidx.compose.ui.geometry.Rect(Offset(centerX - s * .26f, h * .42f), Size(s * .24f, s * .13f))
            drawOval(SceneLeaf, topLeft = leaf.topLeft, size = leaf.size)
            drawOval(BentoInk, topLeft = leaf.topLeft, size = leaf.size, style = stroke)
        }
        rotate(32f, pivot = Offset(centerX, h * .42f)) {
            val leaf = androidx.compose.ui.geometry.Rect(Offset(centerX + s * .02f, h * .34f), Size(s * .24f, s * .13f))
            drawOval(BentoMint, topLeft = leaf.topLeft, size = leaf.size)
            drawOval(BentoInk, topLeft = leaf.topLeft, size = leaf.size, style = stroke)
        }
    }
}
