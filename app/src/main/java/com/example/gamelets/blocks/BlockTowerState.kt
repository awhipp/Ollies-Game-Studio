package com.example.gamelets.blocks

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.random.Random

const val DROP_CLEARANCE_UNITS: Float = 2.0f
const val MIN_VISIBLE_TOWER_UNITS: Float = 6.8f
const val MAX_TOWER_BLOCKS_ON_MAT: Int = MAX_ACTIVE_PHYSICS_BLOCKS

enum class BlockShape {
    PLANK,
    PILLAR,
    CUBE,
    ARCH,
    TRIANGLE_ROOF,
    T_BLOCK,
    L_BLOCK,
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

/**
 * Upcoming Tetris-style wooden block waiting at the top rail or in the Next preview.
 */
data class PendingBlock(
    val shape: BlockShape,
    val pattern: BlockPattern,
    val color: BlockPaletteColor,
    val xUnits: Float = 0f,
    val quarterTurns: Int = 0,
) {
    val angleRad: Float
        get() = ((quarterTurns % 4 + 4) % 4) * (PI.toFloat() / 2f)
}

/**
 * One active rigid-body wooden block in tower-unit coordinates
 * (`y = 0` is top of wooden playmat, `+Y` points upward, `angleRad` is CCW).
 */
data class TowerBlock(
    val id: Long,
    val shape: BlockShape,
    val pattern: BlockPattern,
    val color: BlockPaletteColor,
    val x: Float,
    val y: Float,
    val angleRad: Float = 0f,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val angularVelRad: Float = 0f,
    val isSleeping: Boolean = false,
    val sleepTimerSec: Float = 0f,
)

data class BlockTowerState(
    val blocks: List<TowerBlock> = emptyList(),
    val pendingBlock: PendingBlock,
    val nextBlock: PendingBlock,
    val nextId: Long = 1L,
    val accumulatorSec: Float = 0f,
    val dropCount: Int = 0,
    val crashTrigger: Int = 0,
    val celebrationTrigger: Int = 0,
    val lastImpactSpeed: Float = 0f,
) {
    /**
     * Number of active blocks currently sitting on or above the playmat.
     */
    val count: Int
        get() = blocks.count { abs(it.x) <= FLOOR_COLLISION_HALF_WIDTH && it.y >= -0.5f }

    val towerHeightUnits: Float
        get() = highestBlockTopUnits(blocks)

    val pendingDropCenterY: Float
        get() {
            val minLocalY = rotatedShapeMinY(pendingBlock.shape, pendingBlock.quarterTurns)
            val baseHeight = max(towerHeightUnits + DROP_CLEARANCE_UNITS, MIN_VISIBLE_TOWER_UNITS - 1.7f)
            return baseHeight - minLocalY
        }

    val topVisibleUnits: Float
        get() {
            val maxLocalY = rotatedShapeMaxY(pendingBlock.shape, pendingBlock.quarterTurns)
            return max(MIN_VISIBLE_TOWER_UNITS, pendingDropCenterY + maxLocalY + 0.65f)
        }
}

data class DropBlockResult(
    val nextState: BlockTowerState,
    val droppedCount: Int,
)

private fun pickRandomBlock(
    avoidColor: BlockPaletteColor?,
    random: Random,
): PendingBlock {
    val shapes = BlockShape.entries
    val shape = shapes[random.nextInt(shapes.size)]
    val patterns = BlockPattern.entries
    val pattern = when (shape) {
        BlockShape.TRIANGLE_ROOF, BlockShape.ARCH, BlockShape.T_BLOCK, BlockShape.L_BLOCK -> BlockPattern.PLAIN
        else -> patterns[random.nextInt(patterns.size)]
    }
    val colors = BlockPaletteColor.entries.filter { it != avoidColor }
    val color = colors[random.nextInt(colors.size)]
    return PendingBlock(
        shape = shape,
        pattern = pattern,
        color = color,
        xUnits = 0f,
        quarterTurns = 0,
    )
}

fun createInitialBlockTowerState(random: Random = Random.Default): BlockTowerState {
    val first = PendingBlock(
        shape = BlockShape.PLANK,
        pattern = BlockPattern.DOTS,
        color = BlockPaletteColor.ORANGE,
        xUnits = 0f,
        quarterTurns = 0,
    )
    val next = pickRandomBlock(avoidColor = first.color, random = random)
    return BlockTowerState(
        blocks = emptyList(),
        pendingBlock = first,
        nextBlock = next,
    )
}

fun clampPendingX(shape: BlockShape, quarterTurns: Int, desiredX: Float): Float {
    val halfW = rotatedShapeExtents(shape, quarterTurns).x
    val maxCenterX = (PLAYMAT_HALF_WIDTH - halfW).coerceAtLeast(0f)
    return desiredX.coerceIn(-maxCenterX, maxCenterX)
}

fun movePendingBlock(state: BlockTowerState, xUnits: Float): BlockTowerState {
    val clamped = clampPendingX(state.pendingBlock.shape, state.pendingBlock.quarterTurns, xUnits)
    if (clamped == state.pendingBlock.xUnits) return state
    return state.copy(pendingBlock = state.pendingBlock.copy(xUnits = clamped))
}

fun rotatePendingBlock(state: BlockTowerState): BlockTowerState {
    val nextTurns = (state.pendingBlock.quarterTurns + 1) % 4
    val clampedX = clampPendingX(state.pendingBlock.shape, nextTurns, state.pendingBlock.xUnits)
    return state.copy(
        pendingBlock = state.pendingBlock.copy(
            quarterTurns = nextTurns,
            xUnits = clampedX,
        ),
    )
}

/**
 * Releases the hovering Tetris-style block straight down into the physics world
 * and promotes [BlockTowerState.nextBlock] immediately with zero wait.
 */
fun dropPendingBlock(
    state: BlockTowerState,
    random: Random = Random.Default,
): DropBlockResult {
    val p = state.pendingBlock
    val spawnY = state.pendingDropCenterY
    val spawned = TowerBlock(
        id = state.nextId,
        shape = p.shape,
        pattern = p.pattern,
        color = p.color,
        x = clampPendingX(p.shape, p.quarterTurns, p.xUnits),
        y = spawnY,
        angleRad = p.angleRad,
        vy = -1.6f,
    )
    // Trim oldest settled block only if active count exceeds generous memory cap
    val trimmedExisting = if (state.blocks.size >= MAX_ACTIVE_PHYSICS_BLOCKS) {
        state.blocks.drop(1)
    } else {
        state.blocks
    }
    val updatedBlocks = trimmedExisting + spawned
    val nextPending = state.nextBlock.copy(
        xUnits = clampPendingX(state.nextBlock.shape, 0, p.xUnits),
        quarterTurns = 0,
    )
    val upcoming = pickRandomBlock(avoidColor = nextPending.color, random = random)
    val nextDrops = state.dropCount + 1
    val celebrate = if (nextDrops % 5 == 0) state.celebrationTrigger + 1 else state.celebrationTrigger
    val nextState = state.copy(
        blocks = updatedBlocks,
        pendingBlock = nextPending,
        nextBlock = upcoming,
        nextId = state.nextId + 1,
        dropCount = nextDrops,
        celebrationTrigger = celebrate,
    )
    return DropBlockResult(
        nextState = nextState,
        droppedCount = updatedBlocks.size,
    )
}

/**
 * Applies a real physics impulse across stacked blocks so they tumble, bounce,
 * and roll across the playmat. Passing a non-zero [direction] (-1 left, +1 right)
 * biases the push toward a toddler's swipe; [swipeYUnits] focuses the knock
 * height when swiping across the middle of the tower.
 */
fun crashTower(
    state: BlockTowerState,
    direction: Float = 0f,
    swipeYUnits: Float? = null,
    random: Random = Random.Default,
): BlockTowerState {
    if (state.blocks.isEmpty()) return state

    val bias = direction.coerceIn(-1f, 1f)
    val pushed = state.blocks.mapIndexed { index, block ->
        val altSign = if (index % 2 == 0) 1f else -1f
        val proximity = if (swipeYUnits != null) {
            (1.15f - abs(block.y - swipeYUnits) * 0.22f).coerceIn(0.45f, 1.35f)
        } else {
            0.75f + (block.y.coerceAtLeast(0f) / 6.0f).coerceAtMost(0.95f)
        }
        val vx = if (bias != 0f) {
            bias * (5.2f + random.nextFloat() * 3.8f) * proximity
        } else {
            altSign * (3.6f + random.nextFloat() * 3.4f) * proximity
        }
        val vy = (2.2f + random.nextFloat() * 3.0f) * proximity
        val spin = (if (vx >= 0f) -1f else 1f) * (2.6f + random.nextFloat() * 3.8f)
        block.copy(
            vx = block.vx + vx,
            vy = block.vy + vy,
            angularVelRad = block.angularVelRad + spin,
            isSleeping = false,
            sleepTimerSec = 0f,
        )
    }

    return state.copy(
        blocks = pushed,
        crashTrigger = state.crashTrigger + 1,
    )
}

/**
 * Advances the fixed-timestep 2D rigid-body simulation (120 Hz substeps).
 */
fun stepBlockTower(
    state: BlockTowerState,
    dtSec: Float,
): BlockTowerState {
    val clampedDt = dtSec.coerceIn(0f, 0.05f)
    if (clampedDt == 0f || state.blocks.isEmpty()) {
        return if (state.lastImpactSpeed == 0f) state else state.copy(lastImpactSpeed = 0f)
    }

    var acc = state.accumulatorSec + clampedDt
    var blocks = state.blocks
    var steps = 0
    var maxImpact = 0f
    while (acc >= PHYSICS_SUBSTEP_SEC && steps < MAX_SUBSTEPS_PER_FRAME) {
        val (nextBlocks, impact) = stepPhysicsBodies(blocks, PHYSICS_SUBSTEP_SEC)
        blocks = nextBlocks
        if (impact > maxImpact) maxImpact = impact
        acc -= PHYSICS_SUBSTEP_SEC
        steps++
    }
    if (steps == MAX_SUBSTEPS_PER_FRAME && acc > PHYSICS_SUBSTEP_SEC * 2f) {
        acc = 0f
    }

    return state.copy(
        blocks = blocks,
        accumulatorSec = acc,
        lastImpactSpeed = maxImpact,
    )
}

fun resetTower(state: BlockTowerState): BlockTowerState =
    state.copy(
        blocks = emptyList(),
        accumulatorSec = 0f,
        lastImpactSpeed = 0f,
    )

/**
 * Checks whether a touch point in tower-unit coordinates falls on or near the
 * stacked tower (used to distinguish swipe-to-crash from aiming in open space).
 */
fun isPointOnTower(
    blocks: List<TowerBlock>,
    xUnits: Float,
    yUnits: Float,
    towerHeightUnits: Float,
    horizontalPaddingUnits: Float = 1.5f,
): Boolean {
    if (blocks.isEmpty() || yUnits !in 0f..(towerHeightUnits + 0.5f)) return false
    val span = towerHorizontalSpanUnits(blocks) ?: return false
    return xUnits in (span.first - horizontalPaddingUnits)..(span.second + horizontalPaddingUnits)
}
