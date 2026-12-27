package com.example.gamelets.blocks

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.SoundEffect
import com.example.gamelets.GameletAudioCallbacks
import com.example.gamelets.LaunchFrameTicker
import com.example.ui.components.SparkleBurstOverlay
import com.example.ui.components.ToyPillButton
import com.example.ui.theme.CreamBackground
import com.example.ui.theme.InkNavy
import com.example.ui.theme.InkNavyMuted
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.SoftBorder
import com.example.ui.theme.ToyBerry
import com.example.ui.theme.ToyBerryDeep
import com.example.ui.theme.ToyBrown
import com.example.ui.theme.ToyBrownDeep
import com.example.ui.theme.ToyBrownSoft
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
import com.example.ui.theme.WarmSandSurface
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sign
import kotlin.math.sin

private data class BlockColors(val fill: Color, val deep: Color, val accent: Color)

private fun blockColors(color: BlockPaletteColor): BlockColors = when (color) {
    BlockPaletteColor.CORAL -> BlockColors(ToyCoral, ToyCoralDeep, PaperWhite)
    BlockPaletteColor.ORANGE -> BlockColors(ToyOrange, ToyOrangeDeep, ToySun)
    BlockPaletteColor.SUN -> BlockColors(ToySun, ToySunDeep, PaperWhite)
    BlockPaletteColor.MEADOW -> BlockColors(ToyMeadow, ToyMeadowDeep, ToySun)
    BlockPaletteColor.TEAL -> BlockColors(ToyTeal, ToyTealDeep, PaperWhite)
    BlockPaletteColor.SKY -> BlockColors(ToySky, ToySkyDeep, PaperWhite)
    BlockPaletteColor.BERRY -> BlockColors(ToyBerry, ToyBerryDeep, ToySun)
    BlockPaletteColor.PINK -> BlockColors(ToyPink, ToyPinkDeep, PaperWhite)
}

/**
 * Offline physics-based Block Tower gamelet with Tetris-style piece delivery.
 * A chunky wooden block waits at the top rail with a Next preview and dotted
 * drop guide; toddlers drag horizontally and lift (or tap anywhere) to drop it
 * with zero timer stress. Blocks stack, tilt, balance, and topple physically.
 */
@Composable
fun BlockTowerGameletScreen(
    audio: GameletAudioCallbacks,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val swipeThresholdPx = with(density) { 84.dp.toPx() }
    val dragAimSlopPx = with(density) { 10.dp.toPx() }

    var state by remember { mutableStateOf(createInitialBlockTowerState()) }
    var playfieldSize by remember { mutableStateOf(IntSize.Zero) }
    var lastClackTimeMs by remember { mutableLongStateOf(0L) }

    val handleDrop by rememberUpdatedState<(Float?) -> Unit> { targetXUnits ->
        val aimedState = if (targetXUnits != null) movePendingBlock(state, targetXUnits) else state
        val result = dropPendingBlock(aimedState)
        state = result.nextState
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        audio.playEffect(SoundEffect.BLOCK_DROP)
        audio.playNote((result.droppedCount - 1).coerceIn(0, 9))
        if (result.nextState.celebrationTrigger > 0 && result.nextState.dropCount % 5 == 0) {
            audio.playEffect(SoundEffect.SPARKLE)
        }
    }

    val handleRotate by rememberUpdatedState<() -> Unit> {
        state = rotatePendingBlock(state)
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        audio.playEffect(SoundEffect.POP)
    }

    val handleCrash by rememberUpdatedState<(Float, Float?) -> Unit> { direction, swipeYUnits ->
        if (state.blocks.isEmpty()) return@rememberUpdatedState
        state = crashTower(state, direction = direction, swipeYUnits = swipeYUnits)
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        audio.playEffect(SoundEffect.TOWER_CRASH)
    }

    LaunchFrameTicker { dtSec ->
        val stepped = stepBlockTower(state, dtSec)
        state = stepped
        if (stepped.lastImpactSpeed > 3.6f) {
            val now = System.currentTimeMillis()
            if (now - lastClackTimeMs > 180L) {
                lastClackTimeMs = now
                audio.playEffect(SoundEffect.BLOCK_DROP)
            }
        }
    }

    val countBounce = remember { Animatable(1f) }
    val visibleCount = state.count
    LaunchedEffect(visibleCount) {
        if (visibleCount > 0) {
            countBounce.snapTo(1.18f)
            countBounce.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            )
        }
    }

    val unitPxForZoom by animateFloatAsState(
        targetValue = state.topVisibleUnits,
        animationSpec = spring(
            dampingRatio = 0.80f,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "towerVisibleUnits",
    )

    val playfieldDesc = stringResource(R.string.blocks_build_area_description)
    val countDesc = pluralStringResource(
        R.plurals.blocks_count_description,
        visibleCount,
        visibleCount,
    )
    val hasBlocks = visibleCount > 0
    val burstTrigger = state.celebrationTrigger + state.crashTrigger

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(CreamBackground, WarmSandSurface, ToyBrownSoft),
                ),
            )
            .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Physics tower playfield + Next piece preview
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clipToBounds()
                .onSizeChanged { playfieldSize = it }
                .testTag("blocks_playfield")
                .semantics {
                    contentDescription = playfieldDesc
                    role = Role.Button
                    onClick(label = playfieldDesc) {
                        handleDrop(null)
                        true
                    }
                }
                .pointerInput(swipeThresholdPx, dragAimSlopPx) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        val h = size.height.toFloat().coerceAtLeast(1f)
                        val centerX = w / 2f
                        val floorY = h * 0.90f
                        val unitPx = computeUnitPx(w, h, unitPxForZoom)

                        val downXUnits = (down.position.x - centerX) / unitPx
                        val downYUnits = (floorY - down.position.y) / unitPx
                        val startedOnTower = isPointOnTower(
                            blocks = state.blocks,
                            xUnits = downXUnits,
                            yUnits = downYUnits,
                            towerHeightUnits = state.towerHeightUnits,
                        )

                        if (!startedOnTower) {
                            state = movePendingBlock(state, downXUnits)
                        }

                        var aimXUnits = downXUnits
                        var totalDragX = 0f
                        var totalAbsDrag = 0f
                        var swipedTower = false
                        while (true) {
                            val event = awaitPointerEvent()
                            val lead = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!lead.pressed) break
                            val delta = lead.positionChange()
                            totalDragX += delta.x
                            totalAbsDrag += abs(delta.x) + abs(delta.y)

                            if (startedOnTower && !swipedTower && abs(totalDragX) >= swipeThresholdPx) {
                                swipedTower = true
                                handleCrash(sign(totalDragX), downYUnits)
                            } else if (!startedOnTower && totalAbsDrag >= dragAimSlopPx) {
                                aimXUnits = (lead.position.x - centerX) / unitPx
                                state = movePendingBlock(state, aimXUnits)
                            }
                            lead.consume()
                        }

                        if (!swipedTower && (!startedOnTower || totalAbsDrag < dragAimSlopPx)) {
                            handleDrop(if (startedOnTower) downXUnits else aimXUnits)
                        }
                    }
                },
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val centerX = size.width / 2f
                val floorY = size.height * 0.90f
                val unitPx = computeUnitPx(size.width, size.height, unitPxForZoom)

                // Grounded wooden playroom floor mat matching physics floor half-width
                val matHalfW = FLOOR_COLLISION_HALF_WIDTH * unitPx
                val matLeft = (centerX - matHalfW).coerceAtLeast(size.width * 0.02f)
                val matW = (matHalfW * 2f).coerceAtMost(size.width * 0.96f)
                val matH = (size.height - floorY).coerceAtLeast(18f)
                drawRoundRect(
                    color = ToyBrownDeep,
                    topLeft = Offset(matLeft, floorY + 6f),
                    size = Size(matW, matH),
                    cornerRadius = CornerRadius(24f, 24f),
                )
                drawRoundRect(
                    color = ToyBrown,
                    topLeft = Offset(matLeft, floorY),
                    size = Size(matW, (matH - 6f).coerceAtLeast(10f)),
                    cornerRadius = CornerRadius(24f, 24f),
                )
                drawRoundRect(
                    color = PaperWhite.copy(alpha = 0.20f),
                    topLeft = Offset(matLeft + 14f, floorY + 5f),
                    size = Size((matW - 28f).coerceAtLeast(0f), 8f),
                    cornerRadius = CornerRadius(8f, 8f),
                )

                // Vertical dashed drop-guide matching the rotated pending block width
                val pending = state.pendingBlock
                val pendingExtents = rotatedShapeExtents(pending.shape, pending.quarterTurns)
                val pendingYUnits = state.pendingDropCenterY
                val guideLeft = centerX + (pending.xUnits - pendingExtents.x) * unitPx
                val guideRight = centerX + (pending.xUnits + pendingExtents.x) * unitPx
                val guideTop = floorY - pendingYUnits * unitPx
                val guideStroke = Stroke(
                    width = 3.5f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 12f), 0f),
                )
                drawRect(
                    color = blockColors(pending.color).fill.copy(alpha = 0.09f),
                    topLeft = Offset(guideLeft, guideTop),
                    size = Size((guideRight - guideLeft).coerceAtLeast(0f), (floorY - guideTop).coerceAtLeast(0f)),
                )
                drawLine(
                    color = InkNavy.copy(alpha = 0.22f),
                    start = Offset(guideLeft, guideTop),
                    end = Offset(guideLeft, floorY),
                    strokeWidth = guideStroke.width,
                    pathEffect = guideStroke.pathEffect,
                )
                drawLine(
                    color = InkNavy.copy(alpha = 0.22f),
                    start = Offset(guideRight, guideTop),
                    end = Offset(guideRight, floorY),
                    strokeWidth = guideStroke.width,
                    pathEffect = guideStroke.pathEffect,
                )

                // Draw all physics rigid bodies at exact world position and rotation
                val outline = Stroke(
                    width = (unitPx * 0.068f).coerceIn(2.6f, 5.8f),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                )
                state.blocks.forEach { block ->
                    val bx = centerX + block.x * unitPx
                    val by = floorY - block.y * unitPx
                    val degCanvas = -Math.toDegrees(block.angleRad.toDouble()).toFloat()
                    rotate(degrees = degCanvas, pivot = Offset(bx, by)) {
                        drawPhysicsWoodenBlock(
                            shape = block.shape,
                            pattern = block.pattern,
                            color = block.color,
                            centerX = bx,
                            centerY = by,
                            unitPx = unitPx,
                            outline = outline,
                            alpha = 1f,
                        )
                    }
                }

                // Draw hovering Tetris-style pending block at top rail
                val px = centerX + pending.xUnits * unitPx
                val py = floorY - pendingYUnits * unitPx
                val pendingDeg = -Math.toDegrees(pending.angleRad.toDouble()).toFloat()
                rotate(degrees = pendingDeg, pivot = Offset(px, py)) {
                    drawPhysicsWoodenBlock(
                        shape = pending.shape,
                        pattern = pending.pattern,
                        color = pending.color,
                        centerX = px,
                        centerY = py,
                        unitPx = unitPx,
                        outline = outline,
                        alpha = 0.96f,
                    )
                }
            }

            // Compact top-left "Next" piece preview bubble
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = PaperWhite.copy(alpha = 0.92f),
                border = BorderStroke(2.5.dp, SoftBorder),
                shadowElevation = 3.dp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .testTag("blocks_next_preview"),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.blocks_next_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = InkNavyMuted,
                    )
                    Canvas(modifier = Modifier.size(width = 76.dp, height = 50.dp)) {
                        val previewSpec = blockShapeSpec(state.nextBlock.shape)
                        val fitScale = min(
                            (size.width * 0.80f) / (previewSpec.halfWidth * 2f).coerceAtLeast(1f),
                            (size.height * 0.80f) / (previewSpec.halfHeight * 2f).coerceAtLeast(1f),
                        )
                        drawPhysicsWoodenBlock(
                            shape = state.nextBlock.shape,
                            pattern = state.nextBlock.pattern,
                            color = state.nextBlock.color,
                            centerX = size.width / 2f,
                            centerY = size.height / 2f,
                            unitPx = fitScale,
                            outline = Stroke(width = 2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                            alpha = 1f,
                        )
                    }
                }
            }

            SparkleBurstOverlay(
                trigger = burstTrigger,
                burstColors = listOf(ToySun, ToyCoral, ToySky, ToyMeadow, ToyOrange),
            )
        }

        // Bottom control strip clear of header and lock controls
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(bottom = 6.dp),
        ) {
            ToyPillButton(
                text = stringResource(R.string.blocks_rotate_button),
                onClick = { handleRotate() },
                backgroundColor = ToySky,
                shadowColor = ToySkyDeep,
                icon = Icons.AutoMirrored.Rounded.RotateRight,
                testTag = "blocks_rotate_button",
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
            )

            ToyPillButton(
                text = stringResource(R.string.blocks_drop_button),
                onClick = { handleDrop(null) },
                backgroundColor = ToyMeadow,
                shadowColor = ToyMeadowDeep,
                icon = Icons.Rounded.ArrowDownward,
                testTag = "blocks_drop_button",
                contentPadding = PaddingValues(horizontal = 28.dp, vertical = 14.dp),
            )

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = PaperWhite,
                border = BorderStroke(3.dp, ToySun),
                shadowElevation = 3.dp,
                modifier = Modifier
                    .widthIn(min = 82.dp)
                    .heightIn(min = 52.dp)
                    .scale(countBounce.value)
                    .testTag("blocks_count_badge")
                    .semantics { contentDescription = countDesc },
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = visibleCount.toString(),
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = InkNavy,
                    )
                }
            }

            ToyPillButton(
                text = stringResource(R.string.blocks_crash_button),
                onClick = { handleCrash(0f, null) },
                backgroundColor = ToyCoral,
                shadowColor = ToyCoralDeep,
                icon = Icons.Rounded.Bolt,
                testTag = "blocks_crash_button",
                contentPadding = PaddingValues(horizontal = 26.dp, vertical = 14.dp),
                modifier = Modifier.alpha(if (hasBlocks) 1f else 0.55f),
            )
        }
    }
}

private fun computeUnitPx(widthPx: Float, heightPx: Float, visibleTopUnits: Float): Float {
    val byWidth = widthPx / (FLOOR_COLLISION_HALF_WIDTH * 2.18f)
    val byHeight = (heightPx * 0.88f) / visibleTopUnits.coerceAtLeast(MIN_VISIBLE_TOWER_UNITS)
    return min(byWidth, byHeight).coerceAtLeast(16f)
}

private fun DrawScope.drawPhysicsWoodenBlock(
    shape: BlockShape,
    pattern: BlockPattern,
    color: BlockPaletteColor,
    centerX: Float,
    centerY: Float,
    unitPx: Float,
    outline: Stroke,
    alpha: Float,
) {
    val palette = blockColors(color)
    val spec = blockShapeSpec(shape)

    spec.polys.forEachIndexed { idx, poly ->
        val path = Path()
        poly.vertices.forEachIndexed { vIdx, v ->
            val sx = centerX + v.x * unitPx
            val sy = centerY - v.y * unitPx
            if (vIdx == 0) path.moveTo(sx, sy) else path.lineTo(sx, sy)
        }
        path.close()
        drawPath(path, palette.fill.copy(alpha = alpha))

        // Subtle inner bevel highlight near top edge of each polygon
        val xs = poly.vertices.map { centerX + it.x * unitPx }
        val ys = poly.vertices.map { centerY - it.y * unitPx }
        val left = xs.minOrNull() ?: centerX
        val right = xs.maxOrNull() ?: centerX
        val top = ys.minOrNull() ?: centerY
        val bottom = ys.maxOrNull() ?: centerY
        val w = (right - left).coerceAtLeast(4f)
        val h = (bottom - top).coerceAtLeast(4f)

        if (shape != BlockShape.TRIANGLE_ROOF) {
            drawRoundRect(
                color = palette.deep.copy(alpha = 0.42f * alpha),
                topLeft = Offset(left + w * 0.04f, bottom - h * 0.16f),
                size = Size(w * 0.92f, h * 0.14f),
                cornerRadius = CornerRadius(h * 0.08f),
            )
            drawRoundRect(
                color = PaperWhite.copy(alpha = 0.25f * alpha),
                topLeft = Offset(left + w * 0.08f, top + h * 0.08f),
                size = Size(w * 0.84f, h * 0.14f),
                cornerRadius = CornerRadius(h * 0.08f),
            )
        } else {
            drawLine(
                color = PaperWhite.copy(alpha = 0.45f * alpha),
                start = Offset(centerX - w * 0.02f, top + h * 0.16f),
                end = Offset(left + w * 0.18f, bottom - h * 0.16f),
                strokeWidth = (h * 0.07f).coerceAtLeast(2.5f),
                cap = StrokeCap.Round,
            )
        }

        if (idx == 0 && (shape == BlockShape.PLANK || shape == BlockShape.PILLAR || shape == BlockShape.CUBE)) {
            drawBlockPattern(pattern, left, top, w, h, palette.accent.copy(alpha = alpha))
        }

        if (shape == BlockShape.ARCH && idx == 0) {
            val archW = w * 0.46f
            val archH = h * 0.56f
            val archLeft = left + (w - archW) / 2f
            val archTop = bottom - archH
            val cutout = Path().apply {
                moveTo(archLeft, bottom + 1f)
                lineTo(archLeft, archTop + archW / 2f)
                arcTo(
                    rect = Rect(archLeft, archTop, archLeft + archW, archTop + archW),
                    startAngleDegrees = 180f,
                    sweepAngleDegrees = 180f,
                    forceMoveTo = false,
                )
                lineTo(archLeft + archW, bottom + 1f)
                close()
            }
            drawPath(cutout, WarmSandSurface.copy(alpha = alpha))
            drawPath(cutout, InkNavy.copy(alpha = alpha), style = outline)
        }

        drawPath(path, InkNavy.copy(alpha = alpha), style = outline)
    }
}

private fun DrawScope.drawBlockPattern(
    pattern: BlockPattern,
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    accent: Color,
) {
    val cx = left + width / 2f
    val cy = top + height / 2f
    when (pattern) {
        BlockPattern.PLAIN -> Unit
        BlockPattern.DOTS -> {
            val r = (min(width, height) * 0.11f).coerceAtLeast(3f)
            if (width >= height) {
                listOf(-width * 0.24f, 0f, width * 0.24f).forEach { dx ->
                    drawCircle(accent.copy(alpha = 0.72f), r, Offset(cx + dx, cy))
                }
            } else {
                listOf(-height * 0.24f, 0f, height * 0.24f).forEach { dy ->
                    drawCircle(accent.copy(alpha = 0.72f), r, Offset(cx, cy + dy))
                }
            }
        }
        BlockPattern.STRIPES -> {
            if (width >= height) {
                val stripeW = (width * 0.10f).coerceAtLeast(4f)
                listOf(-width * 0.26f, width * 0.26f).forEach { dx ->
                    drawRoundRect(
                        color = accent.copy(alpha = 0.55f),
                        topLeft = Offset(cx + dx - stripeW / 2f, top + height * 0.18f),
                        size = Size(stripeW, height * 0.64f),
                        cornerRadius = CornerRadius(stripeW / 2f),
                    )
                }
            } else {
                val stripeH = (height * 0.10f).coerceAtLeast(4f)
                listOf(-height * 0.26f, height * 0.26f).forEach { dy ->
                    drawRoundRect(
                        color = accent.copy(alpha = 0.55f),
                        topLeft = Offset(left + width * 0.18f, cy + dy - stripeH / 2f),
                        size = Size(width * 0.64f, stripeH),
                        cornerRadius = CornerRadius(stripeH / 2f),
                    )
                }
            }
        }
        BlockPattern.STAR -> {
            val outer = min(width, height) * 0.28f
            val inner = outer * 0.46f
            val star = Path()
            for (i in 0 until 10) {
                val angle = -PI / 2.0 + i * PI / 5.0
                val rad = if (i % 2 == 0) outer else inner
                val x = cx + (cos(angle) * rad).toFloat()
                val y = cy + (sin(angle) * rad).toFloat()
                if (i == 0) star.moveTo(x, y) else star.lineTo(x, y)
            }
            star.close()
            drawPath(star, accent.copy(alpha = 0.85f))
        }
    }
}

/**
 * Vector hub badge showing three colorful stacked toy blocks topped with a triangle roof.
 */
@Composable
fun BlockTowerBadgeIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val u = size.minDimension * 0.44f
        val outline = Stroke(
            width = (u * 0.10f).coerceAtLeast(2.5f),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        )

        val b1W = u * 1.62f
        val b1H = u * 0.58f
        val b1Top = size.height * 0.60f
        drawRoundRect(ToyOrange, Offset(cx - b1W / 2f, b1Top), Size(b1W, b1H), CornerRadius(u * 0.10f))
        drawRoundRect(InkNavy, Offset(cx - b1W / 2f, b1Top), Size(b1W, b1H), CornerRadius(u * 0.10f), style = outline)
        drawCircle(PaperWhite.copy(alpha = 0.78f), u * 0.10f, Offset(cx - u * 0.36f, b1Top + b1H / 2f))
        drawCircle(PaperWhite.copy(alpha = 0.78f), u * 0.10f, Offset(cx, b1Top + b1H / 2f))
        drawCircle(PaperWhite.copy(alpha = 0.78f), u * 0.10f, Offset(cx + u * 0.36f, b1Top + b1H / 2f))

        val b2W = u * 1.18f
        val b2H = u * 0.56f
        val b2Top = b1Top - b2H
        drawRoundRect(ToyTeal, Offset(cx - b2W / 2f, b2Top), Size(b2W, b2H), CornerRadius(u * 0.10f))
        drawRoundRect(InkNavy, Offset(cx - b2W / 2f, b2Top), Size(b2W, b2H), CornerRadius(u * 0.10f), style = outline)

        val roofW = u * 1.26f
        val roofH = u * 0.66f
        val roof = Path().apply {
            moveTo(cx, b2Top - roofH)
            lineTo(cx + roofW / 2f, b2Top)
            lineTo(cx - roofW / 2f, b2Top)
            close()
        }
        drawPath(roof, ToyCoral)
        drawPath(roof, InkNavy, style = outline)

        drawCircle(ToySun, u * 0.14f, Offset(cx - u * 0.56f, b2Top - u * 0.16f))
    }
}
