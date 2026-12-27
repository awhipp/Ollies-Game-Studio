package com.example.gamelets.bubbles

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

const val MAX_ACTIVE_BUBBLES: Int = 16
const val BUBBLE_SPAWN_INTERVAL_SEC: Float = 0.50f
const val GIANT_SPAWN_INTERVAL: Int = 6
const val GIANT_BUBBLE_TAPS_REQUIRED: Int = 3
const val BUBBLE_HIT_RADIUS_MULTIPLIER: Float = 1.25f

enum class BubbleKind {
    NORMAL,
    GIANT,
    MINI,
}

enum class BubblePaletteColor {
    PINK,
    SKY,
    MINT,
    SUN,
    BERRY,
    CORAL,
    ORANGE,
}

enum class BubbleTapOutcome {
    MISS,
    POPPED,
    GIANT_WOBBLE,
    GIANT_BURST,
}

/**
 * Pure-Kotlin representation of one floating bubble in normalized playfield
 * coordinates ([baseX], [y] in 0..1; [radiusFrac] relative to min dimension).
 */
data class BubbleEntity(
    val id: Long,
    val kind: BubbleKind,
    val baseX: Float,
    val y: Float,
    val radiusFrac: Float,
    val speedY: Float,
    val swayAmplitude: Float,
    val swayFrequencyRad: Float,
    val swayPhase: Float,
    val color: BubblePaletteColor,
    val ageSec: Float = 0f,
    val tapsTaken: Int = 0,
    val tapsRequired: Int = 1,
    val wobbleTimerSec: Float = 0f,
) {
    /**
     * Current horizontal center fraction (0..1) shared by rendering and hit-testing.
     */
    fun displayX(): Float =
        (baseX + sin(ageSec * swayFrequencyRad + swayPhase) * swayAmplitude)
            .coerceIn(0.09f, 0.91f)

    fun centerXPx(widthPx: Float): Float = displayX() * widthPx

    fun centerYPx(heightPx: Float): Float = y * heightPx

    fun radiusPx(widthPx: Float, heightPx: Float): Float =
        radiusFrac * min(widthPx, heightPx)
}

data class BubblePopSimulationState(
    val bubbles: List<BubbleEntity> = emptyList(),
    val nextId: Long = 1L,
    val spawnAccumulatorSec: Float = 0f,
    val normalSpawnsSinceGiant: Int = 0,
    val popCount: Int = 0,
    val totalPopped: Int = 0,
)

data class BubbleTapResult(
    val nextState: BubblePopSimulationState,
    val outcome: BubbleTapOutcome,
    val hitXPx: Float = 0f,
    val hitYPx: Float = 0f,
    val hitRadiusPx: Float = 0f,
    val hitColor: BubblePaletteColor? = null,
    val spokenCount: Int? = null,
)

/**
 * Seeds a lively opening screen with 6 prominent, well-spaced slow-floating bubbles.
 */
fun createInitialBubblePopState(
    random: Random = Random.Default,
): BubblePopSimulationState {
    val startPositions = listOf(
        0.16f to 0.72f,
        0.32f to 0.36f,
        0.48f to 0.78f,
        0.64f to 0.32f,
        0.79f to 0.68f,
        0.88f to 0.38f,
    )
    var nextId = 1L
    val palette = BubblePaletteColor.entries
    val initial = startPositions.mapIndexed { index, (x, y) ->
        createNormalBubble(
            id = nextId++,
            baseX = x,
            y = y,
            color = palette[index % palette.size],
            random = random,
        )
    }
    return BubblePopSimulationState(
        bubbles = initial,
        nextId = nextId,
    )
}

/**
 * Advances bubble positions, gentle sway, wobble decay, off-screen cleanup,
 * and automatic spawning. Zero penalties when bubbles drift past the top.
 */
fun stepBubbleSimulation(
    state: BubblePopSimulationState,
    dtSec: Float,
    random: Random = Random.Default,
): BubblePopSimulationState {
    val clampedDt = dtSec.coerceIn(0f, 0.05f)
    if (clampedDt == 0f) return state

    val advanced = state.bubbles.mapNotNull { bubble ->
        val nextY = bubble.y - bubble.speedY * clampedDt
        if (nextY + bubble.radiusFrac * 2.2f < 0f) {
            null
        } else {
            bubble.copy(
                y = nextY,
                ageSec = bubble.ageSec + clampedDt,
                wobbleTimerSec = (bubble.wobbleTimerSec - clampedDt).coerceAtLeast(0f),
            )
        }
    }

    var bubbles = advanced
    var nextId = state.nextId
    var spawnAcc = state.spawnAccumulatorSec + clampedDt
    var normalsSinceGiant = state.normalSpawnsSinceGiant

    while (spawnAcc >= BUBBLE_SPAWN_INTERVAL_SEC) {
        spawnAcc -= BUBBLE_SPAWN_INTERVAL_SEC
        if (bubbles.size < MAX_ACTIVE_BUBBLES) {
            val hasGiant = bubbles.any { it.kind == BubbleKind.GIANT }
            val shouldSpawnGiant = !hasGiant && normalsSinceGiant >= GIANT_SPAWN_INTERVAL
            if (shouldSpawnGiant) {
                bubbles = bubbles + createGiantBubble(id = nextId++, random = random)
                normalsSinceGiant = 0
            } else {
                val baseX = randomFloat(random, 0.13f, 0.87f)
                val color = BubblePaletteColor.entries[random.nextInt(BubblePaletteColor.entries.size)]
                bubbles = bubbles + createNormalBubble(
                    id = nextId++,
                    baseX = baseX,
                    y = 1.10f,
                    color = color,
                    random = random,
                )
                normalsSinceGiant++
            }
        }
    }

    return state.copy(
        bubbles = bubbles,
        nextId = nextId,
        spawnAccumulatorSec = spawnAcc,
        normalSpawnsSinceGiant = normalsSinceGiant,
    )
}

/**
 * Resolves a single finger touch at ([touchX], [touchY]) against active bubbles
 * using a forgiving toddler hit radius. Giant bubbles wobble/grow across 3 taps
 * before splitting into 3 mini bubbles. Counting continues endlessly (1, 2, 3, ...).
 */
fun tapBubbleField(
    state: BubblePopSimulationState,
    touchX: Float,
    touchY: Float,
    widthPx: Float,
    heightPx: Float,
    random: Random = Random.Default,
): BubbleTapResult {
    if (widthPx <= 0f || heightPx <= 0f || state.bubbles.isEmpty()) {
        return BubbleTapResult(nextState = state, outcome = BubbleTapOutcome.MISS)
    }

    val hitIndex = state.bubbles.indices.reversed().firstOrNull { index ->
        val b = state.bubbles[index]
        val cx = b.centerXPx(widthPx)
        val cy = b.centerYPx(heightPx)
        val hitR = b.radiusPx(widthPx, heightPx) * BUBBLE_HIT_RADIUS_MULTIPLIER
        val dx = touchX - cx
        val dy = touchY - cy
        dx * dx + dy * dy <= hitR * hitR
    } ?: return BubbleTapResult(nextState = state, outcome = BubbleTapOutcome.MISS)

    val target = state.bubbles[hitIndex]
    val cx = target.centerXPx(widthPx)
    val cy = target.centerYPx(heightPx)
    val rPx = target.radiusPx(widthPx, heightPx)

    if (target.kind == BubbleKind.GIANT && target.tapsTaken + 1 < target.tapsRequired) {
        val grown = target.copy(
            tapsTaken = target.tapsTaken + 1,
            radiusFrac = (target.radiusFrac + 0.025f).coerceAtMost(0.215f),
            wobbleTimerSec = 0.45f,
        )
        val updated = state.bubbles.toMutableList().apply { set(hitIndex, grown) }
        return BubbleTapResult(
            nextState = state.copy(bubbles = updated),
            outcome = BubbleTapOutcome.GIANT_WOBBLE,
            hitXPx = cx,
            hitYPx = cy,
            hitRadiusPx = grown.radiusPx(widthPx, heightPx),
            hitColor = grown.color,
        )
    }

    val remaining = state.bubbles.toMutableList().apply { removeAt(hitIndex) }
    var nextId = state.nextId
    val nextTotal = state.totalPopped + 1
    val nextPopCount = nextTotal

    if (target.kind == BubbleKind.GIANT) {
        val splitAnglesDeg = listOf(-145.0, -90.0, -35.0)
        val palette = BubblePaletteColor.entries
        val startColorIdx = palette.indexOf(target.color)
        val minis = splitAnglesDeg.mapIndexed { i, deg ->
            val rad = deg * PI / 180.0
            val offsetDist = target.radiusFrac * 0.95f
            val childX = (target.displayX() + cos(rad).toFloat() * offsetDist).coerceIn(0.11f, 0.89f)
            val childY = (target.y + sin(rad).toFloat() * offsetDist).coerceIn(0.12f, 0.90f)
            BubbleEntity(
                id = nextId++,
                kind = BubbleKind.MINI,
                baseX = childX,
                y = childY,
                radiusFrac = randomFloat(random, 0.066f, 0.082f),
                speedY = randomFloat(random, 0.095f, 0.125f),
                swayAmplitude = randomFloat(random, 0.020f, 0.036f),
                swayFrequencyRad = randomFloat(random, 1.2f, 1.8f),
                swayPhase = randomFloat(random, 0f, (2.0 * PI).toFloat()),
                color = palette[(startColorIdx + i + 1) % palette.size],
            )
        }
        remaining.addAll(minis)
        return BubbleTapResult(
            nextState = state.copy(
                bubbles = remaining,
                nextId = nextId,
                popCount = nextPopCount,
                totalPopped = nextTotal,
            ),
            outcome = BubbleTapOutcome.GIANT_BURST,
            hitXPx = cx,
            hitYPx = cy,
            hitRadiusPx = rPx,
            hitColor = target.color,
            spokenCount = nextPopCount,
        )
    }

    return BubbleTapResult(
        nextState = state.copy(
            bubbles = remaining,
            nextId = nextId,
            popCount = nextPopCount,
            totalPopped = nextTotal,
        ),
        outcome = BubbleTapOutcome.POPPED,
        hitXPx = cx,
        hitYPx = cy,
        hitRadiusPx = rPx,
        hitColor = target.color,
        spokenCount = nextPopCount,
    )
}

/**
 * Helper used by accessibility click fallback to pop the most prominent active
 * bubble when no pointer coordinate is supplied.
 */
fun popTopAccessibleBubble(
    state: BubblePopSimulationState,
    widthPx: Float,
    heightPx: Float,
    random: Random = Random.Default,
): BubbleTapResult {
    val target = state.bubbles.firstOrNull { it.y in 0.05f..0.95f }
        ?: state.bubbles.firstOrNull()
        ?: return BubbleTapResult(nextState = state, outcome = BubbleTapOutcome.MISS)
    return tapBubbleField(
        state = state,
        touchX = target.centerXPx(widthPx),
        touchY = target.centerYPx(heightPx),
        widthPx = widthPx,
        heightPx = heightPx,
        random = random,
    )
}

private fun createNormalBubble(
    id: Long,
    baseX: Float,
    y: Float,
    color: BubblePaletteColor,
    random: Random,
): BubbleEntity = BubbleEntity(
    id = id,
    kind = BubbleKind.NORMAL,
    baseX = baseX.coerceIn(0.11f, 0.89f),
    y = y,
    radiusFrac = randomFloat(random, 0.102f, 0.132f),
    speedY = randomFloat(random, 0.064f, 0.092f),
    swayAmplitude = randomFloat(random, 0.018f, 0.036f),
    swayFrequencyRad = randomFloat(random, 0.9f, 1.5f),
    swayPhase = randomFloat(random, 0f, (2.0 * PI).toFloat()),
    color = color,
    tapsRequired = 1,
)

private fun createGiantBubble(
    id: Long,
    random: Random,
): BubbleEntity = BubbleEntity(
    id = id,
    kind = BubbleKind.GIANT,
    baseX = randomFloat(random, 0.24f, 0.76f),
    y = 1.16f,
    radiusFrac = 0.165f,
    speedY = 0.050f,
    swayAmplitude = 0.025f,
    swayFrequencyRad = 0.85f,
    swayPhase = randomFloat(random, 0f, (2.0 * PI).toFloat()),
    color = BubblePaletteColor.entries[random.nextInt(BubblePaletteColor.entries.size)],
    tapsRequired = GIANT_BUBBLE_TAPS_REQUIRED,
)

private fun randomFloat(random: Random, min: Float, max: Float): Float =
    min + random.nextFloat() * (max - min)
