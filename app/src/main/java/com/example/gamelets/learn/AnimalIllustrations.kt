package com.example.gamelets.learn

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
import com.example.ui.theme.InkNavy
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.ToyCoral
import com.example.ui.theme.ToyMeadow
import com.example.ui.theme.ToyMeadowDeep
import com.example.ui.theme.ToyOrange
import com.example.ui.theme.ToyOrangeDeep
import com.example.ui.theme.ToyPink
import com.example.ui.theme.ToySky
import com.example.ui.theme.ToySkyDeep
import com.example.ui.theme.ToySun
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Canonical ordered list of all 8 Animal Friends supported by both
 * [AnimalIllustration] and [com.example.audio.AnimalSoundSynth].
 */
val AllAnimalIds: List<String> = listOf(
    "dog",
    "cat",
    "cow",
    "duck",
    "lion",
    "elephant",
    "frog",
    "monkey",
)

/**
 * Charming, high-contrast picture-book vector illustrations for all 8 Animal Friends.
 * Resolution-independent and unmistakably recognizable for toddlers.
 */
@Composable
fun AnimalIllustration(
    animalId: String,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension * 0.42f
        val outline = Stroke(
            width = (r * 0.09f).coerceAtLeast(3f),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        )

        when (animalId) {
            "dog" -> drawCuteDog(cx, cy, r, outline)
            "cat" -> drawCuteCat(cx, cy, r, outline)
            "cow" -> drawCuteCow(cx, cy, r, outline)
            "duck" -> drawCuteDuck(cx, cy, r, outline)
            "lion" -> drawCuteLion(cx, cy, r, outline)
            "elephant" -> drawCuteElephant(cx, cy, r, outline)
            "frog" -> drawCuteFrog(cx, cy, r, outline)
            "monkey" -> drawCuteMonkey(cx, cy, r, outline)
        }
    }
}

private fun DrawScope.drawCuteEyes(
    cx: Float,
    cy: Float,
    spacing: Float,
    eyeRadius: Float,
) {
    listOf(-spacing, spacing).forEach { dx ->
        drawCircle(color = InkNavy, radius = eyeRadius, center = Offset(cx + dx, cy))
        drawCircle(
            color = PaperWhite,
            radius = eyeRadius * 0.34f,
            center = Offset(cx + dx - eyeRadius * 0.28f, cy - eyeRadius * 0.28f),
        )
    }
}

private fun DrawScope.drawCuteDog(cx: Float, cy: Float, r: Float, outline: Stroke) {
    val fur = Color(0xFFD99455)
    val earColor = Color(0xFF9E5A2B)
    val muzzle = Color(0xFFFFE6C9)

    // Floppy ears
    rotate(degrees = 18f, pivot = Offset(cx - r * 0.72f, cy - r * 0.06f)) {
        drawOval(earColor, Offset(cx - r * 1.04f, cy - r * 0.56f), Size(r * 0.56f, r * 1.06f))
        drawOval(InkNavy, Offset(cx - r * 1.04f, cy - r * 0.56f), Size(r * 0.56f, r * 1.06f), style = outline)
    }
    rotate(degrees = -18f, pivot = Offset(cx + r * 0.72f, cy - r * 0.06f)) {
        drawOval(earColor, Offset(cx + r * 0.48f, cy - r * 0.56f), Size(r * 0.56f, r * 1.06f))
        drawOval(InkNavy, Offset(cx + r * 0.48f, cy - r * 0.56f), Size(r * 0.56f, r * 1.06f), style = outline)
    }

    // Head
    drawCircle(fur, r * 0.80f, Offset(cx, cy))
    drawCircle(InkNavy, r * 0.80f, Offset(cx, cy), style = outline)

    // Eye spot
    drawCircle(earColor.copy(alpha = 0.7f), r * 0.26f, Offset(cx - r * 0.30f, cy - r * 0.14f))

    // Muzzle
    drawOval(muzzle, Offset(cx - r * 0.42f, cy + r * 0.02f), Size(r * 0.84f, r * 0.58f))

    // Happy pink tongue
    drawRoundRect(
        color = ToyPink,
        topLeft = Offset(cx - r * 0.13f, cy + r * 0.34f),
        size = Size(r * 0.26f, r * 0.30f),
        cornerRadius = CornerRadius(r * 0.13f, r * 0.13f),
    )

    // Nose & smile
    drawOval(InkNavy, Offset(cx - r * 0.16f, cy + r * 0.08f), Size(r * 0.32f, r * 0.22f))
    val mouth = Path().apply {
        moveTo(cx - r * 0.22f, cy + r * 0.34f)
        quadraticTo(cx, cy + r * 0.46f, cx + r * 0.22f, cy + r * 0.34f)
    }
    drawPath(mouth, InkNavy, style = outline)

    drawCuteEyes(cx, cy - r * 0.14f, r * 0.30f, r * 0.11f)
}

private fun DrawScope.drawCuteCat(cx: Float, cy: Float, r: Float, outline: Stroke) {
    val fur = ToyOrange
    val innerEar = ToyPink

    // Pointy ears
    val leftEar = Path().apply {
        moveTo(cx - r * 0.72f, cy - r * 0.18f)
        lineTo(cx - r * 0.62f, cy - r * 0.92f)
        lineTo(cx - r * 0.10f, cy - r * 0.66f)
        close()
    }
    val rightEar = Path().apply {
        moveTo(cx + r * 0.72f, cy - r * 0.18f)
        lineTo(cx + r * 0.62f, cy - r * 0.92f)
        lineTo(cx + r * 0.10f, cy - r * 0.66f)
        close()
    }
    drawPath(leftEar, fur)
    drawPath(leftEar, InkNavy, style = outline)
    drawPath(rightEar, fur)
    drawPath(rightEar, InkNavy, style = outline)

    val leftInner = Path().apply {
        moveTo(cx - r * 0.58f, cy - r * 0.32f)
        lineTo(cx - r * 0.54f, cy - r * 0.72f)
        lineTo(cx - r * 0.22f, cy - r * 0.56f)
        close()
    }
    val rightInner = Path().apply {
        moveTo(cx + r * 0.58f, cy - r * 0.32f)
        lineTo(cx + r * 0.54f, cy - r * 0.72f)
        lineTo(cx + r * 0.22f, cy - r * 0.56f)
        close()
    }
    drawPath(leftInner, innerEar)
    drawPath(rightInner, innerEar)

    // Round kitten head
    drawOval(fur, Offset(cx - r * 0.84f, cy - r * 0.68f), Size(r * 1.68f, r * 1.44f))
    drawOval(InkNavy, Offset(cx - r * 0.84f, cy - r * 0.68f), Size(r * 1.68f, r * 1.44f), style = outline)

    // Forehead tabby stripes
    for (dx in listOf(-0.18f, 0f, 0.18f)) {
        drawLine(
            color = ToyOrangeDeep,
            start = Offset(cx + r * dx, cy - r * 0.64f),
            end = Offset(cx + r * dx, cy - r * 0.42f),
            strokeWidth = r * 0.10f,
            cap = StrokeCap.Round,
        )
    }

    // Cheeks
    drawCircle(Color(0xFFFFE9C6), r * 0.24f, Offset(cx - r * 0.18f, cy + r * 0.28f))
    drawCircle(Color(0xFFFFE9C6), r * 0.24f, Offset(cx + r * 0.18f, cy + r * 0.28f))

    // Pink triangle nose
    val nose = Path().apply {
        moveTo(cx - r * 0.13f, cy + r * 0.08f)
        lineTo(cx + r * 0.13f, cy + r * 0.08f)
        lineTo(cx, cy + r * 0.23f)
        close()
    }
    drawPath(nose, ToyPink)

    // Whiskers
    val whiskerStroke = (r * 0.065f).coerceAtLeast(2.5f)
    listOf(-1f, 1f).forEach { dir ->
        drawLine(InkNavy, Offset(cx + dir * r * 0.44f, cy + r * 0.16f), Offset(cx + dir * r * 0.94f, cy + r * 0.06f), whiskerStroke, StrokeCap.Round)
        drawLine(InkNavy, Offset(cx + dir * r * 0.44f, cy + r * 0.28f), Offset(cx + dir * r * 0.94f, cy + r * 0.34f), whiskerStroke, StrokeCap.Round)
    }

    drawCuteEyes(cx, cy - r * 0.10f, r * 0.34f, r * 0.12f)
}

private fun DrawScope.drawCuteCow(cx: Float, cy: Float, r: Float, outline: Stroke) {
    val cream = PaperWhite
    val spot = Color(0xFF333B4D)
    val horn = Color(0xFFE7C27D)
    val snout = Color(0xFFFFB6C9)

    // Horns
    drawOval(horn, Offset(cx - r * 0.62f, cy - r * 0.98f), Size(r * 0.26f, r * 0.44f))
    drawOval(InkNavy, Offset(cx - r * 0.62f, cy - r * 0.98f), Size(r * 0.26f, r * 0.44f), style = outline)
    drawOval(horn, Offset(cx + r * 0.36f, cy - r * 0.98f), Size(r * 0.26f, r * 0.44f))
    drawOval(InkNavy, Offset(cx + r * 0.36f, cy - r * 0.98f), Size(r * 0.26f, r * 0.44f), style = outline)

    // Side ears
    drawOval(cream, Offset(cx - r * 1.06f, cy - r * 0.56f), Size(r * 0.46f, r * 0.30f))
    drawOval(InkNavy, Offset(cx - r * 1.06f, cy - r * 0.56f), Size(r * 0.46f, r * 0.30f), style = outline)
    drawOval(cream, Offset(cx + r * 0.60f, cy - r * 0.56f), Size(r * 0.46f, r * 0.30f))
    drawOval(InkNavy, Offset(cx + r * 0.60f, cy - r * 0.56f), Size(r * 0.46f, r * 0.30f), style = outline)

    // Head
    drawRoundRect(
        color = cream,
        topLeft = Offset(cx - r * 0.72f, cy - r * 0.72f),
        size = Size(r * 1.44f, r * 1.24f),
        cornerRadius = CornerRadius(r * 0.54f, r * 0.54f),
    )
    // Spots
    drawCircle(spot, r * 0.26f, Offset(cx + r * 0.38f, cy - r * 0.38f))
    drawCircle(spot, r * 0.16f, Offset(cx - r * 0.44f, cy - r * 0.46f))
    drawRoundRect(
        color = InkNavy,
        topLeft = Offset(cx - r * 0.72f, cy - r * 0.72f),
        size = Size(r * 1.44f, r * 1.24f),
        cornerRadius = CornerRadius(r * 0.54f, r * 0.54f),
        style = outline,
    )

    // Big rosy cow snout
    drawOval(snout, Offset(cx - r * 0.62f, cy + r * 0.08f), Size(r * 1.24f, r * 0.72f))
    drawOval(InkNavy, Offset(cx - r * 0.62f, cy + r * 0.08f), Size(r * 1.24f, r * 0.72f), style = outline)

    // Nostrils & smile
    drawCircle(InkNavy, r * 0.08f, Offset(cx - r * 0.24f, cy + r * 0.34f))
    drawCircle(InkNavy, r * 0.08f, Offset(cx + r * 0.24f, cy + r * 0.34f))
    val smile = Path().apply {
        moveTo(cx - r * 0.22f, cy + r * 0.56f)
        quadraticTo(cx, cy + r * 0.68f, cx + r * 0.22f, cy + r * 0.56f)
    }
    drawPath(smile, InkNavy, style = outline)

    drawCuteEyes(cx, cy - r * 0.18f, r * 0.30f, r * 0.11f)
}

private fun DrawScope.drawCuteDuck(cx: Float, cy: Float, r: Float, outline: Stroke) {
    val yellow = ToySun
    val bill = ToyOrange

    // Little tuft feathers on top
    drawOval(yellow, Offset(cx - r * 0.16f, cy - r * 0.96f), Size(r * 0.22f, r * 0.32f))
    drawOval(yellow, Offset(cx, cy - r * 0.92f), Size(r * 0.22f, r * 0.28f))

    // Cute round duck head
    drawCircle(yellow, r * 0.78f, Offset(cx, cy - r * 0.02f))
    drawCircle(InkNavy, r * 0.78f, Offset(cx, cy - r * 0.02f), style = outline)

    // Rosy cheeks
    drawCircle(ToyCoral.copy(alpha = 0.35f), r * 0.15f, Offset(cx - r * 0.46f, cy + r * 0.12f))
    drawCircle(ToyCoral.copy(alpha = 0.35f), r * 0.15f, Offset(cx + r * 0.46f, cy + r * 0.12f))

    // Wide orange duck bill
    drawOval(bill, Offset(cx - r * 0.42f, cy + r * 0.12f), Size(r * 0.84f, r * 0.44f))
    drawOval(InkNavy, Offset(cx - r * 0.42f, cy + r * 0.12f), Size(r * 0.84f, r * 0.44f), style = outline)
    val billLine = Path().apply {
        moveTo(cx - r * 0.28f, cy + r * 0.36f)
        quadraticTo(cx, cy + r * 0.46f, cx + r * 0.28f, cy + r * 0.36f)
    }
    drawPath(billLine, InkNavy, style = outline)

    drawCuteEyes(cx, cy - r * 0.16f, r * 0.32f, r * 0.12f)
}

private fun DrawScope.drawCuteLion(cx: Float, cy: Float, r: Float, outline: Stroke) {
    val mane = ToyOrange
    val face = ToySun

    // Fluffy scalloped lion mane (12 circles around circumference)
    val petals = 12
    for (i in 0 until petals) {
        val angle = (2.0 * PI * i) / petals
        val px = cx + (cos(angle) * r * 0.72f).toFloat()
        val py = cy + (sin(angle) * r * 0.72f).toFloat()
        drawCircle(mane, r * 0.28f, Offset(px, py))
        drawCircle(InkNavy, r * 0.28f, Offset(px, py), style = outline)
    }
    drawCircle(mane, r * 0.76f, Offset(cx, cy))

    // Ears tucked into mane
    drawCircle(face, r * 0.20f, Offset(cx - r * 0.50f, cy - r * 0.50f))
    drawCircle(face, r * 0.20f, Offset(cx + r * 0.50f, cy - r * 0.50f))

    // Face
    drawCircle(face, r * 0.62f, Offset(cx, cy + r * 0.04f))
    drawCircle(InkNavy, r * 0.62f, Offset(cx, cy + r * 0.04f), style = outline)

    // Muzzle & nose
    drawCircle(Color(0xFFFFF1C7), r * 0.20f, Offset(cx - r * 0.15f, cy + r * 0.26f))
    drawCircle(Color(0xFFFFF1C7), r * 0.20f, Offset(cx + r * 0.15f, cy + r * 0.26f))
    val nose = Path().apply {
        moveTo(cx - r * 0.16f, cy + r * 0.06f)
        lineTo(cx + r * 0.16f, cy + r * 0.06f)
        lineTo(cx, cy + r * 0.22f)
        close()
    }
    drawPath(nose, Color(0xFF7B3F1E))

    drawCuteEyes(cx, cy - r * 0.12f, r * 0.26f, r * 0.10f)
}

private fun DrawScope.drawCuteElephant(cx: Float, cy: Float, r: Float, outline: Stroke) {
    val body = ToySky
    val innerEar = ToyPink.copy(alpha = 0.6f)

    // Big floppy ears
    drawOval(body, Offset(cx - r * 1.18f, cy - r * 0.62f), Size(r * 0.74f, r * 1.06f))
    drawOval(InkNavy, Offset(cx - r * 1.18f, cy - r * 0.62f), Size(r * 0.74f, r * 1.06f), style = outline)
    drawOval(innerEar, Offset(cx - r * 1.04f, cy - r * 0.42f), Size(r * 0.46f, r * 0.68f))

    drawOval(body, Offset(cx + r * 0.44f, cy - r * 0.62f), Size(r * 0.74f, r * 1.06f))
    drawOval(InkNavy, Offset(cx + r * 0.44f, cy - r * 0.62f), Size(r * 0.74f, r * 1.06f), style = outline)
    drawOval(innerEar, Offset(cx + r * 0.58f, cy - r * 0.42f), Size(r * 0.46f, r * 0.68f))

    // Round head
    drawCircle(body, r * 0.68f, Offset(cx, cy - r * 0.08f))
    drawCircle(InkNavy, r * 0.68f, Offset(cx, cy - r * 0.08f), style = outline)

    // Playful curving trunk
    val trunk = Path().apply {
        moveTo(cx - r * 0.18f, cy + r * 0.04f)
        cubicTo(cx - r * 0.22f, cy + r * 0.58f, cx + r * 0.06f, cy + r * 0.88f, cx + r * 0.36f, cy + r * 0.70f)
        cubicTo(cx + r * 0.50f, cy + r * 0.60f, cx + r * 0.36f, cy + r * 0.44f, cx + r * 0.24f, cy + r * 0.50f)
        cubicTo(cx + r * 0.12f, cy + r * 0.54f, cx + r * 0.14f, cy + r * 0.24f, cx + r * 0.18f, cy + r * 0.04f)
        close()
    }
    drawPath(trunk, ToySkyDeep.copy(alpha = 0.25f))
    drawPath(trunk, body)
    drawPath(trunk, InkNavy, style = outline)

    drawCuteEyes(cx, cy - r * 0.20f, r * 0.28f, r * 0.10f)
}

private fun DrawScope.drawCuteFrog(cx: Float, cy: Float, r: Float, outline: Stroke) {
    val green = ToyMeadow
    val belly = Color(0xFFBDF2C8)

    // Big perched frog eyes on top
    listOf(-r * 0.44f, r * 0.44f).forEach { dx ->
        drawCircle(green, r * 0.34f, Offset(cx + dx, cy - r * 0.48f))
        drawCircle(InkNavy, r * 0.34f, Offset(cx + dx, cy - r * 0.48f), style = outline)
        drawCircle(PaperWhite, r * 0.22f, Offset(cx + dx, cy - r * 0.48f))
        drawCircle(InkNavy, r * 0.12f, Offset(cx + dx, cy - r * 0.48f))
        drawCircle(PaperWhite, r * 0.045f, Offset(cx + dx - r * 0.04f, cy - r * 0.52f))
    }

    // Wide frog face
    drawOval(green, Offset(cx - r * 0.88f, cy - r * 0.44f), Size(r * 1.76f, r * 1.18f))
    drawOval(belly, Offset(cx - r * 0.56f, cy + r * 0.12f), Size(r * 1.12f, r * 0.56f))
    drawOval(InkNavy, Offset(cx - r * 0.88f, cy - r * 0.44f), Size(r * 1.76f, r * 1.18f), style = outline)

    // Rosy cheeks
    drawCircle(ToyPink.copy(alpha = 0.55f), r * 0.15f, Offset(cx - r * 0.54f, cy + r * 0.12f))
    drawCircle(ToyPink.copy(alpha = 0.55f), r * 0.15f, Offset(cx + r * 0.54f, cy + r * 0.12f))

    // Wide happy frog smile
    val smile = Path().apply {
        moveTo(cx - r * 0.46f, cy + r * 0.18f)
        quadraticTo(cx, cy + r * 0.56f, cx + r * 0.46f, cy + r * 0.18f)
    }
    drawPath(smile, ToyMeadowDeep, style = Stroke(width = outline.width * 1.15f, cap = StrokeCap.Round))
}

private fun DrawScope.drawCuteMonkey(cx: Float, cy: Float, r: Float, outline: Stroke) {
    val brown = Color(0xFF8D5B4C)
    val tan = Color(0xFFF6D5A9)

    // Round ears
    listOf(-r * 0.78f, r * 0.78f).forEach { dx ->
        drawCircle(brown, r * 0.28f, Offset(cx + dx, cy - r * 0.10f))
        drawCircle(InkNavy, r * 0.28f, Offset(cx + dx, cy - r * 0.10f), style = outline)
        drawCircle(tan, r * 0.16f, Offset(cx + dx, cy - r * 0.10f))
    }

    // Head
    drawCircle(brown, r * 0.76f, Offset(cx, cy))
    drawCircle(InkNavy, r * 0.76f, Offset(cx, cy), style = outline)

    // Classic heart-shaped monkey face mask
    drawCircle(tan, r * 0.34f, Offset(cx - r * 0.24f, cy - r * 0.14f))
    drawCircle(tan, r * 0.34f, Offset(cx + r * 0.24f, cy - r * 0.14f))
    drawOval(tan, Offset(cx - r * 0.56f, cy - r * 0.04f), Size(r * 1.12f, r * 0.74f))

    // Nostrils & happy grin
    drawCircle(InkNavy, r * 0.055f, Offset(cx - r * 0.10f, cy + r * 0.14f))
    drawCircle(InkNavy, r * 0.055f, Offset(cx + r * 0.10f, cy + r * 0.14f))
    val smile = Path().apply {
        moveTo(cx - r * 0.30f, cy + r * 0.30f)
        quadraticTo(cx, cy + r * 0.56f, cx + r * 0.30f, cy + r * 0.30f)
    }
    drawPath(smile, InkNavy, style = outline)

    drawCuteEyes(cx, cy - r * 0.14f, r * 0.25f, r * 0.105f)
}
