package com.example.gamelets.xylophone

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.gamelets.GameletAudioCallbacks
import com.example.ui.components.SparkleBurstOverlay
import com.example.ui.theme.InkNavy
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.ToyBerry
import com.example.ui.theme.ToyBerryDeep
import com.example.ui.theme.ToyBrown
import com.example.ui.theme.ToyBrownDeep
import com.example.ui.theme.ToyCoral
import com.example.ui.theme.ToyCoralDeep
import com.example.ui.theme.ToyMeadow
import com.example.ui.theme.ToyMeadowDeep
import com.example.ui.theme.ToyOrange
import com.example.ui.theme.ToyOrangeDeep
import com.example.ui.theme.ToyPink
import com.example.ui.theme.ToyPinkDeep
import com.example.ui.theme.ToySky
import com.example.ui.theme.ToySkyDeep
import com.example.ui.theme.ToySun
import com.example.ui.theme.ToySunDeep
import com.example.ui.theme.ToyTeal
import com.example.ui.theme.ToyTealDeep

private data class XylophoneBarPalette(
    val color: Color,
    val shadowColor: Color,
    val labelColor: Color,
)

private val RainbowBarPalettes = listOf(
    XylophoneBarPalette(ToyCoral, ToyCoralDeep, PaperWhite),
    XylophoneBarPalette(ToyOrange, ToyOrangeDeep, PaperWhite),
    XylophoneBarPalette(ToySun, ToySunDeep, InkNavy),
    XylophoneBarPalette(ToyMeadow, ToyMeadowDeep, PaperWhite),
    XylophoneBarPalette(ToyTeal, ToyTealDeep, PaperWhite),
    XylophoneBarPalette(ToySky, ToySkyDeep, PaperWhite),
    XylophoneBarPalette(ToyBerry, ToyBerryDeep, PaperWhite),
    XylophoneBarPalette(ToyPink, ToyPinkDeep, PaperWhite),
)

/**
 * Offline, toddler-friendly 8-bar Rainbow Xylophone tuned to a C-major
 * pentatonic scale. Supports multi-touch taps and smooth glissando slides
 * with pure marimba chimes (no TTS chatter).
 */
@Composable
fun XylophoneGameletScreen(
    audio: GameletAudioCallbacks,
    modifier: Modifier = Modifier,
) {
    val bars = DefaultXylophoneBars
    val strikeCounts = remember { mutableStateListOf(*Array(bars.size) { 0 }) }
    var pressedBars by remember { mutableStateOf(emptySet<Int>()) }
    val tracker = remember { XylophoneTouchTracker() }
    val haptics = LocalHapticFeedback.current

    val currentStrike by rememberUpdatedState<(Int) -> Unit> { noteIndex ->
        if (noteIndex in strikeCounts.indices) {
            strikeCounts[noteIndex] = strikeCounts[noteIndex] + 1
            audio.playNote(noteIndex)
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 22.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .testTag("xylophone_playfield")
                .pointerInput(bars.size) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Main)
                            var anyChange = false
                            for (change in event.changes) {
                                if (change.pressed) {
                                    val barIndex = resolveXylophoneBarIndex(
                                        xPx = change.position.x,
                                        yPx = change.position.y,
                                        widthPx = size.width.toFloat(),
                                        heightPx = size.height.toFloat(),
                                        barCount = bars.size,
                                    )
                                    val struckBar = tracker.onPointerMove(change.id.value, barIndex)
                                    if (struckBar != null) {
                                        currentStrike(struckBar)
                                    }
                                    change.consume()
                                    anyChange = true
                                } else {
                                    tracker.onPointerUp(change.id.value)
                                    anyChange = true
                                }
                            }
                            if (anyChange) {
                                val nextPressed = tracker.activeBarIndices()
                                if (nextPressed != pressedBars) {
                                    pressedBars = nextPressed
                                }
                            }
                        }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            // Chunky wooden xylophone rails behind the rainbow bars
            Canvas(modifier = Modifier.fillMaxSize()) {
                val railHeight = (size.height * 0.085f).coerceIn(22f, 46f)
                val topRailY = size.height * 0.25f - railHeight / 2f
                val bottomRailY = size.height * 0.75f - railHeight / 2f
                val radius = CornerRadius(railHeight * 0.45f, railHeight * 0.45f)
                val outline = Stroke(
                    width = 5f,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                )

                listOf(topRailY, bottomRailY).forEach { y ->
                    // Shadow base
                    drawRoundRect(
                        color = ToyBrownDeep,
                        topLeft = Offset(0f, y + 6f),
                        size = Size(size.width, railHeight),
                        cornerRadius = radius,
                    )
                    // Main wood rail
                    drawRoundRect(
                        color = ToyBrown,
                        topLeft = Offset(0f, y),
                        size = Size(size.width, railHeight),
                        cornerRadius = radius,
                    )
                    // Subtle top highlight
                    drawRoundRect(
                        color = PaperWhite.copy(alpha = 0.20f),
                        topLeft = Offset(12f, y + 5f),
                        size = Size((size.width - 24f).coerceAtLeast(0f), railHeight * 0.28f),
                        cornerRadius = radius,
                    )
                    drawRoundRect(
                        color = InkNavy.copy(alpha = 0.28f),
                        topLeft = Offset(0f, y),
                        size = Size(size.width, railHeight),
                        cornerRadius = radius,
                        style = outline,
                    )
                }
            }

            // 8 vertical rainbow wooden bars
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                bars.forEachIndexed { index, spec ->
                    val palette = RainbowBarPalettes[index % RainbowBarPalettes.size]
                    XylophoneBar(
                        spec = spec,
                        palette = palette,
                        isPressed = index in pressedBars,
                        strikeCount = strikeCounts[index],
                        onAccessibleTap = { currentStrike(spec.noteIndex) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(spec.heightFraction),
                    )
                }
            }
        }
    }
}

@Composable
private fun XylophoneBar(
    spec: XylophoneBarSpec,
    palette: XylophoneBarPalette,
    isPressed: Boolean,
    strikeCount: Int,
    onAccessibleTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val description = stringResource(R.string.xylophone_bar_description, spec.noteLabel)
    val bounceScale = remember { Animatable(1f) }
    LaunchedEffect(strikeCount) {
        if (strikeCount > 0) {
            bounceScale.snapTo(0.92f)
            bounceScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            )
        }
    }

    val pressOffset by animateDpAsState(
        targetValue = if (isPressed) 6.dp else 0.dp,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "xylophoneBarPressOffset",
    )
    val shape = RoundedCornerShape(26.dp)
    val depth = 10.dp

    Box(
        modifier = modifier
            .testTag("xylophone_bar_${spec.noteIndex}")
            .semantics {
                contentDescription = description
                role = Role.Button
                onClick(label = description) {
                    onAccessibleTap()
                    true
                }
            }
            .scale(bounceScale.value),
    ) {
        // Raised 3D wooden base rim
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(top = depth)
                .clip(shape)
                .background(palette.shadowColor),
        )

        // Main painted wooden bar face
        Surface(
            shape = shape,
            color = palette.color,
            border = BorderStroke(3.dp, Color.White.copy(alpha = 0.55f)),
            modifier = Modifier
                .matchParentSize()
                .padding(bottom = depth)
                .offset { IntOffset(0, pressOffset.roundToPx()) },
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Soft vertical gloss strip
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 10.dp, top = 16.dp, bottom = 28.dp)
                        .fillMaxHeight()
                        .width(10.dp)
                        .clip(RoundedCornerShape(50))
                        .background(PaperWhite.copy(alpha = 0.24f)),
                )

                // Top & bottom peg dots + note label
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = 22.dp, horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    XylophonePeg()

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = spec.noteLabel,
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold,
                            color = palette.labelColor,
                        )
                        XylophonePeg()
                    }
                }

                SparkleBurstOverlay(
                    trigger = strikeCount,
                    burstColors = listOf(palette.color, ToySun, PaperWhite),
                )
            }
        }
    }
}

@Composable
private fun XylophonePeg() {
    Surface(
        shape = CircleShape,
        color = PaperWhite.copy(alpha = 0.88f),
        border = BorderStroke(2.dp, InkNavy.copy(alpha = 0.35f)),
        modifier = Modifier.size(20.dp),
    ) {}
}

/**
 * Vector hub badge showing 5 cheerful rainbow xylophone bars and a wooden mallet.
 */
@Composable
fun XylophoneBadgeIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val u = size.minDimension * 0.44f
        val outline = Stroke(
            width = (u * 0.10f).coerceAtLeast(2.5f),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        )

        val colors = listOf(ToyCoral, ToyOrange, ToySun, ToyMeadow, ToySky)
        val railW = u * 1.92f
        val railH = u * 0.18f

        // Two mini wooden rails
        listOf(-u * 0.32f, u * 0.30f).forEach { dy ->
            drawRoundRect(
                color = ToyBrown,
                topLeft = Offset(cx - railW / 2f, cy + dy - railH / 2f),
                size = Size(railW, railH),
                cornerRadius = CornerRadius(railH * 0.45f, railH * 0.45f),
            )
            drawRoundRect(
                color = InkNavy,
                topLeft = Offset(cx - railW / 2f, cy + dy - railH / 2f),
                size = Size(railW, railH),
                cornerRadius = CornerRadius(railH * 0.45f, railH * 0.45f),
                style = outline,
            )
        }

        // 5 tapering rainbow bars
        val barCount = colors.size
        val totalW = u * 1.66f
        val gap = u * 0.08f
        val barW = (totalW - gap * (barCount - 1)) / barCount
        val startX = cx - totalW / 2f
        colors.forEachIndexed { i, color ->
            val barH = u * (1.42f - i * 0.15f)
            val x = startX + i * (barW + gap)
            val y = cy - barH / 2f
            val r = CornerRadius(barW * 0.35f, barW * 0.35f)
            drawRoundRect(color, Offset(x, y), Size(barW, barH), r)
            drawRoundRect(InkNavy, Offset(x, y), Size(barW, barH), r, style = outline)
            drawCircle(PaperWhite, barW * 0.16f, Offset(x + barW / 2f, y + barW * 0.42f))
            drawCircle(PaperWhite, barW * 0.16f, Offset(x + barW / 2f, y + barH - barW * 0.42f))
        }

        // Cute tilted wooden mallet across the corner
        rotate(degrees = 32f, pivot = Offset(cx + u * 0.18f, cy + u * 0.08f)) {
            drawRoundRect(
                color = ToyBrownDeep,
                topLeft = Offset(cx + u * 0.10f, cy - u * 0.56f),
                size = Size(u * 0.14f, u * 1.18f),
                cornerRadius = CornerRadius(u * 0.07f, u * 0.07f),
            )
            drawCircle(ToyBerry, u * 0.22f, Offset(cx + u * 0.17f, cy - u * 0.58f))
            drawCircle(InkNavy, u * 0.22f, Offset(cx + u * 0.17f, cy - u * 0.58f), style = outline)
        }
    }
}
