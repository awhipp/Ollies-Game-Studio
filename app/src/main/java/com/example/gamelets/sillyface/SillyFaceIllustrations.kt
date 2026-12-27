package com.example.gamelets.sillyface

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
import com.example.ui.theme.InkNavy
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.ToyBerry
import com.example.ui.theme.ToyCoral
import com.example.ui.theme.ToyCoralDeep
import com.example.ui.theme.ToyMeadow
import com.example.ui.theme.ToyOrange
import com.example.ui.theme.ToyPink
import com.example.ui.theme.ToySky
import com.example.ui.theme.ToySkyDeep
import com.example.ui.theme.ToySun
import com.example.ui.theme.ToySunDeep
import com.example.ui.theme.ToyTangerine
import com.example.ui.theme.ToyTeal
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val FaceSkin = Color(0xFFFFDCB8)
private val FaceSkinShadow = Color(0xFFF3C396)
private val MouthInterior = Color(0xFF6B1E2E)
private val TonguePink = Color(0xFFFF6B9D)

/**
 * Hub badge illustration showing a smiling round character wearing a party hat
 * and star sunglasses with crisp InkNavy outlines and generous border clearance.
 */
@Composable
fun SillyFaceBadgeIllustration(modifier: Modifier = Modifier) {
    SillyFaceCanvas(
        state = SillyFaceState(
            hat = FaceHat.PARTY_HAT,
            eyes = FaceEyes.STAR_SHADES,
            nose = FaceNose.CLOWN_RED,
            mouth = FaceMouth.BIG_GRIN,
            accessory = FaceAccessory.BOWTIE,
        ),
        modifier = modifier,
    )
}

/**
 * Oversized high-contrast character face supporting every hat, eye/glasses,
 * nose, mouth/expression, and bonus accessory combination with zero clipping
 * across party hat, beanie, sun hat, bowtie, and bounce overshoot.
 */
@Composable
fun SillyFaceCanvas(
    state: SillyFaceState,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val r = (size.minDimension * 0.27f).coerceAtLeast(8f)
        // Center the full bounding box (hat pom-pom -1.81r .. bowtie +1.25r) vertically
        val cy = size.height / 2f + r * 0.28f
        val strokeW = (r * 0.068f).coerceIn(1.6.dp.toPx(), 6.dp.toPx())
        val outline = Stroke(
            width = strokeW,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        )

        // Ears behind the head
        val earR = r * 0.25f
        val leftEar = Offset(cx - r * 0.92f, cy - r * 0.02f)
        val rightEar = Offset(cx + r * 0.92f, cy - r * 0.02f)
        drawCircle(FaceSkinShadow, earR, leftEar)
        drawCircle(FaceSkinShadow, earR, rightEar)
        drawCircle(ToyPink.copy(alpha = 0.55f), earR * 0.52f, leftEar)
        drawCircle(ToyPink.copy(alpha = 0.55f), earR * 0.52f, rightEar)
        drawCircle(InkNavy, earR, leftEar, style = outline)
        drawCircle(InkNavy, earR, rightEar, style = outline)

        // Friendly round head with subtle cheek shading
        drawCircle(FaceSkinShadow, r, Offset(cx, cy + r * 0.05f))
        drawCircle(FaceSkin, r, Offset(cx, cy))
        drawCircle(InkNavy, r, Offset(cx, cy), style = outline)

        // Warm rosy cheeks
        drawOval(
            color = ToyPink.copy(alpha = 0.45f),
            topLeft = Offset(cx - r * 0.72f, cy + r * 0.08f),
            size = Size(r * 0.34f, r * 0.22f),
        )
        drawOval(
            color = ToyPink.copy(alpha = 0.45f),
            topLeft = Offset(cx + r * 0.38f, cy + r * 0.08f),
            size = Size(r * 0.34f, r * 0.22f),
        )

        // Eyes / Glasses layer
        drawEyes(state.eyes, cx, cy, r, outline)

        // Mouth / Expression layer (drawn before nose so noses sit cleanly above smiles)
        drawMouth(state.mouth, cx, cy, r, outline)

        // Nose layer
        drawNose(state.nose, cx, cy, r, outline)

        // Curly hair peeks out cleanly from beneath any hat brim (drawn after head, before hat)
        if (state.accessory == FaceAccessory.CURLY_TUFT) {
            drawCurlyTuft(cx, cy, r, outline, hasHat = state.hat != FaceHat.NONE)
        }

        // Hat layer
        drawHat(state.hat, cx, cy, r, outline)

        // Bowtie & flower draw cleanly with generous clearance from mouths, glasses & ears
        when (state.accessory) {
            FaceAccessory.BOWTIE -> drawBowtie(cx, cy, r, outline)
            FaceAccessory.FLOWER -> drawHairFlower(cx, cy, r, outline)
            FaceAccessory.CURLY_TUFT, FaceAccessory.NONE -> Unit
        }
    }
}

/**
 * Compact, generously padded vector preview icon rendered inside each category cycling button.
 */
@Composable
fun SillyFaceCategoryIcon(
    category: SillyFaceCategory,
    state: SillyFaceState,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val s = size.minDimension
        val strokeW = (s * 0.045f).coerceIn(1.5.dp.toPx(), 3.2.dp.toPx())
        val outline = Stroke(
            width = strokeW,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        )
        when (category) {
            SillyFaceCategory.HAT -> {
                if (state.hat == FaceHat.NONE) {
                    drawNoItemSlash(cx, cy, s * 0.30f, outline)
                } else {
                    val hatR = when (state.hat) {
                        FaceHat.SUN_HAT -> s * 0.31f
                        FaceHat.BEANIE -> s * 0.35f
                        FaceHat.CROWN -> s * 0.38f
                        FaceHat.PARTY_HAT -> s * 0.36f
                        FaceHat.NONE -> s * 0.32f
                    }
                    val hatCy = when (state.hat) {
                        FaceHat.PARTY_HAT -> cy + hatR * 1.18f
                        FaceHat.CROWN -> cy + hatR * 1.10f
                        FaceHat.SUN_HAT -> cy + hatR * 0.92f
                        FaceHat.BEANIE -> cy + hatR * 1.06f
                        FaceHat.NONE -> cy
                    }
                    drawHat(state.hat, cx, hatCy, hatR, outline)
                }
            }
            SillyFaceCategory.EYES -> {
                val eyeR = when (state.eyes) {
                    FaceEyes.STAR_SHADES, FaceEyes.ROUND_GLASSES -> s * 0.37f
                    FaceEyes.HAPPY, FaceEyes.SLEEPY -> s * 0.50f
                }
                val eyeCy = cy + eyeR * 0.22f
                drawEyes(state.eyes, cx, eyeCy, eyeR, outline)
            }
            SillyFaceCategory.NOSE -> {
                val noseR = when (state.nose) {
                    FaceNose.CLOWN_RED -> s * 0.95f
                    FaceNose.BUTTON -> s * 1.35f
                    FaceNose.HEART -> s * 1.15f
                    FaceNose.TRIANGLE -> s * 1.18f
                }
                drawNose(state.nose, cx, cy - noseR * 0.08f, noseR, outline)
            }
            SillyFaceCategory.MOUTH -> {
                val mouthR = when (state.mouth) {
                    FaceMouth.SURPRISED_O -> s * 0.85f
                    FaceMouth.SLEEPY_YAWN -> s * 0.72f
                    FaceMouth.GOOFY_TONGUE -> s * 0.62f
                    FaceMouth.BIG_GRIN, FaceMouth.GIGGLE -> s * 0.68f
                }
                val mouthCy = when (state.mouth) {
                    FaceMouth.SURPRISED_O -> cy - mouthR * 0.49f
                    FaceMouth.SLEEPY_YAWN -> cy - mouthR * 0.50f
                    FaceMouth.GOOFY_TONGUE -> cy - mouthR * 0.56f
                    FaceMouth.BIG_GRIN, FaceMouth.GIGGLE -> cy - mouthR * 0.52f
                }
                drawMouth(state.mouth, cx, mouthCy, mouthR, outline)
            }
            SillyFaceCategory.ACCESSORY -> {
                when (state.accessory) {
                    FaceAccessory.NONE -> drawNoItemSlash(cx, cy, s * 0.30f, outline)
                    FaceAccessory.BOWTIE -> drawBowtie(cx, cy - s * 0.74f, s * 0.70f, outline)
                    FaceAccessory.FLOWER -> drawHairFlower(cx - s * 0.78f, cy + s * 0.66f, s * 1.0f, outline)
                    FaceAccessory.CURLY_TUFT -> drawCurlyTuft(cx, cy + s * 0.86f, s * 0.88f, outline, hasHat = false)
                }
            }
        }
    }
}

private fun DrawScope.drawNoItemSlash(cx: Float, cy: Float, radius: Float, outline: Stroke) {
    drawCircle(PaperWhite.copy(alpha = 0.85f), radius, Offset(cx, cy))
    drawCircle(InkNavy, radius, Offset(cx, cy), style = outline)
    val delta = radius * 0.66f
    drawLine(
        color = ToyCoral,
        start = Offset(cx - delta, cy + delta),
        end = Offset(cx + delta, cy - delta),
        strokeWidth = outline.width * 1.35f,
        cap = StrokeCap.Round,
    )
}

private fun DrawScope.drawHat(
    hat: FaceHat,
    cx: Float,
    cy: Float,
    r: Float,
    outline: Stroke,
) {
    when (hat) {
        FaceHat.PARTY_HAT -> {
            val cone = Path().apply {
                moveTo(cx - r * 0.58f, cy - r * 0.70f)
                lineTo(cx, cy - r * 1.62f)
                lineTo(cx + r * 0.58f, cy - r * 0.70f)
                close()
            }
            drawPath(cone, ToyBerry)
            // Bright stripe across the party cone
            val stripe = Path().apply {
                moveTo(cx - r * 0.40f, cy - r * 0.99f)
                lineTo(cx - r * 0.24f, cy - r * 1.24f)
                lineTo(cx + r * 0.24f, cy - r * 1.24f)
                lineTo(cx + r * 0.40f, cy - r * 0.99f)
                close()
            }
            drawPath(stripe, ToySun)
            drawPath(cone, InkNavy, style = outline)
            // Fluffy coral pom-pom
            val pomCenter = Offset(cx, cy - r * 1.64f)
            drawCircle(ToyCoral, r * 0.17f, pomCenter)
            drawCircle(InkNavy, r * 0.17f, pomCenter, style = outline)
            // Cute brim dots
            listOf(-0.34f, 0f, 0.34f).forEach { dx ->
                drawCircle(ToySun, r * 0.08f, Offset(cx + r * dx, cy - r * 0.77f))
            }
        }
        FaceHat.CROWN -> {
            val crown = Path().apply {
                moveTo(cx - r * 0.62f, cy - r * 0.72f)
                lineTo(cx - r * 0.72f, cy - r * 1.38f)
                lineTo(cx - r * 0.32f, cy - r * 1.04f)
                lineTo(cx, cy - r * 1.48f)
                lineTo(cx + r * 0.32f, cy - r * 1.04f)
                lineTo(cx + r * 0.72f, cy - r * 1.38f)
                lineTo(cx + r * 0.62f, cy - r * 0.72f)
                close()
            }
            drawPath(crown, ToySun)
            drawPath(crown, InkNavy, style = outline)
            // Crown gems
            drawCircle(ToyCoral, r * 0.095f, Offset(cx, cy - r * 0.92f))
            drawCircle(ToySky, r * 0.08f, Offset(cx - r * 0.38f, cy - r * 0.89f))
            drawCircle(ToyMeadow, r * 0.08f, Offset(cx + r * 0.38f, cy - r * 0.89f))
            // Tip balls
            listOf(
                Offset(cx - r * 0.72f, cy - r * 1.38f),
                Offset(cx, cy - r * 1.48f),
                Offset(cx + r * 0.72f, cy - r * 1.38f),
            ).forEach { tip ->
                drawCircle(ToySunDeep, r * 0.09f, tip)
                drawCircle(InkNavy, r * 0.09f, tip, style = outline)
            }
        }
        FaceHat.SUN_HAT -> {
            // Wide floppy straw brim
            drawOval(
                color = ToySun,
                topLeft = Offset(cx - r * 1.24f, cy - r * 0.98f),
                size = Size(r * 2.48f, r * 0.56f),
            )
            drawOval(
                color = InkNavy,
                topLeft = Offset(cx - r * 1.24f, cy - r * 0.98f),
                size = Size(r * 2.48f, r * 0.56f),
                style = outline,
            )
            // Dome crown sitting cleanly on the brim with crisp InkNavy outline
            val domeTop = Offset(cx - r * 0.66f, cy - r * 1.42f)
            val domeSize = Size(r * 1.32f, r * 0.70f)
            val domeCorner = CornerRadius(r * 0.36f, r * 0.36f)
            drawRoundRect(ToySun, domeTop, domeSize, domeCorner)
            drawRoundRect(InkNavy, domeTop, domeSize, domeCorner, style = outline)
            // Teal hatband ribbon framed neatly along the dome base
            val ribbonTop = Offset(cx - r * 0.65f, cy - r * 0.90f)
            val ribbonSize = Size(r * 1.30f, r * 0.19f)
            val ribbonCorner = CornerRadius(r * 0.09f, r * 0.09f)
            drawRoundRect(ToyTeal, ribbonTop, ribbonSize, ribbonCorner)
            drawRoundRect(InkNavy, ribbonTop, ribbonSize, ribbonCorner, style = outline)
        }
        FaceHat.BEANIE -> {
            // Rounded cozy knit dome
            val domeTop = Offset(cx - r * 0.82f, cy - r * 1.38f)
            val domeSize = Size(r * 1.64f, r * 0.88f)
            drawRoundRect(ToySky, domeTop, domeSize, CornerRadius(r * 0.78f, r * 0.78f))
            drawRoundRect(InkNavy, domeTop, domeSize, CornerRadius(r * 0.78f, r * 0.78f), style = outline)
            // Striped cuff
            val cuffTop = Offset(cx - r * 0.88f, cy - r * 0.86f)
            val cuffSize = Size(r * 1.76f, r * 0.30f)
            drawRoundRect(ToySkyDeep, cuffTop, cuffSize, CornerRadius(r * 0.16f, r * 0.16f))
            drawRoundRect(InkNavy, cuffTop, cuffSize, CornerRadius(r * 0.16f, r * 0.16f), style = outline)
            // Vertical rib seams
            for (i in -3..3) {
                val x = cx + i * r * 0.20f
                drawLine(
                    color = InkNavy.copy(alpha = 0.45f),
                    start = Offset(x, cuffTop.y + r * 0.05f),
                    end = Offset(x, cuffTop.y + cuffSize.height - r * 0.05f),
                    strokeWidth = outline.width * 0.55f,
                    cap = StrokeCap.Round,
                )
            }
            // Fluffy yellow pom-pom
            val pom = Offset(cx, cy - r * 1.50f)
            drawCircle(ToySun, r * 0.20f, pom)
            drawCircle(InkNavy, r * 0.20f, pom, style = outline)
        }
        FaceHat.NONE -> Unit
    }
}

private fun DrawScope.drawEyes(
    eyes: FaceEyes,
    cx: Float,
    cy: Float,
    r: Float,
    outline: Stroke,
) {
    val eyeY = cy - r * 0.22f
    val dx = r * 0.36f
    when (eyes) {
        FaceEyes.HAPPY -> {
            listOf(-dx, dx).forEach { offsetX ->
                val center = Offset(cx + offsetX, eyeY)
                drawCircle(PaperWhite, r * 0.20f, center)
                drawCircle(InkNavy, r * 0.20f, center, style = outline)
                drawCircle(InkNavy, r * 0.11f, center)
                drawCircle(PaperWhite, r * 0.045f, center + Offset(-r * 0.04f, -r * 0.04f))
            }
        }
        FaceEyes.STAR_SHADES -> {
            drawLine(
                color = InkNavy,
                start = Offset(cx - dx, eyeY),
                end = Offset(cx + dx, eyeY),
                strokeWidth = outline.width * 1.35f,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = InkNavy,
                start = Offset(cx - r * 0.88f, eyeY - r * 0.06f),
                end = Offset(cx - dx, eyeY),
                strokeWidth = outline.width,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = InkNavy,
                start = Offset(cx + dx, eyeY),
                end = Offset(cx + r * 0.88f, eyeY - r * 0.06f),
                strokeWidth = outline.width,
                cap = StrokeCap.Round,
            )
            listOf(-dx, dx).forEach { offsetX ->
                drawFivePointStar(
                    center = Offset(cx + offsetX, eyeY),
                    outerRadius = r * 0.31f,
                    innerRadius = r * 0.165f,
                    fill = ToyTangerine,
                    outline = outline,
                )
                drawFivePointStar(
                    center = Offset(cx + offsetX, eyeY),
                    outerRadius = r * 0.20f,
                    innerRadius = r * 0.105f,
                    fill = InkNavy.copy(alpha = 0.88f),
                    outline = null,
                )
                drawCircle(
                    PaperWhite.copy(alpha = 0.72f),
                    r * 0.052f,
                    Offset(cx + offsetX - r * 0.07f, eyeY - r * 0.07f),
                )
            }
        }
        FaceEyes.ROUND_GLASSES -> {
            // Side stems & bridge with subtle InkNavy backing
            drawLine(
                color = InkNavy,
                start = Offset(cx - r * 0.88f, eyeY - r * 0.06f),
                end = Offset(cx - dx - r * 0.25f, eyeY),
                strokeWidth = outline.width * 1.55f,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = ToyCoralDeep,
                start = Offset(cx - r * 0.88f, eyeY - r * 0.06f),
                end = Offset(cx - dx - r * 0.25f, eyeY),
                strokeWidth = outline.width * 0.9f,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = InkNavy,
                start = Offset(cx + dx + r * 0.25f, eyeY),
                end = Offset(cx + r * 0.88f, eyeY - r * 0.06f),
                strokeWidth = outline.width * 1.55f,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = ToyCoralDeep,
                start = Offset(cx + dx + r * 0.25f, eyeY),
                end = Offset(cx + r * 0.88f, eyeY - r * 0.06f),
                strokeWidth = outline.width * 0.9f,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = InkNavy,
                start = Offset(cx - dx + r * 0.24f, eyeY),
                end = Offset(cx + dx - r * 0.24f, eyeY),
                strokeWidth = outline.width * 1.65f,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = ToyCoralDeep,
                start = Offset(cx - dx + r * 0.24f, eyeY),
                end = Offset(cx + dx - r * 0.24f, eyeY),
                strokeWidth = outline.width * 0.95f,
                cap = StrokeCap.Round,
            )
            listOf(-dx, dx).forEach { offsetX ->
                val center = Offset(cx + offsetX, eyeY)
                drawCircle(PaperWhite, r * 0.27f, center)
                drawCircle(ToySky.copy(alpha = 0.24f), r * 0.27f, center)
                drawCircle(InkNavy, r * 0.11f, center)
                drawCircle(PaperWhite, r * 0.042f, center + Offset(-r * 0.035f, -r * 0.035f))
                drawCircle(InkNavy, r * 0.27f, center, style = Stroke(outline.width * 1.65f))
                drawCircle(ToyCoralDeep, r * 0.27f, center, style = Stroke(outline.width * 1.05f))
            }
        }
        FaceEyes.SLEEPY -> {
            listOf(-dx, dx).forEach { offsetX ->
                val p0x = cx + offsetX - r * 0.19f
                val p2x = cx + offsetX + r * 0.19f
                val p1x = cx + offsetX
                val p1y = eyeY + r * 0.16f
                val lid = Path().apply {
                    moveTo(p0x, eyeY)
                    quadraticTo(p1x, p1y, p2x, eyeY)
                }
                drawPath(lid, InkNavy, style = outline)
                // Anchor eyelashes strictly on the quadratic Bezier curve B(t)
                listOf(0.28f, 0.50f, 0.72f).forEach { t ->
                    val inv = 1f - t
                    val bx = inv * inv * p0x + 2f * inv * t * p1x + t * t * p2x
                    val by = inv * inv * eyeY + 2f * inv * t * p1y + t * t * eyeY
                    val spread = (t - 0.5f) * r * 0.22f
                    drawLine(
                        color = InkNavy,
                        start = Offset(bx, by),
                        end = Offset(bx + spread, by + r * 0.10f),
                        strokeWidth = outline.width * 0.72f,
                        cap = StrokeCap.Round,
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawNose(
    nose: FaceNose,
    cx: Float,
    cy: Float,
    r: Float,
    outline: Stroke,
) {
    val ny = cy + r * 0.08f
    when (nose) {
        FaceNose.BUTTON -> {
            drawCircle(ToyOrange, r * 0.12f, Offset(cx, ny))
            drawCircle(InkNavy, r * 0.12f, Offset(cx, ny), style = outline)
            drawCircle(PaperWhite.copy(alpha = 0.65f), r * 0.035f, Offset(cx - r * 0.04f, ny - r * 0.04f))
        }
        FaceNose.CLOWN_RED -> {
            drawCircle(ToyCoral, r * 0.20f, Offset(cx, ny))
            drawCircle(InkNavy, r * 0.20f, Offset(cx, ny), style = outline)
            drawCircle(PaperWhite.copy(alpha = 0.75f), r * 0.062f, Offset(cx - r * 0.065f, ny - r * 0.065f))
        }
        FaceNose.HEART -> {
            val s = r * 0.17f
            val heart = Path().apply {
                moveTo(cx, ny + s * 0.92f)
                cubicTo(cx - s * 1.45f, ny + s * 0.08f, cx - s * 1.05f, ny - s * 1.15f, cx, ny - s * 0.35f)
                cubicTo(cx + s * 1.05f, ny - s * 1.15f, cx + s * 1.45f, ny + s * 0.08f, cx, ny + s * 0.92f)
                close()
            }
            drawPath(heart, ToyPink)
            drawPath(heart, InkNavy, style = outline)
        }
        FaceNose.TRIANGLE -> {
            val tri = Path().apply {
                moveTo(cx, ny - r * 0.16f)
                lineTo(cx + r * 0.18f, ny + r * 0.12f)
                lineTo(cx - r * 0.18f, ny + r * 0.12f)
                close()
            }
            drawPath(tri, ToyMeadow)
            drawPath(tri, InkNavy, style = outline)
        }
    }
}

private fun DrawScope.drawMouth(
    mouth: FaceMouth,
    cx: Float,
    cy: Float,
    r: Float,
    outline: Stroke,
) {
    // Raised slightly so even GOOFY_TONGUE clears the bowtie with generous room
    val my = cy + r * 0.38f
    when (mouth) {
        FaceMouth.BIG_GRIN -> {
            val smile = Path().apply {
                moveTo(cx - r * 0.42f, my - r * 0.08f)
                quadraticTo(cx, my + r * 0.46f, cx + r * 0.42f, my - r * 0.08f)
                close()
            }
            drawPath(smile, MouthInterior)
            val teeth = Path().apply {
                moveTo(cx - r * 0.35f, my - r * 0.06f)
                lineTo(cx + r * 0.35f, my - r * 0.06f)
                lineTo(cx + r * 0.25f, my + r * 0.08f)
                lineTo(cx - r * 0.25f, my + r * 0.08f)
                close()
            }
            drawPath(teeth, PaperWhite)
            drawPath(smile, InkNavy, style = outline)
        }
        FaceMouth.SURPRISED_O -> {
            drawOval(
                color = MouthInterior,
                topLeft = Offset(cx - r * 0.17f, my - r * 0.05f),
                size = Size(r * 0.34f, r * 0.36f),
            )
            drawOval(
                color = InkNavy,
                topLeft = Offset(cx - r * 0.17f, my - r * 0.05f),
                size = Size(r * 0.34f, r * 0.36f),
                style = outline,
            )
        }
        FaceMouth.GOOFY_TONGUE -> {
            val p0x = cx - r * 0.36f
            val p2x = cx + r * 0.36f
            val p0y = my - r * 0.04f
            val p1y = my + r * 0.28f
            val smile = Path().apply {
                moveTo(p0x, p0y)
                quadraticTo(cx, p1y, p2x, p0y)
            }
            // Start tongue anchors directly on the smile Bezier curve so zero pink bleeds above
            fun smileY(t: Float): Float {
                val inv = 1f - t
                return inv * inv * p0y + 2f * inv * t * p1y + t * t * p0y
            }
            val tL = 0.34f
            val tR = 0.68f
            val lx = p0x + (p2x - p0x) * tL
            val rx = p0x + (p2x - p0x) * tR
            val ly = smileY(tL)
            val ry = smileY(tR)
            val tongue = Path().apply {
                moveTo(lx, ly)
                lineTo(lx + r * 0.01f, my + r * 0.28f)
                cubicTo(lx + r * 0.02f, my + r * 0.42f, rx + r * 0.02f, my + r * 0.42f, rx + r * 0.01f, my + r * 0.26f)
                lineTo(rx, ry)
                close()
            }
            drawPath(tongue, TonguePink)
            drawPath(tongue, InkNavy, style = outline)
            drawLine(
                color = InkNavy.copy(alpha = 0.55f),
                start = Offset((lx + rx) / 2f, my + r * 0.14f),
                end = Offset((lx + rx) / 2f + r * 0.01f, my + r * 0.31f),
                strokeWidth = outline.width * 0.6f,
                cap = StrokeCap.Round,
            )
            drawPath(smile, InkNavy, style = outline)
        }
        FaceMouth.GIGGLE -> {
            val openMouth = Path().apply {
                moveTo(cx - r * 0.38f, my - r * 0.04f)
                quadraticTo(cx, my + r * 0.42f, cx + r * 0.38f, my - r * 0.04f)
                quadraticTo(cx, my + r * 0.06f, cx - r * 0.38f, my - r * 0.04f)
                close()
            }
            drawPath(openMouth, MouthInterior)
            drawOval(
                color = TonguePink,
                topLeft = Offset(cx - r * 0.18f, my + r * 0.09f),
                size = Size(r * 0.36f, r * 0.17f),
            )
            drawPath(openMouth, InkNavy, style = outline)
        }
        FaceMouth.SLEEPY_YAWN -> {
            drawOval(
                color = MouthInterior,
                topLeft = Offset(cx - r * 0.23f, my - r * 0.02f),
                size = Size(r * 0.46f, r * 0.32f),
            )
            drawOval(
                color = TonguePink.copy(alpha = 0.9f),
                topLeft = Offset(cx - r * 0.13f, my + r * 0.14f),
                size = Size(r * 0.26f, r * 0.13f),
            )
            drawOval(
                color = InkNavy,
                topLeft = Offset(cx - r * 0.23f, my - r * 0.02f),
                size = Size(r * 0.46f, r * 0.32f),
                style = outline,
            )
        }
    }
}

private fun DrawScope.drawBowtie(cx: Float, cy: Float, r: Float, outline: Stroke) {
    // Lowered cleanly below chin/mouth so GOOFY_TONGUE never touches it
    val by = cy + r * 1.06f
    val leftWing = Path().apply {
        moveTo(cx, by)
        lineTo(cx - r * 0.44f, by - r * 0.19f)
        lineTo(cx - r * 0.44f, by + r * 0.19f)
        close()
    }
    val rightWing = Path().apply {
        moveTo(cx, by)
        lineTo(cx + r * 0.44f, by - r * 0.19f)
        lineTo(cx + r * 0.44f, by + r * 0.19f)
        close()
    }
    drawPath(leftWing, ToyCoral)
    drawPath(rightWing, ToyCoral)
    drawPath(leftWing, InkNavy, style = outline)
    drawPath(rightWing, InkNavy, style = outline)
    drawCircle(ToySun, r * 0.13f, Offset(cx, by))
    drawCircle(InkNavy, r * 0.13f, Offset(cx, by), style = outline)
}

private fun DrawScope.drawHairFlower(cx: Float, cy: Float, r: Float, outline: Stroke) {
    // Positioned cheerfully near the upper-right temple clear of ears and glasses
    val fx = cx + r * 0.78f
    val fy = cy - r * 0.66f
    val petalDist = r * 0.14f
    val petalR = r * 0.105f
    for (i in 0 until 5) {
        val angle = -PI / 2.0 + i * (2.0 * PI / 5.0)
        val pCenter = Offset(
            fx + (cos(angle) * petalDist).toFloat(),
            fy + (sin(angle) * petalDist).toFloat(),
        )
        drawCircle(ToyPink, petalR, pCenter)
        drawCircle(InkNavy, petalR, pCenter, style = outline)
    }
    drawCircle(ToySun, r * 0.095f, Offset(fx, fy))
    drawCircle(InkNavy, r * 0.095f, Offset(fx, fy), style = outline)
}

private fun DrawScope.drawCurlyTuft(
    cx: Float,
    cy: Float,
    r: Float,
    outline: Stroke,
    hasHat: Boolean,
) {
    val curlColor = Color(0xFF7A4426)
    if (hasHat) {
        // Cheerful curly side tufts peeking clearly outside temples under every hat style
        listOf(-1f, 1f).forEach { dir ->
            val sideX = cx + dir * r * 0.78f
            val sideY = cy - r * 0.36f
            listOf(
                Offset(sideX, sideY - r * 0.08f) to r * 0.16f,
                Offset(sideX + dir * r * 0.10f, sideY + r * 0.06f) to r * 0.14f,
            ).forEach { (center, rad) ->
                drawCircle(curlColor, rad, center)
                drawCircle(InkNavy, rad, center, style = outline)
            }
        }
    } else {
        val yOffset = -r * 0.94f
        rotate(degrees = -10f, pivot = Offset(cx, cy + yOffset)) {
            val loops = listOf(
                Offset(cx - r * 0.24f, cy + yOffset) to r * 0.18f,
                Offset(cx, cy + yOffset - r * 0.10f) to r * 0.21f,
                Offset(cx + r * 0.24f, cy + yOffset) to r * 0.17f,
            )
            loops.forEach { (center, rad) ->
                drawCircle(curlColor, rad, center)
                drawCircle(InkNavy, rad, center, style = outline)
            }
        }
    }
}

private fun DrawScope.drawFivePointStar(
    center: Offset,
    outerRadius: Float,
    innerRadius: Float,
    fill: Color,
    outline: Stroke?,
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
    if (outline != null) {
        drawPath(path, InkNavy, style = outline)
    }
}
