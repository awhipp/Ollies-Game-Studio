package com.example.gamelets.blocks

import kotlin.random.Random

const val MAX_TOWER_BLOCKS: Int = 12
const val TOPPLE_AUTO_CLEAR_SEC: Float = 1.35f
const val BLOCK_DROP_SPEED_PER_SEC: Float = 4.2f
const val BLOCK_TOPPLE_GRAVITY: Float = 11.5f

enum class BlockShape {
    SQUARE,
    RECTANGLE,
    ARCH,
    TRIANGLE_TOPPER,
}

enum class BlockPattern {
    PLAIN,
    DOTS,
    STRIPES,
    STAR,
}

enum class BlockPaletteColor {
    CORAL,
    ORANGE,
    SUN,
    MEADOW,
    TEAL,
    SKY,
    BERRY,
    PINK,
}

enum class TowerPhase {
    BUILDING,
    TOPPLING,
}

enum class AddBlockOutcome {
    ADDED,
    REACHED_MAX,
    ALREADY_FULL,
}

/**
 * One chunky wooden block in the stack or tumbling outward during a crash.
 * Width and vertical coordinates are stored in tower units so rendering and
 * physics remain resolution-independent and deterministically testable.
 */
data class TowerBlock(
    val id: Long,
    val shape: BlockShape,
    val pattern: BlockPattern,
    val color: BlockPaletteColor,
    val widthUnits: Float,
    val heightUnits: Float,
    val xOffsetUnits: Float,
    val restBottomUnits: Float,
    val dropProgress: Float = 0f,
    val tumbleX: Float = 0f,
    val tumbleY: Float = 0f,
    val tumbleAngleDeg: Float = 0f,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val angularVelDeg: Float = 0f,
)

data class BlockTowerState(
    val blocks: List<TowerBlock> = emptyList(),
    val phase: TowerPhase = TowerPhase.BUILDING,
    val nextId: Long = 1L,
    val maxHeight: Int = MAX_TOWER_BLOCKS,
    val swayPhaseSec: Float = 0f,
    val celebrationTrigger: Int = 0,
    val crashTrigger: Int = 0,
    val toppleElapsedSec: Float = 0f,
) {
    val count: Int
        get() = if (phase == TowerPhase.TOPPLING) 0 else blocks.size

    val isFull: Boolean
        get() = phase == TowerPhase.BUILDING && blocks.size >= maxHeight

    val towerHeightUnits: Float
        get() = blocks.sumOf { it.heightUnits.toDouble() }.toFloat()
}

data class AddBlockResult(
    val nextState: BlockTowerState,
    val outcome: AddBlockOutcome,
    val newCount: Int,
)

fun createInitialBlockTowerState(maxHeight: Int = MAX_TOWER_BLOCKS): BlockTowerState =
    BlockTowerState(maxHeight = maxHeight.coerceAtLeast(1))

/**
 * Stacks the next chunky wooden block onto the tower. If blocks are currently
 * tumbling from a crash, clears them immediately so toddlers can restack with
 * zero wait. Automatically crowns the final block with a triangle topper.
 */
fun addBlock(
    state: BlockTowerState,
    random: Random = Random.Default,
): AddBlockResult {
    val baseState = if (state.phase == TowerPhase.TOPPLING) {
        state.copy(
            blocks = emptyList(),
            phase = TowerPhase.BUILDING,
            toppleElapsedSec = 0f,
        )
    } else {
        state
    }

    if (baseState.blocks.size >= baseState.maxHeight) {
        return AddBlockResult(
            nextState = baseState.copy(celebrationTrigger = baseState.celebrationTrigger + 1),
            outcome = AddBlockOutcome.ALREADY_FULL,
            newCount = baseState.blocks.size,
        )
    }

    val index = baseState.blocks.size
    val isTopper = index == baseState.maxHeight - 1
    val shape = when {
        isTopper -> BlockShape.TRIANGLE_TOPPER
        index == 0 -> BlockShape.RECTANGLE
        else -> {
            val pool = listOf(BlockShape.SQUARE, BlockShape.RECTANGLE, BlockShape.ARCH)
            pool[index % pool.size]
        }
    }

    val patterns = BlockPattern.entries
    val pattern = if (isTopper || shape == BlockShape.ARCH) {
        BlockPattern.PLAIN
    } else {
        patterns[(index + random.nextInt(patterns.size)) % patterns.size]
    }

    val lastColor = baseState.blocks.lastOrNull()?.color
    val availableColors = BlockPaletteColor.entries.filter { it != lastColor }
    val color = availableColors[random.nextInt(availableColors.size)]

    val widthUnits = when (shape) {
        BlockShape.RECTANGLE -> 2.15f
        BlockShape.SQUARE -> 1.55f
        BlockShape.ARCH -> 1.85f
        BlockShape.TRIANGLE_TOPPER -> 1.95f
    }
    val heightUnits = when (shape) {
        BlockShape.RECTANGLE -> 0.88f
        BlockShape.SQUARE -> 1.00f
        BlockShape.ARCH -> 0.94f
        BlockShape.TRIANGLE_TOPPER -> 0.98f
    }
    val maxJitter = if (index == 0) 0f else 0.14f
    val xOffset = if (maxJitter == 0f) 0f else (random.nextFloat() * 2f - 1f) * maxJitter
    val restBottom = baseState.towerHeightUnits

    val block = TowerBlock(
        id = baseState.nextId,
        shape = shape,
        pattern = pattern,
        color = color,
        widthUnits = widthUnits,
        heightUnits = heightUnits,
        xOffsetUnits = xOffset,
        restBottomUnits = restBottom,
        dropProgress = 0f,
    )

    val updatedBlocks = baseState.blocks + block
    val reachedMax = updatedBlocks.size >= baseState.maxHeight
    val nextState = baseState.copy(
        blocks = updatedBlocks,
        phase = TowerPhase.BUILDING,
        nextId = baseState.nextId + 1,
        celebrationTrigger = if (reachedMax) {
            baseState.celebrationTrigger + 1
        } else {
            baseState.celebrationTrigger
        },
    )
    return AddBlockResult(
        nextState = nextState,
        outcome = if (reachedMax) AddBlockOutcome.REACHED_MAX else AddBlockOutcome.ADDED,
        newCount = updatedBlocks.size,
    )
}

/**
 * Tumbles the tower outward/downward with joyful kinematics. Passing a non-zero
 * [direction] (-1f left, +1f right) biases the crash toward a toddler's swipe.
 */
fun crashTower(
    state: BlockTowerState,
    direction: Float = 0f,
    random: Random = Random.Default,
): BlockTowerState {
    if (state.blocks.isEmpty() || state.phase == TowerPhase.TOPPLING) {
        return state
    }

    val bias = direction.coerceIn(-1f, 1f)
    val tumbled = state.blocks.mapIndexed { index, block ->
        val altSign = if (index % 2 == 0) 1f else -1f
        val heightFactor = 0.7f + (index.toFloat() / state.blocks.size.coerceAtLeast(1)) * 1.1f
        val vx = if (bias != 0f) {
            bias * (2.6f + random.nextFloat() * 2.4f) * heightFactor + altSign * 0.45f
        } else {
            altSign * (1.8f + random.nextFloat() * 2.2f) * heightFactor
        }
        val vy = -(1.8f + random.nextFloat() * 2.1f) * heightFactor
        val spin = (if (vx >= 0f) 1f else -1f) * (120f + random.nextFloat() * 190f)
        block.copy(
            dropProgress = 1f,
            tumbleX = block.xOffsetUnits,
            tumbleY = 0f,
            tumbleAngleDeg = 0f,
            vx = vx,
            vy = vy,
            angularVelDeg = spin,
        )
    }

    return state.copy(
        blocks = tumbled,
        phase = TowerPhase.TOPPLING,
        crashTrigger = state.crashTrigger + 1,
        toppleElapsedSec = 0f,
    )
}

/**
 * Advances tower sway, block drop animations, and tumbling physics.
 * Automatically clears debris after [TOPPLE_AUTO_CLEAR_SEC] so the play mat is
 * immediately ready again.
 */
fun stepBlockTower(
    state: BlockTowerState,
    dtSec: Float,
): BlockTowerState {
    val clampedDt = dtSec.coerceIn(0f, 0.05f)
    if (clampedDt == 0f) return state

    val nextSwayPhase = state.swayPhaseSec + clampedDt
    return when (state.phase) {
        TowerPhase.BUILDING -> {
            val anyDropping = state.blocks.any { it.dropProgress < 1f }
            val updated = if (anyDropping) {
                state.blocks.map { block ->
                    if (block.dropProgress < 1f) {
                        block.copy(
                            dropProgress = (block.dropProgress + BLOCK_DROP_SPEED_PER_SEC * clampedDt)
                                .coerceAtMost(1f),
                        )
                    } else {
                        block
                    }
                }
            } else {
                state.blocks
            }
            state.copy(blocks = updated, swayPhaseSec = nextSwayPhase)
        }

        TowerPhase.TOPPLING -> {
            val elapsed = state.toppleElapsedSec + clampedDt
            if (elapsed >= TOPPLE_AUTO_CLEAR_SEC) {
                state.copy(
                    blocks = emptyList(),
                    phase = TowerPhase.BUILDING,
                    swayPhaseSec = nextSwayPhase,
                    toppleElapsedSec = 0f,
                )
            } else {
                val updated = state.blocks.map { block ->
                    val nextVy = block.vy + BLOCK_TOPPLE_GRAVITY * clampedDt
                    block.copy(
                        tumbleX = block.tumbleX + block.vx * clampedDt,
                        tumbleY = block.tumbleY + nextVy * clampedDt,
                        vy = nextVy,
                        tumbleAngleDeg = block.tumbleAngleDeg + block.angularVelDeg * clampedDt,
                    )
                }
                state.copy(
                    blocks = updated,
                    swayPhaseSec = nextSwayPhase,
                    toppleElapsedSec = elapsed,
                )
            }
        }
    }
}

fun resetTower(state: BlockTowerState): BlockTowerState =
    state.copy(
        blocks = emptyList(),
        phase = TowerPhase.BUILDING,
        toppleElapsedSec = 0f,
    )
