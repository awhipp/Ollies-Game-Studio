package com.example.gamelets.popup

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
import com.example.gamelets.learn.AnimalIllustration
import com.example.ui.theme.InkNavy
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.ToyBerry
import com.example.ui.theme.ToyCoral
import com.example.ui.theme.ToyCoralDeep
import com.example.ui.theme.ToyIndigo
import com.example.ui.theme.ToyIndigoDeep
import com.example.ui.theme.ToyMeadow
import com.example.ui.theme.ToyMeadowDeep
import com.example.ui.theme.ToyOrange
import com.example.ui.theme.ToyPink
import com.example.ui.theme.ToySky
import com.example.ui.theme.ToySkyDeep
import com.example.ui.theme.ToySun
import com.example.ui.theme.ToySunDeep
import com.example.ui.theme.ToyTeal
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Hub emblem showing a bright surprise box with a tilted lid and popping golden star.
 */
@Composable
fun PopupToyBadgeIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val u = size.minDimension * 0.42f
        val outline = Stroke(
            width = (u * 0.11f).coerceAtLeast(3f),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        )

        // Tilted open lid behind star
        rotate(degrees = -28f, pivot = Offset(cx - u * 0.52f, cy - u * 0.08f)) {
            drawRoundRect(
                color = ToyCoral,
                topLeft = Offset(cx - u * 0.58f, cy - u * 0.34f),
                size = Size(u * 1.16f, u * 0.24f),
                cornerRadius = CornerRadius(u * 0.09f, u * 0.09f),
            )
            drawRoundRect(
                color = InkNavy,
                topLeft = Offset(cx - u * 0.58f, cy - u * 0.34f),
                size = Size(u * 1.16f, u * 0.24f),
                cornerRadius = CornerRadius(u * 0.09f, u * 0.09f),
                style = outline,
            )
        }

        // Spring stem
        val springPath = Path().apply {
            moveTo(cx, cy)
            lineTo(cx - u * 0.18f, cy - u * 0.18f)
            lineTo(cx + u * 0.18f, cy - u * 0.34f)
            lineTo(cx, cy - u * 0.48f)
        }
        drawPath(springPath, InkNavy, style = outline)

        // Popping star friend
        drawFivePointStar(
            center = Offset(cx + u * 0.02f, cy - u * 0.62f),
            outerRadius = u * 0.42f,
            innerRadius = u * 0.20f,
            fill = ToySun,
            outline = outline,
        )

        // Decorated toybox base
        val boxTopLeft = Offset(cx - u * 0.56f, cy - u * 0.02f)
        val boxSize = Size(u * 1.12f, u * 0.88f)
        drawRoundRect(ToyIndigo, boxTopLeft, boxSize, CornerRadius(u * 0.14f, u * 0.14f))
        // Vertical sun ribbon stripe
        drawRect(
            color = ToySun,
            topLeft = Offset(cx - u * 0.16f, boxTopLeft.y),
            size = Size(u * 0.32f, boxSize.height),
        )
        drawRoundRect(InkNavy, boxTopLeft, boxSize, CornerRadius(u * 0.14f, u * 0.14f), style = outline)

        // Little crank ball on right edge
        drawLine(
            color = InkNavy,
            start = Offset(cx + u * 0.56f, cy + u * 0.42f),
            end = Offset(cx + u * 0.84f, cy + u * 0.22f),
            strokeWidth = outline.width * 1.1f,
            cap = StrokeCap.Round,
        )
        drawCircle(ToyCoral, u * 0.17f, Offset(cx + u * 0.84f, cy + u * 0.22f))
        drawCircle(InkNavy, u * 0.17f, Offset(cx + u * 0.84f, cy + u * 0.22f), style = outline)
    }
}

/**
 * Renders either a reused [AnimalIllustration] or one of the 3 whimsical
 * surprise characters (`dino`, `star`, `rainbow_owl`).
 */
@Composable
fun PopupFriendIllustration(
    friendId: String,
    modifier: Modifier = Modifier,
) {
    if (isAnimalPopupFriend(friendId)) {
        AnimalIllustration(animalId = friendId, modifier = modifier)
        return
    }
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension * 0.42f
        val outline = Stroke(
            width = (r * 0.09f).coerceAtLeast(3f),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        )
        when (friendId) {
            "dino" -> drawCuteDino(cx, cy, r, outline)
            "star" -> drawSmilingStar(cx, cy, r, outline)
            "rainbow_owl" -> drawRainbowOwl(cx, cy, r, outline)
            else -> drawSmilingStar(cx, cy, r, outline)
        }
    }
}

@Composable
fun PopupToyboxFrontCanvas(
    turnCount: Int,
    totalSteps: Int,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val outlineWidth = (size.minDimension * 0.032f).coerceIn(3f, 6f)
        val outline = Stroke(outlineWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val corner = CornerRadius(h * 0.11f, h * 0.11f)

        // Box shadow base rim
        drawRoundRect(
            color = ToyIndigoDeep,
            topLeft = Offset(0f, h * 0.06f),
            size = Size(w, h * 0.94f),
            cornerRadius = corner,
        )
        // Main decorated box face
        val faceSize = Size(w, h * 0.91f)
        drawRoundRect(
            color = ToyIndigo,
            topLeft = Offset.Zero,
            size = faceSize,
            cornerRadius = corner,
        )

        // Playful diagonal sun stripes along the sides
        val stripeW = w * 0.14f
        drawRect(
            color = ToySun.copy(alpha = 0.95f),
            topLeft = Offset(w * 0.5f - stripeW * 0.5f, 0f),
            size = Size(stripeW, faceSize.height),
        )
        drawCircle(ToyPink.copy(alpha = 0.9f), h * 0.08f, Offset(w * 0.18f, faceSize.height * 0.30f))
        drawCircle(ToySky.copy(alpha = 0.9f), h * 0.07f, Offset(w * 0.82f, faceSize.height * 0.28f))
        drawCircle(ToyTeal.copy(alpha = 0.9f), h * 0.07f, Offset(w * 0.19f, faceSize.height * 0.62f))
        drawCircle(ToyOrange.copy(alpha = 0.9f), h * 0.075f, Offset(w * 0.81f, faceSize.height * 0.62f))

        // Star crest in the middle of the box
        drawFivePointStar(
            center = Offset(w * 0.5f, faceSize.height * 0.42f),
            outerRadius = h * 0.18f,
            innerRadius = h * 0.085f,
            fill = ToyCoral,
            outline = outline,
        )

        // Bottom panel displaying chunky wind-up progress pips
        val pipPanelW = w * 0.78f
        val pipPanelH = h * 0.17f
        val pipPanelLeft = (w - pipPanelW) / 2f
        val pipPanelTop = faceSize.height * 0.76f
        drawRoundRect(
            color = PaperWhite.copy(alpha = 0.92f),
            topLeft = Offset(pipPanelLeft, pipPanelTop),
            size = Size(pipPanelW, pipPanelH),
            cornerRadius = CornerRadius(pipPanelH * 0.5f, pipPanelH * 0.5f),
        )
        drawRoundRect(
            color = InkNavy,
            topLeft = Offset(pipPanelLeft, pipPanelTop),
            size = Size(pipPanelW, pipPanelH),
            cornerRadius = CornerRadius(pipPanelH * 0.5f, pipPanelH * 0.5f),
            style = Stroke(outlineWidth * 0.7f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        val pipCount = totalSteps.coerceAtLeast(1)
        val pipSpacing = pipPanelW / (pipCount + 1)
        val pipRadius = (pipPanelH * 0.27f).coerceAtMost(pipSpacing * 0.34f)
        for (i in 0 until pipCount) {
            val lit = i < turnCount
            val pc = Offset(pipPanelLeft + pipSpacing * (i + 1), pipPanelTop + pipPanelH / 2f)
            drawCircle(if (lit) ToySun else Color(0xFFD6DCE8), pipRadius, pc)
            drawCircle(
                InkNavy,
                pipRadius,
                pc,
                style = Stroke(outlineWidth * 0.52f),
            )
        }

        // Crisp outer box outline
        drawRoundRect(
            color = InkNavy,
            topLeft = Offset.Zero,
            size = faceSize,
            cornerRadius = corner,
            style = outline,
        )
    }
}

@Composable
fun PopupToyboxLidCanvas(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val outlineWidth = (h * 0.11f).coerceIn(3f, 6f)
        val outline = Stroke(outlineWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val r = CornerRadius(h * 0.38f, h * 0.38f)

        drawRoundRect(ToyCoralDeep, Offset(0f, h * 0.16f), Size(w, h * 0.84f), r)
        drawRoundRect(ToyCoral, Offset.Zero, Size(w, h * 0.84f), r)
        // Matching center ribbon clasp
        drawRect(
            color = ToySun,
            topLeft = Offset(w * 0.43f, 0f),
            size = Size(w * 0.14f, h * 0.84f),
        )
        drawRoundRect(InkNavy, Offset.Zero, Size(w, h * 0.84f), r, style = outline)
    }
}

@Composable
fun PopupSpringCanvas(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val outlineW = (size.minDimension * 0.14f).coerceIn(6f, 12f)
        val coils = 4
        val stepY = h / (coils * 2)
        val path = Path().apply {
            moveTo(w * 0.5f, h)
            for (i in 0 until coils) {
                val leftY = h - (i * 2 + 1) * stepY
                val rightY = h - (i * 2 + 2) * stepY
                lineTo(w * 0.18f, leftY)
                lineTo(w * 0.82f, rightY)
            }
            lineTo(w * 0.5f, 0f)
        }
        drawPath(path, InkNavy, style = Stroke(outlineW + 4f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(path, ToySky, style = Stroke(outlineW, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun PopupCrankKnobCanvas(
    angleDeg: Float,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension * 0.44f
        val outline = Stroke((r * 0.08f).coerceIn(3f, 5.5f), cap = StrokeCap.Round, join = StrokeJoin.Round)

        // Subtle circular track guide showing the crank spins around the center
        drawCircle(
            color = PaperWhite.copy(alpha = 0.65f),
            radius = r * 0.82f,
            center = Offset(cx, cy),
        )
        drawCircle(
            color = InkNavy.copy(alpha = 0.18f),
            radius = r * 0.82f,
            center = Offset(cx, cy),
            style = Stroke(width = outline.width * 0.9f),
        )

        rotate(degrees = angleDeg, pivot = Offset(cx, cy)) {
            // Chunky wooden arm connecting hub to knob
            val armW = r * 0.30f
            drawRoundRect(
                color = ToySunDeep,
                topLeft = Offset(cx - armW / 2f, cy - r * 0.72f),
                size = Size(armW, r * 0.82f),
                cornerRadius = CornerRadius(armW * 0.4f, armW * 0.4f),
            )
            drawRoundRect(
                color = ToySun,
                topLeft = Offset(cx - armW / 2f, cy - r * 0.75f),
                size = Size(armW, r * 0.80f),
                cornerRadius = CornerRadius(armW * 0.4f, armW * 0.4f),
            )
            drawRoundRect(
                color = InkNavy,
                topLeft = Offset(cx - armW / 2f, cy - r * 0.75f),
                size = Size(armW, r * 0.80f),
                cornerRadius = CornerRadius(armW * 0.4f, armW * 0.4f),
                style = outline,
            )

            // Big coral ball handle at the end of the lever
            val knobCenter = Offset(cx, cy - r * 0.72f)
            val knobR = r * 0.28f
            drawCircle(ToyCoralDeep, knobR, knobCenter + Offset(0f, 3f))
            drawCircle(ToyCoral, knobR, knobCenter)
            drawCircle(PaperWhite.copy(alpha = 0.45f), knobR * 0.32f, knobCenter + Offset(-knobR * 0.28f, -knobR * 0.28f))
            drawCircle(InkNavy, knobR, knobCenter, style = outline)
        }

        // Center brass/sky hub cap
        val hubR = r * 0.26f
        drawCircle(ToySkyDeep, hubR, Offset(cx, cy + 3f))
        drawCircle(ToySky, hubR, Offset(cx, cy))
        drawCircle(InkNavy, hubR, Offset(cx, cy), style = outline)
        drawCircle(PaperWhite, hubR * 0.28f, Offset(cx - hubR * 0.2f, cy - hubR * 0.2f))
    }
}

private fun DrawScope.drawFivePointStar(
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
}

private fun DrawScope.drawCuteDino(cx: Float, cy: Float, r: Float, outline: Stroke) {
    // Golden spikes along top head crest
    listOf(-0.34f, 0f, 0.34f).forEachIndexed { idx, xOff ->
        val yOff = if (idx == 1) -0.86f else -0.76f
        drawCircle(ToySun, r * 0.16f, Offset(cx + r * xOff, cy + r * yOff))
        drawCircle(InkNavy, r * 0.16f, Offset(cx + r * xOff, cy + r * yOff), style = outline)
    }
    // Rounded plump friendly dino head & neck
    val body = Path().apply {
        moveTo(cx - r * 0.56f, cy + r * 0.85f)
        lineTo(cx - r * 0.42f, cy + r * 0.12f)
        cubicTo(cx - r * 0.82f, cy - r * 0.05f, cx - r * 0.80f, cy - r * 0.72f, cx, cy - r * 0.74f)
        cubicTo(cx + r * 0.82f, cy - r * 0.72f, cx + r * 0.86f, cy - r * 0.02f, cx + r * 0.42f, cy + r * 0.15f)
        lineTo(cx + r * 0.56f, cy + r * 0.85f)
        close()
    }
    drawPath(body, ToyMeadow)
    drawOval(ToySun.copy(alpha = 0.72f), Offset(cx - r * 0.24f, cy + r * 0.26f), Size(r * 0.48f, r * 0.56f))
    drawPath(body, InkNavy, style = outline)
    // Cute spots
    drawCircle(ToyMeadowDeep, r * 0.10f, Offset(cx + r * 0.42f, cy - r * 0.32f))
    drawCircle(ToyMeadowDeep, r * 0.08f, Offset(cx - r * 0.44f, cy - r * 0.28f))
    // Eyes, cheeks, big smile
    drawCircle(InkNavy, r * 0.085f, Offset(cx - r * 0.24f, cy - r * 0.32f))
    drawCircle(InkNavy, r * 0.085f, Offset(cx + r * 0.24f, cy - r * 0.32f))
    drawCircle(PaperWhite, r * 0.032f, Offset(cx - r * 0.27f, cy - r * 0.35f))
    drawCircle(PaperWhite, r * 0.032f, Offset(cx + r * 0.21f, cy - r * 0.35f))
    drawCircle(ToyPink.copy(alpha = 0.65f), r * 0.10f, Offset(cx - r * 0.38f, cy - r * 0.12f))
    drawCircle(ToyPink.copy(alpha = 0.65f), r * 0.10f, Offset(cx + r * 0.38f, cy - r * 0.12f))
    val smile = Path().apply {
        moveTo(cx - r * 0.22f, cy - r * 0.08f)
        quadraticTo(cx, cy + r * 0.14f, cx + r * 0.22f, cy - r * 0.08f)
    }
    drawPath(smile, InkNavy, style = outline)
}

private fun DrawScope.drawSmilingStar(cx: Float, cy: Float, r: Float, outline: Stroke) {
    drawFivePointStar(Offset(cx, cy), r * 1.02f, r * 0.48f, ToySun, outline)
    // Cute eyes, rosy cheeks & joyful smile
    drawCircle(InkNavy, r * 0.08f, Offset(cx - r * 0.20f, cy - r * 0.06f))
    drawCircle(InkNavy, r * 0.08f, Offset(cx + r * 0.20f, cy - r * 0.06f))
    drawCircle(PaperWhite, r * 0.03f, Offset(cx - r * 0.22f, cy - r * 0.09f))
    drawCircle(PaperWhite, r * 0.03f, Offset(cx + r * 0.18f, cy - r * 0.09f))
    drawCircle(ToyPink.copy(alpha = 0.72f), r * 0.09f, Offset(cx - r * 0.32f, cy + r * 0.12f))
    drawCircle(ToyPink.copy(alpha = 0.72f), r * 0.09f, Offset(cx + r * 0.32f, cy + r * 0.12f))
    val smile = Path().apply {
        moveTo(cx - r * 0.18f, cy + r * 0.14f)
        quadraticTo(cx, cy + r * 0.34f, cx + r * 0.18f, cy + r * 0.14f)
    }
    drawPath(smile, InkNavy, style = outline)
}

private fun DrawScope.drawRainbowOwl(cx: Float, cy: Float, r: Float, outline: Stroke) {
    // Rainbow wings
    drawOval(ToyCoral, Offset(cx - r * 0.96f, cy - r * 0.10f), Size(r * 0.56f, r * 0.80f))
    drawOval(InkNavy, Offset(cx - r * 0.96f, cy - r * 0.10f), Size(r * 0.56f, r * 0.80f), style = outline)
    drawOval(ToySky, Offset(cx + r * 0.40f, cy - r * 0.10f), Size(r * 0.56f, r * 0.80f))
    drawOval(InkNavy, Offset(cx + r * 0.40f, cy - r * 0.10f), Size(r * 0.56f, r * 0.80f), style = outline)

    // Ear tufts
    val leftEar = Path().apply {
        moveTo(cx - r * 0.52f, cy - r * 0.42f)
        lineTo(cx - r * 0.64f, cy - r * 0.90f)
        lineTo(cx - r * 0.18f, cy - r * 0.66f)
        close()
    }
    val rightEar = Path().apply {
        moveTo(cx + r * 0.52f, cy - r * 0.42f)
        lineTo(cx + r * 0.64f, cy - r * 0.90f)
        lineTo(cx + r * 0.18f, cy - r * 0.66f)
        close()
    }
    drawPath(leftEar, ToyBerry)
    drawPath(leftEar, InkNavy, style = outline)
    drawPath(rightEar, ToyBerry)
    drawPath(rightEar, InkNavy, style = outline)

    // Round body + rainbow belly arcs
    drawOval(ToyBerry, Offset(cx - r * 0.68f, cy - r * 0.72f), Size(r * 1.36f, r * 1.48f))
    drawOval(ToyMeadow, Offset(cx - r * 0.42f, cy + r * 0.04f), Size(r * 0.84f, r * 0.64f))
    drawOval(ToySun, Offset(cx - r * 0.30f, cy + r * 0.22f), Size(r * 0.60f, r * 0.44f))
    drawOval(InkNavy, Offset(cx - r * 0.68f, cy - r * 0.72f), Size(r * 1.36f, r * 1.48f), style = outline)

    // Big bright owl eyes + golden beak
    drawCircle(PaperWhite, r * 0.24f, Offset(cx - r * 0.26f, cy - r * 0.20f))
    drawCircle(PaperWhite, r * 0.24f, Offset(cx + r * 0.26f, cy - r * 0.20f))
    drawCircle(InkNavy, r * 0.24f, Offset(cx - r * 0.26f, cy - r * 0.20f), style = outline)
    drawCircle(InkNavy, r * 0.24f, Offset(cx + r * 0.26f, cy - r * 0.20f), style = outline)
    drawCircle(InkNavy, r * 0.10f, Offset(cx - r * 0.24f, cy - r * 0.20f))
    drawCircle(InkNavy, r * 0.10f, Offset(cx + r * 0.24f, cy - r * 0.20f))
    drawCircle(PaperWhite, r * 0.036f, Offset(cx - r * 0.27f, cy - r * 0.24f))
    drawCircle(PaperWhite, r * 0.036f, Offset(cx + r * 0.21f, cy - r * 0.24f))

    val beak = Path().apply {
        moveTo(cx - r * 0.12f, cy - r * 0.02f)
        lineTo(cx + r * 0.12f, cy - r * 0.02f)
        lineTo(cx, cy + r * 0.16f)
        close()
    }
    drawPath(beak, ToyOrange)
    drawPath(beak, InkNavy, style = outline)
}
