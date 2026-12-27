package com.example.gamelets.paintbycolor

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.ui.theme.InkNavy
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.ToyCoral
import com.example.ui.theme.ToyMeadow
import com.example.ui.theme.ToyOrange
import com.example.ui.theme.ToySky
import com.example.ui.theme.ToySun
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Hub emblem showing a cheerful color-blocked paint palette star with crisp ink outlines.
 */
@Composable
fun PaintByColorBadgeIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension * 0.42f
        val outline = Stroke(
            width = (r * 0.11f).coerceAtLeast(3f),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        )

        // Four chunky color-filled puzzle quarters inside a soft frame
        val quarterR = r * 0.88f
        val wedges = listOf(
            0f to ToyMeadow,
            90f to ToySky,
            180f to ToyCoral,
            270f to ToySun,
        )
        wedges.forEach { (startAngle, color) ->
            drawArc(
                color = color,
                startAngle = startAngle,
                sweepAngle = 90f,
                useCenter = true,
                topLeft = Offset(cx - quarterR, cy - quarterR),
                size = androidx.compose.ui.geometry.Size(quarterR * 2f, quarterR * 2f),
            )
            drawArc(
                color = InkNavy,
                startAngle = startAngle,
                sweepAngle = 90f,
                useCenter = true,
                topLeft = Offset(cx - quarterR, cy - quarterR),
                size = androidx.compose.ui.geometry.Size(quarterR * 2f, quarterR * 2f),
                style = outline,
            )
        }

        // Cheerful center paint drop / star seal
        val starPath = Path().apply {
            val outer = r * 0.46f
            val inner = r * 0.22f
            for (i in 0 until 10) {
                val angle = -PI / 2.0 + i * PI / 5.0
                val rad = if (i % 2 == 0) outer else inner
                val x = cx + (cos(angle) * rad).toFloat()
                val y = cy + (sin(angle) * rad).toFloat()
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }
        drawPath(starPath, color = ToyOrange)
        drawPath(starPath, color = InkNavy, style = outline)
    }
}

/**
 * Renders a closed-polygon Paint & Fill template centered in the largest square
 * that fits the Canvas (matching [mapCanvasPointToTemplateNorm]).
 */
fun DrawScope.drawPaintTemplate(
    template: PaintTemplate,
    fills: Map<String, String>,
    colorLookup: (String) -> Color,
    paddingFraction: Float = 0.04f,
    lineColor: Color = InkNavy,
    strokeScale: Float = 1f,
    defaultFillColor: Color = PaperWhite,
) {
    val minDim = size.minDimension
    if (minDim <= 0f) return
    val side = minDim * (1f - paddingFraction * 2f)
    val left = (size.width - side) / 2f
    val top = (size.height - side) / 2f

    val strokeWidth = (side * 0.014f * strokeScale).coerceAtLeast(2.2f)
    val stroke = Stroke(
        width = strokeWidth,
        cap = StrokeCap.Round,
        join = StrokeJoin.Round,
    )

    val geometry = templateGeometry(template)
    geometry.segments.forEach { segment ->
        val path = buildSegmentPath(segment.polygon, left, top, side)
        val fillColor = fills[segment.id]?.let(colorLookup) ?: defaultFillColor
        drawPath(path = path, color = fillColor)
        drawPath(path = path, color = lineColor, style = stroke)
    }

    geometry.decorations.forEach { decoration ->
        when (decoration) {
            is PaintDecoration.FilledDot -> {
                drawCircle(
                    color = lineColor,
                    radius = (side * decoration.radiusNorm).coerceAtLeast(2f),
                    center = Offset(
                        x = left + decoration.center.x * side,
                        y = top + decoration.center.y * side,
                    ),
                )
            }
            is PaintDecoration.StrokedCircle -> {
                drawCircle(
                    color = lineColor,
                    radius = (side * decoration.radiusNorm).coerceAtLeast(2f),
                    center = Offset(
                        x = left + decoration.center.x * side,
                        y = top + decoration.center.y * side,
                    ),
                    style = stroke,
                )
            }
            is PaintDecoration.Polyline -> {
                if (decoration.points.size >= 2) {
                    val path = Path().apply {
                        moveTo(left + decoration.points.first().x * side, top + decoration.points.first().y * side)
                        for (i in 1 until decoration.points.size) {
                            val pt = decoration.points[i]
                            lineTo(left + pt.x * side, top + pt.y * side)
                        }
                    }
                    drawPath(path = path, color = lineColor, style = stroke)
                }
            }
        }
    }
}

private fun buildSegmentPath(
    polygon: List<NormPoint>,
    left: Float,
    top: Float,
    side: Float,
): Path = Path().apply {
    if (polygon.isEmpty()) return@apply
    moveTo(left + polygon.first().x * side, top + polygon.first().y * side)
    for (i in 1 until polygon.size) {
        val pt = polygon[i]
        lineTo(left + pt.x * side, top + pt.y * side)
    }
    close()
}

/**
 * Converts a normalized template point into Canvas pixel coordinates using the
 * exact square viewport layout of [drawPaintTemplate].
 */
fun templateNormToCanvasOffset(
    point: NormPoint,
    canvasWidth: Float,
    canvasHeight: Float,
    paddingFraction: Float = 0.04f,
): Offset {
    val minDim = minOf(canvasWidth, canvasHeight)
    val side = minDim * (1f - paddingFraction * 2f)
    val left = (canvasWidth - side) / 2f
    val top = (canvasHeight - side) / 2f
    return Offset(
        x = left + point.x * side,
        y = top + point.y * side,
    )
}
