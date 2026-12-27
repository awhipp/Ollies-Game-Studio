package com.example.gamelets.paintbycolor

import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.SoundEffect
import com.example.gamelets.GameletAudioCallbacks
import com.example.ui.components.SparkleBurstOverlay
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
import com.example.ui.theme.ToySun
import com.example.ui.theme.ToyTeal
import com.example.ui.theme.ToyViolet
import com.example.ui.theme.WarmSandSurface

private data class PaintColorChoice(
    val id: String,
    @StringRes val nameRes: Int,
    val color: Color,
    val noteIndex: Int,
)

private val PaintColorChoices: List<PaintColorChoice> = listOf(
    PaintColorChoice("red", R.string.color_red, ToyCoral, 0),
    PaintColorChoice("orange", R.string.color_orange, ToyOrange, 1),
    PaintColorChoice("yellow", R.string.color_yellow, ToySun, 2),
    PaintColorChoice("green", R.string.color_green, ToyMeadow, 3),
    PaintColorChoice("teal", R.string.color_teal, ToyTeal, 4),
    PaintColorChoice("blue", R.string.color_blue, ToySky, 5),
    PaintColorChoice("purple", R.string.color_purple, ToyBerry, 6),
    PaintColorChoice("pink", R.string.color_pink, ToyPink, 7),
    PaintColorChoice("brown", R.string.color_brown, ToyBrown, 0),
    PaintColorChoice("black", R.string.color_black, ToyCharcoal, 2),
)

private val PaintColorMap: Map<String, PaintColorChoice> = PaintColorChoices.associateBy { it.id }

/**
 * Calm, zero-pressure tap-to-fill gamelet. Toddlers pick any bright color and
 * tap parts of chunky storybook drawings to fill them smoothly — no wrong
 * colors, no scrubbing required, and forgiving undo/clear controls.
 */
@Composable
fun PaintByColorGameletScreen(
    audio: GameletAudioCallbacks,
    modifier: Modifier = Modifier,
) {
    val resources = LocalResources.current
    val haptics = LocalHapticFeedback.current

    var state by remember { mutableStateOf(createInitialPaintByColorState()) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var lastTapCenter by remember { mutableStateOf<Offset?>(null) }
    var lastTapColor by remember { mutableStateOf(PaintColorChoices.first().color) }
    var rippleTrigger by remember { mutableIntStateOf(0) }

    val rippleProgress = remember { Animatable(1f) }
    LaunchedEffect(rippleTrigger) {
        if (rippleTrigger > 0) {
            rippleProgress.snapTo(0f)
            rippleProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
            )
        }
    }

    val canvasDescription = stringResource(R.string.paintbycolor_canvas_description)
    val selectedColor = PaintColorMap[state.selectedColorId] ?: PaintColorChoices.first()
    val latestState by rememberUpdatedState(state)
    val latestCanvasSize by rememberUpdatedState(canvasSize)

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Left 2-column vibrant color palette rail
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = WarmSandSurface,
                border = BorderStroke(2.5.dp, SoftBorder),
                modifier = Modifier
                    .width(128.dp)
                    .fillMaxHeight(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.SpaceEvenly,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    PaintColorChoices.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            pair.forEach { choice ->
                                val colorName = stringResource(choice.nameRes)
                                PaintSwatchButton(
                                    color = choice.color,
                                    contentDesc = stringResource(R.string.coloring_crayon_label, colorName),
                                    isSelected = state.selectedColorId == choice.id,
                                    testTag = "paintbycolor_color_${choice.id}",
                                    onClick = {
                                        state = selectPaintColor(state, choice.id)
                                        audio.speakItem(colorName, choice.noteIndex)
                                    },
                                )
                            }
                        }
                    }
                }
            }

            // Center crisp white tap-to-fill canvas
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = PaperWhite,
                border = BorderStroke(4.dp, SoftBorder),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("paintbycolor_canvas")
                    .semantics { contentDescription = canvasDescription },
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(24.dp))
                        .background(PaperWhite)
                        .onSizeChanged { canvasSize = it },
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    down.consume()
                                    val sizeSnapshot = latestCanvasSize
                                    if (sizeSnapshot.width <= 0 || sizeSnapshot.height <= 0) return@awaitEachGesture
                                    val w = sizeSnapshot.width.toFloat()
                                    val h = sizeSnapshot.height.toFloat()
                                    val current = latestState
                                    val norm = mapCanvasPointToTemplateNorm(down.position.x, down.position.y, w, h)
                                    val hit = hitTestSegment(current.activeTemplate, norm.x, norm.y) ?: return@awaitEachGesture

                                    val result = fillSegment(current, hit.id)
                                    if (result.didFill) {
                                        state = result.nextState
                                        val choice = PaintColorMap[result.nextState.selectedColorId] ?: PaintColorChoices.first()
                                        lastTapCenter = templateNormToCanvasOffset(hit.tapCenter, w, h)
                                        lastTapColor = choice.color
                                        rippleTrigger += 1
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        audio.speakItem(resources.getString(choice.nameRes), choice.noteIndex)
                                        if (result.didCompleteTemplate) {
                                            audio.playEffect(SoundEffect.SPARKLE)
                                        }
                                    }
                                }
                            },
                    ) {
                        drawPaintTemplate(
                            template = state.activeTemplate,
                            fills = state.activeFills,
                            colorLookup = { id -> PaintColorMap[id]?.color ?: PaperWhite },
                        )

                        val tapPos = lastTapCenter
                        if (tapPos != null && rippleProgress.value < 0.99f) {
                            val t = rippleProgress.value
                            drawCircle(
                                color = lastTapColor.copy(alpha = (1f - t) * 0.45f),
                                radius = size.minDimension * (0.04f + 0.14f * t),
                                center = tapPos,
                            )
                        }
                    }

                    // Gentle celebration burst when all segments of a picture are filled
                    SparkleBurstOverlay(
                        trigger = state.celebrationTrigger,
                        burstColors = listOf(selectedColor.color, ToySun, ToyCoral, ToySky, ToyMeadow),
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            // Right rail: generous calm Undo + One-Tap Clear buttons
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = WarmSandSurface,
                border = BorderStroke(2.5.dp, SoftBorder),
                modifier = Modifier
                    .width(96.dp)
                    .fillMaxHeight(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = 18.dp, horizontal = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.Bottom),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    val undoLabel = stringResource(R.string.paintbycolor_undo)
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = PaperWhite,
                        border = BorderStroke(2.dp, SoftBorder),
                        modifier = Modifier
                            .size(72.dp)
                            .testTag("paintbycolor_undo_button")
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(
                                enabled = state.canUndo,
                                role = Role.Button,
                            ) {
                                val result = undoActiveTemplate(state)
                                if (result.didUndo) {
                                    state = result.nextState
                                    audio.playEffect(SoundEffect.UNDO)
                                }
                            }
                            .semantics { contentDescription = undoLabel },
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Undo,
                                contentDescription = null,
                                tint = if (state.canUndo) InkNavy else InkNavyMuted.copy(alpha = 0.4f),
                                modifier = Modifier.size(28.dp),
                            )
                            Text(
                                text = undoLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (state.canUndo) InkNavy else InkNavyMuted.copy(alpha = 0.4f),
                            )
                        }
                    }

                    val clearLabel = stringResource(R.string.paintbycolor_clear)
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (state.canClear) ToyCoralSoft else PaperWhite,
                        border = BorderStroke(
                            width = 2.dp,
                            color = if (state.canClear) ToyCoral.copy(alpha = 0.55f) else SoftBorder,
                        ),
                        modifier = Modifier
                            .size(72.dp)
                            .testTag("paintbycolor_clear_button")
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(
                                enabled = state.canClear,
                                role = Role.Button,
                            ) {
                                val result = clearActiveTemplate(state)
                                if (result.didClear) {
                                    state = result.nextState
                                    audio.playEffect(SoundEffect.CLEAR_PAGE)
                                }
                            }
                            .semantics { contentDescription = clearLabel },
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteSweep,
                                contentDescription = null,
                                tint = if (state.canClear) ToyCoral else InkNavyMuted.copy(alpha = 0.4f),
                                modifier = Modifier.size(28.dp),
                            )
                            Text(
                                text = clearLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (state.canClear) ToyCoral else InkNavyMuted.copy(alpha = 0.4f),
                            )
                        }
                    }
                }
            }
        }

        // Bottom template strip with live mini previews showing each picture's fills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PaintTemplate.entries.forEach { template ->
                val isSelected = state.activeTemplate == template
                val label = stringResource(template.labelRes)
                val previewFills = state.fillsByTemplate[template].orEmpty()
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (isSelected) ToyViolet else PaperWhite,
                    border = BorderStroke(
                        width = if (isSelected) 3.dp else 2.dp,
                        color = if (isSelected) InkNavy else SoftBorder,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("paintbycolor_template_${template.id}")
                        .clip(RoundedCornerShape(20.dp))
                        .clickable(role = Role.Button) {
                            state = selectPaintTemplate(state, template)
                            audio.speakItem(label, template.ordinal)
                        }
                        .semantics { selected = isSelected },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Canvas(
                            modifier = Modifier
                                .size(42.dp)
                                .padding(end = 6.dp),
                        ) {
                            drawPaintTemplate(
                                template = template,
                                fills = previewFills,
                                colorLookup = { id -> PaintColorMap[id]?.color ?: PaperWhite },
                                paddingFraction = 0.02f,
                                lineColor = if (isSelected) PaperWhite else InkNavy,
                                strokeScale = 2.0f,
                                defaultFillColor = if (isSelected) Color.White.copy(alpha = 0.22f) else PaperWhite,
                            )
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
private fun PaintSwatchButton(
    color: Color,
    contentDesc: String,
    isSelected: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.14f else 1f,
        animationSpec = spring(),
        label = "paintSwatchScale",
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(50.dp)
            .scale(scale)
            .testTag(testTag)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics {
                contentDescription = contentDesc
                selected = isSelected
            },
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
