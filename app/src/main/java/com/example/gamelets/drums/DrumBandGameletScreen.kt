package com.example.gamelets.drums

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.DrumInstrument
import com.example.gamelets.GameletAudioCallbacks
import com.example.ui.components.SparkleBurstOverlay
import com.example.ui.theme.InkNavy
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.ToyBerry
import com.example.ui.theme.ToyBerryDeep
import com.example.ui.theme.ToyCrimson
import com.example.ui.theme.ToyCrimsonDeep
import com.example.ui.theme.ToyMeadow
import com.example.ui.theme.ToyMeadowDeep
import com.example.ui.theme.ToyOrange
import com.example.ui.theme.ToyOrangeDeep
import com.example.ui.theme.ToySky
import com.example.ui.theme.ToySkyDeep
import com.example.ui.theme.ToySun
import com.example.ui.theme.ToySunDeep
import kotlinx.coroutines.launch

private data class DrumPadPalette(
    val color: Color,
    val shadowColor: Color,
    val contentColor: Color,
    val labelRes: Int,
)

private fun drumPadPalette(instrument: DrumInstrument): DrumPadPalette = when (instrument) {
    DrumInstrument.CYMBAL -> DrumPadPalette(ToySun, ToySunDeep, InkNavy, R.string.drums_cymbal)
    DrumInstrument.TRIANGLE -> DrumPadPalette(ToySky, ToySkyDeep, InkNavy, R.string.drums_triangle)
    DrumInstrument.TAMBOURINE -> DrumPadPalette(ToyMeadow, ToyMeadowDeep, InkNavy, R.string.drums_tambourine)
    DrumInstrument.SNARE -> DrumPadPalette(ToyOrange, ToyOrangeDeep, InkNavy, R.string.drums_snare)
    DrumInstrument.BOOM_DRUM -> DrumPadPalette(ToyCrimson, ToyCrimsonDeep, PaperWhite, R.string.drums_boom_drum)
    DrumInstrument.WOODBLOCK -> DrumPadPalette(ToyBerry, ToyBerryDeep, PaperWhite, R.string.drums_woodblock)
}

/**
 * Offline, score-free multi-touch Toybox Drum Band. Six oversized percussion
 * pads trigger dedicated polyphonic offline PCM instruments with squash-and-stretch
 * dip, isolated dp-scaled ring ripples, crisp white emblem plates, sparkle bursts,
 * and ZERO TTS chatter.
 */
@Composable
fun DrumBandGameletScreen(
    audio: GameletAudioCallbacks,
    modifier: Modifier = Modifier,
) {
    val pads = DefaultDrumPads
    val strikeCounts = remember { mutableStateListOf(*Array(pads.size) { 0 }) }
    var pressedPads by remember { mutableStateOf(emptySet<Int>()) }
    val tracker = remember { DrumTouchTracker() }
    val haptics = LocalHapticFeedback.current

    val currentStrike by rememberUpdatedState<(Int) -> Unit> { padIndex ->
        if (padIndex in pads.indices) {
            strikeCounts[padIndex] = strikeCounts[padIndex] + 1
            audio.playDrum(pads[padIndex].instrument)
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .testTag("drum_playfield")
                .pointerInput(Unit) {
                    try {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Main)
                                var anyChange = false
                                for (change in event.changes) {
                                    if (change.pressed) {
                                        val padIndex = resolveDrumPadIndex(
                                            xPx = change.position.x,
                                            yPx = change.position.y,
                                            widthPx = size.width.toFloat(),
                                            heightPx = size.height.toFloat(),
                                        )
                                        val struck = tracker.onPointerMove(change.id.value, padIndex)
                                        if (struck != null) {
                                            currentStrike(struck)
                                        }
                                        change.consume()
                                        anyChange = true
                                    } else {
                                        tracker.onPointerUp(change.id.value)
                                        anyChange = true
                                    }
                                }
                                if (anyChange) {
                                    val nextPressed = tracker.activePadIndices()
                                    if (nextPressed != pressedPads) {
                                        pressedPads = nextPressed
                                    }
                                }
                            }
                        }
                    } finally {
                        tracker.clear()
                        pressedPads = emptySet()
                    }
                },
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                for (row in 0 until DRUM_GRID_ROWS) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        for (col in 0 until DRUM_GRID_COLS) {
                            val spec = pads[row * DRUM_GRID_COLS + col]
                            val palette = drumPadPalette(spec.instrument)
                            DrumPad(
                                spec = spec,
                                palette = palette,
                                isPressed = spec.index in pressedPads,
                                strikeCount = strikeCounts[spec.index],
                                onAccessibleTap = { currentStrike(spec.index) },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DrumPad(
    spec: DrumPadSpec,
    palette: DrumPadPalette,
    isPressed: Boolean,
    strikeCount: Int,
    onAccessibleTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = stringResource(palette.labelRes)
    val description = stringResource(R.string.drums_pad_description, label)
    val scaleXAnim = remember { Animatable(1f) }
    val scaleYAnim = remember { Animatable(1f) }

    LaunchedEffect(strikeCount) {
        if (strikeCount > 0) {
            // Bounded squash-and-stretch stays inside the 18dp grid gap without overlapping neighbors
            scaleXAnim.snapTo(1.04f)
            scaleYAnim.snapTo(0.93f)
            launch {
                scaleXAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium,
                    ),
                )
            }
            launch {
                scaleYAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium,
                    ),
                )
            }
        }
    }

    val pressOffset by animateDpAsState(
        targetValue = if (isPressed) 7.dp else 0.dp,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "drumPadPressOffset",
    )
    val shape = RoundedCornerShape(32.dp)
    val depth = 11.dp

    Box(
        modifier = modifier
            .testTag("drum_pad_${spec.instrument.id}")
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
                onClick(label = description) {
                    onAccessibleTap()
                    true
                }
            }
            .graphicsLayer {
                scaleX = scaleXAnim.value
                scaleY = scaleYAnim.value
            },
    ) {
        // Raised 3D drum pad base
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(top = depth)
                .clip(shape)
                .background(palette.shadowColor),
        )

        // Tactile drum face
        Surface(
            shape = shape,
            color = palette.color,
            border = BorderStroke(3.dp, InkNavy),
            modifier = Modifier
                .matchParentSize()
                .padding(bottom = depth)
                .offset { IntOffset(0, pressOffset.roundToPx()) },
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                DrumRippleOverlay(trigger = strikeCount)

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
                ) {
                    // Crisp white emblem plate ensures strong contrast for every instrument
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = PaperWhite.copy(alpha = 0.96f),
                        border = BorderStroke(3.dp, InkNavy),
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .aspectRatio(210f / 178f)
                            .widthIn(max = 210.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            DrumInstrumentIllustration(
                                instrument = spec.instrument,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                    Text(
                        text = label,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                SparkleBurstOverlay(
                    trigger = strikeCount,
                    burstColors = listOf(PaperWhite, ToySun, palette.color),
                )
            }
        }
    }
}

@Composable
private fun DrumRippleOverlay(
    trigger: Int,
    modifier: Modifier = Modifier,
) {
    val progress = remember { Animatable(1f) }
    LaunchedEffect(trigger) {
        if (trigger > 0) {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
            )
        }
    }

    if (progress.value < 0.99f && trigger > 0) {
        Canvas(modifier = modifier.fillMaxSize()) {
            val t = progress.value
            val radius = size.minDimension * (0.20f + 0.56f * t)
            val alpha = (1f - t).coerceIn(0f, 1f) * 0.72f
            val strokePx = (8.dp.toPx() * (1f - t * 0.5f)).coerceAtLeast(2.dp.toPx())
            drawCircle(
                color = PaperWhite.copy(alpha = alpha),
                radius = radius,
                style = Stroke(width = strokePx),
            )
        }
    }
}
