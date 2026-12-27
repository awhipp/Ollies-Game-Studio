package com.example.gamelets.busyboard

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.example.ui.theme.InkNavy
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.ToyBerry
import com.example.ui.theme.ToyCoral
import com.example.ui.theme.ToyCoralDeep
import com.example.ui.theme.ToyHoney
import com.example.ui.theme.ToyMeadow
import com.example.ui.theme.ToyOrange
import com.example.ui.theme.ToySky
import com.example.ui.theme.ToySkyDeep
import com.example.ui.theme.ToySun
import com.example.ui.theme.ToySunDeep
import com.example.ui.theme.ToyTeal
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal const val ZIPPER_LEFT_FRAC = 0.10f
internal const val ZIPPER_RIGHT_FRAC = 0.90f
internal const val LATCH_BOLT_W_FRAC = 0.44f
internal const val LATCH_BOLT_MIN_X_FRAC = 0.10f
internal const val LATCH_BOLT_MAX_X_FRAC = 0.46f

private val WoodGrainDay = Color(0xFFE7CA94)
private val NightStarGlow = Color(0xFFFFEE96)
private val MetalLight = Color(0xFFDDE5EC)
private val MetalMid = Color(0xFF9FB0BE)
private val BrassRim = Color(0xFFE2A832)
private val BrassDeep = Color(0xFF9F6D10)
private val BoltWood = Color(0xFFC58C52)
private val BoltWoodDeep = Color(0xFF8C5B2E)

private val NIGHT_STARS: List<Pair<Float, Float>> = listOf(
    0.04f to 0.03f, 0.22f to 0.025f, 0.42f to 0.03f, 0.61f to 0.025f,
    0.80f to 0.03f, 0.96f to 0.03f, 0.02f to 0.28f, 0.98f to 0.30f,
    0.02f to 0.50f, 0.335f to 0.50f, 0.665f to 0.50f, 0.98f to 0.50f,
    0.02f to 0.74f, 0.98f to 0.72f, 0.16f to 0.975f, 0.49f to 0.975f,
    0.84f to 0.975f,
)

private val NIGHT_FIREFLIES: List<Triple<Float, Float, Float>> = listOf(
    Triple(0.02f, 0.16f, 0.0f),
    Triple(0.50f, 0.03f, 1.7f),
    Triple(0.98f, 0.42f, 3.1f),
    Triple(0.335f, 0.97f, 4.4f),
    Triple(0.665f, 0.50f, 5.2f),
)

/**
 * Hub badge illustration showing a mini wooden Montessori board with a rocker
 * switch, colorful toothed gear, and bouncing coral dome button.
 */
@Composable
fun BusyBoardBadgeIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val s = size.minDimension
        val ox = (size.width - s) / 2f
        val oy = (size.height - s) / 2f
        val pad = s * 0.08f
        val outline = Stroke(
            width = (s * 0.042f).coerceIn(1.5.dp.toPx(), 3.2.dp.toPx()),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        )

        // Mini wood board frame
        val boardSize = Size(s - pad * 2f, s - pad * 2f)
        val boardTopLeft = Offset(ox + pad, oy + pad)
        drawRoundRect(ToyHoney, boardTopLeft, boardSize, CornerRadius(s * 0.16f, s * 0.16f))
        drawRoundRect(InkNavy, boardTopLeft, boardSize, CornerRadius(s * 0.16f, s * 0.16f), style = outline)

        // Tiny rocker switch (top-left) with center seam
        val swPos = Offset(ox + s * 0.19f, oy + s * 0.19f)
        val swSize = Size(s * 0.24f, s * 0.34f)
        val swCorner = CornerRadius(s * 0.05f, s * 0.05f)
        val swPath = Path().apply { addRoundRect(RoundRect(Rect(swPos, swSize), swCorner)) }
        drawPath(swPath, PaperWhite)
        clipPath(swPath) {
            drawRect(ToySun, swPos, Size(swSize.width, swSize.height * 0.50f))
        }
        drawLine(
            InkNavy,
            Offset(swPos.x, swPos.y + swSize.height * 0.50f),
            Offset(swPos.x + swSize.width, swPos.y + swSize.height * 0.50f),
            strokeWidth = outline.width * 0.85f,
        )
        drawPath(swPath, InkNavy, style = outline)

        // Colorful gear (right)
        drawToothedGear(
            center = Offset(ox + s * 0.68f, oy + s * 0.42f),
            outerR = s * 0.20f,
            innerR = s * 0.14f,
            holeR = s * 0.06f,
            teeth = 8,
            angleDeg = 12f,
            fill = ToySky,
            outline = outline,
        )

        // Little coral button (bottom-left)
        val btn = Offset(ox + s * 0.32f, oy + s * 0.72f)
        drawCircle(ToyCoral, s * 0.135f, btn)
        drawCircle(InkNavy, s * 0.135f, btn, style = outline)
    }
}

/**
 * Full-board Montessori background texture: warm sunny birch wood with subtle
 * grain lines by day, or cozy starry twilight sky with twinkling stars and
 * glowing fireflies peaking around the borders/gutters when the light is off.
 */
@Composable
fun BusyBoardBackdropCanvas(
    lightOn: Boolean,
    simTimeSec: Float,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (lightOn) {
            // Subtle warm birch grain stripes
            val stripeCount = 9
            val spacing = h / stripeCount
            val slant = 3.dp.toPx()
            for (i in 0 until stripeCount) {
                val y = i * spacing + spacing * 0.45f
                drawLine(
                    color = WoodGrainDay.copy(alpha = 0.42f),
                    start = Offset(0f, y),
                    end = Offset(w, y + if (i % 2 == 0) slant else -slant),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
        } else {
            // Twinkling stars tucked along borders and tile gutters
            NIGHT_STARS.forEachIndexed { idx, (fx, fy) ->
                val twinkle = 0.45f + 0.55f * (0.5f + 0.5f * sin(simTimeSec * (2.2f + idx * 0.27f) + idx))
                val r = (2.6.dp.toPx() + (idx % 3) * 1.1.dp.toPx()) * (0.75f + 0.32f * twinkle)
                drawCircle(NightStarGlow.copy(alpha = twinkle), r, Offset(w * fx, h * fy))
            }
            // Gently drifting fireflies
            NIGHT_FIREFLIES.forEach { (fx, fy, phase) ->
                val ox = w * fx + sin(simTimeSec * 1.1f + phase) * 8.dp.toPx()
                val oy = h * fy + cos(simTimeSec * 1.4f + phase) * 6.dp.toPx()
                val pulse = 0.5f + 0.5f * sin(simTimeSec * 3.0f + phase)
                drawCircle(ToySun.copy(alpha = 0.26f + 0.22f * pulse), 13.dp.toPx(), Offset(ox, oy))
                drawCircle(NightStarGlow, 3.8.dp.toPx(), Offset(ox, oy))
            }
        }

        // Brass mounting screws inset cleanly inside the rounded board frame
        val inset = 21.dp.toPx()
        val screwR = 4.5.dp.toPx()
        listOf(
            Offset(inset, inset),
            Offset(w - inset, inset),
            Offset(inset, h - inset),
            Offset(w - inset, h - inset),
        ).forEach { sc ->
            drawCircle(BrassRim, screwR, sc)
            drawCircle(InkNavy, screwR, sc, style = Stroke(1.5.dp.toPx()))
            drawLine(
                InkNavy,
                sc + Offset(-screwR * 0.55f, -screwR * 0.55f),
                sc + Offset(screwR * 0.55f, screwR * 0.55f),
                strokeWidth = 1.4.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
    }
}

/**
 * Gadget 1: Classic chunky wall rocker light switch with glowing sun / crescent moon indicator.
 */
@Composable
fun LightSwitchGadgetCanvas(
    lightOn: Boolean,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val u = size.minDimension * 0.42f
        val outline = Stroke((u * 0.055f).coerceIn(2.dp.toPx(), 4.5.dp.toPx()), cap = StrokeCap.Round, join = StrokeJoin.Round)

        // Glowing sun bulb / true crescent moon cutout indicator
        val indicatorCenter = Offset(cx - u * 0.62f, cy)
        val moonR = u * 0.29f
        if (lightOn) {
            drawCircle(ToySun.copy(alpha = 0.40f), u * 0.56f, indicatorCenter)
            for (i in 0 until 8) {
                val a = i * PI / 4.0
                drawLine(
                    ToyOrange,
                    indicatorCenter + Offset((cos(a) * u * 0.34f).toFloat(), (sin(a) * u * 0.34f).toFloat()),
                    indicatorCenter + Offset((cos(a) * u * 0.49f).toFloat(), (sin(a) * u * 0.49f).toFloat()),
                    strokeWidth = outline.width * 1.1f,
                    cap = StrokeCap.Round,
                )
            }
            drawCircle(ToySun, moonR, indicatorCenter)
            drawCircle(InkNavy, moonR, indicatorCenter, style = outline)
        } else {
            drawCircle(ToyHoney.copy(alpha = 0.28f), u * 0.50f, indicatorCenter)
            val outerMoon = Path().apply {
                addOval(Rect(center = indicatorCenter, radius = moonR))
            }
            val cutout = Path().apply {
                addOval(
                    Rect(
                        center = indicatorCenter + Offset(moonR * 0.46f, -moonR * 0.28f),
                        radius = moonR * 0.78f,
                    ),
                )
            }
            val crescent = Path.combine(PathOperation.Difference, outerMoon, cutout)
            drawPath(crescent, ToySun)
            drawPath(crescent, InkNavy, style = outline)
        }

        // Cream switch wall plate
        val plateW = u * 0.96f
        val plateH = u * 1.48f
        val plateLeft = cx + u * 0.02f
        val plateTop = cy - plateH / 2f
        drawRoundRect(
            PaperWhite,
            Offset(plateLeft, plateTop),
            Size(plateW, plateH),
            CornerRadius(u * 0.18f, u * 0.18f),
        )
        drawRoundRect(
            InkNavy,
            Offset(plateLeft, plateTop),
            Size(plateW, plateH),
            CornerRadius(u * 0.18f, u * 0.18f),
            style = outline,
        )

        // Inner rocker slot + raised toggle clipped cleanly to outer rocker path
        val rockerW = plateW * 0.56f
        val rockerH = plateH * 0.62f
        val rockerLeft = plateLeft + (plateW - rockerW) / 2f
        val rockerTop = plateTop + (plateH - rockerH) / 2f
        val rockerCorner = CornerRadius(u * 0.10f, u * 0.10f)
        val rockerPath = Path().apply {
            addRoundRect(RoundRect(Rect(Offset(rockerLeft, rockerTop), Size(rockerW, rockerH)), rockerCorner))
        }
        drawPath(rockerPath, MetalLight)
        val halfH = rockerH * 0.50f
        clipPath(rockerPath) {
            drawRect(
                color = if (lightOn) ToySun else ToySkyDeep,
                topLeft = Offset(rockerLeft, if (lightOn) rockerTop else rockerTop + halfH),
                size = Size(rockerW, halfH),
            )
        }
        drawLine(
            InkNavy,
            Offset(rockerLeft, rockerTop + halfH),
            Offset(rockerLeft + rockerW, rockerTop + halfH),
            strokeWidth = outline.width,
        )
        drawPath(rockerPath, InkNavy, style = outline)
    }
}

/**
 * Gadget 2: Brass doorbell bezel with crisp, unclipped animated chime waves.
 */
@Composable
fun DoorbellGadgetCanvas(
    glowFraction: Float,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension * 0.31f
        val outline = Stroke((r * 0.072f).coerceIn(2.dp.toPx(), 4.5.dp.toPx()), cap = StrokeCap.Round, join = StrokeJoin.Round)

        // High-contrast chime rings constrained cleanly inside canvas bounds (max <= 0.455 * minDim)
        val g = glowFraction.coerceIn(0f, 1f)
        if (g > 0.02f) {
            listOf(1.14f, 1.32f).forEachIndexed { idx, mult ->
                val waveAlpha = g * (if (idx == 0) 0.92f else 0.65f)
                val ringR = r * (mult + (1f - g) * 0.14f)
                drawCircle(
                    color = InkNavy.copy(alpha = waveAlpha * 0.55f),
                    radius = ringR,
                    center = Offset(cx, cy),
                    style = Stroke(width = 7.dp.toPx()),
                )
                drawCircle(
                    color = ToyOrange.copy(alpha = waveAlpha),
                    radius = ringR,
                    center = Offset(cx, cy),
                    style = Stroke(width = 4.dp.toPx()),
                )
            }
        }

        // Brass mounting housing with outlined shadow ledge
        val housingW = r * 1.62f
        val housingH = r * 1.98f
        val housingCorner = CornerRadius(r * 0.48f, r * 0.48f)
        val shadowTopLeft = Offset(cx - housingW / 2f, cy - housingH / 2f + 4.dp.toPx())
        drawRoundRect(BrassDeep, shadowTopLeft, Size(housingW, housingH), housingCorner)
        drawRoundRect(InkNavy, shadowTopLeft, Size(housingW, housingH), housingCorner, style = outline)
        drawRoundRect(BrassRim, Offset(cx - housingW / 2f, cy - housingH / 2f), Size(housingW, housingH), housingCorner)
        drawRoundRect(InkNavy, Offset(cx - housingW / 2f, cy - housingH / 2f), Size(housingW, housingH), housingCorner, style = outline)

        // Glowing coral/sun push button
        val btnR = r * (0.58f - g * 0.04f)
        drawCircle(InkNavy, btnR + 3.dp.toPx(), Offset(cx, cy))
        drawCircle(if (g > 0.15f) ToySun else ToyCoral, btnR, Offset(cx, cy))
        drawCircle(PaperWhite.copy(alpha = 0.45f), btnR * 0.30f, Offset(cx - btnR * 0.28f, cy - btnR * 0.28f))
        drawCircle(InkNavy, btnR, Offset(cx, cy), style = outline)

        // Little bell icon etched inside the button
        val bellPath = Path().apply {
            moveTo(cx - btnR * 0.32f, cy + btnR * 0.18f)
            lineTo(cx + btnR * 0.32f, cy + btnR * 0.18f)
            lineTo(cx + btnR * 0.22f, cy - btnR * 0.12f)
            quadraticTo(cx, cy - btnR * 0.38f, cx - btnR * 0.22f, cy - btnR * 0.12f)
            close()
        }
        drawPath(bellPath, if (g > 0.15f) InkNavy else PaperWhite)
        drawCircle(if (g > 0.15f) InkNavy else PaperWhite, btnR * 0.09f, Offset(cx, cy + btnR * 0.28f))
    }
}

/**
 * Gadget 3: Three mathematically meshed toothed gears (G1 12T -> G2 8T -> G3 10T)
 * positioned at exact pitch-circle distances with tooth-in-valley phase alignment.
 */
@Composable
fun GearsGadgetCanvas(
    gearAngleDeg: Float,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val u = size.minDimension * 0.36f
        val outline = Stroke((u * 0.058f).coerceIn(2.dp.toPx(), 4.dp.toPx()), cap = StrokeCap.Round, join = StrokeJoin.Round)

        // Shared pitch module m = 0.088u -> rp1=0.528, rp2=0.352, rp3=0.440
        val d12 = 0.880f * u
        val d23 = 0.792f * u
        val theta12 = -32.0
        val theta23 = 58.0

        val c1 = Offset(cx - u * 0.55f, cy + u * 0.08f)
        val c2 = c1 + Offset(
            (cos(theta12 * PI / 180.0) * d12).toFloat(),
            (sin(theta12 * PI / 180.0) * d12).toFloat(),
        )
        val c3 = c2 + Offset(
            (cos(theta23 * PI / 180.0) * d23).toFloat(),
            (sin(theta23 * PI / 180.0) * d23).toFloat(),
        )

        // Phase offsets align tooth centers (0.5 * step) straight into opposing valleys (0.0 * step)
        val phi1 = theta12.toFloat() // -32°
        val phi2 = 125.5f // theta12 + 180° - (360° / 8 / 2)
        val phi3 = (theta23 + 180.0).toFloat() // 238° (G2 tooth aligns directly at 58° -> G3 valley at 238°)

        drawToothedGear(c1, u * 0.588f, u * 0.460f, u * 0.16f, 12, gearAngleDeg + phi1, ToyCoral, outline)
        drawToothedGear(c2, u * 0.412f, u * 0.284f, u * 0.11f, 8, -gearAngleDeg * 1.5f + phi2, ToySky, outline)
        drawToothedGear(c3, u * 0.500f, u * 0.372f, u * 0.13f, 10, gearAngleDeg * 1.2f + phi3, ToySun, outline)
    }
}

/**
 * Gadget 4: Coiled metallic zigzag spring holding a wobbling berry dome button.
 */
@Composable
fun SpringButtonGadgetCanvas(
    springEnergy: Float,
    springPhase: Float,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val h = size.height
        val u = size.minDimension * 0.40f
        val outline = Stroke((u * 0.06f).coerceIn(2.dp.toPx(), 4.5.dp.toPx()), cap = StrokeCap.Round, join = StrokeJoin.Round)

        val wobbleX = sin(springPhase) * springEnergy * u * 0.28f
        val squashY = cos(springPhase * 2f) * springEnergy * u * 0.14f
        val baseY = h * 0.86f
        val domeR = u * 0.42f
        val headCenter = Offset(cx + wobbleX, h * 0.35f + squashY)
        val attachY = headCenter.y + domeR * 0.86f
        val baseTopY = baseY - u * 0.08f

        // Zigzag spring coil drawn behind both base disc and dome for clean attachments
        val coils = 4
        val springPath = Path().apply {
            moveTo(cx, baseTopY)
            for (i in 1..coils) {
                val frac = i.toFloat() / (coils + 1)
                val sx = cx + wobbleX * frac + (if (i % 2 == 0) u * 0.26f else -u * 0.26f)
                val sy = baseTopY + (attachY - baseTopY) * frac
                lineTo(sx, sy)
            }
            lineTo(headCenter.x, attachY)
        }
        drawPath(springPath, InkNavy, style = Stroke(outline.width * 3.0f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(springPath, MetalLight, style = Stroke(outline.width * 1.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))

        // Base mounting disc drawn on top of coil bottom end
        drawRoundRect(
            MetalMid,
            Offset(cx - u * 0.56f, baseY - u * 0.14f),
            Size(u * 1.12f, u * 0.20f),
            CornerRadius(u * 0.10f, u * 0.10f),
        )
        drawRoundRect(
            InkNavy,
            Offset(cx - u * 0.56f, baseY - u * 0.14f),
            Size(u * 1.12f, u * 0.20f),
            CornerRadius(u * 0.10f, u * 0.10f),
            style = outline,
        )

        // Glossy berry bouncy dome
        drawCircle(ToyBerry, domeR, headCenter)
        drawCircle(PaperWhite.copy(alpha = 0.42f), domeR * 0.30f, headCenter + Offset(-domeR * 0.28f, -domeR * 0.28f))
        drawCircle(InkNavy, domeR, headCenter, style = outline)
    }
}

/**
 * Gadget 5: Horizontal zipper pull revealing bright rainbow stripes and outlined dots underneath.
 */
@Composable
fun ZipperGadgetCanvas(
    progress: Float,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cy = h / 2f
        val leftX = w * ZIPPER_LEFT_FRAC
        val rightX = w * ZIPPER_RIGHT_FRAC
        val trackW = rightX - leftX
        val p = progress.coerceIn(0f, 1f)
        val pullX = leftX + trackW * p
        val outline = Stroke((size.minDimension * 0.032f).coerceIn(2.dp.toPx(), 4.dp.toPx()), cap = StrokeCap.Round, join = StrokeJoin.Round)

        // Bright hidden rainbow & dot pocket revealed behind the zipper pull
        val pocketH = h * 0.62f
        val pocketTop = cy - pocketH / 2f
        val pocketPath = Path().apply {
            addRoundRect(
                RoundRect(
                    left = leftX,
                    top = pocketTop,
                    right = rightX,
                    bottom = pocketTop + pocketH,
                    cornerRadius = CornerRadius(pocketH * 0.3f, pocketH * 0.3f),
                ),
            )
        }
        drawPath(pocketPath, ToyTeal)
        clipPath(pocketPath) {
            val stripeColors = listOf(ToyCoral, ToyOrange, ToySun, ToyMeadow, ToySky, ToyBerry)
            val sw = trackW / stripeColors.size
            stripeColors.forEachIndexed { idx, color ->
                drawRect(color, Offset(leftX + idx * sw, pocketTop), Size(sw + 1f, pocketH))
            }
            // High-contrast outlined polka dots visible on every stripe color (including yellow)
            for (i in 0..4) {
                val dotCenter = Offset(leftX + trackW * (0.12f + i * 0.19f), cy)
                drawCircle(PaperWhite, 6.dp.toPx(), dotCenter)
                drawCircle(InkNavy, 6.dp.toPx(), dotCenter, style = Stroke(2.dp.toPx()))
            }

            // Closed fabric flap covers everything to the right of pullX
            drawRect(ToySkyDeep, Offset(pullX, pocketTop), Size(rightX - pullX, pocketH))

            // Chunky silver zipper teeth along the closed track
            val toothStep = 14.dp.toPx()
            var tx = pullX + 6.dp.toPx()
            var topSide = true
            while (tx < rightX - 6.dp.toPx()) {
                val ty = if (topSide) cy - 9.dp.toPx() else cy + 1.dp.toPx()
                drawRoundRect(MetalLight, Offset(tx, ty), Size(8.dp.toPx(), 8.dp.toPx()), CornerRadius(2.dp.toPx(), 2.dp.toPx()))
                tx += toothStep * 0.72f
                topSide = !topSide
            }
        }
        drawPath(pocketPath, InkNavy, style = outline)

        // Chunky sunny zipper pull tab centered directly on pullX with zero endpoint dead zone
        val pullW = 32.dp.toPx()
        val pullH = 44.dp.toPx()
        val pullTop = cy - pullH / 2f
        val tabLeft = pullX - pullW / 2f
        drawRoundRect(ToySunDeep, Offset(tabLeft, pullTop + 3.dp.toPx()), Size(pullW, pullH), CornerRadius(12.dp.toPx(), 12.dp.toPx()))
        drawRoundRect(ToySun, Offset(tabLeft, pullTop), Size(pullW, pullH), CornerRadius(12.dp.toPx(), 12.dp.toPx()))
        drawRoundRect(InkNavy, Offset(tabLeft, pullTop), Size(pullW, pullH), CornerRadius(12.dp.toPx(), 12.dp.toPx()), style = outline)
        drawCircle(InkNavy, 4.8.dp.toPx(), Offset(pullX, cy - 8.dp.toPx()))
    }
}

/**
 * Gadget 6: Oversized wooden barrel bolt latch revealing a cheerful smiling star cubby.
 */
@Composable
fun LatchGadgetCanvas(
    slideProgress: Float,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cy = h / 2f
        val p = slideProgress.coerceIn(0f, 1f)
        val outline = Stroke((size.minDimension * 0.032f).coerceIn(2.dp.toPx(), 4.dp.toPx()), cap = StrokeCap.Round, join = StrokeJoin.Round)

        val cubbyLeft = w * 0.10f
        val cubbyW = w * 0.34f
        val cubbySize = Size(cubbyW, h * 0.56f)
        val cubbyTop = cy - cubbySize.height / 2f

        // Metal guide rail tucked to the right of the cubby so the peeking star is 100% unobstructed
        val railLeft = cubbyLeft + cubbyW - w * 0.04f
        val railRight = w * (LATCH_BOLT_MAX_X_FRAC + LATCH_BOLT_W_FRAC)
        val railH = h * 0.24f
        drawRoundRect(
            MetalLight,
            Offset(railLeft, cy - railH / 2f),
            Size(railRight - railLeft, railH),
            CornerRadius(railH / 2f, railH / 2f),
        )
        drawRoundRect(
            InkNavy,
            Offset(railLeft, cy - railH / 2f),
            Size(railRight - railLeft, railH),
            CornerRadius(railH / 2f, railH / 2f),
            style = outline,
        )

        // Secret cubby with cheerful smiling star revealed cleanly when bolt slides right
        drawRoundRect(
            color = Color(0xFF28355E),
            topLeft = Offset(cubbyLeft, cubbyTop),
            size = cubbySize,
            cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
        )
        val starCenter = Offset(cubbyLeft + cubbyW / 2f, cy)
        val starOuterR = cubbySize.minDimension * 0.38f
        drawFivePointStar(
            center = starCenter,
            outerRadius = starOuterR,
            innerRadius = cubbySize.minDimension * 0.19f,
            fill = ToySun,
            outline = outline,
        )
        // Friendly star eyes & smile
        val eyeOffset = starOuterR * 0.16f
        val eyeR = (starOuterR * 0.075f).coerceAtLeast(1.8.dp.toPx())
        drawCircle(InkNavy, eyeR, starCenter + Offset(-eyeOffset, -eyeOffset * 0.35f))
        drawCircle(InkNavy, eyeR, starCenter + Offset(eyeOffset, -eyeOffset * 0.35f))
        val smilePath = Path().apply {
            moveTo(starCenter.x - eyeOffset * 0.9f, starCenter.y + eyeOffset * 0.55f)
            quadraticTo(starCenter.x, starCenter.y + eyeOffset * 1.35f, starCenter.x + eyeOffset * 0.9f, starCenter.y + eyeOffset * 0.55f)
        }
        drawPath(smilePath, InkNavy, style = Stroke(outline.width * 0.8f, cap = StrokeCap.Round))

        drawRoundRect(
            InkNavy,
            Offset(cubbyLeft, cubbyTop),
            cubbySize,
            CornerRadius(16.dp.toPx(), 16.dp.toPx()),
            style = outline,
        )

        // Sliding chunky wooden bolt + round coral knob
        val boltW = w * LATCH_BOLT_W_FRAC
        val boltH = h * 0.36f
        val boltMinX = w * LATCH_BOLT_MIN_X_FRAC
        val boltMaxX = w * LATCH_BOLT_MAX_X_FRAC
        val boltLeft = boltMinX + (boltMaxX - boltMinX) * p
        val boltTop = cy - boltH / 2f
        drawRoundRect(BoltWoodDeep, Offset(boltLeft, boltTop + 4.dp.toPx()), Size(boltW, boltH), CornerRadius(16.dp.toPx(), 16.dp.toPx()))
        drawRoundRect(BoltWood, Offset(boltLeft, boltTop), Size(boltW, boltH), CornerRadius(16.dp.toPx(), 16.dp.toPx()))
        drawRoundRect(InkNavy, Offset(boltLeft, boltTop), Size(boltW, boltH), CornerRadius(16.dp.toPx(), 16.dp.toPx()), style = outline)

        // Big coral easy-grab latch knob
        val knobCenter = Offset(boltLeft + boltW * 0.72f, cy)
        val knobR = boltH * 0.42f
        drawCircle(ToyCoralDeep, knobR, knobCenter + Offset(0f, 3.dp.toPx()))
        drawCircle(ToyCoral, knobR, knobCenter)
        drawCircle(PaperWhite.copy(alpha = 0.40f), knobR * 0.28f, knobCenter + Offset(-knobR * 0.26f, -knobR * 0.26f))
        drawCircle(InkNavy, knobR, knobCenter, style = outline)
    }
}

private fun DrawScope.drawToothedGear(
    center: Offset,
    outerR: Float,
    innerR: Float,
    holeR: Float,
    teeth: Int,
    angleDeg: Float,
    fill: Color,
    outline: Stroke,
) {
    rotate(degrees = angleDeg, pivot = center) {
        val step = (2.0 * PI) / teeth
        val path = Path()
        // Symmetric tooth profile: valley center at 0.0*step, tooth center at 0.5*step
        for (i in 0 until teeth) {
            val base = i * step
            val a1 = base
            val a2 = base + step * 0.20
            val a3 = base + step * 0.28
            val a4 = base + step * 0.72
            val a5 = base + step * 0.80
            val p1 = Offset(center.x + (cos(a1) * innerR).toFloat(), center.y + (sin(a1) * innerR).toFloat())
            val p2 = Offset(center.x + (cos(a2) * innerR).toFloat(), center.y + (sin(a2) * innerR).toFloat())
            val p3 = Offset(center.x + (cos(a3) * outerR).toFloat(), center.y + (sin(a3) * outerR).toFloat())
            val p4 = Offset(center.x + (cos(a4) * outerR).toFloat(), center.y + (sin(a4) * outerR).toFloat())
            val p5 = Offset(center.x + (cos(a5) * innerR).toFloat(), center.y + (sin(a5) * innerR).toFloat())
            if (i == 0) path.moveTo(p1.x, p1.y) else path.lineTo(p1.x, p1.y)
            path.lineTo(p2.x, p2.y)
            path.lineTo(p3.x, p3.y)
            path.lineTo(p4.x, p4.y)
            path.lineTo(p5.x, p5.y)
        }
        path.close()
        drawPath(path, fill)
        drawPath(path, InkNavy, style = outline)
        drawCircle(PaperWhite, holeR, center)
        drawCircle(InkNavy, holeR, center, style = outline)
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
