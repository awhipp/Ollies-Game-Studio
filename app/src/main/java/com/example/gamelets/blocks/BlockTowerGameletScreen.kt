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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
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
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.SoundEffect
import com.example.gamelets.GameletAudioCallbacks
import com.example.ui.components.SparkleBurstOverlay
import com.example.ui.components.ToyPillButton
import com.example.ui.theme.CreamBackground
import com.example.ui.theme.InkNavy
import com.example.ui.theme.PaperWhite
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
import kotlin.math.pow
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
 * Offline build-and-topple Block Tower gamelet. Toddlers tap the playfield or
 * Add Block to stack oversized colorful wooden blocks with gentle sway and
 * smooth zoom-out, then smash Crash! (or swipe horizontally) to tumble them
 * down and immediately stack again with zero wait.
 */
@Composable
fun BlockTowerGameletScreen(
    audio: GameletAudioCallbacks,
    modifier: Modifier = Modifier,
) {
    val resources = LocalResources.current
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val swipeThresholdPx = with(density) { 72.dp.toPx() }

    var state by remember { mutableStateOf(createInitialBlockTowerState()) }

    val handleAddBlock by rememberUpdatedState<() -> Unit> {
        val result = addBlock(state)
        state = result.nextState
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        when (result.outcome) {
            AddBlockOutcome.ADDED -> {
                audio.playEffect(SoundEffect.BLOCK_DROP)
                audio.playNote((result.newCount - 1).coerceIn(0, 9))
            }
            AddBlockOutcome.REACHED_MAX -> {
                audio.playEffect(SoundEffect.BLOCK_DROP)
                audio.playNote(9)
                audio.playEffect(SoundEffect.SPARKLE)
                audio.speakPrompt(resources.getString(R.string.blocks_full_announcement))
            }
            AddBlockOutcome.ALREADY_FULL -> {
                audio.playEffect(SoundEffect.SPARKLE)
                audio.speakPrompt(resources.getString(R.string.blocks_full_announcement))
            }
        }
    }

    val handleCrash by rememberUpdatedState<(Float) -> Unit> { direction ->
        if (state.blocks.isEmpty() || state.phase == TowerPhase.TOPPLING) return@rememberUpdatedState
        state = crashTower(state, direction = direction)
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        audio.playEffect(SoundEffect.TOWER_CRASH)
        audio.speakPrompt(resources.getString(R.string.blocks_crash_announcement))
    }

    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            val nowNanos = withFrameNanos { it }
            if (lastNanos != 0L) {
                val dtSec = ((nowNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                state = stepBlockTower(state, dtSec)
            }
            lastNanos = nowNanos
        }
    }

    val countBounce = remember { Animatable(1f) }
    LaunchedEffect(state.count) {
        if (state.count > 0) {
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

    val targetZoom = remember(state.towerHeightUnits) {
        val visibleUnits = (state.towerHeightUnits + 1.2f).coerceAtLeast(6.0f)
        (6.0f / visibleUnits).coerceIn(0.46f, 1.0f)
    }
    val zoomScale by animateFloatAsState(
        targetValue = targetZoom,
        animationSpec = spring(
            dampingRatio = 0.78f,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "towerZoomScale",
    )

    val playfieldDesc = stringResource(R.string.blocks_build_area_description)
    val countDesc = stringResource(R.string.blocks_count_description, state.count)
    val hasBlocks = state.count > 0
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
        // Tower build & swipe-to-crash canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .testTag("blocks_playfield")
                .semantics {
                    contentDescription = playfieldDesc
                    role = Role.Button
                    onClick(label = playfieldDesc) {
                        handleAddBlock()
                        true
                    }
                }
                .pointerInput(swipeThresholdPx) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        var totalDragX = 0f
                        var swiped = false
                        while (true) {
                            val event = awaitPointerEvent()
                            val active = event.changes.filter { it.pressed }
                            if (active.isEmpty()) break
                            val dx = active.sumOf { it.positionChange().x.toDouble() }.toFloat()
                            totalDragX += dx
                            if (!swiped && abs(totalDragX) >= swipeThresholdPx) {
                                swiped = true
                                handleCrash(sign(totalDragX))
                            }
                            active.forEach { it.consume() }
                        }
                        if (!swiped) {
                            handleAddBlock()
                        }
                    }
                },
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val centerX = size.width / 2f
                val floorY = size.height * 0.90f
                val baseUnitPx = min(size.width * 0.11f, size.height * 0.155f)
                val unitPx = baseUnitPx * zoomScale

                // Grounded wooden playroom floor mat
                val matH = (size.height - floorY).coerceAtLeast(18f)
                drawRoundRect(
                    color = ToyBrownDeep,
                    topLeft = Offset(size.width * 0.06f, floorY + 6f),
                    size = Size(size.width * 0.88f, matH),
                    cornerRadius = CornerRadius(24f, 24f),
                )
                drawRoundRect(
                    color = ToyBrown,
                    topLeft = Offset(size.width * 0.06f, floorY),
                    size = Size(size.width * 0.88f, (matH - 6f).coerceAtLeast(10f)),
                    cornerRadius = CornerRadius(24f, 24f),
                )
                drawRoundRect(
                    color = PaperWhite.copy(alpha = 0.18f),
                    topLeft = Offset(size.width * 0.08f, floorY + 5f),
                    size = Size(size.width * 0.84f, 8f),
                    cornerRadius = CornerRadius(8f, 8f),
                )

                // Inviting dotted placeholder slot before first block
                if (state.blocks.isEmpty()) {
                    val gw = baseUnitPx * 2.15f
                    val gh = baseUnitPx * 0.88f
                    drawRoundRect(
                        color = InkNavy.copy(alpha = 0.25f),
                        topLeft = Offset(centerX - gw / 2f, floorY - gh),
                        size = Size(gw, gh),
                        cornerRadius = CornerRadius(18f, 18f),
                        style = Stroke(
                            width = 5f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 14f), 0f),
                        ),
                    )
                }

                // Draw stacked or tumbling blocks
                val heightRatio = (state.blocks.size.toFloat() / state.maxHeight.toFloat()).coerceIn(0f, 1f)
                state.blocks.forEachIndexed { index, block ->
                    val bw = block.widthUnits * unitPx
                    val bh = block.heightUnits * unitPx
                    val outline = Stroke(
                        width = (unitPx * 0.065f).coerceIn(2.5f, 6f),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    )

                    val bx: Float
                    val by: Float
                    val angleDeg: Float

                    if (state.phase == TowerPhase.BUILDING) {
                        val dropEase = 1f - (1f - block.dropProgress).pow(2)
                        val dropLift = (1f - dropEase) * unitPx * 1.85f
                        val stackFrac = (index + 1).toFloat() / state.maxHeight.toFloat()
                        val swayPx = sin(state.swayPhaseSec * 2.4f) *
                            unitPx * 0.12f * stackFrac.pow(1.4f) * heightRatio
                        bx = centerX + block.xOffsetUnits * unitPx + swayPx
                        by = floorY - block.restBottomUnits * unitPx - bh - dropLift
                        angleDeg = sin(state.swayPhaseSec * 2.4f - index * 0.15f) *
                            2.4f * stackFrac * heightRatio
                    } else {
                        bx = centerX + block.tumbleX * unitPx
                        by = floorY - block.restBottomUnits * unitPx - bh + block.tumbleY * unitPx
                        angleDeg = block.tumbleAngleDeg
                    }

                    rotate(degrees = angleDeg, pivot = Offset(bx, by + bh / 2f)) {
                        drawWoodenBlock(
                            block = block,
                            left = bx - bw / 2f,
                            top = by,
                            width = bw,
                            height = bh,
                            outline = outline,
                        )
                    }
                }
            }

            SparkleBurstOverlay(
                trigger = burstTrigger,
                burstColors = listOf(ToySun, ToyCoral, ToySky, ToyMeadow, ToyOrange),
            )
        }

        // Bottom control strip well clear of the 68dp stage header and lock button
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier.padding(bottom = 6.dp),
        ) {
            ToyPillButton(
                text = stringResource(R.string.blocks_add_button),
                onClick = { handleAddBlock() },
                backgroundColor = ToyMeadow,
                shadowColor = ToyMeadowDeep,
                icon = Icons.Rounded.Add,
                testTag = "blocks_add_button",
                contentPadding = PaddingValues(horizontal = 28.dp, vertical = 14.dp),
            )

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = PaperWhite,
                border = BorderStroke(3.dp, ToySun),
                shadowElevation = 3.dp,
                modifier = Modifier
                    .widthIn(min = 84.dp)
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
                        text = state.count.toString(),
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = InkNavy,
                    )
                }
            }

            ToyPillButton(
                text = stringResource(R.string.blocks_crash_button),
                onClick = { handleCrash(0f) },
                backgroundColor = ToyCoral,
                shadowColor = ToyCoralDeep,
                icon = Icons.Rounded.Bolt,
                testTag = "blocks_crash_button",
                contentPadding = PaddingValues(horizontal = 28.dp, vertical = 14.dp),
                modifier = Modifier.alpha(if (hasBlocks) 1f else 0.55f),
            )
        }
    }
}

private fun DrawScope.drawWoodenBlock(
    block: TowerBlock,
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    outline: Stroke,
) {
    val palette = blockColors(block.color)
    val radius = CornerRadius((min(width, height) * 0.14f).coerceAtLeast(6f))
    val bevel = (height * 0.11f).coerceAtLeast(4f)

    when (block.shape) {
        BlockShape.TRIANGLE_TOPPER -> {
            val roof = Path().apply {
                moveTo(left + width / 2f, top)
                lineTo(left + width, top + height)
                lineTo(left, top + height)
                close()
            }
            val shadowRoof = Path().apply {
                moveTo(left + width / 2f, top + height * 0.08f)
                lineTo(left + width, top + height)
                lineTo(left, top + height)
                close()
            }
            drawPath(roof, palette.fill)
            drawPath(
                shadowRoof,
                palette.deep.copy(alpha = 0.25f),
            )
            // Soft highlight edge
            drawLine(
                color = PaperWhite.copy(alpha = 0.45f),
                start = Offset(left + width * 0.48f, top + height * 0.14f),
                end = Offset(left + width * 0.16f, top + height * 0.84f),
                strokeWidth = (height * 0.07f).coerceAtLeast(3f),
                cap = StrokeCap.Round,
            )
            drawPath(roof, InkNavy, style = outline)
        }

        BlockShape.ARCH -> {
            val archW = width * 0.46f
            val archH = height * 0.56f
            val archLeft = left + (width - archW) / 2f
            val archTop = top + height - archH

            val path = Path().apply {
                addRoundRect(
                    androidx.compose.ui.geometry.RoundRect(
                        left = left,
                        top = top,
                        right = left + width,
                        bottom = top + height,
                        cornerRadius = radius,
                    ),
                )
            }
            drawPath(path, palette.fill)
            // Bottom bevel rim
            drawRoundRect(
                color = palette.deep.copy(alpha = 0.5f),
                topLeft = Offset(left, top + height - bevel),
                size = Size(width, bevel),
                cornerRadius = radius,
            )
            // Arch cutout matching backdrop
            val cutout = Path().apply {
                moveTo(archLeft, top + height + 1f)
                lineTo(archLeft, archTop + archW / 2f)
                arcTo(
                    rect = androidx.compose.ui.geometry.Rect(
                        left = archLeft,
                        top = archTop,
                        right = archLeft + archW,
                        bottom = archTop + archW,
                    ),
                    startAngleDegrees = 180f,
                    sweepAngleDegrees = 180f,
                    forceMoveTo = false,
                )
                lineTo(archLeft + archW, top + height + 1f)
                close()
            }
            drawPath(cutout, WarmSandSurface)
            drawPath(cutout, InkNavy, style = outline)
            drawRoundRect(InkNavy, Offset(left, top), Size(width, height), radius, style = outline)
        }

        BlockShape.SQUARE, BlockShape.RECTANGLE -> {
            drawRoundRect(palette.fill, Offset(left, top), Size(width, height), radius)
            drawRoundRect(
                color = palette.deep.copy(alpha = 0.52f),
                topLeft = Offset(left, top + height - bevel),
                size = Size(width, bevel),
                cornerRadius = radius,
            )
            drawRoundRect(
                color = PaperWhite.copy(alpha = 0.28f),
                topLeft = Offset(left + bevel, top + bevel * 0.6f),
                size = Size((width - bevel * 2f).coerceAtLeast(4f), (height * 0.16f).coerceAtLeast(3f)),
                cornerRadius = radius,
            )
            drawBlockPattern(block.pattern, left, top, width, height - bevel * 0.6f, palette.accent)
            drawRoundRect(InkNavy, Offset(left, top), Size(width, height), radius, style = outline)
        }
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
            listOf(-width * 0.24f, 0f, width * 0.24f).forEach { dx ->
                drawCircle(accent.copy(alpha = 0.72f), r, Offset(cx + dx, cy))
            }
        }
        BlockPattern.STRIPES -> {
            val stripeW = (width * 0.10f).coerceAtLeast(4f)
            listOf(-width * 0.26f, width * 0.26f).forEach { dx ->
                drawRoundRect(
                    color = accent.copy(alpha = 0.55f),
                    topLeft = Offset(cx + dx - stripeW / 2f, top + height * 0.18f),
                    size = Size(stripeW, height * 0.64f),
                    cornerRadius = CornerRadius(stripeW / 2f),
                )
            }
        }
        BlockPattern.STAR -> {
            val outer = min(width, height) * 0.27f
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

        // Bottom wide orange block
        val b1W = u * 1.62f
        val b1H = u * 0.58f
        val b1Top = size.height * 0.60f
        drawRoundRect(ToyOrange, Offset(cx - b1W / 2f, b1Top), Size(b1W, b1H), CornerRadius(u * 0.10f))
        drawRoundRect(InkNavy, Offset(cx - b1W / 2f, b1Top), Size(b1W, b1H), CornerRadius(u * 0.10f), style = outline)
        drawCircle(PaperWhite.copy(alpha = 0.78f), u * 0.10f, Offset(cx - u * 0.36f, b1Top + b1H / 2f))
        drawCircle(PaperWhite.copy(alpha = 0.78f), u * 0.10f, Offset(cx, b1Top + b1H / 2f))
        drawCircle(PaperWhite.copy(alpha = 0.78f), u * 0.10f, Offset(cx + u * 0.36f, b1Top + b1H / 2f))

        // Middle teal block
        val b2W = u * 1.18f
        val b2H = u * 0.56f
        val b2Top = b1Top - b2H
        drawRoundRect(ToyTeal, Offset(cx - b2W / 2f, b2Top), Size(b2W, b2H), CornerRadius(u * 0.10f))
        drawRoundRect(InkNavy, Offset(cx - b2W / 2f, b2Top), Size(b2W, b2H), CornerRadius(u * 0.10f), style = outline)

        // Top coral triangle roof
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

        // Tiny golden accent dot
        drawCircle(ToySun, u * 0.14f, Offset(cx - u * 0.56f, b2Top - u * 0.16f))
    }
}
