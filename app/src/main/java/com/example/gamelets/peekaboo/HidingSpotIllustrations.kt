package com.example.gamelets.peekaboo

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
import com.example.ui.theme.ToyCoral
import com.example.ui.theme.ToyCoralDeep
import com.example.ui.theme.ToyMeadow
import com.example.ui.theme.ToyMeadowDeep
import com.example.ui.theme.ToyOrange
import com.example.ui.theme.ToyOrangeDeep
import com.example.ui.theme.ToyPink
import com.example.ui.theme.ToySky
import com.example.ui.theme.ToySkyDeep
import com.example.ui.theme.ToySun
import com.example.ui.theme.ToySunDeep
import com.example.ui.theme.ToyTeal

/**
 * Picture-book vector artwork for each closed hiding spot in Peek-a-Boo Doors.
 * Matches the crisp InkNavy outline style used in AnimalIllustrations.
 */
@Composable
fun HidingSpotIllustration(
    style: HidingSpotStyle,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val u = size.minDimension * 0.42f
        val outline = Stroke(
            width = (u * 0.10f).coerceAtLeast(3f),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        )

        when (style) {
            HidingSpotStyle.BARN -> drawBarnDoor(cx, cy, u, outline)
            HidingSpotStyle.BUSH -> drawGardenBush(cx, cy, u, outline)
            HidingSpotStyle.CLOUD -> drawFluffyCloud(cx, cy, u, outline)
            HidingSpotStyle.GIFT -> drawGiftBox(cx, cy, u, outline)
            HidingSpotStyle.COTTAGE -> drawCottageDoor(cx, cy, u, outline)
            HidingSpotStyle.TENT -> drawPlayTent(cx, cy, u, outline)
        }
    }
}

private fun DrawScope.drawBarnDoor(cx: Float, cy: Float, u: Float, outline: Stroke) {
    val w = u * 1.56f
    val h = u * 1.66f
    val left = cx - w / 2f
    val top = cy - h / 2f + u * 0.08f
    val corner = CornerRadius(u * 0.16f, u * 0.16f)

    // Pitched red roof cap
    val roof = Path().apply {
        moveTo(left - u * 0.22f, top + u * 0.08f)
        lineTo(cx, top - u * 0.42f)
        lineTo(left + w + u * 0.22f, top + u * 0.08f)
        close()
    }
    drawPath(roof, ToyCoralDeep)
    drawPath(roof, InkNavy, style = outline)

    // Main barn door panel
    drawRoundRect(ToyCoral, Offset(left, top), Size(w, h), corner)
    drawRoundRect(InkNavy, Offset(left, top), Size(w, h), corner, style = outline)

    // Classic white X brace frame
    val inset = u * 0.18f
    val braceStroke = Stroke(width = (u * 0.14f).coerceAtLeast(4f), cap = StrokeCap.Round, join = StrokeJoin.Round)
    drawLine(PaperWhite, Offset(left + inset, top + inset), Offset(left + w - inset, top + h - inset), braceStroke.width, StrokeCap.Round)
    drawLine(PaperWhite, Offset(left + w - inset, top + inset), Offset(left + inset, top + h - inset), braceStroke.width, StrokeCap.Round)
    drawRoundRect(
        color = PaperWhite,
        topLeft = Offset(left + inset, top + inset),
        size = Size(w - inset * 2f, h - inset * 2f),
        cornerRadius = CornerRadius(u * 0.08f, u * 0.08f),
        style = braceStroke,
    )

    // Sunny brass door knob
    drawCircle(ToySun, u * 0.15f, Offset(left + w - u * 0.30f, cy + u * 0.12f))
    drawCircle(InkNavy, u * 0.15f, Offset(left + w - u * 0.30f, cy + u * 0.12f), style = outline)
}

private fun DrawScope.drawGardenBush(cx: Float, cy: Float, u: Float, outline: Stroke) {
    val puffs = listOf(
        Triple(-0.62f, 0.18f, 0.56f),
        Triple(0.62f, 0.18f, 0.56f),
        Triple(-0.34f, -0.26f, 0.56f),
        Triple(0.36f, -0.24f, 0.54f),
        Triple(0.0f, -0.42f, 0.58f),
        Triple(0.0f, 0.24f, 0.62f),
    )

    // Outline backdrop slightly larger for cohesive leafy silhouette
    puffs.forEach { (dx, dy, dr) ->
        drawCircle(InkNavy, u * dr + outline.width * 0.6f, Offset(cx + u * dx, cy + u * dy))
    }
    puffs.forEach { (dx, dy, dr) ->
        drawCircle(ToyMeadow, u * dr, Offset(cx + u * dx, cy + u * dy))
    }
    // Flat soft grass base bar
    drawRoundRect(
        color = ToyMeadowDeep,
        topLeft = Offset(cx - u * 1.12f, cy + u * 0.44f),
        size = Size(u * 2.24f, u * 0.34f),
        cornerRadius = CornerRadius(u * 0.17f, u * 0.17f),
    )

    // Subtle sunny highlight leaf arcs
    drawCircle(Color(0xFF6FE28A), u * 0.24f, Offset(cx - u * 0.20f, cy - u * 0.52f))
    drawCircle(Color(0xFF6FE28A), u * 0.20f, Offset(cx + u * 0.46f, cy - u * 0.26f))

    // Cheerful berry & blossom dots
    val buds = listOf(
        Triple(-0.56f, 0.10f, ToyPink),
        Triple(0.04f, -0.10f, ToySun),
        Triple(0.58f, 0.14f, ToyCoral),
        Triple(-0.22f, -0.34f, PaperWhite),
        Triple(0.32f, -0.32f, ToyPink),
    )
    buds.forEach { (dx, dy, color) ->
        drawCircle(color, u * 0.13f, Offset(cx + u * dx, cy + u * dy))
        drawCircle(InkNavy, u * 0.13f, Offset(cx + u * dx, cy + u * dy), style = Stroke(width = (u * 0.05f).coerceAtLeast(2f)))
    }
}

private fun DrawScope.drawFluffyCloud(cx: Float, cy: Float, u: Float, outline: Stroke) {
    val puffs = listOf(
        Triple(-0.68f, 0.14f, 0.46f),
        Triple(0.68f, 0.14f, 0.46f),
        Triple(-0.34f, -0.22f, 0.54f),
        Triple(0.32f, -0.18f, 0.50f),
        Triple(0.0f, 0.16f, 0.58f),
    )
    // Crisp outline layer behind merged cloud puffs
    puffs.forEach { (dx, dy, dr) ->
        drawCircle(InkNavy, u * dr + outline.width * 0.6f, Offset(cx + u * dx, cy + u * dy))
    }
    drawRoundRect(
        color = InkNavy,
        topLeft = Offset(cx - u * 0.78f - outline.width * 0.6f, cy + u * 0.06f),
        size = Size(u * 1.56f + outline.width * 1.2f, u * 0.60f + outline.width * 0.6f),
        cornerRadius = CornerRadius(u * 0.28f, u * 0.28f),
    )
    // Soft sky-tinted cloud body
    puffs.forEach { (dx, dy, dr) ->
        drawCircle(PaperWhite, u * dr, Offset(cx + u * dx, cy + u * dy))
    }
    drawRoundRect(
        color = PaperWhite,
        topLeft = Offset(cx - u * 0.78f, cy + u * 0.06f),
        size = Size(u * 1.56f, u * 0.58f),
        cornerRadius = CornerRadius(u * 0.26f, u * 0.26f),
    )
    // Subtle sky-blue belly shadow
    drawRoundRect(
        color = ToySky.copy(alpha = 0.24f),
        topLeft = Offset(cx - u * 0.74f, cy + u * 0.34f),
        size = Size(u * 1.48f, u * 0.24f),
        cornerRadius = CornerRadius(u * 0.12f, u * 0.12f),
    )
    // Little twinkling gold sparkle stars around the cloud
    drawCircle(ToySun, u * 0.12f, Offset(cx - u * 0.90f, cy - u * 0.50f))
    drawCircle(ToySun, u * 0.09f, Offset(cx + u * 0.88f, cy - u * 0.44f))
    drawCircle(ToySkyDeep.copy(alpha = 0.55f), u * 0.08f, Offset(cx + u * 0.08f, cy - u * 0.78f))
}

private fun DrawScope.drawGiftBox(cx: Float, cy: Float, u: Float, outline: Stroke) {
    val boxW = u * 1.52f
    val boxH = u * 1.24f
    val left = cx - boxW / 2f
    val top = cy - u * 0.36f
    val corner = CornerRadius(u * 0.14f, u * 0.14f)

    // Big playful coral bow loops on top
    drawOval(ToyCoral, Offset(cx - u * 0.64f, top - u * 0.58f), Size(u * 0.62f, u * 0.48f))
    drawOval(InkNavy, Offset(cx - u * 0.64f, top - u * 0.58f), Size(u * 0.62f, u * 0.48f), style = outline)
    drawOval(ToyCoral, Offset(cx + u * 0.02f, top - u * 0.58f), Size(u * 0.62f, u * 0.48f))
    drawOval(InkNavy, Offset(cx + u * 0.02f, top - u * 0.58f), Size(u * 0.62f, u * 0.48f), style = outline)

    // Gift body
    drawRoundRect(ToySun, Offset(left, top), Size(boxW, boxH), corner)
    // Vertical ribbon
    drawRect(ToyCoral, Offset(cx - u * 0.18f, top), Size(u * 0.36f, boxH))
    // Horizontal ribbon
    drawRect(ToyCoral, Offset(left, top + boxH * 0.42f), Size(boxW, u * 0.30f))
    drawRoundRect(InkNavy, Offset(left, top), Size(boxW, boxH), corner, style = outline)

    // Chunky box lid
    val lidW = boxW + u * 0.18f
    val lidH = u * 0.38f
    val lidLeft = cx - lidW / 2f
    val lidTop = top - u * 0.16f
    drawRoundRect(ToySunDeep, Offset(lidLeft, lidTop), Size(lidW, lidH), CornerRadius(u * 0.12f, u * 0.12f))
    drawRect(ToyCoral, Offset(cx - u * 0.18f, lidTop), Size(u * 0.36f, lidH))
    drawRoundRect(InkNavy, Offset(lidLeft, lidTop), Size(lidW, lidH), CornerRadius(u * 0.12f, u * 0.12f), style = outline)

    // Center bow knot
    drawCircle(ToyCoralDeep, u * 0.17f, Offset(cx, lidTop + u * 0.02f))
    drawCircle(InkNavy, u * 0.17f, Offset(cx, lidTop + u * 0.02f), style = outline)
}

private fun DrawScope.drawCottageDoor(cx: Float, cy: Float, u: Float, outline: Stroke) {
    val w = u * 1.38f
    val h = u * 1.72f
    val left = cx - w / 2f
    val top = cy - h / 2f
    val archRadius = w / 2f

    // Arched fairy cottage door path
    val doorPath = Path().apply {
        moveTo(left, top + h)
        lineTo(left, top + archRadius)
        cubicTo(left, top - u * 0.05f, left + w, top - u * 0.05f, left + w, top + archRadius)
        lineTo(left + w, top + h)
        close()
    }
    drawPath(doorPath, ToyBerry)
    // Vertical plank lines
    listOf(-0.24f, 0.24f).forEach { dx ->
        drawLine(
            color = ToyBerryDeep,
            start = Offset(cx + u * dx, top + u * 0.12f),
            end = Offset(cx + u * dx, top + h),
            strokeWidth = (u * 0.07f).coerceAtLeast(2.5f),
            cap = StrokeCap.Round,
        )
    }
    drawPath(doorPath, InkNavy, style = outline)

    // Cute round porthole window
    drawCircle(ToySun, u * 0.26f, Offset(cx, top + u * 0.62f))
    drawCircle(InkNavy, u * 0.26f, Offset(cx, top + u * 0.62f), style = outline)
    drawCircle(PaperWhite.copy(alpha = 0.70f), u * 0.08f, Offset(cx - u * 0.08f, top + u * 0.54f))

    // Door knob
    drawCircle(ToySun, u * 0.13f, Offset(left + w - u * 0.28f, cy + u * 0.24f))
    drawCircle(InkNavy, u * 0.13f, Offset(left + w - u * 0.28f, cy + u * 0.24f), style = outline)
}

private fun DrawScope.drawPlayTent(cx: Float, cy: Float, u: Float, outline: Stroke) {
    val baseY = cy + u * 0.76f
    val apexY = cy - u * 0.66f
    val halfW = u * 0.96f

    // Cute fluttering teal flag on top
    val flag = Path().apply {
        moveTo(cx, apexY)
        lineTo(cx, apexY - u * 0.34f)
        lineTo(cx + u * 0.42f, apexY - u * 0.20f)
        lineTo(cx, apexY - u * 0.08f)
        close()
    }
    drawPath(flag, ToyTeal)
    drawPath(flag, InkNavy, style = outline)

    // Main triangular tent body
    val tentBody = Path().apply {
        moveTo(cx, apexY)
        lineTo(cx + halfW, baseY)
        lineTo(cx - halfW, baseY)
        close()
    }
    drawPath(tentBody, ToyOrange)

    // Cream center stripe
    val centerStripe = Path().apply {
        moveTo(cx, apexY)
        lineTo(cx + halfW * 0.46f, baseY)
        lineTo(cx - halfW * 0.46f, baseY)
        close()
    }
    drawPath(centerStripe, PaperWhite)

    // Cozy closed tent flap seam
    val flap = Path().apply {
        moveTo(cx, cy + u * 0.04f)
        lineTo(cx + u * 0.36f, baseY)
        lineTo(cx - u * 0.36f, baseY)
        close()
    }
    drawPath(flap, ToyOrangeDeep)
    drawLine(InkNavy, Offset(cx, cy + u * 0.04f), Offset(cx, baseY), outline.width, StrokeCap.Round)
    drawPath(flap, InkNavy, style = outline)
    drawPath(tentBody, InkNavy, style = outline)

    // Decorative yellow pom-pom finial
    drawCircle(ToySun, u * 0.14f, Offset(cx, apexY))
    drawCircle(InkNavy, u * 0.14f, Offset(cx, apexY), style = outline)
}

/**
 * Vector hub badge showing a cheerful barn door slightly ajar with friendly
 * peeking eyes inside.
 */
@Composable
fun PeekabooBadgeIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val u = size.minDimension * 0.42f
        val outline = Stroke(
            width = (u * 0.10f).coerceAtLeast(2.5f),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        )

        val w = u * 1.48f
        val h = u * 1.60f
        val left = cx - w / 2f
        val top = cy - h / 2f + u * 0.06f

        // Warm interior doorway glowing behind the ajar door
        drawRoundRect(InkNavy, Offset(left, top), Size(w, h), CornerRadius(u * 0.16f, u * 0.16f))
        drawRoundRect(ToySun, Offset(left + u * 0.10f, top + u * 0.10f), Size(w - u * 0.20f, h - u * 0.20f), CornerRadius(u * 0.12f, u * 0.12f))

        // Friendly peeking eyes on the right opening
        listOf(u * 0.18f, u * 0.48f).forEach { dx ->
            drawCircle(InkNavy, u * 0.12f, Offset(cx + dx, cy - u * 0.06f))
            drawCircle(PaperWhite, u * 0.04f, Offset(cx + dx - u * 0.03f, cy - u * 0.09f))
        }

        // Red barn door swung partway open on the left
        val doorPanel = Path().apply {
            moveTo(left, top)
            lineTo(cx + u * 0.04f, top + u * 0.16f)
            lineTo(cx + u * 0.04f, top + h - u * 0.16f)
            lineTo(left, top + h)
            close()
        }
        drawPath(doorPanel, ToyCoral)
        drawLine(PaperWhite, Offset(left + u * 0.12f, top + u * 0.18f), Offset(cx - u * 0.08f, top + h - u * 0.28f), (u * 0.11f).coerceAtLeast(3f), StrokeCap.Round)
        drawLine(PaperWhite, Offset(cx - u * 0.08f, top + u * 0.28f), Offset(left + u * 0.12f, top + h - u * 0.18f), (u * 0.11f).coerceAtLeast(3f), StrokeCap.Round)
        drawPath(doorPanel, InkNavy, style = outline)
        drawCircle(ToySun, u * 0.11f, Offset(cx - u * 0.12f, cy + u * 0.10f))
        drawCircle(InkNavy, u * 0.11f, Offset(cx - u * 0.12f, cy + u * 0.10f), style = outline)
    }
}
