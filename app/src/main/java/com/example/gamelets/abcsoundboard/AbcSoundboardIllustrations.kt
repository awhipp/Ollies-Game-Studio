package com.example.gamelets.abcsoundboard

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
import com.example.gamelets.busyboard.GearsGadgetCanvas
import com.example.gamelets.busyboard.ZipperGadgetCanvas
import com.example.gamelets.countingjar.CountingJarBadgeIllustration
import com.example.gamelets.feedfriend.SnackIllustration
import com.example.gamelets.feedfriend.SnackKind
import com.example.gamelets.learn.AnimalIllustration
import com.example.gamelets.learn.ShapeIllustration
import com.example.gamelets.minitown.VehicleIllustration
import com.example.gamelets.minitown.VehicleType
import com.example.gamelets.popup.PopupFriendIllustration
import com.example.gamelets.stickers.StickerArtwork
import com.example.gamelets.xylophone.XylophoneBadgeIllustration
import com.example.ui.theme.InkNavy
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.ToyBrown
import com.example.ui.theme.ToyCedar
import com.example.ui.theme.ToyCoral
import com.example.ui.theme.ToyOlive
import com.example.ui.theme.ToyPink
import com.example.ui.theme.ToyPinkSoft
import com.example.ui.theme.ToySky
import com.example.ui.theme.ToySkySoft
import com.example.ui.theme.ToySun
import com.example.ui.theme.ToyViolet

/** Picture for [letter], reusing studio art wherever a gamelet already draws it. */
@Composable
fun AbcArtwork(letter: Char, modifier: Modifier = Modifier) {
    when (letter) {
        'A' -> SnackIllustration(SnackKind.APPLE, modifier)
        'B' -> VehicleIllustration(VehicleType.BUS, wheelPhaseRad = 0f, sirenActive = false, modifier = modifier)
        'C' -> AnimalIllustration("cow", modifier)
        'D' -> AnimalIllustration("dog", modifier)
        'E' -> AnimalIllustration("elephant", modifier)
        'F' -> AnimalIllustration("frog", modifier)
        'G' -> GearsGadgetCanvas(gearAngleDeg = 0f, modifier = modifier)
        'H' -> ShapeIllustration("heart", fillColor = ToyPink, modifier = modifier)
        'J' -> CountingJarBadgeIllustration(modifier)
        'L' -> AnimalIllustration("lion", modifier)
        'M' -> AnimalIllustration("monkey", modifier)
        'O' -> PopupFriendIllustration("rainbow_owl", modifier)
        'R' -> StickerArtwork("rocket", modifier)
        'S' -> StickerArtwork("sun", modifier)
        'T' -> VehicleIllustration(VehicleType.TRAIN, wheelPhaseRad = 0f, sirenActive = false, modifier = modifier)
        'W' -> StickerArtwork("whale", modifier)
        'X' -> XylophoneBadgeIllustration(modifier)
        'Z' -> ZipperGadgetCanvas(progress = 0.5f, modifier = modifier)
        else -> Canvas(modifier) {
            val u = size.minDimension * 0.46f
            when (letter) {
                'I' -> drawIgloo(center, u)
                'K' -> drawKeys(center, u)
                'N' -> drawNest(center, u)
                'P' -> drawPig(center, u)
                'Q' -> drawQueen(center, u)
                'U' -> drawUmbrella(center, u)
                'V' -> drawViolin(center, u)
                'Y' -> drawYoyo(center, u)
            }
        }
    }
}

private fun outlineFor(u: Float) = Stroke(
    width = (u * 0.09f).coerceAtLeast(2.5f),
    cap = StrokeCap.Round,
    join = StrokeJoin.Round,
)

private fun DrawScope.blob(color: Color, c: Offset, r: Float, u: Float) {
    drawCircle(color, r, c)
    drawCircle(InkNavy, r, c, style = outlineFor(u))
}

private fun DrawScope.shape(path: Path, color: Color, u: Float) {
    drawPath(path, color)
    drawPath(path, InkNavy, style = outlineFor(u))
}

private fun polygon(points: List<Offset>) = Path().apply {
    moveTo(points[0].x, points[0].y)
    points.drop(1).forEach { lineTo(it.x, it.y) }
    close()
}

private fun DrawScope.drawIgloo(c: Offset, u: Float) {
    fun at(x: Float, y: Float) = c + Offset(x * u, y * u)
    val dome = Path().apply {
        moveTo(c.x - u, c.y + u * 0.5f)
        cubicTo(c.x - u, c.y - u * 0.9f, c.x + u, c.y - u * 0.9f, c.x + u, c.y + u * 0.5f)
        close()
    }
    shape(dome, ToySkySoft, u)
    listOf(-0.2f to 0.82f, 0.14f to 0.96f).forEach { (y, half) ->
        drawLine(ToySky, at(-half * 0.92f, y), at(half * 0.92f, y), u * 0.07f, StrokeCap.Round)
    }
    val door = Path().apply {
        moveTo(c.x - u * 0.32f, c.y + u * 0.5f)
        cubicTo(c.x - u * 0.32f, c.y - u * 0.14f, c.x + u * 0.32f, c.y - u * 0.14f, c.x + u * 0.32f, c.y + u * 0.5f)
        close()
    }
    shape(door, ToySky, u)
}

private fun DrawScope.drawKeys(c: Offset, u: Float) {
    fun key(color: Color, angle: Float) = rotate(angle, pivot = c + Offset(0f, -u * 0.6f)) {
        val top = c + Offset(0f, -u * 0.35f)
        shape(
            polygon(listOf(
                top + Offset(-u * 0.1f, 0f), top + Offset(u * 0.1f, 0f), top + Offset(u * 0.1f, u * 0.75f),
                top + Offset(u * 0.34f, u * 0.75f), top + Offset(u * 0.34f, u * 0.95f),
                top + Offset(u * 0.1f, u * 0.95f), top + Offset(u * 0.1f, u * 1.15f),
                top + Offset(-u * 0.1f, u * 1.15f))),
            color,
            u,
        )
        blob(color, top, u * 0.28f, u)
        drawCircle(InkNavy, u * 0.09f, top)
    }
    drawCircle(InkNavy, u * 0.3f, c + Offset(0f, -u * 0.66f), style = Stroke(u * 0.12f))
    key(ToySun, 28f)
    key(ToySky, -28f)
}

private fun DrawScope.drawNest(c: Offset, u: Float) {
    listOf(-0.4f, 0f, 0.4f).forEachIndexed { i, x ->
        val egg = if (i == 1) PaperWhite else ToySkySoft
        val top = c + Offset(x * u - u * 0.24f, -u * 0.5f)
        drawOval(egg, top, Size(u * 0.48f, u * 0.64f))
        drawOval(InkNavy, top, Size(u * 0.48f, u * 0.64f), style = outlineFor(u))
    }
    val bowl = Path().apply {
        moveTo(c.x - u, c.y)
        cubicTo(c.x - u * 0.8f, c.y + u * 0.95f, c.x + u * 0.8f, c.y + u * 0.95f, c.x + u, c.y)
        close()
    }
    shape(bowl, ToyCedar, u)
    listOf(0.18f, 0.38f).forEach { y ->
        drawLine(ToySun, c + Offset(-u * 0.65f, y * u), c + Offset(u * 0.6f, (y - 0.08f) * u), u * 0.07f, StrokeCap.Round)
    }
}

private fun DrawScope.drawPig(c: Offset, u: Float) {
    listOf(-1f, 1f).forEach { side ->
        shape(
            polygon(listOf(c + Offset(side * u * 0.8f, -u * 0.2f), c + Offset(side * u * 0.75f, -u * 0.95f), c + Offset(side * u * 0.2f, -u * 0.65f))),
            ToyPink,
            u,
        )
    }
    blob(ToyPinkSoft, c, u * 0.82f, u)
    listOf(-1f, 1f).forEach { drawCircle(InkNavy, u * 0.09f, c + Offset(it * u * 0.32f, -u * 0.22f)) }
    val snout = c + Offset(-u * 0.38f, u * 0.05f)
    drawOval(ToyPink, snout, Size(u * 0.76f, u * 0.5f))
    drawOval(InkNavy, snout, Size(u * 0.76f, u * 0.5f), style = outlineFor(u))
    listOf(-1f, 1f).forEach { drawCircle(InkNavy, u * 0.08f, c + Offset(it * u * 0.16f, u * 0.3f)) }
}

private fun DrawScope.drawQueen(c: Offset, u: Float) {
    blob(ToyBrown, c + Offset(0f, u * 0.2f), u * 0.74f, u)
    blob(ToyPinkSoft, c + Offset(0f, u * 0.3f), u * 0.56f, u)
    listOf(-1f, 1f).forEach { drawCircle(InkNavy, u * 0.07f, c + Offset(it * u * 0.2f, u * 0.2f)) }
    drawArc(ToyCoral, 20f, 140f, false, c + Offset(-u * 0.24f, u * 0.24f), Size(u * 0.48f, u * 0.36f), style = outlineFor(u))
    shape(
        polygon(listOf(
            c + Offset(-u * 0.6f, -u * 0.25f), c + Offset(-u * 0.66f, -u * 0.95f), c + Offset(-u * 0.3f, -u * 0.62f),
            c + Offset(0f, -u), c + Offset(u * 0.3f, -u * 0.62f), c + Offset(u * 0.66f, -u * 0.95f),
            c + Offset(u * 0.6f, -u * 0.25f))),
        ToySun,
        u,
    )
    drawCircle(ToyViolet, u * 0.11f, c + Offset(0f, -u * 0.48f))
}

private fun DrawScope.drawUmbrella(c: Offset, u: Float) {
    drawLine(InkNavy, c + Offset(0f, -u * 0.1f), c + Offset(0f, u * 0.7f), u * 0.13f, StrokeCap.Round)
    drawArc(InkNavy, 0f, 180f, false, c + Offset(-u * 0.32f, u * 0.55f), Size(u * 0.32f, u * 0.32f), style = Stroke(u * 0.13f, cap = StrokeCap.Round))
    val canopy = Path().apply {
        moveTo(c.x - u, c.y)
        cubicTo(c.x - u * 0.9f, c.y - u * 1.25f, c.x + u * 0.9f, c.y - u * 1.25f, c.x + u, c.y)
        quadraticTo(c.x + u * 0.66f, c.y - u * 0.24f, c.x + u * 0.33f, c.y)
        quadraticTo(c.x, c.y - u * 0.24f, c.x - u * 0.33f, c.y)
        quadraticTo(c.x - u * 0.66f, c.y - u * 0.24f, c.x - u, c.y)
        close()
    }
    shape(canopy, ToyCoral, u)
}

private fun DrawScope.drawViolin(c: Offset, u: Float) = rotate(30f, pivot = c) {
    drawRoundRect(InkNavy, c + Offset(-u * 0.09f, -u), Size(u * 0.18f, u * 0.9f), CornerRadius(u * 0.08f))
    blob(ToyCedar, c + Offset(0f, -u * 0.02f), u * 0.38f, u)
    blob(ToyCedar, c + Offset(0f, u * 0.5f), u * 0.5f, u)
    drawRect(ToyCedar, c + Offset(-u * 0.25f, u * 0.05f), Size(u * 0.5f, u * 0.3f))
    drawLine(PaperWhite, c + Offset(0f, -u * 0.8f), c + Offset(0f, u * 0.65f), u * 0.05f)
    drawLine(ToySun, c + Offset(-u * 0.2f, u * 0.5f), c + Offset(u * 0.2f, u * 0.5f), u * 0.1f, StrokeCap.Round)
}

private fun DrawScope.drawYoyo(c: Offset, u: Float) {
    val body = c + Offset(0f, u * 0.3f)
    drawLine(InkNavy, c + Offset(u * 0.2f, -u * 0.9f), body, u * 0.07f, StrokeCap.Round)
    drawCircle(InkNavy, u * 0.14f, c + Offset(u * 0.2f, -u * 0.86f), style = Stroke(u * 0.07f))
    blob(ToyViolet, body, u * 0.66f, u)
    blob(ToySun, body, u * 0.34f, u)
    drawCircle(ToyCoral, u * 0.12f, body)
}

/** Hub emblem: three toy blocks spelling A B C. */
@Composable
fun AbcSoundboardBadgeIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val u = size.minDimension * 0.42f
        val side = u * 0.86f
        val corners = listOf(
            center + Offset(-side / 2f, -u * 0.9f),
            center + Offset(-side - u * 0.04f, 0f),
            center + Offset(u * 0.04f, 0f),
        )
        val fills = listOf(ToySun, ToySkySoft, ToyPinkSoft)
        corners.zip(fills).forEach { (topLeft, fill) ->
            drawRoundRect(fill, topLeft, Size(side, side), CornerRadius(u * 0.18f))
            drawRoundRect(InkNavy, topLeft, Size(side, side), CornerRadius(u * 0.18f), style = outlineFor(u))
        }
        val pen = Stroke(u * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun at(i: Int, x: Float, y: Float) = corners[i] + Offset(x * side, y * side)
        val a = Path().apply {
            at(0, 0.28f, 0.78f).let { moveTo(it.x, it.y) }
            at(0, 0.5f, 0.22f).let { lineTo(it.x, it.y) }
            at(0, 0.72f, 0.78f).let { lineTo(it.x, it.y) }
        }
        drawPath(a, ToyOlive, style = pen)
        drawLine(ToyOlive, at(0, 0.38f, 0.58f), at(0, 0.62f, 0.58f), pen.width, StrokeCap.Round)
        drawLine(ToyOlive, at(1, 0.32f, 0.22f), at(1, 0.32f, 0.78f), pen.width, StrokeCap.Round)
        listOf(0.22f, 0.5f).forEach { top ->
            drawArc(ToyOlive, -90f, 180f, false, at(1, 0.14f, top), Size(side * 0.54f, side * 0.28f), style = pen)
        }
        drawArc(ToyOlive, 45f, 270f, false, at(2, 0.24f, 0.22f), Size(side * 0.56f, side * 0.56f), style = pen)
    }
}
