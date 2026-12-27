package com.example.gamelets.garden

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.ui.theme.InkNavy
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.ToyBerry
import com.example.ui.theme.ToyBerryDeep
import com.example.ui.theme.ToyBrown
import com.example.ui.theme.ToyBrownDeep
import com.example.ui.theme.ToyCoral
import com.example.ui.theme.ToyCoralDeep
import com.example.ui.theme.ToyLime
import com.example.ui.theme.ToyMeadow
import com.example.ui.theme.ToyMeadowDeep
import com.example.ui.theme.ToyOrange
import com.example.ui.theme.ToyOrangeDeep
import com.example.ui.theme.ToyPink
import com.example.ui.theme.ToySky
import com.example.ui.theme.ToySkyDeep
import com.example.ui.theme.ToySun
import com.example.ui.theme.ToySunDeep
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Hub emblem showing a bright storybook daisy blooming out of a rounded soil mound.
 */
@Composable
fun GardenBadgeIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val outline = Stroke(
            width = (size.minDimension * 0.048f).coerceAtLeast(3f),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        )
        drawSoilMound(w * 0.5f, h * 0.80f, w * 0.42f, h * 0.22f, outline)
        drawPlantSprout(w * 0.5f, h * 0.72f, size.minDimension * 0.24f, outline, isBloomBase = true)
        drawDaisyBloom(w * 0.5f, h * 0.34f, size.minDimension * 0.26f, outline)
    }
}

/**
 * Crisp storybook icon for the Seed, Rain, and Sun tool cards.
 */
@Composable
fun GardenToolIcon(
    tool: GardenTool,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension * 0.42f
        val outline = Stroke((r * 0.095f).coerceAtLeast(3f), cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (tool) {
            GardenTool.SEED -> drawSeedPouch(cx, cy, r, outline)
            GardenTool.WATER -> drawRainCloud(cx, cy, r, outline)
            GardenTool.SUN -> drawSmilingSun(cx, cy, r, outline)
        }
    }
}

/**
 * Draws a rich soil mound plus the stage-appropriate seed, sprout, or bloomed
 * storybook plant variety.
 */
@Composable
fun GardenPlotIllustration(
    stage: GardenStage,
    plantKind: GardenPlantKind,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val u = size.minDimension * 0.40f
        val outline = Stroke((u * 0.085f).coerceAtLeast(3f), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val moundCx = w * 0.5f
        val moundBaseY = h * 0.88f
        val moundRx = w * 0.44f
        val moundRy = h * 0.19f
        val stemBaseY = moundBaseY - moundRy * 0.80f

        when (stage) {
            GardenStage.EMPTY -> {
                drawSoilMound(moundCx, moundBaseY, moundRx, moundRy, outline)
                // Gentle dimple cue showing where seeds land
                drawOval(
                    color = ToyBrownDeep.copy(alpha = 0.65f),
                    topLeft = Offset(moundCx - moundRx * 0.20f, stemBaseY - moundRy * 0.14f),
                    size = Size(moundRx * 0.40f, moundRy * 0.28f),
                )
            }

            GardenStage.SEEDED -> {
                drawSoilMound(moundCx, moundBaseY, moundRx, moundRy, outline)
                val seedOffsets = listOf(-0.24f, 0f, 0.24f)
                seedOffsets.forEachIndexed { idx, xFrac ->
                    val sy = stemBaseY - if (idx == 1) u * 0.14f else u * 0.04f
                    drawOval(
                        color = ToySun,
                        topLeft = Offset(moundCx + moundRx * xFrac - u * 0.11f, sy - u * 0.14f),
                        size = Size(u * 0.22f, u * 0.28f),
                    )
                    drawOval(
                        color = InkNavy,
                        topLeft = Offset(moundCx + moundRx * xFrac - u * 0.11f, sy - u * 0.14f),
                        size = Size(u * 0.22f, u * 0.28f),
                        style = outline,
                    )
                }
            }

            GardenStage.SPROUTED -> {
                drawSoilMound(moundCx, moundBaseY, moundRx, moundRy, outline)
                drawPlantSprout(moundCx, stemBaseY + u * 0.08f, u * 0.90f, outline, isBloomBase = false)
            }

            GardenStage.BLOOMED -> {
                when (plantKind) {
                    GardenPlantKind.FLOWER -> {
                        drawPlantSprout(moundCx, stemBaseY + u * 0.06f, u * 0.88f, outline, isBloomBase = true)
                        drawDaisyBloom(moundCx, h * 0.32f, u * 0.66f, outline)
                    }
                    GardenPlantKind.SUNFLOWER -> {
                        drawPlantSprout(moundCx, stemBaseY + u * 0.06f, u * 0.92f, outline, isBloomBase = true)
                        drawSunflowerBloom(moundCx, h * 0.31f, u * 0.72f, outline)
                    }
                    GardenPlantKind.STRAWBERRY -> {
                        drawSoilMound(moundCx, moundBaseY, moundRx, moundRy, outline)
                        drawStrawberryPlant(moundCx, stemBaseY + u * 0.02f, u * 0.78f, outline)
                    }
                    GardenPlantKind.PUMPKIN -> {
                        drawSoilMound(moundCx, moundBaseY, moundRx, moundRy, outline)
                        drawPumpkinPlant(moundCx, stemBaseY + u * 0.06f, u * 0.78f, outline)
                    }
                    GardenPlantKind.TULIP -> {
                        drawPlantSprout(moundCx, stemBaseY + u * 0.06f, u * 0.90f, outline, isBloomBase = true)
                        drawTulipBloom(moundCx, h * 0.32f, u * 0.64f, outline)
                    }
                }
                // Re-draw soil rim on top for grounded planting on stem flowers
                if (plantKind == GardenPlantKind.FLOWER ||
                    plantKind == GardenPlantKind.SUNFLOWER ||
                    plantKind == GardenPlantKind.TULIP
                ) {
                    drawSoilMound(moundCx, moundBaseY, moundRx, moundRy, outline)
                }
            }
        }
    }
}

/**
 * Brief celebratory falling raindrop or golden sunray burst rendered over a plot.
 */
@Composable
fun GardenPlotWeatherOverlay(
    effectKind: PlotEffectKind,
    progress: Float,
    modifier: Modifier = Modifier,
) {
    if (effectKind == PlotEffectKind.NONE || progress >= 0.99f) return
    Canvas(modifier = modifier) {
        val alpha = (1f - progress).coerceIn(0f, 1f)
        val w = size.width
        val h = size.height
        if (effectKind == PlotEffectKind.WATER) {
            val dropXFracs = listOf(0.24f, 0.40f, 0.56f, 0.72f, 0.32f, 0.64f)
            dropXFracs.forEachIndexed { idx, xFrac ->
                val delay = (idx % 3) * 0.14f
                val localT = ((progress - delay) / (1f - delay)).coerceIn(0f, 1f)
                val dy = h * (0.06f + 0.68f * localT)
                val dx = w * xFrac
                val dropR = size.minDimension * 0.048f
                val dropPath = Path().apply {
                    moveTo(dx, dy - dropR * 1.4f)
                    quadraticTo(dx + dropR * 1.1f, dy + dropR * 0.3f, dx, dy + dropR)
                    quadraticTo(dx - dropR * 1.1f, dy + dropR * 0.3f, dx, dy - dropR * 1.4f)
                    close()
                }
                drawPath(dropPath, ToySky.copy(alpha = alpha))
                drawPath(dropPath, InkNavy.copy(alpha = alpha * 0.7f), style = Stroke(width = 2.2f))
            }
        } else {
            val center = Offset(w * 0.5f, h * 0.28f)
            val maxR = size.minDimension * (0.30f + 0.42f * progress)
            for (i in 0 until 8) {
                val angle = -PI * 0.85 + i * (PI * 0.70 / 7.0)
                val start = Offset(
                    center.x + (cos(angle) * maxR * 0.32f).toFloat(),
                    center.y + (sin(angle) * maxR * 0.32f).toFloat(),
                )
                val end = Offset(
                    center.x + (cos(angle) * maxR).toFloat(),
                    center.y + (sin(angle) * maxR).toFloat(),
                )
                drawLine(
                    color = ToySun.copy(alpha = alpha),
                    start = start,
                    end = end,
                    strokeWidth = (size.minDimension * 0.048f).coerceAtLeast(4f),
                    cap = StrokeCap.Round,
                )
            }
        }
    }
}

private fun DrawScope.drawSoilMound(
    cx: Float,
    baseY: Float,
    rx: Float,
    ry: Float,
    outline: Stroke,
) {
    val mound = Path().apply {
        moveTo(cx - rx, baseY)
        cubicTo(
            cx - rx * 0.86f, baseY - ry * 1.48f,
            cx + rx * 0.86f, baseY - ry * 1.48f,
            cx + rx, baseY,
        )
        quadraticTo(cx, baseY + ry * 0.38f, cx - rx, baseY)
        close()
    }
    drawPath(mound, ToyBrown)
    drawCircle(ToyBrownDeep.copy(alpha = 0.55f), rx * 0.07f, Offset(cx - rx * 0.42f, baseY - ry * 0.30f))
    drawCircle(ToyBrownDeep.copy(alpha = 0.55f), rx * 0.055f, Offset(cx + rx * 0.36f, baseY - ry * 0.24f))
    drawCircle(ToyBrownDeep.copy(alpha = 0.55f), rx * 0.05f, Offset(cx + rx * 0.08f, baseY - ry * 0.16f))
    drawPath(mound, InkNavy, style = outline)
}

private fun DrawScope.drawPlantSprout(
    cx: Float,
    baseY: Float,
    u: Float,
    outline: Stroke,
    isBloomBase: Boolean,
) {
    val topY = baseY - if (isBloomBase) u * 1.25f else u * 0.78f
    val stemStroke = Stroke(width = (u * 0.17f).coerceAtLeast(6f), cap = StrokeCap.Round)
    drawLine(InkNavy, Offset(cx, baseY), Offset(cx, topY), strokeWidth = stemStroke.width + 5f, cap = StrokeCap.Round)
    drawLine(ToyMeadow, Offset(cx, baseY), Offset(cx, topY), strokeWidth = stemStroke.width, cap = StrokeCap.Round)

    val leafY = baseY - u * if (isBloomBase) 0.56f else 0.48f
    val leftLeaf = Path().apply {
        moveTo(cx, leafY)
        cubicTo(cx - u * 0.68f, leafY - u * 0.18f, cx - u * 0.64f, leafY - u * 0.62f, cx - u * 0.10f, leafY - u * 0.40f)
        quadraticTo(cx - u * 0.02f, leafY - u * 0.16f, cx, leafY)
        close()
    }
    val rightLeaf = Path().apply {
        moveTo(cx, leafY - u * 0.05f)
        cubicTo(cx + u * 0.68f, leafY - u * 0.22f, cx + u * 0.64f, leafY - u * 0.66f, cx + u * 0.10f, leafY - u * 0.44f)
        quadraticTo(cx + u * 0.02f, leafY - u * 0.20f, cx, leafY - u * 0.05f)
        close()
    }
    drawPath(leftLeaf, ToyLime)
    drawPath(leftLeaf, InkNavy, style = outline)
    drawPath(rightLeaf, ToyMeadow)
    drawPath(rightLeaf, InkNavy, style = outline)

    if (!isBloomBase) {
        drawCircle(ToyLime, u * 0.16f, Offset(cx, topY))
        drawCircle(InkNavy, u * 0.16f, Offset(cx, topY), style = outline)
    }
}

private fun DrawScope.drawDaisyBloom(cx: Float, cy: Float, r: Float, outline: Stroke) {
    val petalCount = 8
    val petalDist = r * 0.62f
    val petalR = r * 0.36f
    for (i in 0 until petalCount) {
        val angle = 2.0 * PI * i / petalCount
        val px = cx + (cos(angle) * petalDist).toFloat()
        val py = cy + (sin(angle) * petalDist).toFloat()
        drawCircle(if (i % 2 == 0) ToyPink else ToyCoral, petalR, Offset(px, py))
        drawCircle(InkNavy, petalR, Offset(px, py), style = outline)
    }
    drawCircle(ToySun, r * 0.44f, Offset(cx, cy))
    drawCircle(InkNavy, r * 0.44f, Offset(cx, cy), style = outline)
    drawHappyMiniFace(cx, cy, r * 0.34f, outline)
}

private fun DrawScope.drawSunflowerBloom(cx: Float, cy: Float, r: Float, outline: Stroke) {
    val petalCount = 12
    val petalDist = r * 0.66f
    val petalR = r * 0.28f
    for (i in 0 until petalCount) {
        val angle = 2.0 * PI * i / petalCount
        val px = cx + (cos(angle) * petalDist).toFloat()
        val py = cy + (sin(angle) * petalDist).toFloat()
        drawCircle(if (i % 2 == 0) ToySun else ToyOrange, petalR, Offset(px, py))
        drawCircle(InkNavy, petalR, Offset(px, py), style = outline)
    }
    drawCircle(ToyBrown, r * 0.48f, Offset(cx, cy))
    drawCircle(InkNavy, r * 0.48f, Offset(cx, cy), style = outline)
    drawHappyMiniFace(cx, cy, r * 0.35f, outline, lightInk = PaperWhite)
}

private fun DrawScope.drawStrawberryPlant(cx: Float, groundY: Float, r: Float, outline: Stroke) {
    val cy = groundY - r * 0.62f
    val berry = Path().apply {
        moveTo(cx, cy + r * 0.80f)
        cubicTo(cx + r * 0.86f, cy + r * 0.36f, cx + r * 0.82f, cy - r * 0.62f, cx, cy - r * 0.56f)
        cubicTo(cx - r * 0.82f, cy - r * 0.62f, cx - r * 0.86f, cy + r * 0.36f, cx, cy + r * 0.80f)
        close()
    }
    drawPath(berry, ToyCoral)
    drawPath(berry, InkNavy, style = outline)

    // Tiny golden strawberry seeds
    listOf(
        Offset(-0.34f, -0.10f), Offset(0.34f, -0.10f),
        Offset(-0.20f, 0.24f), Offset(0.20f, 0.24f), Offset(0f, 0.44f),
    ).forEach { (ox, oy) ->
        drawCircle(ToySun, r * 0.068f, Offset(cx + r * ox, cy + r * oy))
    }

    // Leafy green cap
    val cap = Path().apply {
        moveTo(cx - r * 0.58f, cy - r * 0.44f)
        lineTo(cx - r * 0.22f, cy - r * 0.72f)
        lineTo(cx, cy - r * 0.90f)
        lineTo(cx + r * 0.22f, cy - r * 0.72f)
        lineTo(cx + r * 0.58f, cy - r * 0.44f)
        lineTo(cx + r * 0.24f, cy - r * 0.28f)
        lineTo(cx, cy - r * 0.42f)
        lineTo(cx - r * 0.24f, cy - r * 0.28f)
        close()
    }
    drawPath(cap, ToyMeadow)
    drawPath(cap, InkNavy, style = outline)
    drawHappyMiniFace(cx, cy + r * 0.02f, r * 0.34f, outline)
}

private fun DrawScope.drawPumpkinPlant(cx: Float, groundY: Float, r: Float, outline: Stroke) {
    val cy = groundY - r * 0.52f
    // Stem
    drawRoundRect(
        color = ToyMeadowDeep,
        topLeft = Offset(cx - r * 0.14f, cy - r * 0.88f),
        size = Size(r * 0.28f, r * 0.44f),
        cornerRadius = CornerRadius(r * 0.08f, r * 0.08f),
    )
    drawRoundRect(
        color = InkNavy,
        topLeft = Offset(cx - r * 0.14f, cy - r * 0.88f),
        size = Size(r * 0.28f, r * 0.44f),
        cornerRadius = CornerRadius(r * 0.08f, r * 0.08f),
        style = outline,
    )
    // Ribbed plump pumpkin lobes
    drawOval(ToyOrangeDeep, Offset(cx - r * 0.90f, cy - r * 0.52f), Size(r * 0.96f, r * 1.10f))
    drawOval(InkNavy, Offset(cx - r * 0.90f, cy - r * 0.52f), Size(r * 0.96f, r * 1.10f), style = outline)
    drawOval(ToyOrangeDeep, Offset(cx - r * 0.06f, cy - r * 0.52f), Size(r * 0.96f, r * 1.10f))
    drawOval(InkNavy, Offset(cx - r * 0.06f, cy - r * 0.52f), Size(r * 0.96f, r * 1.10f), style = outline)
    drawOval(ToyOrange, Offset(cx - r * 0.54f, cy - r * 0.56f), Size(r * 1.08f, r * 1.18f))
    drawOval(InkNavy, Offset(cx - r * 0.54f, cy - r * 0.56f), Size(r * 1.08f, r * 1.18f), style = outline)
    drawHappyMiniFace(cx, cy + r * 0.04f, r * 0.36f, outline)
}

private fun DrawScope.drawTulipBloom(cx: Float, cy: Float, r: Float, outline: Stroke) {
    val cup = Path().apply {
        moveTo(cx - r * 0.62f, cy - r * 0.58f)
        lineTo(cx - r * 0.28f, cy - r * 0.16f)
        lineTo(cx, cy - r * 0.72f)
        lineTo(cx + r * 0.28f, cy - r * 0.16f)
        lineTo(cx + r * 0.62f, cy - r * 0.58f)
        cubicTo(cx + r * 0.76f, cy + r * 0.56f, cx + r * 0.30f, cy + r * 0.72f, cx, cy + r * 0.72f)
        cubicTo(cx - r * 0.30f, cy + r * 0.72f, cx - r * 0.76f, cy + r * 0.56f, cx - r * 0.62f, cy - r * 0.58f)
        close()
    }
    drawPath(cup, ToyBerry)
    drawPath(cup, InkNavy, style = outline)
    // Bright pink center petal highlight
    drawOval(ToyPink.copy(alpha = 0.72f), Offset(cx - r * 0.24f, cy - r * 0.18f), Size(r * 0.48f, r * 0.78f))
    drawHappyMiniFace(cx, cy + r * 0.16f, r * 0.32f, outline, lightInk = PaperWhite)
}

private fun DrawScope.drawSeedPouch(cx: Float, cy: Float, r: Float, outline: Stroke) {
    val packetW = r * 1.24f
    val packetH = r * 1.50f
    val topLeft = Offset(cx - packetW / 2f, cy - packetH * 0.46f)
    drawRoundRect(ToySunDeep, topLeft + Offset(0f, 3f), Size(packetW, packetH), CornerRadius(r * 0.16f, r * 0.16f))
    drawRoundRect(ToySun, topLeft, Size(packetW, packetH), CornerRadius(r * 0.16f, r * 0.16f))
    drawRoundRect(ToyCoral, Offset(topLeft.x, topLeft.y + packetH * 0.14f), Size(packetW, packetH * 0.26f))
    drawRoundRect(InkNavy, topLeft, Size(packetW, packetH), CornerRadius(r * 0.16f, r * 0.16f), style = outline)

    // Three plump seeds on packet label
    listOf(-0.28f, 0f, 0.28f).forEach { ox ->
        drawOval(
            color = ToyBrown,
            topLeft = Offset(cx + r * ox - r * 0.12f, cy + r * 0.16f - r * 0.15f),
            size = Size(r * 0.24f, r * 0.30f),
        )
        drawOval(
            color = InkNavy,
            topLeft = Offset(cx + r * ox - r * 0.12f, cy + r * 0.16f - r * 0.15f),
            size = Size(r * 0.24f, r * 0.30f),
            style = Stroke(outline.width * 0.7f),
        )
    }
}

private fun DrawScope.drawRainCloud(cx: Float, cy: Float, r: Float, outline: Stroke) {
    // Three falling raindrops
    listOf(-0.42f, 0f, 0.42f).forEachIndexed { idx, ox ->
        val dy = cy + r * (if (idx == 1) 0.70f else 0.56f)
        val dx = cx + r * ox
        val dr = r * 0.17f
        val drop = Path().apply {
            moveTo(dx, dy - dr * 1.4f)
            quadraticTo(dx + dr * 1.1f, dy + dr * 0.3f, dx, dy + dr)
            quadraticTo(dx - dr * 1.1f, dy + dr * 0.3f, dx, dy - dr * 1.4f)
            close()
        }
        drawPath(drop, ToySkyDeep)
        drawPath(drop, InkNavy, style = outline)
    }

    // Fluffy cloud puff
    val puffY = cy - r * 0.12f
    drawCircle(ToySky, r * 0.44f, Offset(cx - r * 0.46f, puffY + r * 0.12f))
    drawCircle(ToySky, r * 0.44f, Offset(cx + r * 0.46f, puffY + r * 0.12f))
    drawCircle(ToySky, r * 0.56f, Offset(cx, puffY - r * 0.08f))
    drawRoundRect(
        color = ToySky,
        topLeft = Offset(cx - r * 0.52f, puffY + r * 0.10f),
        size = Size(r * 1.04f, r * 0.46f),
        cornerRadius = CornerRadius(r * 0.2f, r * 0.2f),
    )
    drawCircle(InkNavy, r * 0.44f, Offset(cx - r * 0.46f, puffY + r * 0.12f), style = outline)
    drawCircle(InkNavy, r * 0.44f, Offset(cx + r * 0.46f, puffY + r * 0.12f), style = outline)
    drawCircle(InkNavy, r * 0.56f, Offset(cx, puffY - r * 0.08f), style = outline)
    drawCircle(ToySky, r * 0.41f, Offset(cx - r * 0.46f, puffY + r * 0.12f))
    drawCircle(ToySky, r * 0.41f, Offset(cx + r * 0.46f, puffY + r * 0.12f))
    drawCircle(ToySky, r * 0.52f, Offset(cx, puffY - r * 0.08f))
    drawHappyMiniFace(cx, puffY + r * 0.06f, r * 0.36f, outline, lightInk = InkNavy)
}

private fun DrawScope.drawSmilingSun(cx: Float, cy: Float, r: Float, outline: Stroke) {
    // 8 chunky golden rays
    for (i in 0 until 8) {
        val angle = 2.0 * PI * i / 8.0
        val start = Offset(
            cx + (cos(angle) * r * 0.62f).toFloat(),
            cy + (sin(angle) * r * 0.62f).toFloat(),
        )
        val end = Offset(
            cx + (cos(angle) * r * 0.96f).toFloat(),
            cy + (sin(angle) * r * 0.96f).toFloat(),
        )
        drawLine(InkNavy, start, end, strokeWidth = (r * 0.24f).coerceAtLeast(6f), cap = StrokeCap.Round)
        drawLine(ToyOrange, start, end, strokeWidth = (r * 0.15f).coerceAtLeast(3.5f), cap = StrokeCap.Round)
    }
    drawCircle(ToySun, r * 0.58f, Offset(cx, cy))
    drawCircle(InkNavy, r * 0.58f, Offset(cx, cy), style = outline)
    drawHappyMiniFace(cx, cy, r * 0.42f, outline)
}

private fun DrawScope.drawHappyMiniFace(
    cx: Float,
    cy: Float,
    scale: Float,
    outline: Stroke,
    lightInk: Color = InkNavy,
) {
    drawCircle(lightInk, scale * 0.16f, Offset(cx - scale * 0.44f, cy - scale * 0.16f))
    drawCircle(lightInk, scale * 0.16f, Offset(cx + scale * 0.44f, cy - scale * 0.16f))
    val smile = Path().apply {
        moveTo(cx - scale * 0.42f, cy + scale * 0.18f)
        quadraticTo(cx, cy + scale * 0.58f, cx + scale * 0.42f, cy + scale * 0.18f)
    }
    drawPath(smile, lightInk, style = Stroke(width = (outline.width * 0.85f).coerceAtLeast(2.5f), cap = StrokeCap.Round))
}
