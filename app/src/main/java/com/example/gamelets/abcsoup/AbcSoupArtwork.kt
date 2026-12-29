package com.example.gamelets.abcsoup

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.ui.theme.InkNavy
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.ToyBrown
import com.example.ui.theme.ToyCedar
import com.example.ui.theme.ToyLime
import com.example.ui.theme.ToyOrange
import com.example.ui.theme.ToyPink
import com.example.ui.theme.ToySky
import com.example.ui.theme.ToySun
import kotlin.math.sin

private val Broth = Color(0xFFE8622C)
private val BrothLight = Color(0xFFF2823F)
private val TileFills = listOf(ToySun, ToySky, ToyLime, ToyPink, PaperWhite)

private fun DrawScope.oval(color: Color, inset: Float, style: Stroke? = null) {
    val topLeft = Offset(inset, inset)
    val area = Size(size.width - inset * 2f, size.height - inset * 2f)
    if (style == null) drawOval(color, topLeft, area) else drawOval(color, topLeft, area, style = style)
}

/** Top-down wooden-rimmed pot; the rim sits just outside the area letters can reach. */
fun DrawScope.drawSoupPot(elapsedSec: Float) {
    val rim = size.height * 0.05f
    oval(ToyCedar, -rim * 0.6f)
    oval(InkNavy, -rim * 0.6f, Stroke(width = 5f))
    oval(Broth, rim * 0.35f)
    oval(InkNavy, rim * 0.35f, Stroke(width = 5f))
    oval(BrothLight, size.height * 0.2f)
    // Bubbles swelling in fixed spots.
    listOf(0.2f to 0.35f, 0.72f to 0.24f, 0.55f to 0.7f, 0.32f to 0.76f, 0.83f to 0.62f)
        .forEachIndexed { i, (x, y) ->
            val swell = 0.5f + 0.5f * sin(elapsedSec * 1.7f + i * 1.9f)
            drawCircle(
                PaperWhite.copy(alpha = 0.35f),
                size.height * (0.012f + 0.018f * swell),
                Offset(size.width * x, size.height * y),
                style = Stroke(width = 4f),
            )
        }
}

fun DrawScope.drawSoupRipple(center: Offset, maxRadius: Float, progress: Float) {
    drawCircle(
        PaperWhite.copy(alpha = (1f - progress) * 0.7f),
        maxRadius * (0.3f + progress),
        center,
        style = Stroke(width = 5f),
    )
}

fun DrawScope.drawLadle(center: Offset, radius: Float) {
    val handleEnd = center + Offset(radius * 1.8f, -radius * 2.2f)
    drawLine(InkNavy, center, handleEnd, radius * 0.5f, StrokeCap.Round)
    drawLine(ToyBrown, center, handleEnd, radius * 0.3f, StrokeCap.Round)
    drawCircle(ToyBrown, radius, center)
    drawCircle(ToyOrange, radius * 0.66f, center)
    drawCircle(InkNavy, radius, center, style = Stroke(width = 5f))
}

/** Glossy round letter tile; [index] picks its colour. */
fun DrawScope.drawLetterTile(index: Int) {
    val r = size.minDimension / 2f - 3f
    drawCircle(InkNavy.copy(alpha = 0.25f), r, center + Offset(0f, r * 0.1f))
    drawCircle(TileFills[index % TileFills.size], r, center)
    drawCircle(PaperWhite.copy(alpha = 0.6f), r * 0.16f, center + Offset(-r * 0.46f, -r * 0.46f))
    drawCircle(InkNavy, r, center, style = Stroke(width = 5f))
}

/** Hub emblem: a little pot with three letters bobbing in it. */
@Composable
fun AbcSoupBadgeIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val u = size.minDimension * 0.42f
        val outline = Stroke(width = (u * 0.1f).coerceAtLeast(3f), cap = StrokeCap.Round)
        listOf(-1f, 1f).forEach {
            drawCircle(InkNavy, u * 0.2f, center + Offset(it * u * 0.96f, u * 0.2f), style = outline)
        }
        drawArc(ToyCedar, 0f, 180f, true, center + Offset(-u * 0.9f, -u * 0.7f), Size(u * 1.8f, u * 1.6f))
        drawArc(InkNavy, 0f, 180f, true, center + Offset(-u * 0.9f, -u * 0.7f), Size(u * 1.8f, u * 1.6f), style = outline)
        drawOval(Broth, center + Offset(-u * 0.9f, -u * 0.18f), Size(u * 1.8f, u * 0.56f))
        drawOval(InkNavy, center + Offset(-u * 0.9f, -u * 0.18f), Size(u * 1.8f, u * 0.56f), style = outline)
        listOf(Offset(-0.46f, -0.12f), Offset(0.04f, -0.5f), Offset(0.5f, -0.04f)).forEachIndexed { i, at ->
            val c = center + at * u
            drawCircle(TileFills[i], u * 0.26f, c)
            drawCircle(InkNavy, u * 0.26f, c, style = outline)
        }
    }
}
