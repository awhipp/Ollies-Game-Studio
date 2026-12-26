package com.example.gamelets.coloring

import androidx.annotation.StringRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.SoundEffect
import com.example.gamelets.GameletAudioCallbacks
import com.example.ui.theme.InkNavy
import com.example.ui.theme.InkNavyMuted
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.SoftBorder
import com.example.ui.theme.ToyBerry
import com.example.ui.theme.ToyBrown
import com.example.ui.theme.ToyCharcoal
import com.example.ui.theme.ToyCoral
import com.example.ui.theme.ToyCoralSoft
import com.example.ui.theme.ToyMeadow
import com.example.ui.theme.ToyOrange
import com.example.ui.theme.ToyPink
import com.example.ui.theme.ToySky
import com.example.ui.theme.ToySkySoft
import com.example.ui.theme.ToySun
import com.example.ui.theme.ToyTeal
import com.example.ui.theme.WarmSandSurface
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private data class CrayonChoice(
    val id: String,
    @StringRes val nameRes: Int,
    val color: Color,
    val noteIndex: Int,
)

private enum class BrushPreset(
    val id: String,
    @StringRes val labelRes: Int,
    val strokePx: Float,
    val dotDp: Int,
) {
    SMALL("small", R.string.coloring_size_small, 16f, 12),
    MEDIUM("medium", R.string.coloring_size_medium, 32f, 20),
    JUMBO("jumbo", R.string.coloring_size_large, 54f, 30),
}

private data class DrawnStroke(
    val points: List<Offset>,
    val color: Color,
    val strokeWidth: Float,
)

private val CrayonChoices = listOf(
    CrayonChoice("red", R.string.color_red, ToyCoral, 0),
    CrayonChoice("orange", R.string.color_orange, ToyOrange, 1),
    CrayonChoice("yellow", R.string.color_yellow, ToySun, 2),
    CrayonChoice("green", R.string.color_green, ToyMeadow, 3),
    CrayonChoice("teal", R.string.color_teal, ToyTeal, 4),
    CrayonChoice("blue", R.string.color_blue, ToySky, 5),
    CrayonChoice("purple", R.string.color_purple, ToyBerry, 6),
    CrayonChoice("pink", R.string.color_pink, ToyPink, 7),
    CrayonChoice("brown", R.string.color_brown, ToyBrown, 0),
    CrayonChoice("black", R.string.color_black, ToyCharcoal, 2),
)

@Composable
fun ColoringGameletScreen(
    audio: GameletAudioCallbacks,
    modifier: Modifier = Modifier,
) {
    var selectedCrayon by remember { mutableStateOf(CrayonChoices.first()) }
    var isEraser by remember { mutableStateOf(false) }
    var selectedBrush by remember { mutableStateOf(BrushPreset.MEDIUM) }
    var selectedTemplate by remember { mutableStateOf(ColoringTemplate.DINO) }

    val strokes = remember { mutableStateListOf<DrawnStroke>() }
    var activePoints by remember { mutableStateOf<List<Offset>>(emptyList()) }

    val canvasDescription = stringResource(R.string.coloring_canvas_description)
    val clearedText = stringResource(R.string.coloring_cleared_announcement)
    val eraserLabel = stringResource(R.string.coloring_eraser)

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Main landscape row: Left Crayon Palette | Center Paper Canvas | Right Brush & Undo/Clear Rail
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Left 2-column vibrant Crayon Palette
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = WarmSandSurface,
                border = BorderStroke(2.5.dp, SoftBorder),
                modifier = Modifier
                    .width(126.dp)
                    .fillMaxHeight(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.SpaceEvenly,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CrayonChoices.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            pair.forEach { crayon ->
                                val crayonName = stringResource(crayon.nameRes)
                                val isSelected = !isEraser && selectedCrayon.id == crayon.id
                                CrayonDotButton(
                                    color = crayon.color,
                                    contentDesc = stringResource(R.string.coloring_crayon_label, crayonName),
                                    isSelected = isSelected,
                                    testTag = "coloring_crayon_${crayon.id}",
                                    onClick = {
                                        isEraser = false
                                        selectedCrayon = crayon
                                        audio.speakItem(crayonName, crayon.noteIndex)
                                    },
                                )
                            }
                        }
                    }

                    // Eraser Pill
                    val eraserScale by animateFloatAsState(
                        targetValue = if (isEraser) 1.08f else 1f,
                        animationSpec = spring(),
                        label = "eraserScale",
                    )
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isEraser) ToyCoralSoft else PaperWhite,
                        border = BorderStroke(
                            width = if (isEraser) 3.dp else 2.dp,
                            color = if (isEraser) ToyCoral else SoftBorder,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .scale(eraserScale)
                            .testTag("coloring_eraser_button")
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(role = Role.Button) {
                                isEraser = true
                                audio.speakItem(eraserLabel, 4)
                            },
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoFixHigh,
                                contentDescription = eraserLabel,
                                tint = InkNavy,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = eraserLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = InkNavy,
                                modifier = Modifier.padding(start = 6.dp),
                            )
                        }
                    }
                }
            }

            // Center Full-Bleed Crisp Paper Canvas
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = PaperWhite,
                border = BorderStroke(4.dp, SoftBorder),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("coloring_canvas")
                    .semantics { contentDescription = canvasDescription },
            ) {
                val activeColor = if (isEraser) PaperWhite else selectedCrayon.color
                val activeStrokeWidth = if (isEraser) selectedBrush.strokePx * 1.45f else selectedBrush.strokePx

                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(24.dp))
                        .background(PaperWhite)
                        .pointerInput(activeColor, activeStrokeWidth) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                down.consume()
                                val currentList = mutableListOf(down.position)
                                activePoints = currentList.toList()

                                drag(down.id) { change ->
                                    change.consume()
                                    val pos = change.position
                                    if (currentList.lastOrNull()?.let { (it - pos).getDistance() > 2.5f } != false) {
                                        currentList.add(pos)
                                        activePoints = currentList.toList()
                                    }
                                }

                                if (currentList.isNotEmpty()) {
                                    strokes.add(
                                        DrawnStroke(
                                            points = currentList.toList(),
                                            color = activeColor,
                                            strokeWidth = activeStrokeWidth,
                                        ),
                                    )
                                }
                                activePoints = emptyList()
                            }
                        },
                ) {
                    // Draw committed strokes
                    for (stroke in strokes) {
                        drawSmoothStroke(stroke.points, stroke.color, stroke.strokeWidth)
                    }
                    // Draw live stroke under Ollie's finger
                    if (activePoints.isNotEmpty()) {
                        drawSmoothStroke(activePoints, activeColor, activeStrokeWidth)
                    }
                    // Overlay crisp coloring-book outlines on top so strokes never cover the picture!
                    drawColoringTemplate(selectedTemplate)
                }
            }

            // Right Tool Rail: Brush Sizes + Undo + Brief-Hold Clear Page
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = WarmSandSurface,
                border = BorderStroke(2.5.dp, SoftBorder),
                modifier = Modifier
                    .width(92.dp)
                    .fillMaxHeight(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = 12.dp, horizontal = 8.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Brush size buttons
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        BrushPreset.entries.forEach { preset ->
                            val isSelected = selectedBrush == preset
                            val brushDesc = stringResource(preset.labelRes)
                            Surface(
                                shape = CircleShape,
                                color = if (isSelected) ToySkySoft else PaperWhite,
                                border = BorderStroke(
                                    width = if (isSelected) 3.dp else 2.dp,
                                    color = if (isSelected) ToySky else SoftBorder,
                                ),
                                modifier = Modifier
                                    .size(54.dp)
                                    .testTag("coloring_brush_${preset.id}")
                                    .clip(CircleShape)
                                    .clickable(role = Role.Button) {
                                        selectedBrush = preset
                                        audio.playEffect(SoundEffect.POP)
                                    }
                                    .semantics { contentDescription = brushDesc },
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Box(
                                        modifier = Modifier
                                            .size(preset.dotDp.dp)
                                            .clip(CircleShape)
                                            .background(if (isEraser) InkNavyMuted else selectedCrayon.color),
                                    )
                                }
                            }
                        }
                    }

                    // Undo + Hold-to-Clear actions
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        val undoLabel = stringResource(R.string.coloring_undo)
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = PaperWhite,
                            border = BorderStroke(2.dp, SoftBorder),
                            modifier = Modifier
                                .size(64.dp)
                                .testTag("coloring_undo_button")
                                .clip(RoundedCornerShape(18.dp))
                                .clickable(role = Role.Button) {
                                    if (strokes.isNotEmpty()) {
                                        strokes.removeAt(strokes.lastIndex)
                                        audio.playEffect(SoundEffect.UNDO)
                                    }
                                },
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Undo,
                                    contentDescription = undoLabel,
                                    tint = if (strokes.isNotEmpty()) InkNavy else InkNavyMuted.copy(alpha = 0.4f),
                                    modifier = Modifier.size(26.dp),
                                )
                                Text(
                                    text = undoLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (strokes.isNotEmpty()) InkNavy else InkNavyMuted.copy(alpha = 0.4f),
                                )
                            }
                        }

                        HoldToClearButton(
                            enabled = strokes.isNotEmpty(),
                            onCleared = {
                                strokes.clear()
                                activePoints = emptyList()
                                audio.playEffect(SoundEffect.CLEAR_PAGE)
                                audio.speakPrompt(clearedText)
                            },
                        )
                    }
                }
            }
        }

        // Bottom Switchable Coloring Outlines Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ColoringTemplate.entries.forEach { template ->
                val isSelected = selectedTemplate == template
                val label = stringResource(template.labelRes)
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (isSelected) ToySky else PaperWhite,
                    border = BorderStroke(
                        width = if (isSelected) 3.dp else 2.dp,
                        color = if (isSelected) InkNavy else SoftBorder,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("coloring_template_${template.id}")
                        .clip(RoundedCornerShape(20.dp))
                        .clickable(role = Role.Button) {
                            selectedTemplate = template
                            audio.speakItem(label, template.ordinal)
                        },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        if (template != ColoringTemplate.BLANK) {
                            Canvas(
                                modifier = Modifier
                                    .size(38.dp)
                                    .padding(end = 6.dp),
                            ) {
                                drawColoringTemplate(
                                    template = template,
                                    lineColor = if (isSelected) PaperWhite else InkNavy,
                                    strokeScale = 2.0f,
                                )
                            }
                        }
                        Text(
                            text = label,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) PaperWhite else InkNavy,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CrayonDotButton(
    color: Color,
    contentDesc: String,
    isSelected: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.14f else 1f,
        animationSpec = spring(),
        label = "crayonDotScale",
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(50.dp)
            .scale(scale)
            .testTag(testTag)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = contentDesc },
    ) {
        Surface(
            shape = CircleShape,
            color = color,
            border = BorderStroke(
                width = if (isSelected) 4.dp else 2.5.dp,
                color = if (isSelected) InkNavy else PaperWhite,
            ),
            shadowElevation = if (isSelected) 5.dp else 2.dp,
            modifier = Modifier.size(42.dp),
        ) {}
    }
}

/**
 * Requires a short 0.9-second hold to clear the page so toddlers don't wipe
 * their drawing accidentally with a stray hand press.
 */
@Composable
private fun HoldToClearButton(
    enabled: Boolean,
    onCleared: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var progress by remember { mutableFloatStateOf(0f) }
    val clearLabel = stringResource(R.string.coloring_clear_hold)

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(64.dp)
            .testTag("coloring_clear_button")
            .semantics { contentDescription = clearLabel }
            .clip(RoundedCornerShape(18.dp))
            .background(if (enabled) ToyCoralSoft else PaperWhite)
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    var cleared = false
                    val job: Job = scope.launch {
                        val start = System.currentTimeMillis()
                        val holdMs = 850L
                        while (isActive) {
                            val frac = ((System.currentTimeMillis() - start).toFloat() / holdMs).coerceIn(0f, 1f)
                            progress = frac
                            if (frac >= 1f) {
                                cleared = true
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onCleared()
                                delay(120L)
                                progress = 0f
                                break
                            }
                            delay(16L)
                        }
                    }
                    waitForUpOrCancellation()
                    job.cancel()
                    if (!cleared) {
                        progress = 0f
                    }
                }
            },
    ) {
        if (progress > 0f) {
            Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
                drawArc(
                    color = ToyCoral,
                    startAngle = -90f,
                    sweepAngle = 360f * progress,
                    useCenter = false,
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round),
                    size = Size(size.width, size.height),
                )
            }
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(4.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.DeleteSweep,
                contentDescription = null,
                tint = if (enabled) ToyCoral else InkNavyMuted.copy(alpha = 0.4f),
                modifier = Modifier.size(26.dp),
            )
            Text(
                text = stringResource(R.string.coloring_clear_short),
                style = MaterialTheme.typography.labelMedium,
                color = if (enabled) ToyCoral else InkNavyMuted.copy(alpha = 0.4f),
            )
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSmoothStroke(
    points: List<Offset>,
    color: Color,
    strokeWidth: Float,
) {
    if (points.isEmpty()) return
    if (points.size == 1) {
        drawCircle(
            color = color,
            radius = strokeWidth / 2f,
            center = points.first(),
        )
        return
    }
    val path = Path().apply {
        moveTo(points.first().x, points.first().y)
        for (i in 1 until points.size) {
            val prev = points[i - 1]
            val curr = points[i]
            val mid = Offset((prev.x + curr.x) / 2f, (prev.y + curr.y) / 2f)
            quadraticTo(prev.x, prev.y, mid.x, mid.y)
        }
        lineTo(points.last().x, points.last().y)
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(
            width = strokeWidth,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        ),
    )
}
