package com.example.gamelets.coloring

import androidx.annotation.StringRes
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.R
import com.example.ui.theme.InkNavy
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class ColoringTemplate(
    val id: String,
    @StringRes val labelRes: Int,
) {
    BLANK("blank", R.string.coloring_template_blank),
    DINO("dino", R.string.coloring_template_dino),
    SUN_RAINBOW("sun", R.string.coloring_template_sun),
    ROCKET("rocket", R.string.coloring_template_rocket),
    WHALE("whale", R.string.coloring_template_whale),
    BUTTERFLY("butterfly", R.string.coloring_template_butterfly),
}

/**
 * Draws a crisp, transparent-interior coloring book outline scaled to the canvas.
 * Drawn above crayon strokes so thick toddler coloring stays neatly framed.
 */
fun DrawScope.drawColoringTemplate(
    template: ColoringTemplate,
    lineColor: Color = InkNavy,
    strokeScale: Float = 1f,
) {
    if (template == ColoringTemplate.BLANK) return

    val minDim = size.minDimension
    val strokeWidth = (minDim * 0.016f * strokeScale).coerceAtLeast(2.5f)
    val stroke = Stroke(
        width = strokeWidth,
        cap = StrokeCap.Round,
        join = StrokeJoin.Round,
    )

    when (template) {
        ColoringTemplate.BLANK -> Unit
        ColoringTemplate.DINO -> drawFriendlyDinoOutline(lineColor, stroke, strokeWidth)
        ColoringTemplate.SUN_RAINBOW -> drawSunAndRainbowOutline(lineColor, stroke, strokeWidth)
        ColoringTemplate.ROCKET -> drawRocketOutline(lineColor, stroke, strokeWidth)
        ColoringTemplate.WHALE -> drawHappyWhaleOutline(lineColor, stroke, strokeWidth)
        ColoringTemplate.BUTTERFLY -> drawButterflyOutline(lineColor, stroke, strokeWidth)
    }
}

private fun DrawScope.drawFriendlyDinoOutline(
    lineColor: Color,
    stroke: Stroke,
    strokeWidth: Float,
) {
    val cx = size.width * 0.5f
    val cy = size.height * 0.52f
    val u = size.minDimension * 0.38f

    // Chunky friendly brontosaurus silhouette
    val body = Path().apply {
        // Start at chest
        moveTo(cx - u * 0.25f, cy - u * 0.05f)
        // Long neck up to head
        cubicTo(
            cx - u * 0.35f, cy - u * 0.55f,
            cx - u * 0.42f, cy - u * 0.80f,
            cx - u * 0.62f, cy - u * 0.82f,
        )
        // Rounded snout
        cubicTo(
            cx - u * 0.92f, cy - u * 0.84f,
            cx - u * 0.92f, cy - u * 0.48f,
            cx - u * 0.60f, cy - u * 0.48f,
        )
        // Front of neck down to belly
        cubicTo(
            cx - u * 0.52f, cy - u * 0.25f,
            cx - u * 0.50f, cy + u * 0.20f,
            cx - u * 0.42f, cy + u * 0.45f,
        )
        // Front leg
        lineTo(cx - u * 0.42f, cy + u * 0.82f)
        quadraticTo(cx - u * 0.26f, cy + u * 0.90f, cx - u * 0.14f, cy + u * 0.82f)
        lineTo(cx - u * 0.14f, cy + u * 0.52f)
        // Belly across
        quadraticTo(cx + u * 0.08f, cy + u * 0.56f, cx + u * 0.24f, cy + u * 0.52f)
        // Back leg
        lineTo(cx + u * 0.24f, cy + u * 0.82f)
        quadraticTo(cx + u * 0.40f, cy + u * 0.90f, cx + u * 0.52f, cy + u * 0.82f)
        lineTo(cx + u * 0.52f, cy + u * 0.42f)
        // Wagging tail
        cubicTo(
            cx + u * 0.80f, cy + u * 0.38f,
            cx + u * 0.98f, cy + u * 0.12f,
            cx + u * 0.92f, cy + u * 0.04f,
        )
        cubicTo(
            cx + u * 0.82f, cy + u * 0.18f,
            cx + u * 0.66f, cy + u * 0.12f,
            cx + u * 0.56f, cy - u * 0.05f,
        )
        // Rounded back dome
        cubicTo(
            cx + u * 0.42f, cy - u * 0.42f,
            cx - u * 0.08f, cy - u * 0.42f,
            cx - u * 0.25f, cy - u * 0.05f,
        )
        close()
    }
    drawPath(body, color = lineColor, style = stroke)

    // Back plates (cute rounded triangles along back)
    val plateCenters = listOf(
        Offset(cx - u * 0.05f, cy - u * 0.33f),
        Offset(cx + u * 0.16f, cy - u * 0.35f),
        Offset(cx + u * 0.36f, cy - u * 0.25f),
    )
    plateCenters.forEach { p ->
        drawCircle(
            color = lineColor,
            radius = u * 0.09f,
            center = p,
            style = stroke,
        )
    }

    // Playful spots on dino body
    drawCircle(color = lineColor, radius = u * 0.11f, center = Offset(cx + u * 0.02f, cy + u * 0.08f), style = stroke)
    drawCircle(color = lineColor, radius = u * 0.08f, center = Offset(cx + u * 0.28f, cy + u * 0.14f), style = stroke)

    // Eye & big smile
    drawCircle(color = lineColor, radius = strokeWidth * 1.15f, center = Offset(cx - u * 0.66f, cy - u * 0.69f))
    val smile = Path().apply {
        moveTo(cx - u * 0.82f, cy - u * 0.57f)
        quadraticTo(cx - u * 0.72f, cy - u * 0.49f, cx - u * 0.62f, cy - u * 0.58f)
    }
    drawPath(smile, color = lineColor, style = stroke)
}

private fun DrawScope.drawSunAndRainbowOutline(
    lineColor: Color,
    stroke: Stroke,
    strokeWidth: Float,
) {
    val cx = size.width * 0.5f
    val baseY = size.height * 0.74f
    val u = size.minDimension * 0.42f

    // 4 concentric rainbow arcs
    val arcRadii = listOf(u * 1.05f, u * 0.86f, u * 0.67f, u * 0.48f)
    arcRadii.forEach { r ->
        drawArc(
            color = lineColor,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(cx - r, baseY - r),
            size = Size(r * 2f, r * 2f),
            style = stroke,
        )
    }

    // Fluffy cloud left & right
    drawCloud(Offset(cx - u * 0.76f, baseY + u * 0.02f), u * 0.36f, lineColor, stroke)
    drawCloud(Offset(cx + u * 0.76f, baseY + u * 0.02f), u * 0.36f, lineColor, stroke)

    // Smiling Sun tucked in upper-right
    val sunCenter = Offset(cx + u * 0.78f, baseY - u * 0.92f)
    val sunR = u * 0.26f
    drawCircle(color = lineColor, radius = sunR, center = sunCenter, style = stroke)
    for (i in 0 until 8) {
        val angle = (2.0 * PI * i) / 8.0
        val start = Offset(
            sunCenter.x + (cos(angle) * (sunR * 1.25f)).toFloat(),
            sunCenter.y + (sin(angle) * (sunR * 1.25f)).toFloat(),
        )
        val end = Offset(
            sunCenter.x + (cos(angle) * (sunR * 1.62f)).toFloat(),
            sunCenter.y + (sin(angle) * (sunR * 1.62f)).toFloat(),
        )
        drawLine(color = lineColor, start = start, end = end, strokeWidth = strokeWidth, cap = StrokeCap.Round)
    }
    // Sun face
    drawCircle(color = lineColor, radius = strokeWidth * 0.9f, center = Offset(sunCenter.x - sunR * 0.32f, sunCenter.y - sunR * 0.14f))
    drawCircle(color = lineColor, radius = strokeWidth * 0.9f, center = Offset(sunCenter.x + sunR * 0.32f, sunCenter.y - sunR * 0.14f))
    val sunSmile = Path().apply {
        moveTo(sunCenter.x - sunR * 0.34f, sunCenter.y + sunR * 0.16f)
        quadraticTo(sunCenter.x, sunCenter.y + sunR * 0.45f, sunCenter.x + sunR * 0.34f, sunCenter.y + sunR * 0.16f)
    }
    drawPath(sunSmile, color = lineColor, style = stroke)
}

private fun DrawScope.drawCloud(
    center: Offset,
    width: Float,
    lineColor: Color,
    stroke: Stroke,
) {
    val h = width * 0.48f
    val path = Path().apply {
        moveTo(center.x - width * 0.52f, center.y + h * 0.35f)
        cubicTo(
            center.x - width * 0.72f, center.y + h * 0.35f,
            center.x - width * 0.70f, center.y - h * 0.25f,
            center.x - width * 0.34f, center.y - h * 0.22f,
        )
        cubicTo(
            center.x - width * 0.24f, center.y - h * 0.78f,
            center.x + width * 0.24f, center.y - h * 0.78f,
            center.x + width * 0.34f, center.y - h * 0.22f,
        )
        cubicTo(
            center.x + width * 0.70f, center.y - h * 0.25f,
            center.x + width * 0.72f, center.y + h * 0.35f,
            center.x + width * 0.52f, center.y + h * 0.35f,
        )
        close()
    }
    drawPath(path, color = lineColor, style = stroke)
}

private fun DrawScope.drawRocketOutline(
    lineColor: Color,
    stroke: Stroke,
    strokeWidth: Float,
) {
    val cx = size.width * 0.5f
    val cy = size.height * 0.48f
    val u = size.minDimension * 0.38f

    // Rocket fuselage
    val fuselage = Path().apply {
        moveTo(cx, cy - u * 0.96f)
        cubicTo(cx + u * 0.46f, cy - u * 0.48f, cx + u * 0.42f, cy + u * 0.28f, cx + u * 0.26f, cy + u * 0.58f)
        lineTo(cx - u * 0.26f, cy + u * 0.58f)
        cubicTo(cx - u * 0.42f, cy + u * 0.28f, cx - u * 0.46f, cy - u * 0.48f, cx, cy - u * 0.96f)
        close()
    }
    drawPath(fuselage, color = lineColor, style = stroke)

    // Nose stripe
    drawLine(
        color = lineColor,
        start = Offset(cx - u * 0.26f, cy - u * 0.42f),
        end = Offset(cx + u * 0.26f, cy - u * 0.42f),
        strokeWidth = strokeWidth,
        cap = StrokeCap.Round,
    )

    // Porthole window
    drawCircle(color = lineColor, radius = u * 0.20f, center = Offset(cx, cy - u * 0.04f), style = stroke)
    drawCircle(color = lineColor, radius = u * 0.11f, center = Offset(cx, cy - u * 0.04f), style = stroke)

    // Left & Right Fins
    val leftFin = Path().apply {
        moveTo(cx - u * 0.34f, cy + u * 0.22f)
        quadraticTo(cx - u * 0.68f, cy + u * 0.45f, cx - u * 0.56f, cy + u * 0.72f)
        lineTo(cx - u * 0.26f, cy + u * 0.54f)
        close()
    }
    val rightFin = Path().apply {
        moveTo(cx + u * 0.34f, cy + u * 0.22f)
        quadraticTo(cx + u * 0.68f, cy + u * 0.45f, cx + u * 0.56f, cy + u * 0.72f)
        lineTo(cx + u * 0.26f, cy + u * 0.54f)
        close()
    }
    drawPath(leftFin, color = lineColor, style = stroke)
    drawPath(rightFin, color = lineColor, style = stroke)

    // Exhaust Flame
    val flame = Path().apply {
        moveTo(cx - u * 0.18f, cy + u * 0.58f)
        quadraticTo(cx - u * 0.22f, cy + u * 0.86f, cx, cy + u * 1.02f)
        quadraticTo(cx + u * 0.22f, cy + u * 0.86f, cx + u * 0.18f, cy + u * 0.58f)
    }
    drawPath(flame, color = lineColor, style = stroke)

    // Nearby Stars & Planet
    drawStarOutline(Offset(cx - u * 0.92f, cy - u * 0.45f), u * 0.18f, lineColor, stroke)
    drawStarOutline(Offset(cx + u * 0.88f, cy - u * 0.32f), u * 0.16f, lineColor, stroke)
    drawCircle(color = lineColor, radius = u * 0.18f, center = Offset(cx + u * 0.92f, cy + u * 0.34f), style = stroke)
}

private fun DrawScope.drawHappyWhaleOutline(
    lineColor: Color,
    stroke: Stroke,
    strokeWidth: Float,
) {
    val cx = size.width * 0.48f
    val cy = size.height * 0.56f
    val u = size.minDimension * 0.38f

    val body = Path().apply {
        moveTo(cx - u * 0.82f, cy + u * 0.18f)
        cubicTo(cx - u * 0.85f, cy - u * 0.58f, cx + u * 0.05f, cy - u * 0.62f, cx + u * 0.40f, cy - u * 0.02f)
        cubicTo(cx + u * 0.58f, cy + u * 0.20f, cx + u * 0.72f, cy + u * 0.05f, cx + u * 0.82f, cy - u * 0.22f)
        // Tail flukes
        cubicTo(cx + u * 0.66f, cy - u * 0.42f, cx + u * 0.88f, cy - u * 0.54f, cx + u * 0.96f, cy - u * 0.25f)
        cubicTo(cx + u * 1.14f, cy - u * 0.42f, cx + u * 1.18f, cy - u * 0.12f, cx + u * 0.96f, cy - u * 0.06f)
        // Underside back to belly
        cubicTo(cx + u * 0.82f, cy + u * 0.48f, cx - u * 0.76f, cy + u * 0.62f, cx - u * 0.82f, cy + u * 0.18f)
        close()
    }
    drawPath(body, color = lineColor, style = stroke)

    // Belly stripe
    val belly = Path().apply {
        moveTo(cx - u * 0.76f, cy + u * 0.24f)
        quadraticTo(cx - u * 0.25f, cy + u * 0.12f, cx + u * 0.22f, cy + u * 0.42f)
    }
    drawPath(belly, color = lineColor, style = stroke)

    // Eye & smile
    drawCircle(color = lineColor, radius = strokeWidth * 1.2f, center = Offset(cx - u * 0.48f, cy - u * 0.02f))
    val smile = Path().apply {
        moveTo(cx - u * 0.78f, cy + u * 0.16f)
        quadraticTo(cx - u * 0.58f, cy + u * 0.26f, cx - u * 0.42f, cy + u * 0.14f)
    }
    drawPath(smile, color = lineColor, style = stroke)

    // Water spout
    val spoutLeft = Path().apply {
        moveTo(cx - u * 0.28f, cy - u * 0.48f)
        cubicTo(cx - u * 0.30f, cy - u * 0.86f, cx - u * 0.60f, cy - u * 0.92f, cx - u * 0.64f, cy - u * 0.72f)
    }
    val spoutRight = Path().apply {
        moveTo(cx - u * 0.28f, cy - u * 0.48f)
        cubicTo(cx - u * 0.26f, cy - u * 0.86f, cx + u * 0.04f, cy - u * 0.92f, cx + u * 0.08f, cy - u * 0.72f)
    }
    drawPath(spoutLeft, color = lineColor, style = stroke)
    drawPath(spoutRight, color = lineColor, style = stroke)
}

private fun DrawScope.drawButterflyOutline(
    lineColor: Color,
    stroke: Stroke,
    strokeWidth: Float,
) {
    val cx = size.width * 0.5f
    val cy = size.height * 0.52f
    val u = size.minDimension * 0.38f

    // Left Upper & Lower Wings
    val leftUpper = Path().apply {
        moveTo(cx - u * 0.10f, cy - u * 0.15f)
        cubicTo(cx - u * 0.65f, cy - u * 0.95f, cx - u * 1.05f, cy - u * 0.15f, cx - u * 0.12f, cy + u * 0.08f)
        close()
    }
    val rightUpper = Path().apply {
        moveTo(cx + u * 0.10f, cy - u * 0.15f)
        cubicTo(cx + u * 0.65f, cy - u * 0.95f, cx + u * 1.05f, cy - u * 0.15f, cx + u * 0.12f, cy + u * 0.08f)
        close()
    }
    val leftLower = Path().apply {
        moveTo(cx - u * 0.10f, cy + u * 0.08f)
        cubicTo(cx - u * 0.88f, cy + u * 0.15f, cx - u * 0.65f, cy + u * 0.88f, cx - u * 0.08f, cy + u * 0.42f)
        close()
    }
    val rightLower = Path().apply {
        moveTo(cx + u * 0.10f, cy + u * 0.08f)
        cubicTo(cx + u * 0.88f, cy + u * 0.15f, cx + u * 0.65f, cy + u * 0.88f, cx + u * 0.08f, cy + u * 0.42f)
        close()
    }
    drawPath(leftUpper, color = lineColor, style = stroke)
    drawPath(rightUpper, color = lineColor, style = stroke)
    drawPath(leftLower, color = lineColor, style = stroke)
    drawPath(rightLower, color = lineColor, style = stroke)

    // Decorative wing circles to color in
    drawCircle(color = lineColor, radius = u * 0.16f, center = Offset(cx - u * 0.50f, cy - u * 0.25f), style = stroke)
    drawCircle(color = lineColor, radius = u * 0.16f, center = Offset(cx + u * 0.50f, cy - u * 0.25f), style = stroke)
    drawCircle(color = lineColor, radius = u * 0.12f, center = Offset(cx - u * 0.38f, cy + u * 0.36f), style = stroke)
    drawCircle(color = lineColor, radius = u * 0.12f, center = Offset(cx + u * 0.38f, cy + u * 0.36f), style = stroke)

    // Cute caterpillar body & head
    drawRoundRect(
        color = lineColor,
        topLeft = Offset(cx - u * 0.11f, cy - u * 0.34f),
        size = Size(u * 0.22f, u * 0.90f),
        cornerRadius = CornerRadius(u * 0.11f, u * 0.11f),
        style = stroke,
    )
    drawCircle(color = lineColor, radius = u * 0.15f, center = Offset(cx, cy - u * 0.46f), style = stroke)
    // Antennae
    val antL = Path().apply {
        moveTo(cx - u * 0.07f, cy - u * 0.60f)
        quadraticTo(cx - u * 0.24f, cy - u * 0.86f, cx - u * 0.32f, cy - u * 0.78f)
    }
    val antR = Path().apply {
        moveTo(cx + u * 0.07f, cy - u * 0.60f)
        quadraticTo(cx + u * 0.24f, cy - u * 0.86f, cx + u * 0.32f, cy - u * 0.78f)
    }
    drawPath(antL, color = lineColor, style = stroke)
    drawPath(antR, color = lineColor, style = stroke)
    // Eyes
    drawCircle(color = lineColor, radius = strokeWidth * 0.8f, center = Offset(cx - u * 0.05f, cy - u * 0.48f))
    drawCircle(color = lineColor, radius = strokeWidth * 0.8f, center = Offset(cx + u * 0.05f, cy - u * 0.48f))
}

private fun DrawScope.drawStarOutline(
    center: Offset,
    outerRadius: Float,
    lineColor: Color,
    stroke: Stroke,
) {
    val innerRadius = outerRadius * 0.46f
    val path = Path()
    for (i in 0 until 10) {
        val angle = -PI / 2.0 + i * PI / 5.0
        val r = if (i % 2 == 0) outerRadius else innerRadius
        val x = center.x + (cos(angle) * r).toFloat()
        val y = center.y + (sin(angle) * r).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color = lineColor, style = stroke)
}
