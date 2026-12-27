package com.example.gamelets.lilypadhop

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.SoundEffect
import com.example.gamelets.GameletAudioCallbacks
import com.example.gamelets.LaunchFrameTicker
import com.example.gamelets.learn.AnimalIllustration
import com.example.ui.components.SparkleBurstOverlay
import com.example.ui.theme.InkNavy
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.ToyHoney
import com.example.ui.theme.ToyLilypad
import com.example.ui.theme.ToyLilypadDeep
import com.example.ui.theme.ToyLime
import com.example.ui.theme.ToyMeadow
import com.example.ui.theme.ToyPink
import com.example.ui.theme.ToySky
import com.example.ui.theme.ToySkySoft
import com.example.ui.theme.ToySun
import com.example.ui.theme.ToyTeal
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private val PondTop = Color(0xFF47B3D6)
private val PondMid = Color(0xFF2896BA)
private val PondDeep = Color(0xFF1D7496)

/**
 * Calm musical pond path gamelet inspired by Beep-Beep Track and Bubble Pop.
 * A friendly frog waits patiently on the current lilypad while the next pad
 * glows warmly. Strictly zero TTS: hops, ripples, and scenery play soft
 * pentatonic notes and synthesized water/sparkle effects only.
 */
@Composable
fun LilypadHopGameletScreen(
    audio: GameletAudioCallbacks,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    var simState by remember { mutableStateOf(createInitialLilypadHopState()) }
    var lotusSparkleTrigger by remember { mutableIntStateOf(0) }

    LaunchFrameTicker { dtSec ->
        simState = tickLilypadHopState(simState, dtSec)
    }

    val duckDesc = stringResource(R.string.lilypadhop_scenery_duck_description)
    val dragonflyDesc = stringResource(R.string.lilypadhop_scenery_dragonfly_description)
    val cattailsDesc = stringResource(R.string.lilypadhop_scenery_cattails_description)
    val cloudDesc = stringResource(R.string.lilypadhop_scenery_cloud_description)
    val frogDesc = stringResource(R.string.lilypadhop_frog_description)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .testTag("lilypadhop_playfield")
            .background(
                Brush.verticalGradient(colors = listOf(PondTop, PondMid, PondDeep)),
            ),
    ) {
        val stageW = maxWidth
        val stageH = maxHeight
        val minDim = if (stageW < stageH) stageW else stageH

        // Calm water ripples and dotted path ribbon connecting lilypads
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawPondDetails(simState.elapsedSec)
            drawPadConnectorPath(simState.pads)
            simState.ripples.forEach { ripple ->
                val radius = min(size.width, size.height) * (0.07f + 0.14f * ripple.progress)
                drawCircle(
                    color = PaperWhite.copy(alpha = (1f - ripple.progress) * 0.55f),
                    radius = radius,
                    center = Offset(ripple.xNorm * size.width, ripple.yNorm * size.height),
                    style = Stroke(width = 4f),
                )
            }
        }

        // Clickable lilypads
        simState.pads.forEach { pad ->
            val padSize = minDim * (pad.radiusFrac * 2.25f)
            val isNext = simState.nextPadIndex == pad.index
            val pulse = if (isNext) {
                1f + 0.06f * sin(simState.elapsedSec * 4.2f)
            } else {
                1f
            }
            val padDesc = if (isNext) {
                stringResource(R.string.lilypadhop_pad_next_description, pad.index + 1)
            } else {
                stringResource(R.string.lilypadhop_pad_description, pad.index + 1)
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .offset(
                        x = stageW * pad.xNorm - padSize / 2,
                        y = stageH * pad.yNorm - padSize / 2,
                    )
                    .size(padSize)
                    .scale(pulse)
                    .testTag("lilypadhop_pad_${pad.index}")
                    .semantics {
                        contentDescription = padDesc
                        role = Role.Button
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClick = {
                            val res = tapLilypad(simState, pad.index)
                            simState = res.nextState
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (res.reachedLotus) {
                                lotusSparkleTrigger += 1
                                audio.playEffect(SoundEffect.SPARKLE)
                                audio.playNote(res.noteIndex)
                            } else if (res.didAdvance) {
                                audio.playEffect(SoundEffect.WATER_SPRINKLE)
                                audio.playNote(res.noteIndex)
                            } else {
                                audio.playNote(res.noteIndex)
                            }
                        },
                    ),
            ) {
                LilypadArtwork(
                    notchAngleDeg = pad.notchAngleDeg,
                    isNextTarget = isNext,
                    hasLotus = pad.hasLotus,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        // Friendly frog positioned along the hop arc
        val (fx, fy) = simState.frogPositionNorm()
        val frogSize = minDim * 0.16f
        val frogTapScale = if (simState.isFrogHopping) 1.12f else 1f
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .offset(
                    x = stageW * fx - frogSize / 2,
                    y = stageH * fy - frogSize * 0.62f,
                )
                .size(frogSize)
                .scale(frogTapScale)
                .testTag("lilypadhop_frog")
                .semantics {
                    contentDescription = frogDesc
                    role = Role.Button
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Button,
                    onClick = {
                        val nextIdx = simState.nextPadIndex
                        if (nextIdx != null) {
                            val res = tapLilypad(simState, nextIdx)
                            simState = res.nextState
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (res.reachedLotus) {
                                lotusSparkleTrigger += 1
                                audio.playEffect(SoundEffect.SPARKLE)
                            } else {
                                audio.playEffect(SoundEffect.WATER_SPRINKLE)
                            }
                            audio.playNote(res.noteIndex)
                        } else {
                            audio.playEffect(SoundEffect.BOING)
                        }
                    },
                ),
        ) {
            AnimalIllustration(
                animalId = "frog",
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Scenery surprises along pond edges (SFX & notes only)
        PondSceneryButton(
            bounceTrigger = simState.sceneryBounceCount(PondSceneryId.CLOUD),
            contentDescription = cloudDesc,
            testTag = "lilypadhop_scenery_cloud",
            onClick = {
                simState = tapPondScenery(simState, PondSceneryId.CLOUD)
                audio.playEffect(SoundEffect.WATER_SPRINKLE)
            },
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 24.dp, top = 12.dp)
                .size(width = 104.dp, height = 68.dp),
        ) {
            PondCloudArtwork(modifier = Modifier.fillMaxSize())
        }

        PondSceneryButton(
            bounceTrigger = simState.sceneryBounceCount(PondSceneryId.DRAGONFLY),
            contentDescription = dragonflyDesc,
            testTag = "lilypadhop_scenery_dragonfly",
            onClick = {
                simState = tapPondScenery(simState, PondSceneryId.DRAGONFLY)
                audio.playNote(8)
            },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 14.dp, start = 240.dp)
                .size(72.dp),
        ) {
            DragonflyArtwork(
                wingFlap = sin(simState.elapsedSec * 12f),
                modifier = Modifier.fillMaxSize(),
            )
        }

        PondSceneryButton(
            bounceTrigger = simState.sceneryBounceCount(PondSceneryId.DUCK),
            contentDescription = duckDesc,
            testTag = "lilypadhop_scenery_duck",
            onClick = {
                simState = tapPondScenery(simState, PondSceneryId.DUCK)
                audio.playEffect(SoundEffect.BOING)
                audio.playNote(3)
            },
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 28.dp, bottom = 18.dp)
                .size(84.dp),
        ) {
            AnimalIllustration(
                animalId = "duck",
                modifier = Modifier.fillMaxSize(),
            )
        }

        PondSceneryButton(
            bounceTrigger = simState.sceneryBounceCount(PondSceneryId.CATTAILS),
            contentDescription = cattailsDesc,
            testTag = "lilypadhop_scenery_cattails",
            onClick = {
                simState = tapPondScenery(simState, PondSceneryId.CATTAILS)
                audio.playNote(5)
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 24.dp, bottom = 14.dp)
                .size(width = 88.dp, height = 84.dp),
        ) {
            CattailsArtwork(
                swayRad = sin(simState.elapsedSec * 1.5f) * 0.08f,
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Lotus arrival celebration burst
        val lotusPad = simState.pads.last()
        val burstSize = minDim * 0.34f
        Box(
            modifier = Modifier
                .offset(
                    x = stageW * lotusPad.xNorm - burstSize / 2,
                    y = stageH * lotusPad.yNorm - burstSize / 2,
                )
                .size(burstSize),
        ) {
            SparkleBurstOverlay(
                trigger = lotusSparkleTrigger,
                burstColors = listOf(ToyPink, ToySun, PaperWhite, ToyLime),
            )
        }
    }
}

@Composable
private fun PondSceneryButton(
    bounceTrigger: Int,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val scale = remember { Animatable(1f) }
    LaunchedEffect(bounceTrigger) {
        if (bounceTrigger > 0) {
            scale.snapTo(1.20f)
            scale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            )
        }
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .scale(scale.value)
            .testTag(testTag)
            .semantics {
                this.contentDescription = contentDescription
                role = Role.Button
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
    ) {
        content()
    }
}

private fun DrawScope.drawPondDetails(elapsedSec: Float) {
    val waveSpots = listOf(
        Triple(0.18f, 0.28f, 0.08f),
        Triple(0.50f, 0.22f, 0.10f),
        Triple(0.76f, 0.24f, 0.07f),
        Triple(0.32f, 0.84f, 0.09f),
        Triple(0.64f, 0.86f, 0.11f),
    )
    waveSpots.forEachIndexed { idx, (fx, fy, w) ->
        val drift = sin(elapsedSec * 0.9f + idx * 1.4f) * 14f
        val x = fx * size.width + drift
        val y = fy * size.height
        val len = size.width * w
        drawLine(
            color = PaperWhite.copy(alpha = 0.24f),
            start = Offset(x - len / 2f, y),
            end = Offset(x + len / 2f, y),
            strokeWidth = 6f,
            cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.drawPadConnectorPath(pads: List<LilypadNode>) {
    for (i in 0 until pads.lastIndex) {
        val a = pads[i]
        val b = pads[i + 1]
        for (step in 1..3) {
            val t = step / 4f
            drawCircle(
                color = PaperWhite.copy(alpha = 0.42f),
                radius = 5.5f,
                center = Offset(
                    x = (a.xNorm + (b.xNorm - a.xNorm) * t) * size.width,
                    y = (a.yNorm + (b.yNorm - a.yNorm) * t) * size.height,
                ),
            )
        }
    }
}

@Composable
private fun LilypadArtwork(
    notchAngleDeg: Float,
    isNextTarget: Boolean,
    hasLotus: Boolean,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension * 0.40f
        val outline = Stroke(
            width = (r * 0.11f).coerceAtLeast(3.5f),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        )

        // Warm golden halo on the next glowing lilypad
        if (isNextTarget) {
            drawCircle(
                color = ToySun.copy(alpha = 0.48f),
                radius = r * 1.24f,
                center = Offset(cx, cy),
            )
            drawCircle(
                color = ToySun,
                radius = r * 1.12f,
                center = Offset(cx, cy),
                style = Stroke(width = 6f),
            )
        }

        // Shadow on water
        drawCircle(
            color = InkNavy.copy(alpha = 0.22f),
            radius = r,
            center = Offset(cx, cy + r * 0.10f),
        )

        // Classic notched lilypad
        rotate(degrees = notchAngleDeg, pivot = Offset(cx, cy)) {
            val topLeft = Offset(cx - r, cy - r)
            val arcSize = Size(r * 2f, r * 2f)
            drawArc(
                color = if (isNextTarget) ToyLime else ToyMeadow,
                startAngle = 22f,
                sweepAngle = 316f,
                useCenter = true,
                topLeft = topLeft,
                size = arcSize,
            )
            drawArc(
                color = InkNavy,
                startAngle = 22f,
                sweepAngle = 316f,
                useCenter = true,
                topLeft = topLeft,
                size = arcSize,
                style = outline,
            )
            // Soft vein lines
            for (angleDeg in listOf(90f, 160f, 230f, 300f)) {
                val rad = angleDeg * (PI / 180.0)
                drawLine(
                    color = ToyLilypadDeep.copy(alpha = 0.55f),
                    start = Offset(cx, cy),
                    end = Offset(
                        cx + (cos(rad) * r * 0.72f).toFloat(),
                        cy + (sin(rad) * r * 0.72f).toFloat(),
                    ),
                    strokeWidth = 3f,
                    cap = StrokeCap.Round,
                )
            }
        }

        if (hasLotus) {
            for (i in 0 until 6) {
                val deg = i * 60f
                rotate(degrees = deg, pivot = Offset(cx, cy)) {
                    drawOval(
                        color = ToyPink,
                        topLeft = Offset(cx - r * 0.18f, cy - r * 0.54f),
                        size = Size(r * 0.36f, r * 0.52f),
                    )
                    drawOval(
                        color = InkNavy,
                        topLeft = Offset(cx - r * 0.18f, cy - r * 0.54f),
                        size = Size(r * 0.36f, r * 0.52f),
                        style = Stroke(width = 3f),
                    )
                }
            }
            drawCircle(ToySun, r * 0.18f, Offset(cx, cy))
            drawCircle(InkNavy, r * 0.18f, Offset(cx, cy), style = Stroke(width = 3f))
        }
    }
}

@Composable
private fun PondCloudArtwork(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val outline = Stroke(width = 4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawCircle(ToySkySoft, h * 0.28f, Offset(w * 0.30f, h * 0.56f))
        drawCircle(ToySkySoft, h * 0.34f, Offset(w * 0.52f, h * 0.44f))
        drawCircle(ToySkySoft, h * 0.26f, Offset(w * 0.74f, h * 0.56f))
        drawRoundRect(
            color = ToySkySoft,
            topLeft = Offset(w * 0.16f, h * 0.48f),
            size = Size(w * 0.68f, h * 0.36f),
            cornerRadius = CornerRadius(h * 0.20f, h * 0.20f),
        )
        drawCircle(InkNavy, 4f, Offset(w * 0.44f, h * 0.56f))
        drawCircle(InkNavy, 4f, Offset(w * 0.60f, h * 0.56f))
        val smile = Path().apply {
            moveTo(w * 0.46f, h * 0.67f)
            quadraticTo(w * 0.52f, h * 0.76f, w * 0.58f, h * 0.67f)
        }
        drawPath(smile, InkNavy, style = outline)
    }
}

@Composable
private fun DragonflyArtwork(
    wingFlap: Float,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val u = size.minDimension * 0.38f
        val outline = Stroke(width = 3.5f, cap = StrokeCap.Round)
        val deg = 14f + wingFlap * 10f
        rotate(-deg, pivot = Offset(cx, cy)) {
            drawOval(PaperWhite.copy(alpha = 0.90f), Offset(cx - u * 1.1f, cy - u * 0.26f), Size(u * 0.98f, u * 0.40f))
            drawOval(InkNavy, Offset(cx - u * 1.1f, cy - u * 0.26f), Size(u * 0.98f, u * 0.40f), style = outline)
        }
        rotate(deg, pivot = Offset(cx, cy)) {
            drawOval(PaperWhite.copy(alpha = 0.90f), Offset(cx + u * 0.12f, cy - u * 0.26f), Size(u * 0.98f, u * 0.40f))
            drawOval(InkNavy, Offset(cx + u * 0.12f, cy - u * 0.26f), Size(u * 0.98f, u * 0.40f), style = outline)
        }
        drawRoundRect(ToySun, Offset(cx - u * 0.16f, cy - u * 0.55f), Size(u * 0.32f, u * 1.35f), CornerRadius(12f, 12f))
        drawRoundRect(InkNavy, Offset(cx - u * 0.16f, cy - u * 0.55f), Size(u * 0.32f, u * 1.35f), CornerRadius(12f, 12f), style = outline)
        drawCircle(ToyTeal, u * 0.26f, Offset(cx, cy - u * 0.52f))
        drawCircle(InkNavy, u * 0.26f, Offset(cx, cy - u * 0.52f), style = outline)
    }
}

@Composable
private fun CattailsArtwork(
    swayRad: Float,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val bases = listOf(0.26f to 0.72f, 0.52f to 0.88f, 0.76f to 0.66f)
        bases.forEachIndexed { idx, (fx, hf) ->
            val bx = fx * size.width
            val by = size.height * 0.96f
            val tx = bx + sin(swayRad + idx * 0.6f) * 10f
            val ty = by - size.height * hf
            drawLine(ToyLilypadDeep, Offset(bx, by), Offset(tx, ty), strokeWidth = 7f, cap = StrokeCap.Round)
            drawRoundRect(ToyHoney, Offset(tx - 8f, ty - 4f), Size(16f, 28f), CornerRadius(8f, 8f))
            drawRoundRect(InkNavy, Offset(tx - 8f, ty - 4f), Size(16f, 28f), CornerRadius(8f, 8f), style = Stroke(width = 3f))
        }
    }
}

/**
 * Hub emblem showing a bright green lilypad with a pink lotus blossom.
 */
@Composable
fun LilypadHopBadgeIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val u = size.minDimension * 0.42f
        val outline = Stroke(
            width = (u * 0.11f).coerceAtLeast(3f),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        )

        drawCircle(ToySky.copy(alpha = 0.45f), u * 0.98f, Offset(cx, cy))
        val padTopLeft = Offset(cx - u * 0.86f, cy - u * 0.76f)
        val padSize = Size(u * 1.72f, u * 1.52f)
        drawArc(ToyLime, 25f, 310f, true, padTopLeft, padSize)
        drawArc(InkNavy, 25f, 310f, true, padTopLeft, padSize, style = outline)

        for (deg in listOf(0f, 60f, 120f, 180f, 240f, 300f)) {
            rotate(degrees = deg, pivot = Offset(cx, cy - u * 0.08f)) {
                drawOval(
                    color = ToyPink,
                    topLeft = Offset(cx - u * 0.16f, cy - u * 0.54f),
                    size = Size(u * 0.32f, u * 0.46f),
                )
                drawOval(
                    color = InkNavy,
                    topLeft = Offset(cx - u * 0.16f, cy - u * 0.54f),
                    size = Size(u * 0.32f, u * 0.46f),
                    style = Stroke(width = (u * 0.08f).coerceAtLeast(2.5f)),
                )
            }
        }
        drawCircle(ToySun, u * 0.18f, Offset(cx, cy - u * 0.08f))
        drawCircle(InkNavy, u * 0.18f, Offset(cx, cy - u * 0.08f), style = Stroke(width = (u * 0.08f).coerceAtLeast(2.5f)))
    }
}
