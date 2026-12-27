package com.example.gamelets.stickers

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.gamelets.garden.GardenTool
import com.example.gamelets.garden.GardenToolIcon
import com.example.gamelets.learn.AnimalIllustration
import com.example.gamelets.peekaboo.HidingSpotIllustration
import com.example.gamelets.peekaboo.HidingSpotStyle
import com.example.gamelets.popup.PopupFriendIllustration
import com.example.ui.theme.InkNavy
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.ToyBerry
import com.example.ui.theme.ToyBrown
import com.example.ui.theme.ToyBrownDeep
import com.example.ui.theme.ToyCoral
import com.example.ui.theme.ToyCoralDeep
import com.example.ui.theme.ToyIndigo
import com.example.ui.theme.ToyLime
import com.example.ui.theme.ToyMeadow
import com.example.ui.theme.ToyMeadowDeep
import com.example.ui.theme.ToyOrange
import com.example.ui.theme.ToyPink
import com.example.ui.theme.ToyRaspberry
import com.example.ui.theme.ToySky
import com.example.ui.theme.ToySkyDeep
import com.example.ui.theme.ToySkySoft
import com.example.ui.theme.ToySun
import com.example.ui.theme.ToySunDeep
import com.example.ui.theme.ToyTeal
import com.example.ui.theme.ToyTealDeep
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Hub emblem showing a playful peeling felt-board star sticker with bright dots.
 */
@Composable
fun StickerBadgeIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val u = size.minDimension * 0.42f
        val outline = Stroke(
            width = (u * 0.11f).coerceAtLeast(3f),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        )

        // Felt board card backdrop
        rotate(degrees = -10f, pivot = Offset(cx, cy)) {
            drawRoundRect(
                color = ToySkySoft,
                topLeft = Offset(cx - u * 0.78f, cy - u * 0.74f),
                size = Size(u * 1.56f, u * 1.48f),
                cornerRadius = CornerRadius(u * 0.24f, u * 0.24f),
            )
            drawRoundRect(
                color = InkNavy,
                topLeft = Offset(cx - u * 0.78f, cy - u * 0.74f),
                size = Size(u * 1.56f, u * 1.48f),
                cornerRadius = CornerRadius(u * 0.24f, u * 0.24f),
                style = outline,
            )
        }

        // Peeling die-cut star sticker
        rotate(degrees = 12f, pivot = Offset(cx + u * 0.08f, cy)) {
            drawCircle(PaperWhite, u * 0.62f, Offset(cx + u * 0.08f, cy))
            drawCircle(InkNavy, u * 0.62f, Offset(cx + u * 0.08f, cy), style = outline)
            drawStickerStar(Offset(cx + u * 0.08f, cy), u * 0.44f, u * 0.20f, ToySun, outline)
        }

        // Cheerful tiny sticker dots
        drawCircle(ToyRaspberry, u * 0.16f, Offset(cx - u * 0.54f, cy + u * 0.46f))
        drawCircle(InkNavy, u * 0.16f, Offset(cx - u * 0.54f, cy + u * 0.46f), style = Stroke(outline.width * 0.7f))
        drawCircle(ToyMeadow, u * 0.14f, Offset(cx + u * 0.56f, cy - u * 0.48f))
        drawCircle(InkNavy, u * 0.14f, Offset(cx + u * 0.56f, cy - u * 0.48f), style = Stroke(outline.width * 0.7f))
    }
}

/**
 * Renders any sticker in the tray or on the felt board, reusing studio animal,
 * pop-up friend, sun, and cloud illustrations wherever available.
 */
@Composable
fun StickerArtwork(
    stickerId: String,
    modifier: Modifier = Modifier,
) {
    when {
        isAnimalSticker(stickerId) -> AnimalIllustration(animalId = stickerId, modifier = modifier)
        stickerId == "dino" || stickerId == "star" -> PopupFriendIllustration(friendId = stickerId, modifier = modifier)
        stickerId == "sun" -> GardenToolIcon(tool = GardenTool.SUN, modifier = modifier)
        stickerId == "cloud" -> HidingSpotIllustration(style = HidingSpotStyle.CLOUD, modifier = modifier)
        else -> Canvas(modifier = modifier) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val u = size.minDimension * 0.42f
            val outline = Stroke(
                width = (u * 0.095f).coerceAtLeast(3f),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            )
            when (stickerId) {
                "rocket" -> drawCuteRocket(cx, cy, u, outline)
                "whale" -> drawHappyWhale(cx, cy, u, outline)
                "tree" -> drawStorybookTree(cx, cy, u, outline)
                else -> drawStickerStar(Offset(cx, cy), u * 0.85f, u * 0.40f, ToySun, outline)
            }
        }
    }
}

/**
 * Full-bleed high-contrast vector backdrops for Silly Sticker Scene.
 */
@Composable
fun StickerBackdropCanvas(
    backdrop: StickerBackdrop,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        when (backdrop) {
            StickerBackdrop.FARM -> drawFarmBackdrop()
            StickerBackdrop.OCEAN -> drawOceanBackdrop()
            StickerBackdrop.SPACE -> drawSpaceBackdrop()
            StickerBackdrop.SUNNY_PARK -> drawSunnyParkBackdrop()
        }
    }
}

private fun DrawScope.drawFarmBackdrop() {
    val w = size.width
    val h = size.height
    val outline = Stroke(width = (size.minDimension * 0.008f).coerceAtLeast(2.5f), cap = StrokeCap.Round, join = StrokeJoin.Round)

    drawRect(
        Brush.verticalGradient(
            colorStops = arrayOf(
                0f to Color(0xFF7FD3FA),
                0.56f to Color(0xFFD5F1FF),
                0.57f to ToyLime,
                1f to Color(0xFF66B846),
            ),
        ),
    )

    // Soft clouds
    drawSimpleCloud(w * 0.16f, h * 0.18f, h * 0.085f)
    drawSimpleCloud(w * 0.78f, h * 0.16f, h * 0.075f)

    // Rolling back hill
    drawOval(
        color = ToyMeadow,
        topLeft = Offset(-w * 0.10f, h * 0.44f),
        size = Size(w * 0.78f, h * 0.50f),
    )
    drawOval(
        color = Color(0xFF5DC45D),
        topLeft = Offset(w * 0.36f, h * 0.48f),
        size = Size(w * 0.78f, h * 0.54f),
    )

    // Classic distant red barn on left-center hill
    val barnW = w * 0.16f
    val barnH = h * 0.22f
    val barnLeft = w * 0.14f
    val barnTop = h * 0.38f
    val roof = Path().apply {
        moveTo(barnLeft - barnW * 0.10f, barnTop + barnH * 0.06f)
        lineTo(barnLeft + barnW * 0.5f, barnTop - barnH * 0.44f)
        lineTo(barnLeft + barnW * 1.10f, barnTop + barnH * 0.06f)
        close()
    }
    drawPath(roof, ToyCoralDeep)
    drawPath(roof, InkNavy, style = outline)
    drawRoundRect(ToyCoral, Offset(barnLeft, barnTop), Size(barnW, barnH), CornerRadius(6f, 6f))
    drawRoundRect(InkNavy, Offset(barnLeft, barnTop), Size(barnW, barnH), CornerRadius(6f, 6f), style = outline)
    // Barn X door
    val doorW = barnW * 0.46f
    val doorH = barnH * 0.54f
    val doorX = barnLeft + (barnW - doorW) / 2f
    val doorY = barnTop + barnH - doorH
    drawRect(PaperWhite, Offset(doorX, doorY), Size(doorW, doorH), style = Stroke(outline.width * 1.1f))
    drawLine(PaperWhite, Offset(doorX, doorY), Offset(doorX + doorW, doorY + doorH), outline.width * 1.1f, StrokeCap.Round)
    drawLine(PaperWhite, Offset(doorX + doorW, doorY), Offset(doorX, doorY + doorH), outline.width * 1.1f, StrokeCap.Round)

    // Wooden fence across right side
    val fenceY = h * 0.57f
    val fenceRight = w * 0.94f
    val fenceLeft = w * 0.44f
    drawRoundRect(Color(0xFFD7A56B), Offset(fenceLeft, fenceY + h * 0.02f), Size(fenceRight - fenceLeft, h * 0.025f), CornerRadius(4f, 4f))
    drawRoundRect(Color(0xFFD7A56B), Offset(fenceLeft, fenceY + h * 0.075f), Size(fenceRight - fenceLeft, h * 0.025f), CornerRadius(4f, 4f))
    for (i in 0..6) {
        val px = fenceLeft + (fenceRight - fenceLeft) * (i / 6f) - 6f
        drawRoundRect(Color(0xFFC08B52), Offset(px, fenceY), Size(14f, h * 0.13f), CornerRadius(5f, 5f))
        drawRoundRect(InkNavy.copy(alpha = 0.7f), Offset(px, fenceY), Size(14f, h * 0.13f), CornerRadius(5f, 5f), style = Stroke(2f))
    }
}

private fun DrawScope.drawOceanBackdrop() {
    val w = size.width
    val h = size.height

    drawRect(
        Brush.verticalGradient(
            colorStops = arrayOf(
                0f to Color(0xFF8BE2FF),
                0.22f to ToySky,
                0.68f to Color(0xFF0A97C2),
                1f to Color(0xFF076D96),
            ),
        ),
    )

    // Light sunbeams
    val beamColor = PaperWhite.copy(alpha = 0.16f)
    listOf(0.18f, 0.46f, 0.74f).forEachIndexed { idx, xFrac ->
        val beam = Path().apply {
            moveTo(w * xFrac, 0f)
            lineTo(w * (xFrac + 0.09f), 0f)
            lineTo(w * (xFrac + 0.22f - idx * 0.02f), h * 0.85f)
            lineTo(w * (xFrac - 0.04f), h * 0.85f)
            close()
        }
        drawPath(beam, beamColor)
    }

    // Gentle wave line near top
    val wavePath = Path().apply {
        moveTo(0f, h * 0.15f)
        var x = 0f
        val step = w / 6f
        while (x < w + step) {
            quadraticTo(x + step * 0.5f, h * 0.10f, x + step, h * 0.15f)
            x += step
        }
    }
    drawPath(wavePath, PaperWhite.copy(alpha = 0.55f), style = Stroke(width = 7f, cap = StrokeCap.Round))

    // Sandy ocean floor
    val sand = Path().apply {
        moveTo(0f, h * 0.82f)
        quadraticTo(w * 0.28f, h * 0.73f, w * 0.55f, h * 0.81f)
        quadraticTo(w * 0.80f, h * 0.88f, w, h * 0.78f)
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    drawPath(sand, Color(0xFFF6D68E))
    drawPath(sand, Color(0xFFE0B45A), style = Stroke(width = 4f))

    // Seaweed ribbons
    listOf(0.08f, 0.13f, 0.85f, 0.91f).forEachIndexed { i, xFrac ->
        val base = h * 0.86f
        val top = h * (0.58f + (i % 2) * 0.06f)
        val sway = if (i % 2 == 0) 22f else -22f
        val kelp = Path().apply {
            moveTo(w * xFrac, base)
            cubicTo(w * xFrac + sway, h * 0.76f, w * xFrac - sway, h * 0.68f, w * xFrac + sway * 0.5f, top)
        }
        drawPath(kelp, ToyMeadowDeep, style = Stroke(width = 16f, cap = StrokeCap.Round))
        drawPath(kelp, ToyMeadow, style = Stroke(width = 9f, cap = StrokeCap.Round))
    }

    // Coral pops
    drawCircle(ToyCoral, h * 0.055f, Offset(w * 0.26f, h * 0.84f))
    drawCircle(ToyPink, h * 0.042f, Offset(w * 0.31f, h * 0.86f))
    drawCircle(ToyOrange, h * 0.048f, Offset(w * 0.75f, h * 0.86f))

    // Ambient bubble circles
    listOf(
        Triple(0.20f, 0.42f, 12f),
        Triple(0.24f, 0.32f, 8f),
        Triple(0.68f, 0.45f, 14f),
        Triple(0.72f, 0.34f, 9f),
        Triple(0.52f, 0.26f, 10f),
    ).forEach { (xf, yf, rad) ->
        drawCircle(PaperWhite.copy(alpha = 0.40f), rad, Offset(w * xf, h * yf), style = Stroke(width = 3f))
    }
}

private fun DrawScope.drawSpaceBackdrop() {
    val w = size.width
    val h = size.height

    drawRect(
        Brush.verticalGradient(
            colorStops = arrayOf(
                0f to Color(0xFF171C42),
                0.55f to Color(0xFF28326D),
                1f to Color(0xFF3A357A),
            ),
        ),
    )

    // Soft nebula glows
    drawCircle(ToyBerry.copy(alpha = 0.22f), size.minDimension * 0.42f, Offset(w * 0.18f, h * 0.72f))
    drawCircle(ToySky.copy(alpha = 0.16f), size.minDimension * 0.36f, Offset(w * 0.82f, h * 0.32f))

    // Glowing twinkling stars
    val stars = listOf(
        Triple(0.08f, 0.18f, 5f),
        Triple(0.18f, 0.30f, 4f),
        Triple(0.28f, 0.12f, 6f),
        Triple(0.42f, 0.24f, 3.5f),
        Triple(0.56f, 0.14f, 5.5f),
        Triple(0.67f, 0.32f, 4f),
        Triple(0.78f, 0.18f, 6f),
        Triple(0.92f, 0.26f, 5f),
        Triple(0.12f, 0.64f, 4.5f),
        Triple(0.36f, 0.72f, 5f),
        Triple(0.58f, 0.62f, 3.5f),
        Triple(0.84f, 0.68f, 5.5f),
        Triple(0.93f, 0.82f, 4f),
        Triple(0.48f, 0.84f, 4.5f),
    )
    stars.forEachIndexed { idx, (xf, yf, rad) ->
        drawCircle(if (idx % 3 == 0) ToySun else PaperWhite, rad, Offset(w * xf, h * yf))
    }

    // Smiling crescent moon top-left
    val moonCenter = Offset(w * 0.14f, h * 0.22f)
    val moonR = h * 0.12f
    drawCircle(ToySun, moonR, moonCenter)
    drawCircle(Color(0xFF1F2657), moonR * 0.82f, Offset(moonCenter.x + moonR * 0.36f, moonCenter.y - moonR * 0.16f))

    // Ringed planet bottom-right
    val planetCenter = Offset(w * 0.82f, h * 0.72f)
    val planetR = h * 0.11f
    rotate(degrees = -18f, pivot = planetCenter) {
        drawOval(
            color = ToySun.copy(alpha = 0.85f),
            topLeft = Offset(planetCenter.x - planetR * 1.9f, planetCenter.y - planetR * 0.42f),
            size = Size(planetR * 3.8f, planetR * 0.84f),
            style = Stroke(width = (planetR * 0.22f).coerceAtLeast(6f)),
        )
    }
    drawCircle(ToyOrange, planetR, planetCenter)
    drawCircle(ToyCoral.copy(alpha = 0.45f), planetR * 0.42f, Offset(planetCenter.x - planetR * 0.26f, planetCenter.y + planetR * 0.18f))
    drawCircle(InkNavy, planetR, planetCenter, style = Stroke(width = 3.5f))
}

private fun DrawScope.drawSunnyParkBackdrop() {
    val w = size.width
    val h = size.height

    drawRect(
        Brush.verticalGradient(
            colorStops = arrayOf(
                0f to Color(0xFF66CCFF),
                0.52f to Color(0xFFD9F4FF),
                0.53f to Color(0xFF6EDB6B),
                1f to ToyMeadow,
            ),
        ),
    )

    // Warm sun peek top-right
    drawCircle(ToySun.copy(alpha = 0.30f), h * 0.22f, Offset(w * 0.88f, h * 0.18f))
    drawCircle(ToySun, h * 0.12f, Offset(w * 0.88f, h * 0.18f))

    drawSimpleCloud(w * 0.22f, h * 0.18f, h * 0.08f)
    drawSimpleCloud(w * 0.56f, h * 0.14f, h * 0.068f)

    // Winding sandy park path
    val path = Path().apply {
        moveTo(w * 0.46f, h * 0.53f)
        cubicTo(w * 0.34f, h * 0.68f, w * 0.68f, h * 0.78f, w * 0.42f, h)
        lineTo(w * 0.66f, h)
        cubicTo(w * 0.86f, h * 0.78f, w * 0.50f, h * 0.68f, w * 0.56f, h * 0.53f)
        close()
    }
    drawPath(path, Color(0xFFF6E2B0))
    drawPath(path, Color(0xFFE0C27E), style = Stroke(width = 4f))

    // Friendly bushes & tiny flower pops
    listOf(Offset(w * 0.08f, h * 0.56f), Offset(w * 0.15f, h * 0.58f), Offset(w * 0.90f, h * 0.58f)).forEach { pt ->
        drawCircle(ToyMeadowDeep, h * 0.065f, pt)
        drawCircle(ToyMeadow, h * 0.052f, Offset(pt.x, pt.y - 6f))
    }
    listOf(
        Offset(w * 0.14f, h * 0.80f) to ToyPink,
        Offset(w * 0.22f, h * 0.70f) to ToySun,
        Offset(w * 0.80f, h * 0.76f) to ToyCoral,
        Offset(w * 0.88f, h * 0.84f) to ToySun,
        Offset(w * 0.32f, h * 0.86f) to PaperWhite,
    ).forEach { (pt, color) ->
        drawCircle(color, 10f, pt)
        drawCircle(ToySunDeep, 4f, pt)
    }
}

private fun DrawScope.drawSimpleCloud(cx: Float, cy: Float, r: Float) {
    val color = PaperWhite.copy(alpha = 0.92f)
    drawCircle(color, r * 0.68f, Offset(cx - r * 0.70f, cy + r * 0.12f))
    drawCircle(color, r * 0.85f, Offset(cx, cy - r * 0.10f))
    drawCircle(color, r * 0.64f, Offset(cx + r * 0.72f, cy + r * 0.12f))
}

private fun DrawScope.drawCuteRocket(cx: Float, cy: Float, u: Float, outline: Stroke) {
    rotate(degrees = 26f, pivot = Offset(cx, cy)) {
        // Flame
        val flame = Path().apply {
            moveTo(cx - u * 0.22f, cy + u * 0.54f)
            quadraticTo(cx, cy + u * 1.12f, cx + u * 0.22f, cy + u * 0.54f)
            close()
        }
        drawPath(flame, ToyOrange)
        drawPath(flame, ToySun, style = Stroke(outline.width * 0.7f))

        // Side fins
        val leftFin = Path().apply {
            moveTo(cx - u * 0.34f, cy + u * 0.10f)
            lineTo(cx - u * 0.68f, cy + u * 0.58f)
            lineTo(cx - u * 0.24f, cy + u * 0.48f)
            close()
        }
        val rightFin = Path().apply {
            moveTo(cx + u * 0.34f, cy + u * 0.10f)
            lineTo(cx + u * 0.68f, cy + u * 0.58f)
            lineTo(cx + u * 0.24f, cy + u * 0.48f)
            close()
        }
        drawPath(leftFin, ToyCoral)
        drawPath(leftFin, InkNavy, style = outline)
        drawPath(rightFin, ToyCoral)
        drawPath(rightFin, InkNavy, style = outline)

        // Rocket body
        val body = Path().apply {
            moveTo(cx, cy - u * 0.88f)
            cubicTo(cx + u * 0.44f, cy - u * 0.44f, cx + u * 0.42f, cy + u * 0.16f, cx + u * 0.32f, cy + u * 0.54f)
            lineTo(cx - u * 0.32f, cy + u * 0.54f)
            cubicTo(cx - u * 0.42f, cy + u * 0.16f, cx - u * 0.44f, cy - u * 0.44f, cx, cy - u * 0.88f)
            close()
        }
        drawPath(body, PaperWhite)
        // Coral nose cone
        val nose = Path().apply {
            moveTo(cx, cy - u * 0.88f)
            cubicTo(cx + u * 0.24f, cy - u * 0.62f, cx + u * 0.30f, cy - u * 0.42f, cx + u * 0.32f, cy - u * 0.34f)
            lineTo(cx - u * 0.32f, cy - u * 0.34f)
            cubicTo(cx - u * 0.30f, cy - u * 0.42f, cx - u * 0.24f, cy - u * 0.62f, cx, cy - u * 0.88f)
            close()
        }
        drawPath(nose, ToyCoral)
        drawPath(body, InkNavy, style = outline)

        // Porthole window
        drawCircle(ToySky, u * 0.22f, Offset(cx, cy - u * 0.02f))
        drawCircle(InkNavy, u * 0.22f, Offset(cx, cy - u * 0.02f), style = outline)
        drawCircle(PaperWhite, u * 0.07f, Offset(cx - u * 0.07f, cy - u * 0.09f))
    }
}

private fun DrawScope.drawHappyWhale(cx: Float, cy: Float, u: Float, outline: Stroke) {
    // Little water spout
    val spoutLeft = Path().apply {
        moveTo(cx - u * 0.22f, cy - u * 0.44f)
        quadraticTo(cx - u * 0.40f, cy - u * 0.88f, cx - u * 0.56f, cy - u * 0.68f)
    }
    val spoutRight = Path().apply {
        moveTo(cx - u * 0.22f, cy - u * 0.44f)
        quadraticTo(cx - u * 0.04f, cy - u * 0.88f, cx + u * 0.14f, cy - u * 0.68f)
    }
    drawPath(spoutLeft, ToySkyDeep, style = Stroke(outline.width * 1.1f, cap = StrokeCap.Round))
    drawPath(spoutRight, ToySkyDeep, style = Stroke(outline.width * 1.1f, cap = StrokeCap.Round))

    // Tail fluke
    val tail = Path().apply {
        moveTo(cx + u * 0.54f, cy + u * 0.10f)
        quadraticTo(cx + u * 0.96f, cy - u * 0.04f, cx + u * 0.92f, cy - u * 0.40f)
        quadraticTo(cx + u * 0.72f, cy - u * 0.24f, cx + u * 0.62f, cy - u * 0.08f)
        quadraticTo(cx + u * 0.88f, cy - u * 0.18f, cx + u * 0.96f, cy + u * 0.08f)
        quadraticTo(cx + u * 0.74f, cy + u * 0.22f, cx + u * 0.54f, cy + u * 0.28f)
        close()
    }
    drawPath(tail, ToySky)
    drawPath(tail, InkNavy, style = outline)

    // Whale body
    val body = Path().apply {
        moveTo(cx - u * 0.84f, cy + u * 0.22f)
        cubicTo(cx - u * 0.84f, cy - u * 0.46f, cx + u * 0.20f, cy - u * 0.54f, cx + u * 0.58f, cy + u * 0.08f)
        quadraticTo(cx + u * 0.66f, cy + u * 0.56f, cx - u * 0.18f, cy + u * 0.56f)
        quadraticTo(cx - u * 0.82f, cy + u * 0.56f, cx - u * 0.84f, cy + u * 0.22f)
        close()
    }
    drawPath(body, ToySky)
    drawOval(PaperWhite.copy(alpha = 0.85f), Offset(cx - u * 0.74f, cy + u * 0.22f), Size(u * 0.96f, u * 0.30f))
    drawPath(body, InkNavy, style = outline)

    // Eye & smile
    drawCircle(InkNavy, u * 0.09f, Offset(cx - u * 0.42f, cy + u * 0.04f))
    drawCircle(PaperWhite, u * 0.032f, Offset(cx - u * 0.45f, cy + u * 0.01f))
    val smile = Path().apply {
        moveTo(cx - u * 0.66f, cy + u * 0.28f)
        quadraticTo(cx - u * 0.42f, cy + u * 0.44f, cx - u * 0.22f, cy + u * 0.28f)
    }
    drawPath(smile, InkNavy, style = outline)
    // Flipper
    drawOval(ToyTealDeep.copy(alpha = 0.3f), Offset(cx - u * 0.14f, cy + u * 0.28f), Size(u * 0.36f, u * 0.22f))
    drawOval(ToyIndigo.copy(alpha = 0.65f), Offset(cx - u * 0.14f, cy + u * 0.26f), Size(u * 0.36f, u * 0.20f))
    drawOval(InkNavy, Offset(cx - u * 0.14f, cy + u * 0.26f), Size(u * 0.36f, u * 0.20f), style = outline)
}

private fun DrawScope.drawStorybookTree(cx: Float, cy: Float, u: Float, outline: Stroke) {
    // Sturdy trunk
    val trunkTopLeft = Offset(cx - u * 0.18f, cy + u * 0.08f)
    val trunkSize = Size(u * 0.36f, u * 0.72f)
    drawRoundRect(ToyBrown, trunkTopLeft, trunkSize, CornerRadius(u * 0.08f, u * 0.08f))
    drawRoundRect(InkNavy, trunkTopLeft, trunkSize, CornerRadius(u * 0.08f, u * 0.08f), style = outline)
    drawLine(ToyBrownDeep, Offset(cx - u * 0.04f, cy + u * 0.20f), Offset(cx - u * 0.04f, cy + u * 0.68f), outline.width * 0.6f, StrokeCap.Round)

    // Lush puffy canopy
    val puffs = listOf(
        Triple(-0.36f, -0.06f, 0.38f),
        Triple(0.36f, -0.06f, 0.38f),
        Triple(-0.24f, -0.38f, 0.36f),
        Triple(0.24f, -0.38f, 0.36f),
        Triple(0f, -0.50f, 0.40f),
        Triple(0f, -0.10f, 0.44f),
    )
    puffs.forEach { (dx, dy, dr) ->
        drawCircle(InkNavy, u * dr + outline.width * 0.6f, Offset(cx + u * dx, cy + u * dy))
    }
    puffs.forEach { (dx, dy, dr) ->
        drawCircle(ToyMeadow, u * dr, Offset(cx + u * dx, cy + u * dy))
    }
    // Sunny leaf highlight + 2 tiny apples
    drawCircle(ToyLime, u * 0.22f, Offset(cx - u * 0.16f, cy - u * 0.52f))
    drawCircle(ToyCoral, u * 0.11f, Offset(cx - u * 0.26f, cy - u * 0.06f))
    drawCircle(ToyCoral, u * 0.11f, Offset(cx + u * 0.24f, cy - u * 0.22f))
}

private fun DrawScope.drawStickerStar(
    center: Offset,
    outerRadius: Float,
    innerRadius: Float,
    fill: Color,
    outline: Stroke,
) {
    val path = Path()
    for (i in 0 until 10) {
        val angle = -PI / 2.0 + i * PI / 5.0
        val rad = if (i % 2 == 0) outerRadius else innerRadius
        val x = center.x + (cos(angle) * rad).toFloat()
        val y = center.y + (sin(angle) * rad).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, fill)
    drawPath(path, InkNavy, style = outline)
    // Sweet tiny smile on star
    val eyeR = (outerRadius * 0.085f).coerceAtLeast(2.5f)
    drawCircle(InkNavy, eyeR, Offset(center.x - outerRadius * 0.20f, center.y - outerRadius * 0.04f))
    drawCircle(InkNavy, eyeR, Offset(center.x + outerRadius * 0.20f, center.y - outerRadius * 0.04f))
    val smile = Path().apply {
        moveTo(center.x - outerRadius * 0.18f, center.y + outerRadius * 0.18f)
        quadraticTo(center.x, center.y + outerRadius * 0.34f, center.x + outerRadius * 0.18f, center.y + outerRadius * 0.18f)
    }
    drawPath(smile, InkNavy, style = Stroke(width = outline.width * 0.7f, cap = StrokeCap.Round))
}
