package com.example.gamelets.marblerun

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.SoundEffect
import com.example.gamelets.GameletAudioCallbacks
import com.example.gamelets.LaunchFrameTicker
import com.example.ui.components.ToyPillButton
import com.example.ui.theme.InkNavy
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.ToyBerry
import com.example.ui.theme.ToyBrown
import com.example.ui.theme.ToyCedar
import com.example.ui.theme.ToyCedarDeep
import com.example.ui.theme.ToyCedarSoft
import com.example.ui.theme.ToyCoral
import com.example.ui.theme.ToyMeadow
import com.example.ui.theme.ToyOrange
import com.example.ui.theme.ToySky
import com.example.ui.theme.ToySun
import com.example.ui.theme.ToySunDeep
import com.example.ui.theme.ToyTeal
import com.example.ui.theme.WarmSandSurface
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private fun styleLabelRes(style: MarbleStyle): Int = when (style) {
    MarbleStyle.WOODEN -> R.string.marblerun_style_wooden
    MarbleStyle.GLASS -> R.string.marblerun_style_glass
    MarbleStyle.STAR -> R.string.marblerun_style_star
}

private val PegColors = listOf(ToyCoral, ToySun, ToyMeadow, ToySky, ToyBerry, ToyOrange)

/**
 * Calm wooden tabletop Marble Run powered by pure-Kotlin 1/120s physics.
 * Inspired by Beep-Beep Track and Block Tower. Strictly zero TTS: rolling,
 * chime pegs, track switches, and finish bell emit tactile SFX & notes only.
 */
@Composable
fun WoodenMarbleRunGameletScreen(
    audio: GameletAudioCallbacks,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    var simState by remember { mutableStateOf(createInitialMarbleRunState()) }
    var boardSize by remember { mutableStateOf(IntSize.Zero) }
    val latestState by rememberUpdatedState(simState)
    val latestBoardSize by rememberUpdatedState(boardSize)

    LaunchFrameTicker { dtSec ->
        val result = stepMarbleRun(simState, dtSec)
        simState = result.nextState
        result.events.forEach { ev ->
            if (ev.noteIndex != null) {
                audio.playNote(ev.noteIndex)
            }
            if (ev.rangBell) {
                audio.playEffect(SoundEffect.CROSSING_DING)
            }
        }
    }

    val bellScale = remember { Animatable(1f) }
    LaunchedEffect(simState.bellRingTrigger) {
        if (simState.bellRingTrigger > 0) {
            bellScale.snapTo(1.18f)
            bellScale.animateTo(
                1f,
                spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
            )
        }
    }

    val countDesc = pluralStringResource(
        R.plurals.marblerun_count_description,
        simState.bellCount,
        simState.bellCount,
    )
    val playfieldDesc = stringResource(R.string.marblerun_playfield_description)

    Column(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .background(Brush.verticalGradient(colors = listOf(ToyCedarSoft, WarmSandSurface)))
            .padding(start = 20.dp, end = 20.dp, top = 48.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Control bar: Drop, Switch, Marble style pickers (mix-and-match), Pour Again, Bell Counter
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ToyPillButton(
                    text = stringResource(R.string.marblerun_drop_button),
                    onClick = {
                        simState = dropMarble(simState)
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        audio.playEffect(SoundEffect.BLOCK_DROP)
                    },
                    backgroundColor = ToyCedar,
                    shadowColor = ToyCedarDeep,
                    testTag = "marblerun_hopper",
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                )
                ToyPillButton(
                    text = stringResource(
                        if (simState.switchRight) R.string.marblerun_switch_right else R.string.marblerun_switch_left,
                    ),
                    onClick = {
                        simState = toggleDiverterSwitch(simState)
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        audio.playEffect(SoundEffect.SWITCH_CLICK)
                    },
                    backgroundColor = ToySun,
                    shadowColor = ToySunDeep,
                    contentColor = InkNavy,
                    testTag = "marblerun_switch",
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MarbleStyle.entries.forEach { style ->
                    val isActive = simState.selectedStyle == style
                    ToyPillButton(
                        text = stringResource(styleLabelRes(style)),
                        onClick = {
                            simState = selectMarbleStyle(simState, style)
                            audio.playNote(style.ordinal * 2)
                        },
                        backgroundColor = if (isActive) ToySky else PaperWhite,
                        shadowColor = if (isActive) Color(0xFF0277BD) else Color(0xFFD9C9AB),
                        contentColor = if (isActive) PaperWhite else InkNavy,
                        testTag = "marblerun_style_${style.id}",
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ToyPillButton(
                    text = stringResource(R.string.marblerun_pour_again),
                    onClick = {
                        simState = clearMarbleTray(simState)
                        audio.playEffect(SoundEffect.CLEAR_PAGE)
                    },
                    backgroundColor = ToyCoral,
                    shadowColor = Color(0xFFD63031),
                    testTag = "marblerun_pour_again",
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = PaperWhite,
                    border = BorderStroke(3.dp, InkNavy),
                    modifier = Modifier
                        .scale(bellScale.value)
                        .widthIn(min = 66.dp)
                        .heightIn(min = 48.dp)
                        .testTag("marblerun_count_badge")
                        .semantics { contentDescription = countDesc },
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = simState.bellCount.toString(),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = InkNavy,
                        )
                    }
                }
            }
        }

        // Main wooden marble run board
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = Color(0xFFF3E2C7),
            border = BorderStroke(5.dp, ToyCedarDeep),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .testTag("marblerun_playfield")
                .semantics { contentDescription = playfieldDesc }
                .onSizeChanged { boardSize = it }
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Main)
                            for (change in event.changes) {
                                if (change.pressed && !change.previousPressed) {
                                    val sz = latestBoardSize
                                    if (sz.width > 0 && sz.height > 0) {
                                        val scale = min(
                                            sz.width / MARBLE_WORLD_WIDTH,
                                            sz.height / MARBLE_WORLD_HEIGHT,
                                        )
                                        val ox = (sz.width - MARBLE_WORLD_WIDTH * scale) / 2f
                                        val oy = (sz.height - MARBLE_WORLD_HEIGHT * scale) / 2f
                                        val wx = (change.position.x - ox) / scale
                                        val wy = (change.position.y - oy) / scale
                                        if (hopMarbleAt(latestState, wx, wy)) {
                                            simState = nudgeMarbleAt(latestState, wx, wy)
                                            audio.playEffect(SoundEffect.BOING)
                                            change.consume()
                                        }
                                    }
                                }
                            }
                        }
                    }
                },
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val scale = min(size.width / MARBLE_WORLD_WIDTH, size.height / MARBLE_WORLD_HEIGHT)
                val ox = (size.width - MARBLE_WORLD_WIDTH * scale) / 2f
                val oy = (size.height - MARBLE_WORLD_HEIGHT * scale) / 2f
                fun pt(x: Float, y: Float) = Offset(ox + x * scale, oy + y * scale)

                // Top hopper funnel
                val hopperPath = Path().apply {
                    moveTo(pt(0.68f, 0.02f).x, pt(0.68f, 0.02f).y)
                    lineTo(pt(0.92f, 0.02f).x, pt(0.92f, 0.02f).y)
                    lineTo(pt(0.85f, 0.12f).x, pt(0.85f, 0.12f).y)
                    lineTo(pt(0.75f, 0.12f).x, pt(0.75f, 0.12f).y)
                    close()
                }
                drawPath(hopperPath, ToyCedar)
                drawPath(hopperPath, InkNavy, style = Stroke(width = 5f, join = StrokeJoin.Round))

                // Clear bottom catch tray backing
                drawRoundRect(
                    color = ToySky.copy(alpha = 0.18f),
                    topLeft = pt(0.24f, 0.77f),
                    size = Size(1.12f * scale, 0.125f * scale),
                    cornerRadius = CornerRadius(18f, 18f),
                )

                // Static wooden ramps
                StaticRunSegments.forEach { seg ->
                    val color = when {
                        seg.noteIndex == 0 -> ToyTeal
                        seg.noteIndex == 5 -> ToyOrange
                        else -> ToyCedar
                    }
                    drawLine(
                        color = InkNavy,
                        start = pt(seg.x1, seg.y1),
                        end = pt(seg.x2, seg.y2),
                        strokeWidth = 0.042f * scale,
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        color = color,
                        start = pt(seg.x1, seg.y1),
                        end = pt(seg.x2, seg.y2),
                        strokeWidth = 0.028f * scale,
                        cap = StrokeCap.Round,
                    )
                }

                // Active toggleable diverter gate
                val gate = diverterSegment(simState.switchRight)
                drawLine(
                    color = InkNavy,
                    start = pt(gate.x1, gate.y1),
                    end = pt(gate.x2, gate.y2),
                    strokeWidth = 0.046f * scale,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = ToySun,
                    start = pt(gate.x1, gate.y1),
                    end = pt(gate.x2, gate.y2),
                    strokeWidth = 0.030f * scale,
                    cap = StrokeCap.Round,
                )

                // Musical chime pegs
                RunChimePegs.forEach { peg ->
                    val c = pt(peg.x, peg.y)
                    val r = peg.radius * scale
                    drawCircle(PegColors[peg.id % PegColors.size], r, c)
                    drawCircle(PaperWhite.copy(alpha = 0.50f), r * 0.30f, c + Offset(-r * 0.25f, -r * 0.25f))
                    drawCircle(InkNavy, r, c, style = Stroke(width = 4f))
                }

                // Brass finish bell sitting above catch tray center
                val bellCenter = pt(0.80f, 0.76f)
                drawCircle(ToySun, 0.044f * scale, bellCenter)
                drawCircle(InkNavy, 0.044f * scale, bellCenter, style = Stroke(width = 4f))

                // Live marbles (per-entity styles!)
                simState.marbles.forEach { m ->
                    drawMarble(pt(m.x, m.y), MARBLE_RADIUS * scale, m.style, m.angleRad)
                }
            }
        }
    }
}

private fun DrawScope.drawMarble(
    center: Offset,
    radius: Float,
    style: MarbleStyle,
    angleRad: Float,
) {
    rotate(degrees = (angleRad * 180f / PI.toFloat()), pivot = center) {
        when (style) {
            MarbleStyle.WOODEN -> {
                drawCircle(Color(0xFFC77B42), radius, center)
                drawLine(
                    Color(0xFF964B1F),
                    Offset(center.x - radius * 0.65f, center.y - radius * 0.18f),
                    Offset(center.x + radius * 0.65f, center.y - radius * 0.18f),
                    strokeWidth = 4f,
                    cap = StrokeCap.Round,
                )
            }
            MarbleStyle.GLASS -> {
                drawCircle(ToySky, radius, center)
                drawCircle(ToyTeal, radius * 0.45f, center + Offset(radius * 0.18f, radius * 0.16f))
            }
            MarbleStyle.STAR -> {
                drawCircle(ToyBerry, radius, center)
                val star = Path().apply {
                    for (i in 0 until 10) {
                        val a = -PI / 2.0 + i * (PI / 5.0)
                        val r = if (i % 2 == 0) radius * 0.64f else radius * 0.28f
                        val x = center.x + (cos(a) * r).toFloat()
                        val y = center.y + (sin(a) * r).toFloat()
                        if (i == 0) moveTo(x, y) else lineTo(x, y)
                    }
                    close()
                }
                drawPath(star, ToySun)
            }
        }
        drawCircle(PaperWhite.copy(alpha = 0.60f), radius * 0.26f, center + Offset(-radius * 0.26f, -radius * 0.26f))
        drawCircle(InkNavy, radius, center, style = Stroke(width = 4f))
    }
}

/**
 * Hub emblem showing wooden ramps with a bright rolling glass marble.
 */
@Composable
fun MarbleRunBadgeIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val u = size.minDimension * 0.42f
        // Upper wooden ramp
        drawLine(InkNavy, Offset(cx - u * 0.86f, cy - u * 0.56f), Offset(cx + u * 0.84f, cy - u * 0.08f), strokeWidth = 18f, cap = StrokeCap.Round)
        drawLine(ToyCedar, Offset(cx - u * 0.86f, cy - u * 0.56f), Offset(cx + u * 0.84f, cy - u * 0.08f), strokeWidth = 11f, cap = StrokeCap.Round)
        // Lower wooden ramp
        drawLine(InkNavy, Offset(cx + u * 0.84f, cy + u * 0.14f), Offset(cx - u * 0.84f, cy + u * 0.62f), strokeWidth = 18f, cap = StrokeCap.Round)
        drawLine(ToySun, Offset(cx + u * 0.84f, cy + u * 0.14f), Offset(cx - u * 0.84f, cy + u * 0.62f), strokeWidth = 11f, cap = StrokeCap.Round)
        // Rolling marble
        val mCenter = Offset(cx - u * 0.10f, cy - u * 0.56f)
        drawCircle(ToySky, u * 0.30f, mCenter)
        drawCircle(PaperWhite.copy(alpha = 0.6f), u * 0.09f, mCenter + Offset(-u * 0.08f, -u * 0.08f))
        drawCircle(InkNavy, u * 0.30f, mCenter, style = Stroke(width = 4.5f))
        // Finish bell dot
        drawCircle(ToyCoral, u * 0.22f, Offset(cx - u * 0.52f, cy + u * 0.22f))
        drawCircle(InkNavy, u * 0.22f, Offset(cx - u * 0.52f, cy + u * 0.22f), style = Stroke(width = 4f))
    }
}
