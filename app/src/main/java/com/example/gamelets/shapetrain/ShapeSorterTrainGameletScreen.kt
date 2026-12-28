package com.example.gamelets.shapetrain

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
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
import com.example.audio.SoundEffect
import com.example.gamelets.GameletAudioCallbacks
import com.example.gamelets.LaunchFrameTicker
import com.example.gamelets.learn.ShapeIllustration
import com.example.ui.components.SparkleBurstOverlay
import com.example.ui.theme.InkNavy
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.ToyBerry
import com.example.ui.theme.ToyBrown
import com.example.ui.theme.ToyBrownDeep
import com.example.ui.theme.ToyCoral
import com.example.ui.theme.ToyMarigold
import com.example.ui.theme.ToyMarigoldDeep
import com.example.ui.theme.ToyMeadow
import com.example.ui.theme.ToyMeadowDeep
import com.example.ui.theme.ToyMeadowSoft
import com.example.ui.theme.ToyOrange
import com.example.ui.theme.ToyPink
import com.example.ui.theme.ToySky
import com.example.ui.theme.ToySkySoft
import com.example.ui.theme.ToySun
import com.example.ui.theme.ToyTeal
import com.example.ui.theme.WarmSandSurface
import kotlin.math.hypot
import kotlin.math.roundToInt

private fun shapeLabelRes(shape: TrainShapeSpec): Int = when (shape) {
    TrainShapeSpec.CIRCLE -> R.string.shape_circle
    TrainShapeSpec.SQUARE -> R.string.shape_square
    TrainShapeSpec.TRIANGLE -> R.string.shape_triangle
    TrainShapeSpec.STAR -> R.string.shape_star
    TrainShapeSpec.HEART -> R.string.shape_heart
    TrainShapeSpec.RECTANGLE -> R.string.shape_rectangle
    TrainShapeSpec.OVAL -> R.string.shape_oval
    TrainShapeSpec.DIAMOND -> R.string.shape_diamond
}

private fun shapeFillColor(shape: TrainShapeSpec): Color = when (shape) {
    TrainShapeSpec.CIRCLE -> ToyCoral
    TrainShapeSpec.SQUARE -> ToySky
    TrainShapeSpec.TRIANGLE -> ToyMeadow
    TrainShapeSpec.STAR -> ToySun
    TrainShapeSpec.HEART -> ToyPink
    TrainShapeSpec.RECTANGLE -> ToyOrange
    TrainShapeSpec.OVAL -> ToyBerry
    TrainShapeSpec.DIAMOND -> ToyTeal
}

/**
 * Calm wooden Shape Sorter Train inspired by Beep-Beep Track and Sticker Scene.
 * The train waits patiently at the station with 3 shape cutouts. Toddlers drag
 * or tap-then-tap matching blocks into the cars. Bare shape names are spoken
 * once per pick/match; engine toots, gentle bounces, and departures are SFX-only.
 */
@Composable
fun ShapeSorterTrainGameletScreen(
    audio: GameletAudioCallbacks,
    modifier: Modifier = Modifier,
) {
    val resources = LocalResources.current
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current

    var simState by remember { mutableStateOf(createInitialShapeTrainState()) }
    var celebrateTrigger by remember { mutableIntStateOf(0) }
    var stageRootOffset by remember { mutableStateOf(Offset.Zero) }
    val slotBounds = remember { mutableStateMapOf<Int, Rect>() }
    val trayCenters = remember { mutableStateMapOf<String, Offset>() }
    var activeDragBlockId by remember { mutableStateOf<String?>(null) }
    var activeDragRootPos by remember { mutableStateOf<Offset?>(null) }

    val latestState by rememberUpdatedState(simState)
    val dragSlopPx by rememberUpdatedState(with(density) { 10.dp.toPx() })
    val dropInflationPx by rememberUpdatedState(with(density) { 28.dp.toPx() })
    val floatingBlockSizeDp = 128.dp
    val floatingBlockHalfPx = with(density) { (floatingBlockSizeDp / 2f).toPx() }

    LaunchedEffect(simState.phase) {
        if (simState.phase != TrainPhase.WAITING) {
            activeDragBlockId = null
            activeDragRootPos = null
        }
    }

    val onSelectBlock by rememberUpdatedState<(String) -> Unit> { blockId ->
        val live = latestState
        val block = live.trayBlocks.firstOrNull { it.id == blockId && !it.placed }
        if (live.phase == TrainPhase.WAITING && block != null) {
            simState = selectTrayBlock(live, block.id)
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            audio.speakItem(resources.getString(shapeLabelRes(block.shape)), block.shape.noteIndex)
        }
    }

    val onClearSelection by rememberUpdatedState<() -> Unit> {
        val live = latestState
        if (live.selectedBlockId != null) {
            simState = live.copy(selectedBlockId = null)
        }
    }

    val handleSlotResult by rememberUpdatedState<(SlotAttemptResult, Boolean) -> Unit> { res, speakOnMatch ->
        simState = res.nextState
        if (res.matched && res.matchedShape != null) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            audio.playEffect(SoundEffect.BLOCK_DROP)
            if (speakOnMatch) {
                audio.speakItem(resources.getString(shapeLabelRes(res.matchedShape)), res.matchedShape.noteIndex)
            }
            if (res.trainCompleted) {
                celebrateTrigger += 1
                audio.playEffect(SoundEffect.TRAIN_CHOO)
                audio.playEffect(SoundEffect.SPARKLE)
            }
        } else {
            audio.playEffect(SoundEffect.BOING)
        }
    }

    LaunchFrameTicker { dtSec ->
        simState = tickShapeTrainState(simState, dtSec)
    }

    val engineBounce = remember { Animatable(1f) }
    LaunchedEffect(simState.engineBounceTrigger) {
        if (simState.engineBounceTrigger > 0) {
            engineBounce.snapTo(1.14f)
            engineBounce.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            )
        }
    }

    val engineDesc = stringResource(R.string.shapetrain_engine_description)
    val countDesc = pluralStringResource(
        R.plurals.shapetrain_count_description,
        simState.trainsCompleted,
        simState.trainsCompleted,
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .onGloballyPositioned { coords -> stageRootOffset = coords.positionInRoot() }
            .testTag("shapetrain_playfield")
            .background(
                Brush.verticalGradient(
                    colors = listOf(ToySkySoft, PaperWhite, ToyMeadowSoft),
                ),
            ),
    ) {
        val stageW = maxWidth
        val stageWPx = with(density) { stageW.toPx() }

        // Sunny station grass & wooden rail line
        Canvas(modifier = Modifier.fillMaxSize()) {
            val railY = size.height * 0.56f
            // Distant sunny hills
            drawCircle(ToyMeadowSoft, size.minDimension * 0.55f, Offset(size.width * 0.16f, railY + size.minDimension * 0.28f))
            drawCircle(ToyMeadowSoft, size.minDimension * 0.62f, Offset(size.width * 0.84f, railY + size.minDimension * 0.30f))
            // Meadow band
            drawRect(
                color = ToyMeadow.copy(alpha = 0.28f),
                topLeft = Offset(0f, railY - 10f),
                size = Size(size.width, size.height - railY + 10f),
            )
            // Wooden sleepers
            val tieSpacing = 44f
            var x = 12f
            while (x < size.width) {
                drawRoundRect(
                    color = ToyBrown,
                    topLeft = Offset(x, railY - 6f),
                    size = Size(22f, 22f),
                    cornerRadius = CornerRadius(5f, 5f),
                )
                x += tieSpacing
            }
            // Twin track rails
            drawRect(InkNavy, Offset(0f, railY - 2f), Size(size.width, 8f))
            drawRect(ToyBrownDeep, Offset(0f, railY + 12f), Size(size.width, 6f))
        }

        // Loaded trains counter badge
        Surface(
            shape = RoundedCornerShape(50),
            color = PaperWhite,
            border = BorderStroke(3.dp, InkNavy),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 14.dp, end = 24.dp)
                .widthIn(min = 74.dp)
                .heightIn(min = 48.dp)
                .testTag("shapetrain_count_badge")
                .semantics { contentDescription = countDesc },
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp),
            ) {
                Text(
                    text = simState.trainsCompleted.toString(),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = InkNavy,
                )
            }
        }

        // Train cars & engine rolling smoothly on the track
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                contentAlignment = Alignment.BottomCenter,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.60f)
                    .padding(horizontal = 24.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Bottom,
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = (simState.trainOffsetX * stageWPx).roundToInt(),
                                y = (-26f).roundToInt(),
                            )
                        }
                        .padding(bottom = 14.dp),
                ) {
                    // 3 cargo cars with shape cutouts
                    simState.slots.forEach { slot ->
                        key(slot.index) {
                            val shapeName = stringResource(shapeLabelRes(slot.shape))
                            val slotDesc = if (slot.filled) {
                                stringResource(R.string.shapetrain_slot_filled_description, shapeName)
                            } else {
                                stringResource(R.string.shapetrain_slot_open_description, shapeName)
                            }
                            val wobble = remember { Animatable(0f) }
                            LaunchedEffect(simState.wrongBounceTrigger) {
                                if (simState.wrongBounceTrigger > 0 && simState.lastWrongSlotIndex == slot.index) {
                                    wobble.snapTo(1f)
                                    wobble.animateTo(
                                        0f,
                                        spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMedium),
                                    )
                                }
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(width = 146.dp, height = 142.dp)
                                    .offset(y = (wobble.value * -10f).dp)
                                    .testTag("shapetrain_slot_${slot.index}")
                                    .onGloballyPositioned { coords ->
                                        slotBounds[slot.index] = coords.boundsInRoot()
                                    }
                                    .semantics {
                                        contentDescription = slotDesc
                                        role = Role.Button
                                    }
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        role = Role.Button,
                                        onClick = {
                                            val live = latestState
                                            if (live.selectedBlockId != null) {
                                                val res = attemptPlaceBlock(live, slot.index)
                                                handleSlotResult(res, false)
                                            }
                                        },
                                    ),
                            ) {
                                CargoCarArtwork(
                                    slot = slot,
                                    isTargetHighlighted = (simState.selectedBlock != null || activeDragBlockId != null) && !slot.filled,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                    }

                    // Chunky locomotive engine
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(width = 166.dp, height = 162.dp)
                            .scale(engineBounce.value)
                            .testTag("shapetrain_engine")
                            .semantics {
                                contentDescription = engineDesc
                                role = Role.Button
                            }
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button,
                                onClick = {
                                    simState = tapTrainEngine(simState)
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    audio.playEffect(SoundEffect.TRAIN_CHOO)
                                },
                            ),
                    ) {
                        TrainEngineArtwork(modifier = Modifier.fillMaxSize())
                    }
                }

                SparkleBurstOverlay(
                    trigger = celebrateTrigger,
                    burstColors = listOf(ToySun, ToyCoral, ToyMeadow, ToySky, ToyPink),
                )
            }

            // Wooden shape block tray at bottom
            Surface(
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = WarmSandSurface,
                border = BorderStroke(3.dp, ToyBrownDeep),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(152.dp)
                    .padding(horizontal = 36.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    simState.trayBlocks.forEach { block ->
                        key(block.id) {
                            val latestBlockId by rememberUpdatedState(block.id)
                            val isSelected = simState.selectedBlockId == block.id
                            val isDragging = activeDragBlockId == block.id
                            val shapeName = stringResource(shapeLabelRes(block.shape))
                            val blockDesc = stringResource(R.string.shapetrain_tray_description, shapeName)
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(116.dp)
                                    .scale(if (isSelected && !isDragging) 1.08f else 1f)
                                    .alpha(
                                        when {
                                            block.placed -> 0.16f
                                            isDragging -> 0.25f
                                            else -> 1f
                                        },
                                    )
                                    .onGloballyPositioned { coords ->
                                        trayCenters[block.id] = coords.boundsInRoot().center
                                    }
                                    .testTag("shapetrain_tray_${block.shape.id}")
                                    .semantics(mergeDescendants = true) {
                                        contentDescription = blockDesc
                                        role = Role.Button
                                        onClick(label = blockDesc) {
                                            val live = latestState
                                            if (live.phase == TrainPhase.WAITING &&
                                                live.trayBlocks.any { it.id == latestBlockId && !it.placed }
                                            ) {
                                                onSelectBlock(latestBlockId)
                                                true
                                            } else {
                                                false
                                            }
                                        }
                                    }
                                    .pointerInput(Unit) {
                                        awaitEachGesture {
                                            val down = awaitFirstDown(requireUnconsumed = false)
                                            val blockId = latestBlockId
                                            val initial = latestState
                                            if (initial.phase != TrainPhase.WAITING ||
                                                activeDragBlockId != null ||
                                                initial.trayBlocks.none { it.id == blockId && !it.placed }
                                            ) {
                                                return@awaitEachGesture
                                            }
                                            val centerRoot = trayCenters[blockId] ?: return@awaitEachGesture
                                            var startedDrag = false
                                            var lastPointerRoot = centerRoot

                                            val finishedCleanly = drag(down.id) { change ->
                                                val currentCenterRoot = trayCenters[blockId] ?: centerRoot
                                                val displacement = hypot(
                                                    change.position.x - down.position.x,
                                                    change.position.y - down.position.y,
                                                )
                                                val pointerRoot = currentCenterRoot +
                                                    (change.position - Offset(size.width / 2f, size.height / 2f))
                                                if (!startedDrag && displacement > dragSlopPx) {
                                                    startedDrag = true
                                                    onClearSelection()
                                                    activeDragBlockId = blockId
                                                    activeDragRootPos = pointerRoot
                                                    lastPointerRoot = pointerRoot
                                                    change.consume()
                                                } else if (startedDrag) {
                                                    activeDragRootPos = pointerRoot
                                                    lastPointerRoot = pointerRoot
                                                    change.consume()
                                                }
                                            }

                                            if (startedDrag) {
                                                val hitSlot = if (finishedCleanly && latestState.phase == TrainPhase.WAITING) {
                                                    findDropSlotIndex(
                                                        dropCenter = lastPointerRoot,
                                                        slotBounds = slotBounds,
                                                        inflatePx = dropInflationPx,
                                                    )
                                                } else {
                                                    null
                                                }
                                                activeDragBlockId = null
                                                activeDragRootPos = null
                                                if (hitSlot != null) {
                                                    val res = attemptPlaceBlock(latestState, hitSlot, blockId)
                                                    handleSlotResult(res, true)
                                                }
                                            } else if (finishedCleanly) {
                                                onSelectBlock(blockId)
                                            }
                                        }
                                    },
                            ) {
                                ShapeBlockCard(
                                    shape = block.shape,
                                    isSelected = isSelected && !isDragging,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Floating dragged block overlay rendered above both tray and train cars (unclipped)
        val draggedBlock = activeDragBlockId?.let { dragId ->
            simState.trayBlocks.firstOrNull { it.id == dragId && !it.placed }
        }
        val dragRootPos = activeDragRootPos
        if (draggedBlock != null && dragRootPos != null) {
            val localPos = dragRootPos - stageRootOffset
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = (localPos.x - floatingBlockHalfPx).roundToInt(),
                            y = (localPos.y - floatingBlockHalfPx).roundToInt(),
                        )
                    }
                    .size(floatingBlockSizeDp)
                    .testTag("shapetrain_dragged_block"),
            ) {
                ShapeBlockCard(
                    shape = draggedBlock.shape,
                    isSelected = true,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

private fun findDropSlotIndex(
    dropCenter: Offset,
    slotBounds: Map<Int, Rect>,
    inflatePx: Float,
): Int? = slotBounds.entries
    .filter { (_, rect) -> rect.inflate(inflatePx).contains(dropCenter) }
    .minByOrNull { (_, rect) -> (rect.center - dropCenter).getDistanceSquared() }
    ?.key

@Composable
private fun ShapeBlockCard(
    shape: TrainShapeSpec,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = if (isSelected) ToyMarigold.copy(alpha = 0.25f) else PaperWhite,
        border = BorderStroke(
            width = if (isSelected) 4.dp else 3.dp,
            color = if (isSelected) ToyMarigoldDeep else InkNavy,
        ),
        modifier = modifier,
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(10.dp),
        ) {
            ShapeIllustration(
                shapeId = shape.id,
                fillColor = shapeFillColor(shape),
                outlineColor = InkNavy,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun CargoCarArtwork(
    slot: CargoSlot,
    isTargetHighlighted: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val outline = Stroke(width = 5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val bodyTop = h * 0.16f
            val bodyH = h * 0.64f
            // Car coupling
            drawRect(InkNavy, Offset(w - 6f, bodyTop + bodyH * 0.65f), Size(20f, 10f))
            // Wooden cargo bed
            drawRoundRect(
                color = if (isTargetHighlighted) Color(0xFFFFF8DC) else ToyMarigold,
                topLeft = Offset(w * 0.04f, bodyTop),
                size = Size(w * 0.92f, bodyH),
                cornerRadius = CornerRadius(20f, 20f),
            )
            drawRoundRect(
                color = InkNavy,
                topLeft = Offset(w * 0.04f, bodyTop),
                size = Size(w * 0.92f, bodyH),
                cornerRadius = CornerRadius(20f, 20f),
                style = outline,
            )
            // Chunky wheels
            for (wx in listOf(w * 0.28f, w * 0.72f)) {
                drawCircle(InkNavy, h * 0.15f, Offset(wx, h * 0.84f))
                drawCircle(ToySun, h * 0.07f, Offset(wx, h * 0.84f))
            }
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .padding(bottom = 14.dp)
                .size(78.dp),
        ) {
            ShapeIllustration(
                shapeId = slot.shape.id,
                fillColor = if (slot.filled) shapeFillColor(slot.shape) else Color(0xFFE7D8BC),
                outlineColor = if (slot.filled) InkNavy else InkNavy.copy(alpha = 0.55f),
                wiggleTrigger = if (slot.filled) 1 else 0,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun TrainEngineArtwork(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val outline = Stroke(width = 5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        // Smokestack
        drawRoundRect(InkNavy, Offset(w * 0.62f, h * 0.12f), Size(w * 0.16f, h * 0.28f), CornerRadius(6f, 6f))
        drawRoundRect(ToySun, Offset(w * 0.58f, h * 0.08f), Size(w * 0.24f, h * 0.10f), CornerRadius(6f, 6f))
        drawRoundRect(InkNavy, Offset(w * 0.58f, h * 0.08f), Size(w * 0.24f, h * 0.10f), CornerRadius(6f, 6f), style = outline)
        // Cab
        drawRoundRect(ToySky, Offset(w * 0.04f, h * 0.18f), Size(w * 0.44f, h * 0.62f), CornerRadius(16f, 16f))
        drawRoundRect(PaperWhite, Offset(w * 0.12f, h * 0.28f), Size(w * 0.28f, h * 0.22f), CornerRadius(8f, 8f))
        drawRoundRect(InkNavy, Offset(w * 0.12f, h * 0.28f), Size(w * 0.28f, h * 0.22f), CornerRadius(8f, 8f), style = outline)
        drawRoundRect(InkNavy, Offset(w * 0.04f, h * 0.18f), Size(w * 0.44f, h * 0.62f), CornerRadius(16f, 16f), style = outline)
        // Boiler
        drawRoundRect(ToyCoral, Offset(w * 0.42f, h * 0.34f), Size(w * 0.46f, h * 0.46f), CornerRadius(16f, 16f))
        drawRoundRect(InkNavy, Offset(w * 0.42f, h * 0.34f), Size(w * 0.46f, h * 0.46f), CornerRadius(16f, 16f), style = outline)
        // Friendly cowcatcher
        val catcher = Path().apply {
            moveTo(w * 0.86f, h * 0.58f)
            lineTo(w * 0.96f, h * 0.80f)
            lineTo(w * 0.84f, h * 0.80f)
            close()
        }
        drawPath(catcher, ToySun)
        drawPath(catcher, InkNavy, style = outline)
        // Wheels
        for (wx in listOf(w * 0.24f, w * 0.62f)) {
            drawCircle(InkNavy, h * 0.16f, Offset(wx, h * 0.84f))
            drawCircle(ToySun, h * 0.07f, Offset(wx, h * 0.84f))
        }
    }
}

/**
 * Hub emblem showing a cheerful train car holding a bright star block.
 */
@Composable
fun ShapeTrainBadgeIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val u = size.minDimension * 0.42f
        val outline = Stroke(
            width = (u * 0.11f).coerceAtLeast(3f),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        )
        // Track rail
        drawLine(InkNavy, Offset(cx - u * 0.95f, cy + u * 0.68f), Offset(cx + u * 0.95f, cy + u * 0.68f), strokeWidth = 5f, cap = StrokeCap.Round)
        // Wooden car body
        drawRoundRect(ToyCoral, Offset(cx - u * 0.78f, cy - u * 0.34f), Size(u * 1.56f, u * 0.86f), CornerRadius(u * 0.18f, u * 0.18f))
        drawRoundRect(InkNavy, Offset(cx - u * 0.78f, cy - u * 0.34f), Size(u * 1.56f, u * 0.86f), CornerRadius(u * 0.18f, u * 0.18f), style = outline)
        // Cutout shapes inside the car
        drawCircle(ToySky, u * 0.24f, Offset(cx - u * 0.34f, cy + u * 0.08f))
        drawCircle(InkNavy, u * 0.24f, Offset(cx - u * 0.34f, cy + u * 0.08f), style = Stroke(width = 3.5f))
        drawRect(ToyMeadow, Offset(cx + u * 0.08f, cy - u * 0.14f), Size(u * 0.44f, u * 0.44f))
        drawRect(InkNavy, Offset(cx + u * 0.08f, cy - u * 0.14f), Size(u * 0.44f, u * 0.44f), style = Stroke(width = 3.5f))
        // Wheels
        drawCircle(InkNavy, u * 0.20f, Offset(cx - u * 0.42f, cy + u * 0.56f))
        drawCircle(ToySun, u * 0.08f, Offset(cx - u * 0.42f, cy + u * 0.56f))
        drawCircle(InkNavy, u * 0.20f, Offset(cx + u * 0.42f, cy + u * 0.56f))
        drawCircle(ToySun, u * 0.08f, Offset(cx + u * 0.42f, cy + u * 0.56f))
    }
}
