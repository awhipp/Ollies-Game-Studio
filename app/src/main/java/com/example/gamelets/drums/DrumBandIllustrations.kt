package com.example.gamelets.drums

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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.example.audio.DrumInstrument
import com.example.ui.theme.InkNavy
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.ToyBrown
import com.example.ui.theme.ToyCoral
import com.example.ui.theme.ToyCrimson
import com.example.ui.theme.ToyOrange
import com.example.ui.theme.ToySky
import com.example.ui.theme.ToySun
import com.example.ui.theme.ToySunDeep
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val DrumHeadCream = Color(0xFFFFF8E1)
private val WoodLight = Color(0xFFD99B66)
private val MetalSilver = Color(0xFFCFD8DC)

/**
 * Hub badge illustration showing a classic toy snare drum with crossed drumsticks.
 */
@Composable
fun DrumBandBadgeIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height * 0.58f
        val r = size.minDimension * 0.36f
        val outline = Stroke(
            width = (r * 0.14f).coerceIn(1.8.dp.toPx(), 4.dp.toPx()),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        )

        // Crossed drumsticks behind drum with crisp InkNavy outlines
        rotate(degrees = -26f, pivot = Offset(cx, cy - r * 0.5f)) {
            val stickTop = Offset(cx - r * 0.92f, cy - r * 0.80f)
            val stickSize = Size(r * 1.40f, r * 0.18f)
            val cr = CornerRadius(r * 0.09f, r * 0.09f)
            drawRoundRect(WoodLight, stickTop, stickSize, cr)
            drawRoundRect(InkNavy, stickTop, stickSize, cr, style = outline)
            drawCircle(ToySun, r * 0.16f, Offset(cx + r * 0.52f, cy - r * 0.71f))
            drawCircle(InkNavy, r * 0.16f, Offset(cx + r * 0.52f, cy - r * 0.71f), style = outline)
        }
        rotate(degrees = 26f, pivot = Offset(cx, cy - r * 0.5f)) {
            val stickTop = Offset(cx - r * 0.48f, cy - r * 0.80f)
            val stickSize = Size(r * 1.40f, r * 0.18f)
            val cr = CornerRadius(r * 0.09f, r * 0.09f)
            drawRoundRect(WoodLight, stickTop, stickSize, cr)
            drawRoundRect(InkNavy, stickTop, stickSize, cr, style = outline)
            drawCircle(ToyCoral, r * 0.16f, Offset(cx - r * 0.52f, cy - r * 0.71f))
            drawCircle(InkNavy, r * 0.16f, Offset(cx - r * 0.52f, cy - r * 0.71f), style = outline)
        }

        // Toy drum body
        val bodyTop = Offset(cx - r * 0.92f, cy - r * 0.30f)
        val bodySize = Size(r * 1.84f, r * 0.98f)
        drawRoundRect(ToyCrimson, bodyTop, bodySize, CornerRadius(r * 0.18f, r * 0.18f))
        val cord = Path().apply {
            moveTo(bodyTop.x + r * 0.18f, bodyTop.y + r * 0.14f)
            lineTo(bodyTop.x + r * 0.54f, bodyTop.y + bodySize.height - r * 0.14f)
            lineTo(bodyTop.x + r * 0.92f, bodyTop.y + r * 0.14f)
            lineTo(bodyTop.x + r * 1.30f, bodyTop.y + bodySize.height - r * 0.14f)
            lineTo(bodyTop.x + r * 1.66f, bodyTop.y + r * 0.14f)
        }
        drawPath(cord, ToySun, style = Stroke(outline.width * 1.25f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawRoundRect(InkNavy, bodyTop, bodySize, CornerRadius(r * 0.18f, r * 0.18f), style = outline)

        // Drum top head oval
        drawOval(DrumHeadCream, Offset(cx - r * 0.96f, cy - r * 0.54f), Size(r * 1.92f, r * 0.52f))
        drawOval(InkNavy, Offset(cx - r * 0.96f, cy - r * 0.54f), Size(r * 1.92f, r * 0.52f), style = outline)
    }
}

/**
 * Crisp high-contrast vector illustration for each of the 6 drum band instruments.
 */
@Composable
fun DrumInstrumentIllustration(
    instrument: DrumInstrument,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = (size.minDimension * 0.40f).coerceAtLeast(1.dp.toPx())
        val strokeW = (r * 0.088f).coerceIn(2.dp.toPx(), 5.dp.toPx())
        val outline = Stroke(strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawInstrument(instrument, cx, cy, r, outline)
    }
}

private fun DrawScope.drawInstrument(
    instrument: DrumInstrument,
    cx: Float,
    cy: Float,
    r: Float,
    outline: Stroke,
) {
    when (instrument) {
        DrumInstrument.BOOM_DRUM -> {
            drawCircle(ToySun, r * 0.90f, Offset(cx, cy))
            drawCircle(InkNavy, r * 0.90f, Offset(cx, cy), style = outline)
            drawCircle(DrumHeadCream, r * 0.72f, Offset(cx, cy))
            drawCircle(InkNavy, r * 0.72f, Offset(cx, cy), style = outline)
            drawCircle(ToyCrimson, r * 0.42f, Offset(cx, cy))
            drawCircle(ToySun, r * 0.20f, Offset(cx, cy))
            for (i in 0 until 8) {
                val a = i * PI / 4.0
                val bc = Offset(cx + (cos(a) * r * 0.81f).toFloat(), cy + (sin(a) * r * 0.81f).toFloat())
                drawCircle(InkNavy, r * 0.055f, bc)
            }
        }
        DrumInstrument.SNARE -> {
            // Drumstick resting across top
            rotate(degrees = -22f, pivot = Offset(cx, cy - r * 0.30f)) {
                val stickTop = Offset(cx - r * 0.82f, cy - r * 0.72f)
                val stickSize = Size(r * 1.46f, r * 0.14f)
                val cr = CornerRadius(r * 0.07f, r * 0.07f)
                drawRoundRect(WoodLight, stickTop, stickSize, cr)
                drawRoundRect(InkNavy, stickTop, stickSize, cr, style = Stroke(outline.width * 0.75f))
                drawCircle(PaperWhite, r * 0.12f, Offset(cx + r * 0.66f, cy - r * 0.65f))
                drawCircle(InkNavy, r * 0.12f, Offset(cx + r * 0.66f, cy - r * 0.65f), style = Stroke(outline.width * 0.75f))
            }
            // Side-view snare shell
            val bodyTop = Offset(cx - r * 0.86f, cy - r * 0.16f)
            val bodySize = Size(r * 1.72f, r * 0.78f)
            drawRoundRect(ToySky, bodyTop, bodySize, CornerRadius(r * 0.16f, r * 0.16f))
            // Outlined metallic tension lugs
            listOf(-0.56f, 0f, 0.56f).forEach { dx ->
                val start = Offset(cx + r * dx, bodyTop.y + r * 0.10f)
                val end = Offset(cx + r * dx, bodyTop.y + bodySize.height - r * 0.10f)
                drawLine(InkNavy, start, end, strokeWidth = outline.width * 2.1f, cap = StrokeCap.Round)
                drawLine(MetalSilver, start, end, strokeWidth = outline.width * 1.1f, cap = StrokeCap.Round)
            }
            drawRoundRect(InkNavy, bodyTop, bodySize, CornerRadius(r * 0.16f, r * 0.16f), style = outline)
            drawOval(DrumHeadCream, Offset(cx - r * 0.88f, cy - r * 0.38f), Size(r * 1.76f, r * 0.44f))
            drawOval(InkNavy, Offset(cx - r * 0.88f, cy - r * 0.38f), Size(r * 1.76f, r * 0.44f), style = outline)
        }
        DrumInstrument.CYMBAL -> {
            drawLine(
                InkNavy,
                Offset(cx, cy + r * 0.05f),
                Offset(cx, cy + r * 0.88f),
                strokeWidth = outline.width * 1.5f,
                cap = StrokeCap.Round,
            )
            // Sparkling amber chime lines clearly readable on white emblem plate
            listOf(-0.78f to -0.52f, 0f to -0.78f, 0.78f to -0.52f).forEach { (dx, dy) ->
                drawLine(
                    InkNavy,
                    Offset(cx + r * dx * 0.65f, cy + r * dy * 0.65f),
                    Offset(cx + r * dx, cy + r * dy),
                    strokeWidth = outline.width * 1.25f,
                    cap = StrokeCap.Round,
                )
            }
            // Wide glossy golden brass disc
            drawOval(ToySunDeep, Offset(cx - r * 0.94f, cy - r * 0.20f), Size(r * 1.88f, r * 0.56f))
            drawOval(ToySun, Offset(cx - r * 0.94f, cy - r * 0.28f), Size(r * 1.88f, r * 0.54f))
            drawOval(InkNavy, Offset(cx - r * 0.94f, cy - r * 0.28f), Size(r * 1.88f, r * 0.54f), style = outline)
            drawOval(ToySunDeep, Offset(cx - r * 0.32f, cy - r * 0.40f), Size(r * 0.64f, r * 0.36f))
            drawOval(InkNavy, Offset(cx - r * 0.32f, cy - r * 0.40f), Size(r * 0.64f, r * 0.36f), style = outline)
            drawCircle(InkNavy, r * 0.09f, Offset(cx, cy - r * 0.24f))
        }
        DrumInstrument.WOODBLOCK -> {
            rotate(degrees = -12f, pivot = Offset(cx, cy)) {
                val blockTop = Offset(cx - r * 0.84f, cy - r * 0.34f)
                val blockSize = Size(r * 1.68f, r * 0.86f)
                drawRoundRect(ToyBrown, blockTop, blockSize, CornerRadius(r * 0.20f, r * 0.20f))
                drawRoundRect(WoodLight, Offset(blockTop.x + r * 0.08f, blockTop.y + r * 0.06f), Size(blockSize.width - r * 0.16f, r * 0.26f), CornerRadius(r * 0.10f, r * 0.10f))
                drawRoundRect(InkNavy, Offset(cx - r * 0.58f, cy + r * 0.06f), Size(r * 1.16f, r * 0.18f), CornerRadius(r * 0.09f, r * 0.09f))
                drawRoundRect(InkNavy, blockTop, blockSize, CornerRadius(r * 0.20f, r * 0.20f), style = outline)
            }
            // Outlined wooden striker floating cleanly above block
            rotate(degrees = 26f, pivot = Offset(cx + r * 0.22f, cy - r * 0.48f)) {
                val shaftTop = Offset(cx - r * 0.16f, cy - r * 0.58f)
                val shaftSize = Size(r * 1.00f, r * 0.14f)
                val cr = CornerRadius(r * 0.07f, r * 0.07f)
                drawRoundRect(WoodLight, shaftTop, shaftSize, cr)
                drawRoundRect(InkNavy, shaftTop, shaftSize, cr, style = Stroke(outline.width * 0.8f))
                drawCircle(ToyOrange, r * 0.18f, Offset(cx - r * 0.18f, cy - r * 0.51f))
                drawCircle(InkNavy, r * 0.18f, Offset(cx - r * 0.18f, cy - r * 0.51f), style = outline)
            }
        }
        DrumInstrument.TAMBOURINE -> {
            drawCircle(WoodLight, r * 0.84f, Offset(cx, cy))
            drawCircle(InkNavy, r * 0.84f, Offset(cx, cy), style = outline)
            drawCircle(DrumHeadCream, r * 0.62f, Offset(cx, cy))
            drawCircle(InkNavy, r * 0.62f, Offset(cx, cy), style = outline)
            for (i in 0 until 6) {
                val angle = -PI / 2.0 + i * (PI / 3.0)
                val jc = Offset(cx + (cos(angle) * r * 0.74f).toFloat(), cy + (sin(angle) * r * 0.74f).toFloat())
                drawCircle(ToySun, r * 0.15f, jc)
                drawCircle(InkNavy, r * 0.15f, jc, style = outline)
            }
        }
        DrumInstrument.TRIANGLE -> {
            drawLine(
                InkNavy,
                Offset(cx, cy - r * 0.96f),
                Offset(cx, cy - r * 0.72f),
                strokeWidth = outline.width * 1.1f,
                cap = StrokeCap.Round,
            )
            // Classic open-corner metal triangle with wide gap for striker wand
            val tri = Path().apply {
                moveTo(cx + r * 0.14f, cy - r * 0.50f)
                lineTo(cx, cy - r * 0.74f)
                lineTo(cx - r * 0.78f, cy + r * 0.66f)
                lineTo(cx + r * 0.78f, cy + r * 0.66f)
                lineTo(cx + r * 0.44f, cy + r * 0.04f)
            }
            drawPath(tri, InkNavy, style = Stroke(outline.width * 2.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(tri, MetalSilver, style = Stroke(outline.width * 1.35f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            // Bright striker wand positioned cleanly outside the open gap
            val wandStart = Offset(cx + r * 0.56f, cy - r * 0.66f)
            val wandEnd = Offset(cx + r * 0.96f, cy - r * 0.14f)
            drawLine(InkNavy, wandStart, wandEnd, strokeWidth = outline.width * 1.8f, cap = StrokeCap.Round)
            drawLine(ToySun, wandStart, wandEnd, strokeWidth = outline.width * 0.9f, cap = StrokeCap.Round)
        }
    }
}
