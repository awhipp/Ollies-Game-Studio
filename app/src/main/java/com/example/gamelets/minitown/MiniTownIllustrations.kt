package com.example.gamelets.minitown

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.example.gamelets.learn.AnimalIllustration
import com.example.ui.theme.InkNavy
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.ToyBrown
import com.example.ui.theme.ToyBrownDeep
import com.example.ui.theme.ToyCobalt
import com.example.ui.theme.ToyCoral
import com.example.ui.theme.ToyCoralDeep
import com.example.ui.theme.ToyLime
import com.example.ui.theme.ToyMeadow
import com.example.ui.theme.ToyMeadowDeep
import com.example.ui.theme.ToyOrange
import com.example.ui.theme.ToyPink
import com.example.ui.theme.ToySky
import com.example.ui.theme.ToySkyDeep
import com.example.ui.theme.ToySun
import com.example.ui.theme.ToySunDeep
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val TrackPoints = buildTrackPolyline(TRACK_LUT_SAMPLES)

/**
 * Hub emblem showing a cheerful toy choo-choo train on a curved wooden track.
 */
@Composable
fun MiniTownBadgeIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val u = size.minDimension * 0.42f
        val outline = Stroke(width = (u * 0.10f).coerceAtLeast(3f), cap = StrokeCap.Round, join = StrokeJoin.Round)

        // Curved wooden track base
        val track = Path().apply {
            moveTo(w * 0.08f, h * 0.80f)
            quadraticTo(w * 0.50f, h * 0.66f, w * 0.92f, h * 0.80f)
        }
        drawPath(track, ToyBrown, style = Stroke(width = u * 0.24f, cap = StrokeCap.Round))
        drawPath(track, ToySun, style = Stroke(width = u * 0.06f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 14f))))

        // Puff clouds
        drawCircle(PaperWhite, u * 0.16f, Offset(w * 0.66f, h * 0.22f))
        drawCircle(InkNavy, u * 0.16f, Offset(w * 0.66f, h * 0.22f), style = Stroke(outline.width * 0.7f))
        drawCircle(PaperWhite, u * 0.11f, Offset(w * 0.50f, h * 0.16f))
        drawCircle(InkNavy, u * 0.11f, Offset(w * 0.50f, h * 0.16f), style = Stroke(outline.width * 0.7f))

        drawToyTrain(w * 0.50f, h * 0.52f, u * 0.92f, wheelPhase = 0f, outline = outline)
    }
}

/**
 * Full-bleed sky/meadow town backdrop with the looping track/road rendered
 * as wooden railroad ties (Train) or dashed sunny road (Bus / Fire Truck).
 */
@Composable
fun MiniTownTrackBackdrop(
    vehicle: VehicleType,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        drawRect(
            Brush.verticalGradient(
                colorStops = arrayOf(
                    0f to Color(0xFF81D8FF),
                    0.26f to Color(0xFFD9F5FF),
                    0.27f to Color(0xFF91DE67),
                    1f to Color(0xFF61BA53),
                ),
            ),
        )

        // Cheerful tiny meadow flowers outside the loop
        listOf(
            Offset(w * 0.05f, h * 0.72f) to ToyPink,
            Offset(w * 0.08f, h * 0.88f) to ToySun,
            Offset(w * 0.93f, h * 0.76f) to ToyCoral,
            Offset(w * 0.91f, h * 0.88f) to PaperWhite,
            Offset(w * 0.24f, h * 0.90f) to ToySun,
            Offset(w * 0.76f, h * 0.91f) to ToyPink,
        ).forEach { (pt, color) ->
            drawCircle(color, 9f, pt)
            drawCircle(ToySunDeep, 4f, pt)
        }

        // Build closed track Path
        val trackPath = Path()
        TrackPoints.forEachIndexed { idx, (xf, yf) ->
            val x = xf * w
            val y = yf * h
            if (idx == 0) trackPath.moveTo(x, y) else trackPath.lineTo(x, y)
        }
        trackPath.close()

        val trackWidth = (size.minDimension * 0.095f).coerceAtLeast(36f)
        // Outer ink rim & soft dirt shoulder
        drawPath(trackPath, InkNavy.copy(alpha = 0.25f), style = Stroke(trackWidth + 16f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(trackPath, Color(0xFFEBD3A7), style = Stroke(trackWidth + 8f, cap = StrokeCap.Round, join = StrokeJoin.Round))

        if (vehicle == VehicleType.TRAIN) {
            // Wooden railroad ties
            drawPath(trackPath, Color(0xFFC59B6D), style = Stroke(trackWidth * 0.82f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            for (i in TrackPoints.indices step 2) {
                val (xf, yf) = TrackPoints[i]
                val next = TrackPoints[(i + 1) % TrackPoints.size]
                val x = xf * w
                val y = yf * h
                val dx = (next.first - xf) * w
                val dy = (next.second - yf) * h
                val len = kotlin.math.hypot(dx, dy).coerceAtLeast(1f)
                val nx = -dy / len
                val ny = dx / len
                val halfTie = trackWidth * 0.42f
                drawLine(
                    color = ToyBrownDeep,
                    start = Offset(x - nx * halfTie, y - ny * halfTie),
                    end = Offset(x + nx * halfTie, y + ny * halfTie),
                    strokeWidth = 7f,
                    cap = StrokeCap.Round,
                )
            }
            // Twin steel rails
            drawPath(trackPath, Color(0xFF4F5D75), style = Stroke(trackWidth * 0.44f, join = StrokeJoin.Round))
            drawPath(trackPath, Color(0xFFC59B6D), style = Stroke(trackWidth * 0.26f, join = StrokeJoin.Round))
        } else {
            // Smooth sunny town road + dashed yellow center line
            drawPath(trackPath, Color(0xFF5A6578), style = Stroke(trackWidth * 0.90f, join = StrokeJoin.Round))
            drawPath(
                trackPath,
                ToySun,
                style = Stroke(
                    width = 6f,
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(22f, 22f)),
                ),
            )
        }

        // Painted striped crossing pad beside the right-side Crossing Gate
        val padCenter = Offset(w * 0.885f, h * 0.48f)
        for (i in -1..1) {
            drawRoundRect(
                color = PaperWhite.copy(alpha = 0.88f),
                topLeft = Offset(padCenter.x - trackWidth * 0.36f, padCenter.y + i * 16f - 5f),
                size = Size(trackWidth * 0.72f, 9f),
                cornerRadius = CornerRadius(4f, 4f),
            )
        }
    }
}

@Composable
fun VehicleIllustration(
    vehicle: VehicleType,
    wheelPhaseRad: Float,
    sirenActive: Boolean,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val u = size.minDimension * 0.42f
        val outline = Stroke(width = (u * 0.095f).coerceAtLeast(3f), cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (vehicle) {
            VehicleType.TRAIN -> drawToyTrain(cx, cy, u, wheelPhaseRad, outline)
            VehicleType.BUS -> drawSchoolBus(cx, cy, u, wheelPhaseRad, outline)
            VehicleType.FIRE_TRUCK -> drawFireTruck(cx, cy, u, wheelPhaseRad, sirenActive, outline)
        }
    }
}

@Composable
fun SceneryLandmarkArtwork(
    sceneryId: SceneryId,
    crossingGateDown: Boolean,
    modifier: Modifier = Modifier,
) {
    when (sceneryId) {
        SceneryId.BARN_COW -> {
            Box(modifier = modifier, contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val outline = Stroke(width = (size.minDimension * 0.042f).coerceAtLeast(3f), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    val roof = Path().apply {
                        moveTo(w * 0.04f, h * 0.38f)
                        lineTo(w * 0.50f, h * 0.06f)
                        lineTo(w * 0.96f, h * 0.38f)
                        close()
                    }
                    drawPath(roof, ToyCoralDeep)
                    drawPath(roof, InkNavy, style = outline)
                    drawRoundRect(ToyCoral, Offset(w * 0.12f, h * 0.35f), Size(w * 0.76f, h * 0.60f), CornerRadius(14f, 14f))
                    drawRoundRect(InkNavy, Offset(w * 0.12f, h * 0.35f), Size(w * 0.76f, h * 0.60f), CornerRadius(14f, 14f), style = outline)
                    // Open barn doorway framing the cow
                    drawRoundRect(Color(0xFF4A2E25), Offset(w * 0.24f, h * 0.44f), Size(w * 0.52f, h * 0.50f), CornerRadius(12f, 12f))
                    drawRoundRect(PaperWhite, Offset(w * 0.24f, h * 0.44f), Size(w * 0.52f, h * 0.50f), CornerRadius(12f, 12f), style = Stroke(4f))
                }
                AnimalIllustration(
                    animalId = "cow",
                    modifier = Modifier
                        .size(54.dp)
                        .offset(y = 14.dp),
                )
            }
        }

        SceneryId.POND_DUCK -> {
            Box(modifier = modifier, contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val outline = Stroke(width = (size.minDimension * 0.040f).coerceAtLeast(3f))
                    drawOval(ToySkyDeep, Offset(w * 0.04f, h * 0.22f), Size(w * 0.92f, h * 0.68f))
                    drawOval(ToySky, Offset(w * 0.07f, h * 0.20f), Size(w * 0.86f, h * 0.62f))
                    drawOval(InkNavy, Offset(w * 0.04f, h * 0.20f), Size(w * 0.92f, h * 0.66f), style = outline)
                    // Soft water ripple rings
                    drawOval(PaperWhite.copy(alpha = 0.55f), Offset(w * 0.22f, h * 0.36f), Size(w * 0.56f, h * 0.32f), style = Stroke(3.5f))
                }
                AnimalIllustration(
                    animalId = "duck",
                    modifier = Modifier
                        .size(58.dp)
                        .offset(y = (-2).dp),
                )
            }
        }

        SceneryId.CROSSING_GATE -> {
            val armAngle by animateFloatAsState(
                targetValue = if (crossingGateDown) 0f else -76f,
                animationSpec = spring(dampingRatio = 0.58f, stiffness = 280f),
                label = "crossingGateArm",
            )
            Canvas(modifier = modifier) {
                val w = size.width
                val h = size.height
                val outline = Stroke(width = (size.minDimension * 0.040f).coerceAtLeast(3f), cap = StrokeCap.Round, join = StrokeJoin.Round)
                val poleX = w * 0.26f

                // Post base
                drawRoundRect(Color(0xFF4F5D75), Offset(poleX - 10f, h * 0.26f), Size(20f, h * 0.68f), CornerRadius(8f, 8f))
                drawRoundRect(InkNavy, Offset(poleX - 10f, h * 0.26f), Size(20f, h * 0.68f), CornerRadius(8f, 8f), style = outline)

                // Striped gate arm pivoting cleanly
                val pivot = Offset(poleX, h * 0.62f)
                rotate(degrees = armAngle, pivot = pivot) {
                    val armW = w * 0.68f
                    val armH = h * 0.14f
                    drawRoundRect(PaperWhite, Offset(pivot.x - 4f, pivot.y - armH / 2f), Size(armW, armH), CornerRadius(8f, 8f))
                    for (i in 0 until 4) {
                        if (i % 2 == 0) {
                            drawRect(
                                color = ToyCoral,
                                topLeft = Offset(pivot.x + i * (armW / 4f), pivot.y - armH / 2f),
                                size = Size(armW / 4f, armH),
                            )
                        }
                    }
                    drawRoundRect(InkNavy, Offset(pivot.x - 4f, pivot.y - armH / 2f), Size(armW, armH), CornerRadius(8f, 8f), style = outline)
                }

                // Crossing lights (alternate glow when down)
                drawRoundRect(InkNavy, Offset(poleX - 24f, h * 0.18f), Size(48f, 24f), CornerRadius(12f, 12f))
                drawCircle(if (crossingGateDown) ToyCoral else ToyCoral.copy(alpha = 0.45f), 8f, Offset(poleX - 11f, h * 0.18f + 12f))
                drawCircle(if (crossingGateDown) ToySun else ToySun.copy(alpha = 0.45f), 8f, Offset(poleX + 11f, h * 0.18f + 12f))

                // Hinge knob
                drawCircle(ToySun, 12f, pivot)
                drawCircle(InkNavy, 12f, pivot, style = outline)
            }
        }

        SceneryId.CLOUD -> {
            Canvas(modifier = modifier) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val u = size.minDimension * 0.40f
                val outline = Stroke(width = (u * 0.10f).coerceAtLeast(3f), cap = StrokeCap.Round, join = StrokeJoin.Round)
                val puffs = listOf(
                    Triple(-0.66f, 0.14f, 0.46f),
                    Triple(0.66f, 0.14f, 0.46f),
                    Triple(-0.34f, -0.22f, 0.52f),
                    Triple(0.32f, -0.20f, 0.48f),
                    Triple(0f, 0.14f, 0.56f),
                )
                puffs.forEach { (dx, dy, dr) -> drawCircle(InkNavy, u * dr + outline.width * 0.55f, Offset(cx + u * dx, cy + u * dy)) }
                puffs.forEach { (dx, dy, dr) -> drawCircle(PaperWhite, u * dr, Offset(cx + u * dx, cy + u * dy)) }
                // Smiling face
                drawCircle(InkNavy, u * 0.085f, Offset(cx - u * 0.24f, cy + u * 0.06f))
                drawCircle(InkNavy, u * 0.085f, Offset(cx + u * 0.24f, cy + u * 0.06f))
                val smile = Path().apply {
                    moveTo(cx - u * 0.22f, cy + u * 0.26f)
                    quadraticTo(cx, cy + u * 0.44f, cx + u * 0.22f, cy + u * 0.26f)
                }
                drawPath(smile, InkNavy, style = outline)
                drawCircle(ToyPink.copy(alpha = 0.6f), u * 0.10f, Offset(cx - u * 0.42f, cy + u * 0.20f))
                drawCircle(ToyPink.copy(alpha = 0.6f), u * 0.10f, Offset(cx + u * 0.42f, cy + u * 0.20f))
            }
        }

        SceneryId.TREE -> {
            Canvas(modifier = modifier) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val u = size.minDimension * 0.42f
                val outline = Stroke(width = (u * 0.10f).coerceAtLeast(3f), cap = StrokeCap.Round, join = StrokeJoin.Round)
                drawRoundRect(ToyBrown, Offset(cx - u * 0.18f, cy + u * 0.12f), Size(u * 0.36f, u * 0.72f), CornerRadius(8f, 8f))
                drawRoundRect(InkNavy, Offset(cx - u * 0.18f, cy + u * 0.12f), Size(u * 0.36f, u * 0.72f), CornerRadius(8f, 8f), style = outline)
                val puffs = listOf(
                    Triple(-0.36f, -0.06f, 0.38f),
                    Triple(0.36f, -0.06f, 0.38f),
                    Triple(-0.22f, -0.40f, 0.36f),
                    Triple(0.22f, -0.40f, 0.36f),
                    Triple(0f, -0.52f, 0.40f),
                    Triple(0f, -0.10f, 0.44f),
                )
                puffs.forEach { (dx, dy, dr) -> drawCircle(InkNavy, u * dr + outline.width * 0.55f, Offset(cx + u * dx, cy + u * dy)) }
                puffs.forEach { (dx, dy, dr) -> drawCircle(ToyMeadow, u * dr, Offset(cx + u * dx, cy + u * dy)) }
                drawCircle(ToyLime, u * 0.20f, Offset(cx - u * 0.14f, cy - u * 0.54f))
                drawCircle(ToyCoral, u * 0.11f, Offset(cx - u * 0.26f, cy - u * 0.04f))
                drawCircle(ToyCoral, u * 0.11f, Offset(cx + u * 0.24f, cy - u * 0.22f))
            }
        }
    }
}

private fun DrawScope.drawToyTrain(
    cx: Float,
    cy: Float,
    u: Float,
    wheelPhase: Float,
    outline: Stroke,
) {
    // Smokestack
    drawRoundRect(InkNavy, Offset(cx + u * 0.36f, cy - u * 0.68f), Size(u * 0.26f, u * 0.44f), CornerRadius(6f, 6f))
    drawRoundRect(ToySun, Offset(cx + u * 0.30f, cy - u * 0.74f), Size(u * 0.38f, u * 0.14f), CornerRadius(6f, 6f))
    drawRoundRect(InkNavy, Offset(cx + u * 0.30f, cy - u * 0.74f), Size(u * 0.38f, u * 0.14f), CornerRadius(6f, 6f), style = outline)

    // Boiler
    drawRoundRect(ToyCobalt, Offset(cx - u * 0.28f, cy - u * 0.26f), Size(u * 1.12f, u * 0.62f), CornerRadius(14f, 14f))
    drawRoundRect(InkNavy, Offset(cx - u * 0.28f, cy - u * 0.26f), Size(u * 1.12f, u * 0.62f), CornerRadius(14f, 14f), style = outline)

    // Cab
    drawRoundRect(ToyCoral, Offset(cx - u * 0.86f, cy - u * 0.62f), Size(u * 0.66f, u * 0.98f), CornerRadius(12f, 12f))
    drawRoundRect(ToySun, Offset(cx - u * 0.94f, cy - u * 0.72f), Size(u * 0.82f, u * 0.16f), CornerRadius(8f, 8f))
    drawRoundRect(InkNavy, Offset(cx - u * 0.94f, cy - u * 0.72f), Size(u * 0.82f, u * 0.16f), CornerRadius(8f, 8f), style = outline)
    drawRoundRect(InkNavy, Offset(cx - u * 0.86f, cy - u * 0.62f), Size(u * 0.66f, u * 0.98f), CornerRadius(12f, 12f), style = outline)

    // Cab window
    drawRoundRect(ToySky, Offset(cx - u * 0.72f, cy - u * 0.44f), Size(u * 0.38f, u * 0.34f), CornerRadius(8f, 8f))
    drawRoundRect(InkNavy, Offset(cx - u * 0.72f, cy - u * 0.44f), Size(u * 0.38f, u * 0.34f), CornerRadius(8f, 8f), style = outline)

    // Cowcatcher
    val catcher = Path().apply {
        moveTo(cx + u * 0.80f, cy + u * 0.08f)
        lineTo(cx + u * 1.06f, cy + u * 0.42f)
        lineTo(cx + u * 0.78f, cy + u * 0.42f)
        close()
    }
    drawPath(catcher, ToySun)
    drawPath(catcher, InkNavy, style = outline)

    // Rolling wheels
    drawSpinningWheel(Offset(cx - u * 0.48f, cy + u * 0.42f), u * 0.28f, ToySun, wheelPhase, outline)
    drawSpinningWheel(Offset(cx + u * 0.14f, cy + u * 0.44f), u * 0.22f, ToyCoral, wheelPhase, outline)
    drawSpinningWheel(Offset(cx + u * 0.56f, cy + u * 0.44f), u * 0.22f, ToyCoral, wheelPhase, outline)
}

private fun DrawScope.drawSchoolBus(
    cx: Float,
    cy: Float,
    u: Float,
    wheelPhase: Float,
    outline: Stroke,
) {
    // Rounded sunny-yellow bus body
    val bodyTopLeft = Offset(cx - u * 0.98f, cy - u * 0.48f)
    val bodySize = Size(u * 1.96f, u * 0.88f)
    drawRoundRect(ToySun, bodyTopLeft, bodySize, CornerRadius(22f, 22f))
    // Black safety stripe
    drawRect(InkNavy, Offset(cx - u * 0.96f, cy + u * 0.12f), Size(u * 1.92f, u * 0.12f))
    drawRoundRect(InkNavy, bodyTopLeft, bodySize, CornerRadius(22f, 22f), style = outline)

    // Cheerful windows
    for (i in 0 until 4) {
        val wx = cx - u * 0.80f + i * u * 0.42f
        val ww = if (i == 3) u * 0.34f else u * 0.32f
        drawRoundRect(ToySky, Offset(wx, cy - u * 0.32f), Size(ww, u * 0.34f), CornerRadius(8f, 8f))
        drawRoundRect(InkNavy, Offset(wx, cy - u * 0.32f), Size(ww, u * 0.34f), CornerRadius(8f, 8f), style = outline)
    }

    // Headlight
    drawCircle(PaperWhite, u * 0.10f, Offset(cx + u * 0.92f, cy + u * 0.20f))
    drawCircle(InkNavy, u * 0.10f, Offset(cx + u * 0.92f, cy + u * 0.20f), style = Stroke(3f))

    drawSpinningWheel(Offset(cx - u * 0.56f, cy + u * 0.44f), u * 0.24f, PaperWhite, wheelPhase, outline)
    drawSpinningWheel(Offset(cx + u * 0.56f, cy + u * 0.44f), u * 0.24f, PaperWhite, wheelPhase, outline)
}

private fun DrawScope.drawFireTruck(
    cx: Float,
    cy: Float,
    u: Float,
    wheelPhase: Float,
    sirenActive: Boolean,
    outline: Stroke,
) {
    // Silver ladder rack on top
    val ladderY = cy - u * 0.62f
    drawLine(Color(0xFFD5DEE8), Offset(cx - u * 0.90f, ladderY), Offset(cx + u * 0.28f, ladderY), 10f, StrokeCap.Round)
    drawLine(InkNavy, Offset(cx - u * 0.90f, ladderY), Offset(cx + u * 0.28f, ladderY), 3f, StrokeCap.Round)
    for (i in 0..4) {
        val rx = cx - u * 0.80f + i * u * 0.24f
        drawLine(InkNavy, Offset(rx, ladderY - 5f), Offset(rx, ladderY + 12f), 4f, StrokeCap.Round)
    }

    // Siren beacon glow on cab roof
    val beaconCenter = Offset(cx + u * 0.54f, cy - u * 0.58f)
    if (sirenActive) {
        drawCircle(ToySun.copy(alpha = 0.55f), u * 0.28f, beaconCenter)
    }
    drawRoundRect(
        color = if (sirenActive) ToySun else ToySky,
        topLeft = Offset(beaconCenter.x - u * 0.14f, beaconCenter.y - u * 0.10f),
        size = Size(u * 0.28f, u * 0.20f),
        cornerRadius = CornerRadius(8f, 8f),
    )
    drawRoundRect(
        color = InkNavy,
        topLeft = Offset(beaconCenter.x - u * 0.14f, beaconCenter.y - u * 0.10f),
        size = Size(u * 0.28f, u * 0.20f),
        cornerRadius = CornerRadius(8f, 8f),
        style = outline,
    )

    // Red truck body + cab
    drawRoundRect(ToyCoral, Offset(cx - u * 0.96f, cy - u * 0.36f), Size(u * 1.92f, u * 0.76f), CornerRadius(18f, 18f))
    drawRect(PaperWhite, Offset(cx - u * 0.94f, cy + u * 0.10f), Size(u * 1.88f, u * 0.12f))
    drawRoundRect(InkNavy, Offset(cx - u * 0.96f, cy - u * 0.36f), Size(u * 1.92f, u * 0.76f), CornerRadius(18f, 18f), style = outline)

    // Cab window & side roll-up door
    drawRoundRect(ToySky, Offset(cx + u * 0.36f, cy - u * 0.24f), Size(u * 0.44f, u * 0.30f), CornerRadius(8f, 8f))
    drawRoundRect(InkNavy, Offset(cx + u * 0.36f, cy - u * 0.24f), Size(u * 0.44f, u * 0.30f), CornerRadius(8f, 8f), style = outline)
    drawRoundRect(Color(0xFFD5DEE8), Offset(cx - u * 0.74f, cy - u * 0.20f), Size(u * 0.80f, u * 0.36f), CornerRadius(6f, 6f))
    drawRoundRect(InkNavy, Offset(cx - u * 0.74f, cy - u * 0.20f), Size(u * 0.80f, u * 0.36f), CornerRadius(6f, 6f), style = outline)

    drawSpinningWheel(Offset(cx - u * 0.56f, cy + u * 0.44f), u * 0.24f, ToySun, wheelPhase, outline)
    drawSpinningWheel(Offset(cx + u * 0.56f, cy + u * 0.44f), u * 0.24f, ToySun, wheelPhase, outline)
}

private fun DrawScope.drawSpinningWheel(
    center: Offset,
    radius: Float,
    hubColor: Color,
    wheelPhase: Float,
    outline: Stroke,
) {
    drawCircle(InkNavy, radius, center)
    drawCircle(hubColor, radius * 0.54f, center)
    val spokeAngle = wheelPhase.toDouble()
    val dx = (cos(spokeAngle) * radius * 0.46f).toFloat()
    val dy = (sin(spokeAngle) * radius * 0.46f).toFloat()
    drawLine(InkNavy, Offset(center.x - dx, center.y - dy), Offset(center.x + dx, center.y + dy), 3.5f, StrokeCap.Round)
    drawCircle(InkNavy, radius, center, style = Stroke(width = outline.width * 0.6f))
}

internal fun drawPuffParticles(
    scope: DrawScope,
    puffs: List<PuffParticle>,
) {
    val w = scope.size.width
    val h = scope.size.height
    puffs.forEach { puff ->
        val t = (puff.ageSec / puff.maxAgeSec).coerceIn(0f, 1f)
        val alpha = (1f - t).coerceIn(0f, 1f)
        val center = Offset(puff.xNorm * w, puff.yNorm * h)
        val radius = if (puff.isSparkle) (8f + t * 14f) else (12f + t * 22f)
        val color = if (puff.isSparkle) {
            (if (puff.id % 2L == 0L) ToySun else ToyOrange).copy(alpha = alpha)
        } else {
            PaperWhite.copy(alpha = alpha * 0.90f)
        }
        scope.drawCircle(color, radius, center)
        if (!puff.isSparkle) {
            scope.drawCircle(InkNavy.copy(alpha = alpha * 0.25f), radius, center, style = Stroke(2.5f))
        }
    }
}
