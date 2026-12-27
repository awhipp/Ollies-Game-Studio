package com.example.gamelets.bubbles

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.SoundEffect
import com.example.gamelets.GameletAudioCallbacks
import com.example.gamelets.numberWordResId
import com.example.ui.components.SparkleBurstOverlay
import com.example.ui.theme.CreamBackground
import com.example.ui.theme.InkNavy
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.ToyBerry
import com.example.ui.theme.ToyCoral
import com.example.ui.theme.ToyMeadow
import com.example.ui.theme.ToyOrange
import com.example.ui.theme.ToyPink
import com.example.ui.theme.ToyPinkSoft
import com.example.ui.theme.ToySky
import com.example.ui.theme.ToySkySoft
import com.example.ui.theme.ToySun
import com.example.ui.theme.ToyTeal
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private data class BubblePopBurst(
    val id: Long,
    val centerX: Float,
    val centerY: Float,
    val sizePx: Float,
    val color: Color,
)

private fun bubbleColor(palette: BubblePaletteColor): Color = when (palette) {
    BubblePaletteColor.PINK -> ToyPink
    BubblePaletteColor.SKY -> ToySky
    BubblePaletteColor.MINT -> ToyTeal
    BubblePaletteColor.SUN -> ToySun
    BubblePaletteColor.BERRY -> ToyBerry
    BubblePaletteColor.CORAL -> ToyCoral
    BubblePaletteColor.ORANGE -> ToyOrange
}

/**
 * Offline, zero-penalty sensory Bubble Pop gamelet. Slow glossy bubbles drift
 * gently upward with horizontal sway; multi-touch taps pop bubbles immediately
 * with POP audio, sparkle bursts, and cycling 1–10 spoken counts (respecting
 * VoiceMode.OFF). Giant bubbles wobble/grow across 3 taps then split into 3 minis.
 */
@Composable
fun BubblePopGameletScreen(
    audio: GameletAudioCallbacks,
    modifier: Modifier = Modifier,
) {
    val resources = LocalResources.current
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current

    var simState by remember { mutableStateOf(createInitialBubblePopState()) }
    var playfieldSize by remember { mutableStateOf(IntSize.Zero) }
    var nextBurstId by remember { mutableLongStateOf(1L) }
    val activeBursts = remember { mutableStateListOf<BubblePopBurst>() }

    val handleTapResult by rememberUpdatedState<(BubbleTapResult) -> Unit> { result ->
        if (result.outcome == BubbleTapOutcome.MISS) return@rememberUpdatedState
        simState = result.nextState
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        audio.playEffect(SoundEffect.POP)

        val tint = result.hitColor?.let { bubbleColor(it) } ?: ToyPink
        val burstDiameter = (result.hitRadiusPx * 3.1f).coerceAtLeast(with(density) { 128.dp.toPx() })
        val burstId = nextBurstId++
        if (activeBursts.size >= 12) {
            activeBursts.removeAt(0)
        }
        activeBursts.add(
            BubblePopBurst(
                id = burstId,
                centerX = result.hitXPx,
                centerY = result.hitYPx,
                sizePx = burstDiameter,
                color = tint,
            ),
        )

        when (result.outcome) {
            BubbleTapOutcome.GIANT_WOBBLE -> Unit
            BubbleTapOutcome.GIANT_BURST -> {
                audio.playEffect(SoundEffect.SPARKLE)
                audio.speakPrompt(resources.getString(R.string.bubbles_big_pop_announcement))
            }
            BubbleTapOutcome.POPPED -> {
                val count = result.spokenCount
                if (count != null) {
                    audio.speakPrompt(resources.getString(numberWordResId(count)))
                }
            }
            BubbleTapOutcome.MISS -> Unit
        }
    }

    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            val nowNanos = withFrameNanos { it }
            if (lastNanos != 0L) {
                val dtSec = ((nowNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                simState = stepBubbleSimulation(simState, dtSec)
            }
            lastNanos = nowNanos
        }
    }

    val playfieldDescription = stringResource(R.string.bubbles_playfield_description)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(ToySkySoft, CreamBackground, ToyPinkSoft.copy(alpha = 0.5f)),
                ),
            )
            .onSizeChanged { playfieldSize = it }
            .testTag("bubbles_playfield")
            .semantics {
                contentDescription = playfieldDescription
                role = Role.Button
                onClick(label = playfieldDescription) {
                    val w = playfieldSize.width.toFloat().coerceAtLeast(1f)
                    val h = playfieldSize.height.toFloat().coerceAtLeast(1f)
                    handleTapResult(popTopAccessibleBubble(simState, w, h))
                    true
                }
            }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        val w = size.width.toFloat()
                        val h = size.height.toFloat()
                        for (change in event.changes) {
                            if (change.pressed && !change.previousPressed) {
                                val result = tapBubbleField(
                                    state = simState,
                                    touchX = change.position.x,
                                    touchY = change.position.y,
                                    widthPx = w,
                                    heightPx = h,
                                )
                                if (result.outcome != BubbleTapOutcome.MISS) {
                                    handleTapResult(result)
                                    change.consume()
                                }
                            }
                        }
                    }
                }
            },
    ) {
        // Soft clouds + floating glossy soap bubbles
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawDecorativeClouds()
            simState.bubbles.forEach { bubble ->
                drawStorybookBubble(bubble)
            }
        }

        // Positioned sparkle bursts on every popped bubble
        activeBursts.forEach { burst ->
            key(burst.id) {
                LaunchedEffect(burst.id) {
                    delay(580L)
                    activeBursts.removeAll { it.id == burst.id }
                }
                val sizeDp = with(density) { burst.sizePx.toDp() }
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = (burst.centerX - burst.sizePx / 2f).roundToInt(),
                                y = (burst.centerY - burst.sizePx / 2f).roundToInt(),
                            )
                        }
                        .size(sizeDp),
                ) {
                    SparkleBurstOverlay(
                        trigger = burst.id.toInt().coerceAtLeast(1),
                        burstColors = listOf(burst.color, ToySun, ToySky, PaperWhite),
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawDecorativeClouds() {
    val cloudColor = PaperWhite.copy(alpha = 0.65f)
    val w = size.width
    val h = size.height

    val clusters = listOf(
        Triple(w * 0.14f, h * 0.22f, size.minDimension * 0.08f),
        Triple(w * 0.80f, h * 0.18f, size.minDimension * 0.09f),
        Triple(w * 0.50f, h * 0.86f, size.minDimension * 0.075f),
    )
    clusters.forEach { (cx, cy, r) ->
        drawCircle(cloudColor, r, Offset(cx, cy))
        drawCircle(cloudColor, r * 0.78f, Offset(cx - r * 0.85f, cy + r * 0.18f))
        drawCircle(cloudColor, r * 0.82f, Offset(cx + r * 0.88f, cy + r * 0.16f))
    }
}

private fun DrawScope.drawStorybookBubble(bubble: BubbleEntity) {
    val tint = bubbleColor(bubble.color)
    val cx = bubble.centerXPx(size.width)
    val cy = bubble.centerYPx(size.height)
    val baseR = bubble.radiusPx(size.width, size.height)

    // Playful squash-and-stretch wobble after tapping a giant bubble
    val wobbleWave = if (bubble.wobbleTimerSec > 0f) {
        sin(bubble.wobbleTimerSec * 36f) * 0.14f * (bubble.wobbleTimerSec / 0.45f)
    } else {
        0f
    }
    val rx = baseR * (1f + wobbleWave)
    val ry = baseR * (1f - wobbleWave * 0.85f)
    val topLeft = Offset(cx - rx, cy - ry)
    val ovalSize = Size(rx * 2f, ry * 2f)

    // Soft translucent tinted body
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(
                PaperWhite.copy(alpha = 0.52f),
                tint.copy(alpha = 0.28f),
                tint.copy(alpha = 0.52f),
            ),
            center = Offset(cx - rx * 0.22f, cy - ry * 0.22f),
            radius = baseR * 1.2f,
        ),
        topLeft = topLeft,
        size = ovalSize,
    )

    // Iridescent inner rim + crisp subtle outline for visibility on bright skies
    drawOval(
        color = tint.copy(alpha = 0.78f),
        topLeft = topLeft,
        size = ovalSize,
        style = Stroke(width = (baseR * 0.085f).coerceAtLeast(3f)),
    )
    drawOval(
        color = InkNavy.copy(alpha = 0.16f),
        topLeft = topLeft,
        size = ovalSize,
        style = Stroke(width = 2.2f),
    )

    // Glossy specular crescent & mini shine dot
    drawArc(
        color = PaperWhite.copy(alpha = 0.88f),
        startAngle = 200f,
        sweepAngle = 62f,
        useCenter = false,
        topLeft = Offset(cx - rx * 0.72f, cy - ry * 0.72f),
        size = Size(rx * 1.44f, ry * 1.44f),
        style = Stroke(
            width = (baseR * 0.14f).coerceAtLeast(4f),
            cap = StrokeCap.Round,
        ),
    )
    drawCircle(
        color = PaperWhite.copy(alpha = 0.80f),
        radius = (baseR * 0.10f).coerceAtLeast(3f),
        center = Offset(cx + rx * 0.42f, cy + ry * 0.36f),
    )

    // Giant bubble shows playful rainbow halo ring + tap progress dots
    if (bubble.kind == BubbleKind.GIANT) {
        drawOval(
            color = ToySun.copy(alpha = 0.72f),
            topLeft = Offset(cx - rx * 1.09f, cy - ry * 1.09f),
            size = Size(rx * 2.18f, ry * 2.18f),
            style = Stroke(width = 4f),
        )
        val dotCount = bubble.tapsRequired
        val dotSpacing = baseR * 0.36f
        val startX = cx - dotSpacing * (dotCount - 1) / 2f
        val dotY = cy + ry * 0.08f
        for (i in 0 until dotCount) {
            val filled = i < bubble.tapsTaken
            drawCircle(
                color = if (filled) ToySun else PaperWhite.copy(alpha = 0.75f),
                radius = (baseR * 0.11f).coerceAtLeast(5f),
                center = Offset(startX + i * dotSpacing, dotY),
            )
            drawCircle(
                color = InkNavy.copy(alpha = 0.45f),
                radius = (baseR * 0.11f).coerceAtLeast(5f),
                center = Offset(startX + i * dotSpacing, dotY),
                style = Stroke(width = 2.5f),
            )
        }
    }
}

/**
 * Vector hub badge showing clustered glossy pastel soap bubbles with specular highlights.
 */
@Composable
fun BubblePopBadgeIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val u = size.minDimension * 0.42f

        val bubbles = listOf(
            Triple(Offset(cx - u * 0.24f, cy - u * 0.10f), u * 0.62f, ToyPink),
            Triple(Offset(cx + u * 0.44f, cy - u * 0.38f), u * 0.36f, ToySky),
            Triple(Offset(cx + u * 0.38f, cy + u * 0.44f), u * 0.42f, ToyTeal),
            Triple(Offset(cx - u * 0.56f, cy + u * 0.56f), u * 0.22f, ToySun),
        )

        bubbles.forEach { (center, r, color) ->
            drawCircle(color.copy(alpha = 0.36f), r, center)
            drawCircle(color, r, center, style = Stroke(width = (r * 0.16f).coerceAtLeast(2.5f)))
            drawCircle(InkNavy.copy(alpha = 0.30f), r, center, style = Stroke(width = 2f))
            drawArc(
                color = PaperWhite.copy(alpha = 0.92f),
                startAngle = 200f,
                sweepAngle = 60f,
                useCenter = false,
                topLeft = Offset(center.x - r * 0.66f, center.y - r * 0.66f),
                size = Size(r * 1.32f, r * 1.32f),
                style = Stroke(width = (r * 0.20f).coerceAtLeast(2.5f), cap = StrokeCap.Round),
            )
            drawCircle(
                color = PaperWhite.copy(alpha = 0.85f),
                radius = r * 0.13f,
                center = Offset(center.x + r * 0.38f, center.y + r * 0.34f),
            )
        }

        // Tiny sparkle star dots around top-left
        val sparkleCenter = Offset(cx - u * 0.62f, cy - u * 0.60f)
        for (i in 0 until 4) {
            val angle = i * PI / 2.0
            drawLine(
                color = ToyMeadow,
                start = sparkleCenter,
                end = Offset(
                    sparkleCenter.x + (cos(angle) * u * 0.18f).toFloat(),
                    sparkleCenter.y + (sin(angle) * u * 0.18f).toFloat(),
                ),
                strokeWidth = 3f,
                cap = StrokeCap.Round,
            )
        }
    }
}
