package com.example.gamelets.feedfriend

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.example.ui.theme.InkNavy
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.ToyCoral
import com.example.ui.theme.ToyCoralDeep
import com.example.ui.theme.ToyEmerald
import com.example.ui.theme.ToyEmeraldDeep
import com.example.ui.theme.ToyMeadow
import com.example.ui.theme.ToyOrange
import com.example.ui.theme.ToyOrangeDeep
import com.example.ui.theme.ToyPink
import com.example.ui.theme.ToySun
import kotlin.math.PI
import kotlin.math.sin

private val MouthDark = Color(0xFF5D1726)
private val BellyCream = Color(0xFFFFE57F)
private val DinoSpot = Color(0xFF0A6032)
private val CookieBrown = Color(0xFFD59B5D)
private val CookieChip = Color(0xFF52301A)
private val WatermelonRind = Color(0xFF21963E)
private val BroccoliStem = Color(0xFF7CB342)

/**
 * Hub badge illustration showing the friendly emerald Dino next to a bright red apple.
 */
@Composable
fun FeedFriendBadgeIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cx = size.width * 0.44f
        val cy = size.height * 0.56f
        val u = size.minDimension * 0.30f
        val outline = Stroke(
            width = (u * 0.13f).coerceIn(1.8.dp.toPx(), 4.dp.toPx()),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        )

        // Head spikes
        listOf(-0.34f, 0f, 0.34f).forEachIndexed { idx, xOff ->
            val yOff = if (idx == 1) -0.92f else -0.78f
            drawCircle(ToyOrange, u * 0.18f, Offset(cx + u * xOff, cy + u * yOff))
            drawCircle(InkNavy, u * 0.18f, Offset(cx + u * xOff, cy + u * yOff), style = outline)
        }

        // Plump friendly head
        drawCircle(ToyEmerald, u * 0.86f, Offset(cx, cy))
        drawCircle(InkNavy, u * 0.86f, Offset(cx, cy), style = outline)

        // Eyes & joyful clipped open mouth
        listOf(-0.28f, 0.28f).forEach { dx ->
            drawCircle(PaperWhite, u * 0.19f, Offset(cx + u * dx, cy - u * 0.22f))
            drawCircle(InkNavy, u * 0.19f, Offset(cx + u * dx, cy - u * 0.22f), style = outline)
            drawCircle(InkNavy, u * 0.10f, Offset(cx + u * (dx + 0.04f), cy - u * 0.20f))
        }
        val mouth = Path().apply {
            moveTo(cx - u * 0.36f, cy + u * 0.14f)
            quadraticTo(cx, cy + u * 0.64f, cx + u * 0.36f, cy + u * 0.14f)
            close()
        }
        drawPath(mouth, MouthDark)
        clipPath(mouth) {
            drawOval(ToyPink, Offset(cx - u * 0.18f, cy + u * 0.24f), Size(u * 0.36f, u * 0.22f))
        }
        drawPath(mouth, InkNavy, style = outline)

        // Cheerful apple beside mouth
        drawSnack(
            snack = SnackKind.APPLE,
            cx = size.width * 0.80f,
            cy = size.height * 0.64f,
            r = size.minDimension * 0.18f,
            outline = outline,
        )
    }
}

/**
 * Oversized friendly emerald Dino using [computeDinoMetrics] so body clears the
 * bottom snack tray on every landscape tablet size, tongue/teeth clip cleanly
 * inside the mouth outline, and the dashed magnetic ring matches the exact snap circle.
 */
@Composable
fun HungryFriendCanvas(
    state: FeedFriendState,
    bottomReservedPx: Float,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val metrics = computeDinoMetrics(size.width, size.height, bottomReservedPx)
        val cx = metrics.centerX
        val mouthY = metrics.mouthY
        val u = metrics.unit
        val strokeW = (u * 0.036f).coerceIn(2.dp.toPx(), 6.dp.toPx())
        val outline = Stroke(strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)

        val bounceProgress = (state.bellyBounceSec / BELLY_BOUNCE_DURATION_SEC).coerceIn(0f, 1f)
        val bounceWave = sin(bounceProgress * PI.toFloat() * 3f) * bounceProgress
        val bellyScale = 1f + 0.10f * bounceWave
        val armSwing = when (state.mood) {
            FriendMood.HAPPY -> 18f
            FriendMood.ANTICIPATING -> 12f
            else -> 0f
        }

        // Soft floor shadow under Dino
        drawOval(
            color = InkNavy.copy(alpha = 0.12f),
            topLeft = Offset(cx - u * 0.92f, mouthY + u * 1.00f),
            size = Size(u * 1.84f, u * 0.28f),
        )

        // Playful back tail peeking out left
        val tail = Path().apply {
            moveTo(cx - u * 0.56f, mouthY + u * 0.56f)
            quadraticTo(cx - u * 1.24f, mouthY + u * 0.68f, cx - u * 1.32f, mouthY + u * 0.26f)
            quadraticTo(cx - u * 1.02f, mouthY + u * 0.34f, cx - u * 0.60f, mouthY + u * 0.28f)
            close()
        }
        drawPath(tail, ToyEmeraldDeep)
        drawPath(tail, InkNavy, style = outline)

        // Cute chunky feet
        listOf(-0.42f, 0.42f).forEach { dir ->
            drawOval(
                color = ToyEmeraldDeep,
                topLeft = Offset(cx + u * dir - u * 0.26f, mouthY + u * 0.86f),
                size = Size(u * 0.52f, u * 0.30f),
            )
            drawOval(
                color = InkNavy,
                topLeft = Offset(cx + u * dir - u * 0.26f, mouthY + u * 0.86f),
                size = Size(u * 0.52f, u * 0.30f),
                style = outline,
            )
        }

        // Plump bouncy torso + sunny belly
        val torsoW = u * 1.48f * bellyScale
        val torsoH = u * 1.04f * (1f - 0.04f * bounceWave)
        val torsoTop = Offset(cx - torsoW / 2f, mouthY + u * 0.14f)
        drawOval(ToyEmerald, torsoTop, Size(torsoW, torsoH))
        drawOval(
            color = BellyCream,
            topLeft = Offset(cx - torsoW * 0.32f, torsoTop.y + torsoH * 0.20f),
            size = Size(torsoW * 0.64f, torsoH * 0.72f),
        )
        drawOval(InkNavy, torsoTop, Size(torsoW, torsoH), style = outline)

        // Wiggling stubby arms
        rotate(degrees = -18f - armSwing, pivot = Offset(cx - u * 0.68f, mouthY + u * 0.44f)) {
            drawRoundRect(
                color = ToyEmerald,
                topLeft = Offset(cx - u * 1.00f, mouthY + u * 0.34f),
                size = Size(u * 0.40f, u * 0.22f),
                cornerRadius = CornerRadius(u * 0.11f, u * 0.11f),
            )
            drawRoundRect(
                color = InkNavy,
                topLeft = Offset(cx - u * 1.00f, mouthY + u * 0.34f),
                size = Size(u * 0.40f, u * 0.22f),
                cornerRadius = CornerRadius(u * 0.11f, u * 0.11f),
                style = outline,
            )
        }
        rotate(degrees = 18f + armSwing, pivot = Offset(cx + u * 0.68f, mouthY + u * 0.44f)) {
            drawRoundRect(
                color = ToyEmerald,
                topLeft = Offset(cx + u * 0.60f, mouthY + u * 0.34f),
                size = Size(u * 0.40f, u * 0.22f),
                cornerRadius = CornerRadius(u * 0.11f, u * 0.11f),
            )
            drawRoundRect(
                color = InkNavy,
                topLeft = Offset(cx + u * 0.60f, mouthY + u * 0.34f),
                size = Size(u * 0.40f, u * 0.22f),
                cornerRadius = CornerRadius(u * 0.11f, u * 0.11f),
                style = outline,
            )
        }

        // Crest spikes behind head
        listOf(-0.36f, 0f, 0.36f).forEachIndexed { idx, xOff ->
            val yOff = if (idx == 1) -0.96f else -0.84f
            val spikeR = if (idx == 1) u * 0.19f else u * 0.15f
            val sc = Offset(cx + u * xOff, mouthY + u * yOff)
            drawCircle(ToyOrange, spikeR, sc)
            drawCircle(InkNavy, spikeR, sc, style = outline)
        }

        // Big friendly Dino head centered so mouth sits cleanly at (cx, mouthY)
        val headTop = Offset(cx - u * 0.88f, mouthY - u * 0.88f)
        val headSize = Size(u * 1.76f, u * 1.32f)
        drawOval(ToyEmerald, headTop, headSize)
        drawCircle(DinoSpot, u * 0.10f, Offset(cx - u * 0.56f, mouthY - u * 0.34f))
        drawCircle(DinoSpot, u * 0.08f, Offset(cx + u * 0.58f, mouthY - u * 0.30f))
        drawCircle(DinoSpot, u * 0.06f, Offset(cx + u * 0.48f, mouthY - u * 0.52f))
        drawOval(InkNavy, headTop, headSize, style = outline)

        // Glowing magnetic ring matches the exact snap circle hit test
        if (state.draggedSnack != null) {
            val isNear = isInsideMouthSnapCircle(
                normX = state.dragNormX,
                normY = state.dragNormY,
                stageWidthPx = size.width,
                stageHeightPx = size.height,
                metrics = metrics,
            )
            drawCircle(
                color = (if (isNear) ToySun else PaperWhite).copy(alpha = if (isNear) 0.72f else 0.42f),
                radius = metrics.snapRadiusPx,
                center = Offset(cx, mouthY),
                style = Stroke(
                    width = 4.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx())),
                ),
            )
        }

        // Rosy cheeks (brighter when happy!)
        val cheekAlpha = if (state.mood == FriendMood.HAPPY) 0.72f else 0.42f
        drawOval(
            color = ToyPink.copy(alpha = cheekAlpha),
            topLeft = Offset(cx - u * 0.68f, mouthY - u * 0.10f),
            size = Size(u * 0.28f, u * 0.18f),
        )
        drawOval(
            color = ToyPink.copy(alpha = cheekAlpha),
            topLeft = Offset(cx + u * 0.40f, mouthY - u * 0.10f),
            size = Size(u * 0.28f, u * 0.18f),
        )

        // Gaze-tracking eyes (happy squinting arcs on HAPPY mood)
        val eyeY = mouthY - u * 0.44f
        val eyeDx = u * 0.32f
        if (state.mood == FriendMood.HAPPY) {
            listOf(-eyeDx, eyeDx).forEach { dx ->
                val arc = Path().apply {
                    moveTo(cx + dx - u * 0.14f, eyeY + u * 0.04f)
                    quadraticTo(cx + dx, eyeY - u * 0.15f, cx + dx + u * 0.14f, eyeY + u * 0.04f)
                }
                drawPath(arc, InkNavy, style = outline)
            }
        } else {
            listOf(-eyeDx, eyeDx).forEach { dx ->
                val eyeCenter = Offset(cx + dx, eyeY)
                drawCircle(PaperWhite, u * 0.19f, eyeCenter)
                drawCircle(InkNavy, u * 0.19f, eyeCenter, style = outline)
                val pupilOffset = Offset(
                    state.gazeTargetX * u * 0.075f,
                    state.gazeTargetY * u * 0.075f,
                )
                val pupilCenter = eyeCenter + pupilOffset
                drawCircle(InkNavy, u * 0.095f, pupilCenter)
                drawCircle(PaperWhite, u * 0.036f, pupilCenter + Offset(-u * 0.032f, -u * 0.032f))
            }
        }

        // Cute tiny dino nostrils
        drawCircle(InkNavy, u * 0.028f, Offset(cx - u * 0.08f, mouthY - u * 0.23f))
        drawCircle(InkNavy, u * 0.028f, Offset(cx + u * 0.08f, mouthY - u * 0.23f))

        // Articulated expressive mouth with clipped tongue & upper teeth
        val openFrac = state.mouthOpenFraction.coerceIn(0f, 1f)
        if (openFrac < 0.12f) {
            val smile = Path().apply {
                moveTo(cx - u * 0.34f, mouthY - u * 0.04f)
                quadraticTo(cx, mouthY + u * 0.24f, cx + u * 0.34f, mouthY - u * 0.04f)
            }
            drawPath(smile, InkNavy, style = outline)
        } else {
            val halfW = u * (0.34f + 0.08f * openFrac)
            val topY = mouthY - u * (0.10f + 0.06f * openFrac)
            val botY = mouthY + u * (0.14f + 0.22f * openFrac)
            val mouthPath = Path().apply {
                moveTo(cx - halfW, topY + u * 0.05f)
                quadraticTo(cx, topY - u * 0.04f, cx + halfW, topY + u * 0.05f)
                cubicTo(cx + halfW * 1.02f, botY, cx - halfW * 1.02f, botY, cx - halfW, topY + u * 0.05f)
                close()
            }
            drawPath(mouthPath, MouthDark)
            clipPath(mouthPath) {
                val actualBottom = 0.25f * (topY + u * 0.05f) + 0.75f * botY
                val tongueW = halfW * 1.15f
                val tongueH = (actualBottom - topY) * 0.56f
                drawOval(
                    color = ToyPink,
                    topLeft = Offset(cx - tongueW / 2f, actualBottom - tongueH * 0.65f),
                    size = Size(tongueW, tongueH),
                )
                listOf(-0.18f, 0.04f).forEach { toothOffset ->
                    val toothW = u * 0.14f
                    val toothH = u * 0.11f
                    drawRoundRect(
                        color = PaperWhite,
                        topLeft = Offset(cx + u * toothOffset, topY),
                        size = Size(toothW, toothH),
                        cornerRadius = CornerRadius(toothW * 0.3f, toothW * 0.3f),
                    )
                }
            }
            drawPath(mouthPath, InkNavy, style = outline)
        }
    }
}

/**
 * Crisp high-contrast vector illustration for one of the 7 snacks.
 */
@Composable
fun SnackIllustration(
    snack: SnackKind,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = (size.minDimension * 0.40f).coerceAtLeast(8f)
        val strokeW = (r * 0.11f).coerceIn(1.5.dp.toPx(), 4.dp.toPx())
        val outline = Stroke(strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawSnack(snack, cx, cy, r, outline)
    }
}

private fun DrawScope.drawSnack(
    snack: SnackKind,
    cx: Float,
    cy: Float,
    r: Float,
    outline: Stroke,
) {
    when (snack) {
        SnackKind.APPLE -> {
            drawLine(
                color = CookieChip,
                start = Offset(cx, cy - r * 0.52f),
                end = Offset(cx + r * 0.08f, cy - r * 0.94f),
                strokeWidth = outline.width * 1.35f,
                cap = StrokeCap.Round,
            )
            val leaf = Path().apply {
                moveTo(cx + r * 0.06f, cy - r * 0.70f)
                quadraticTo(cx + r * 0.52f, cy - r * 0.94f, cx + r * 0.56f, cy - r * 0.52f)
                quadraticTo(cx + r * 0.28f, cy - r * 0.42f, cx + r * 0.06f, cy - r * 0.70f)
                close()
            }
            drawPath(leaf, ToyMeadow)
            drawPath(leaf, InkNavy, style = outline)
            val appleBody = Path().apply {
                moveTo(cx, cy - r * 0.44f)
                cubicTo(cx - r * 0.85f, cy - r * 0.78f, cx - r * 1.05f, cy + r * 0.42f, cx, cy + r * 0.82f)
                cubicTo(cx + r * 1.05f, cy + r * 0.42f, cx + r * 0.85f, cy - r * 0.78f, cx, cy - r * 0.44f)
                close()
            }
            drawPath(appleBody, ToyCoral)
            drawOval(
                PaperWhite.copy(alpha = 0.52f),
                Offset(cx - r * 0.42f, cy - r * 0.26f),
                Size(r * 0.20f, r * 0.34f),
            )
            drawPath(appleBody, InkNavy, style = outline)
        }
        SnackKind.BANANA -> {
            rotate(degrees = -22f, pivot = Offset(cx, cy)) {
                val banana = Path().apply {
                    moveTo(cx - r * 0.78f, cy - r * 0.26f)
                    quadraticTo(cx - r * 0.12f, cy + r * 0.96f, cx + r * 0.84f, cy + r * 0.02f)
                    quadraticTo(cx + r * 0.12f, cy + r * 0.24f, cx - r * 0.60f, cy - r * 0.40f)
                    close()
                }
                drawPath(banana, ToySun)
                drawPath(banana, InkNavy, style = outline)
                val tip = Offset(cx - r * 0.69f, cy - r * 0.33f)
                drawCircle(CookieChip, r * 0.11f, tip)
                drawCircle(InkNavy, r * 0.11f, tip, style = outline)
            }
        }
        SnackKind.CARROT -> {
            rotate(degrees = 32f, pivot = Offset(cx, cy)) {
                // Leafy crown overlapping behind body top so zero gap appears
                listOf(-0.22f, 0f, 0.22f).forEach { dx ->
                    drawOval(
                        ToyMeadow,
                        Offset(cx + r * dx - r * 0.13f, cy - r * 0.94f),
                        Size(r * 0.26f, r * 0.56f),
                    )
                    drawOval(
                        InkNavy,
                        Offset(cx + r * dx - r * 0.13f, cy - r * 0.94f),
                        Size(r * 0.26f, r * 0.56f),
                        style = outline,
                    )
                }
                val body = Path().apply {
                    moveTo(cx - r * 0.42f, cy - r * 0.46f)
                    lineTo(cx + r * 0.42f, cy - r * 0.46f)
                    quadraticTo(cx + r * 0.28f, cy + r * 0.46f, cx, cy + r * 0.92f)
                    quadraticTo(cx - r * 0.28f, cy + r * 0.46f, cx - r * 0.42f, cy - r * 0.46f)
                    close()
                }
                drawPath(body, ToyOrange)
                drawLine(ToyOrangeDeep, Offset(cx - r * 0.18f, cy - r * 0.12f), Offset(cx + r * 0.12f, cy - r * 0.12f), strokeWidth = outline.width)
                drawLine(ToyOrangeDeep, Offset(cx - r * 0.10f, cy + r * 0.26f), Offset(cx + r * 0.14f, cy + r * 0.26f), strokeWidth = outline.width)
                drawPath(body, InkNavy, style = outline)
            }
        }
        SnackKind.BROCCOLI -> {
            val stem = Path().apply {
                moveTo(cx - r * 0.24f, cy + r * 0.04f)
                lineTo(cx + r * 0.24f, cy + r * 0.04f)
                lineTo(cx + r * 0.30f, cy + r * 0.84f)
                lineTo(cx - r * 0.30f, cy + r * 0.84f)
                close()
            }
            drawPath(stem, BroccoliStem)
            drawPath(stem, InkNavy, style = outline)
            // Bright ToyMeadow crown (distinct from Dino's deeper ToyEmerald) with unified outer stroke
            val puffs = listOf(
                Offset(cx - r * 0.44f, cy - r * 0.08f) to r * 0.36f,
                Offset(cx + r * 0.44f, cy - r * 0.08f) to r * 0.36f,
                Offset(cx - r * 0.24f, cy - r * 0.42f) to r * 0.36f,
                Offset(cx + r * 0.24f, cy - r * 0.42f) to r * 0.36f,
                Offset(cx, cy - r * 0.18f) to r * 0.39f,
            )
            puffs.forEach { (center, rad) ->
                drawCircle(InkNavy, rad + outline.width * 0.5f, center)
            }
            puffs.forEach { (center, rad) ->
                drawCircle(ToyMeadow, rad, center)
            }
        }
        SnackKind.WATERMELON -> {
            val rind = Path().apply {
                moveTo(cx - r * 0.88f, cy - r * 0.16f)
                quadraticTo(cx, cy + r * 1.12f, cx + r * 0.88f, cy - r * 0.16f)
                close()
            }
            drawPath(rind, WatermelonRind)
            val pink = Path().apply {
                moveTo(cx - r * 0.72f, cy - r * 0.16f)
                quadraticTo(cx, cy + r * 0.80f, cx + r * 0.72f, cy - r * 0.16f)
                close()
            }
            drawPath(pink, ToyPink)
            drawPath(rind, InkNavy, style = outline)
            listOf(
                Offset(cx - r * 0.28f, cy + r * 0.10f),
                Offset(cx, cy + r * 0.21f),
                Offset(cx + r * 0.28f, cy + r * 0.10f),
            ).forEach { seed ->
                drawCircle(InkNavy, r * 0.068f, seed)
            }
        }
        SnackKind.COOKIE -> {
            drawCircle(CookieBrown, r * 0.80f, Offset(cx, cy))
            drawCircle(InkNavy, r * 0.80f, Offset(cx, cy), style = outline)
            listOf(
                Offset(cx - r * 0.34f, cy - r * 0.24f),
                Offset(cx + r * 0.28f, cy - r * 0.30f),
                Offset(cx - r * 0.04f, cy + r * 0.04f),
                Offset(cx - r * 0.30f, cy + r * 0.34f),
                Offset(cx + r * 0.30f, cy + r * 0.26f),
            ).forEach { chip ->
                drawCircle(CookieChip, r * 0.13f, chip)
            }
        }
        SnackKind.STRAWBERRY -> {
            val berry = Path().apply {
                moveTo(cx - r * 0.58f, cy - r * 0.36f)
                quadraticTo(cx, cy - r * 0.58f, cx + r * 0.58f, cy - r * 0.36f)
                cubicTo(cx + r * 0.72f, cy + r * 0.26f, cx + r * 0.24f, cy + r * 0.78f, cx, cy + r * 0.86f)
                cubicTo(cx - r * 0.24f, cy + r * 0.78f, cx - r * 0.72f, cy + r * 0.26f, cx - r * 0.58f, cy - r * 0.36f)
                close()
            }
            drawPath(berry, ToyCoralDeep)
            drawPath(berry, InkNavy, style = outline)
            // Sunny seeds
            listOf(
                Offset(cx - r * 0.24f, cy - r * 0.04f),
                Offset(cx + r * 0.24f, cy - r * 0.04f),
                Offset(cx, cy + r * 0.16f),
                Offset(cx - r * 0.20f, cy + r * 0.36f),
                Offset(cx + r * 0.20f, cy + r * 0.36f),
            ).forEach { seed ->
                drawCircle(ToySun, r * 0.07f, seed)
            }
            // Draw leaf cap on top of berry so zig-zag sepals are crisply visible
            val cap = Path().apply {
                moveTo(cx - r * 0.44f, cy - r * 0.46f)
                lineTo(cx, cy - r * 0.82f)
                lineTo(cx + r * 0.44f, cy - r * 0.46f)
                lineTo(cx + r * 0.16f, cy - r * 0.28f)
                lineTo(cx, cy - r * 0.42f)
                lineTo(cx - r * 0.16f, cy - r * 0.28f)
                close()
            }
            drawPath(cap, ToyMeadow)
            drawPath(cap, InkNavy, style = outline)
        }
    }
}
