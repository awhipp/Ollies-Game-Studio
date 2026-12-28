package com.example.gamelets.lettertrace

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.SoundEffect
import com.example.gamelets.GameletAudioCallbacks
import com.example.ui.components.SparkleBurstOverlay
import com.example.ui.components.ToyPillButton
import com.example.ui.theme.InkNavy
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.ToyCoral
import com.example.ui.theme.ToyCoralDeep
import com.example.ui.theme.ToyMagenta
import com.example.ui.theme.ToyMagentaDeep
import com.example.ui.theme.ToyMagentaSoft
import com.example.ui.theme.ToyMeadow
import com.example.ui.theme.ToySky
import com.example.ui.theme.ToySkyDeep
import com.example.ui.theme.WarmSandSurface
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private fun traceColorLabelRes(color: TraceColor): Int = when (color) {
    TraceColor.RAINBOW -> R.string.lettertrace_color_rainbow
    TraceColor.RED -> R.string.color_red
    TraceColor.ORANGE -> R.string.color_orange
    TraceColor.YELLOW -> R.string.color_yellow
    TraceColor.GREEN -> R.string.color_green
    TraceColor.BLUE -> R.string.color_blue
    TraceColor.PURPLE -> R.string.color_purple
    TraceColor.PINK -> R.string.color_pink
}

/**
 * Finger-paint over giant bubble letters. Speech is limited to palette picks,
 * A–Z strip picks and completion; drawing and buttons are SFX-only.
 */
@Composable
fun LetterTraceGameletScreen(
    audio: GameletAudioCallbacks,
    modifier: Modifier = Modifier,
) {
    var state by remember { mutableStateOf(LetterTraceState()) }
    var sparkle by remember { mutableIntStateOf(0) }

    fun commit(points: List<TracePoint>, color: TraceColor) {
        val result = addTraceStroke(state, TraceStroke(points, color))
        state = result.state
        if (result.justCompleted) {
            sparkle++
            audio.playEffect(SoundEffect.SPARKLE)
            audio.speakItem(state.letter.toString(), state.letter - 'A')
        }
    }

    fun change(next: LetterTraceState, effect: SoundEffect) {
        state = next
        audio.playEffect(effect)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .background(Brush.verticalGradient(colors = listOf(ToyMagentaSoft, WarmSandSurface)))
            .padding(start = 16.dp, end = 16.dp, top = 52.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().weight(1f),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ColorDock(
                selected = state.color,
                onSelect = { color, name ->
                    state = state.copy(color = color)
                    audio.speakItem(name, color.ordinal)
                },
            )

            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxHeight().aspectRatio(1f)) {
                TraceCanvas(state = state, onStroke = ::commit)
                SparkleBurstOverlay(trigger = sparkle)
            }

            Column(
                modifier = Modifier.width(132.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ToyPillButton(
                    text = stringResource(
                        if (state.lowercase) R.string.lettertrace_case_lower else R.string.lettertrace_case_upper,
                    ),
                    onClick = { change(toggleTraceCase(state), SoundEffect.POP) },
                    backgroundColor = ToyMagenta,
                    shadowColor = ToyMagentaDeep,
                    testTag = "lettertrace_case_toggle",
                )
                ToyPillButton(
                    text = stringResource(R.string.lettertrace_next),
                    onClick = { change(stepTraceLetter(state, 1), SoundEffect.POP) },
                    // Turns green once the letter is traced, inviting the next one.
                    backgroundColor = if (state.celebrated) ToyMeadow else PaperWhite,
                    shadowColor = if (state.celebrated) InkNavy else Color(0xFFD9C9AB),
                    contentColor = InkNavy,
                    testTag = "lettertrace_next",
                )
                ToyPillButton(
                    text = stringResource(R.string.lettertrace_prev),
                    onClick = { change(stepTraceLetter(state, -1), SoundEffect.POP) },
                    backgroundColor = PaperWhite,
                    shadowColor = Color(0xFFD9C9AB),
                    contentColor = InkNavy,
                    testTag = "lettertrace_prev",
                )
                ToyPillButton(
                    text = stringResource(R.string.lettertrace_undo),
                    onClick = { if (state.strokes.isNotEmpty()) change(undoTrace(state), SoundEffect.UNDO) },
                    backgroundColor = ToySky,
                    shadowColor = ToySkyDeep,
                    testTag = "lettertrace_undo",
                )
                ToyPillButton(
                    text = stringResource(R.string.lettertrace_clear),
                    onClick = { if (state.strokes.isNotEmpty()) change(clearTrace(state), SoundEffect.CLEAR_PAGE) },
                    backgroundColor = ToyCoral,
                    shadowColor = ToyCoralDeep,
                    testTag = "lettertrace_clear",
                )
            }
        }

        LetterStrip(
            state = state,
            onSelect = { letter ->
                state = selectTraceLetter(state, letter)
                audio.speakItem(letter.toString(), letter - 'A')
            },
        )
    }
}

@Composable
private fun ColorDock(selected: TraceColor, onSelect: (TraceColor, String) -> Unit) {
    Column(
        modifier = Modifier.width(132.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TraceColor.entries.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEach { color ->
                    val name = stringResource(traceColorLabelRes(color))
                    Canvas(
                        modifier = Modifier
                            .size(58.dp)
                            .testTag("lettertrace_color_${color.id}")
                            .clip(CircleShape)
                            .clickable(role = Role.RadioButton) { onSelect(color, name) }
                            .semantics { contentDescription = name },
                    ) {
                        val r = size.minDimension / 2f
                        if (color == selected) drawCircle(InkNavy, r)
                        val dot = if (color == selected) r * 0.76f else r * 0.9f
                        drawCircle(traceBrush(color), dot)
                        drawCircle(PaperWhite, dot, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 4f))
                    }
                }
            }
        }
    }
}

@Composable
private fun TraceCanvas(state: LetterTraceState, onStroke: (List<TracePoint>, TraceColor) -> Unit) {
    val latestColor by androidx.compose.runtime.rememberUpdatedState(state.color)
    val latestOnStroke by androidx.compose.runtime.rememberUpdatedState(onStroke)
    val live = remember { mutableStateListOf<TracePoint>() }
    var liveColor by remember { mutableStateOf(state.color) }
    val brushWidth = with(LocalDensity.current) { 30.dp.toPx() }
    val drift by rememberInfiniteTransition(label = "traceHint").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 1600, easing = LinearEasing)),
        label = "traceHintDrift",
    )
    val description = stringResource(R.string.lettertrace_canvas_description, state.letter.toString())
    // The hint points at the first pen stroke that still needs tracing.
    val hintStroke = remember(state.glyph, state.strokes) {
        val index = strokeCoverage(state.glyph, state.strokes).indexOfFirst { it < 0.5f }
        LetterGlyphs.getValue(state.glyph).getOrNull(index)
    }

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = PaperWhite,
        border = BorderStroke(4.dp, InkNavy),
        modifier = Modifier.fillMaxSize(),
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(28.dp))
                .testTag("lettertrace_canvas")
                .semantics { contentDescription = description }
                .pointerInput(Unit) {
                    fun normalized(position: Offset) =
                        TracePoint(position.x / size.width, position.y / size.height)
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        liveColor = latestColor
                        live.clear()
                        live.add(normalized(down.position))
                        drag(down.id) { change ->
                            change.consume()
                            live.add(normalized(change.position))
                        }
                        latestOnStroke(live.toList(), liveColor)
                        live.clear()
                    }
                },
        ) {
            drawBubbleLetter(state.glyph)
            state.strokes.forEach { drawFingerStroke(it.points, traceBrush(it.color), brushWidth) }
            drawFingerStroke(live, traceBrush(liveColor), brushWidth)
            if (hintStroke != null) drawStartHint(hintStroke, drift)
        }
    }
}

/** Green start dot plus an arrow drifting along the first stretch of the stroke. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawStartHint(path: List<TracePoint>, drift: Float) {
    val points = path.map { Offset(it.x * size.width, it.y * size.height) }
    val dotRadius = size.minDimension * 0.032f
    drawCircle(ToyMeadow, dotRadius, points.first())
    drawCircle(InkNavy, dotRadius, points.first(), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 4f))

    var remaining = drift * size.minDimension * 0.2f + dotRadius * 1.6f
    for (i in 1 until points.size) {
        val a = points[i - 1]
        val b = points[i]
        val length = hypot(b.x - a.x, b.y - a.y)
        if (remaining <= length) {
            val tip = a + (b - a) * (remaining / length)
            val angle = atan2(b.y - a.y, b.x - a.x)
            fun wing(offset: Float) = tip - Offset(cos(angle + offset), sin(angle + offset)) * dotRadius * 1.5f
            val arrow = Path().apply {
                moveTo(tip.x, tip.y)
                wing(0.6f).let { lineTo(it.x, it.y) }
                wing(-0.6f).let { lineTo(it.x, it.y) }
                close()
            }
            drawPath(arrow, InkNavy.copy(alpha = 1f - drift * 0.6f))
            return
        }
        remaining -= length
    }
}

@Composable
private fun LetterStrip(state: LetterTraceState, onSelect: (Char) -> Unit) {
    val scroll = rememberScrollState()
    val pitch = with(LocalDensity.current) { 66.dp.roundToPx() }
    // Keeps the current letter in view when Prev / Next walks past the edge.
    LaunchedEffect(state.letter) {
        val start = (state.letter - 'A') * pitch
        if (start < scroll.value || start + pitch > scroll.value + scroll.viewportSize) {
            scroll.animateScrollTo(start - scroll.viewportSize / 2)
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(scroll),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ('A'..'Z').forEach { letter ->
            val isSelected = state.letter == letter
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (isSelected) ToyMagenta else PaperWhite,
                border = BorderStroke(2.5.dp, InkNavy),
                modifier = Modifier
                    .size(58.dp)
                    .testTag("lettertrace_letter_${letter.lowercaseChar()}")
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(role = Role.Button) { onSelect(letter) },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = (if (state.lowercase) letter.lowercaseChar() else letter).toString(),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) PaperWhite else InkNavy,
                    )
                }
            }
        }
    }
}
