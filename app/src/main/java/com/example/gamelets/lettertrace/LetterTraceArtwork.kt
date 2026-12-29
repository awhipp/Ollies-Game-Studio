package com.example.gamelets.lettertrace

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.ui.theme.InkNavy
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.ToyBerry
import com.example.ui.theme.ToyCoral
import com.example.ui.theme.ToyMeadow
import com.example.ui.theme.ToyOrange
import com.example.ui.theme.ToyPink
import com.example.ui.theme.ToySky
import com.example.ui.theme.ToySun

private val RainbowColors = listOf(ToyCoral, ToyOrange, ToySun, ToyMeadow, ToySky, ToyBerry)

fun traceColorValue(color: TraceColor): Color = when (color) {
    TraceColor.RAINBOW -> ToySun
    TraceColor.RED -> ToyCoral
    TraceColor.ORANGE -> ToyOrange
    TraceColor.YELLOW -> ToySun
    TraceColor.GREEN -> ToyMeadow
    TraceColor.BLUE -> ToySky
    TraceColor.PURPLE -> ToyBerry
    TraceColor.PINK -> ToyPink
}

fun DrawScope.traceBrush(color: TraceColor): Brush = if (color == TraceColor.RAINBOW) {
    Brush.linearGradient(RainbowColors, start = Offset.Zero, end = Offset(size.width, size.height))
} else {
    SolidColor(traceColorValue(color))
}

private fun DrawScope.tracePath(points: List<TracePoint>) = Path().apply {
    moveTo(points.first().x * size.width, points.first().y * size.height)
    points.drop(1).forEach { lineTo(it.x * size.width, it.y * size.height) }
    // A lone tap still paints a round dot.
    if (points.size == 1) lineTo(points.first().x * size.width + 0.1f, points.first().y * size.height)
}

private fun round(width: Float) = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round)

fun DrawScope.drawFingerStroke(points: List<TracePoint>, brush: Brush, width: Float) {
    if (points.isNotEmpty()) drawPath(tracePath(points), brush, style = round(width))
}

/** Hollow bubble letter: every stroke's navy rim first, then every white fill, so joints merge. */
fun DrawScope.drawBubbleLetter(glyph: Char, fill: Color = PaperWhite) {
    val paths = LetterGlyphs.getValue(glyph).map { tracePath(it) }
    paths.forEach { drawPath(it, InkNavy, style = round(size.minDimension * 0.135f)) }
    paths.forEach { drawPath(it, fill, style = round(size.minDimension * 0.108f)) }
}

/** Hub emblem: a bubble "A" with a rainbow trace running up one side. */
@Composable
fun LetterTraceBadgeIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val path = LetterGlyphs.getValue('A').first()
        drawBubbleLetter('A')
        drawFingerStroke(path.take(2), traceBrush(TraceColor.RAINBOW), size.minDimension * 0.07f)
        drawCircle(ToyMeadow, size.minDimension * 0.07f, Offset(path[0].x * size.width, path[0].y * size.height))
    }
}
