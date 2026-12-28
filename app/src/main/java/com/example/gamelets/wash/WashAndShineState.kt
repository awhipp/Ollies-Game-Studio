package com.example.gamelets.wash

import kotlin.math.hypot
import kotlin.random.Random

const val WASH_COMPLETION_THRESHOLD: Float = 0.85f
const val DEFAULT_SCRUB_RADIUS_NORM: Float = 0.095f
const val WASH_AUTO_ADVANCE_DELAY_MS: Long = 3_000L

enum class MessKind {
    MUD,
    FOAM,
    DUST,
}

data class WashSubject(
    val id: String,
    val isAnimal: Boolean,
    val messKind: MessKind,
)

/**
 * Initial 5 Wash & Shine subjects reusing existing Animal Friends and
 * Storybook Sticker vector illustrations.
 */
val DefaultWashSubjects: List<WashSubject> = listOf(
    WashSubject(id = "dog", isAnimal = true, messKind = MessKind.MUD),
    WashSubject(id = "duck", isAnimal = true, messKind = MessKind.FOAM),
    WashSubject(id = "dino", isAnimal = false, messKind = MessKind.MUD),
    WashSubject(id = "rocket", isAnimal = false, messKind = MessKind.DUST),
    WashSubject(id = "whale", isAnimal = false, messKind = MessKind.FOAM),
)

data class MessBlob(
    val id: Int,
    val xNorm: Float,
    val yNorm: Float,
    val radiusNorm: Float,
    val cleared: Boolean = false,
    val shadeVariant: Int = 0,
    val shapeSeed: Int = 0,
)

data class WashAndShineState(
    val activeSubjectId: String = DefaultWashSubjects.first().id,
    val blobs: List<MessBlob> = emptyList(),
    val isComplete: Boolean = false,
    val celebrationTrigger: Int = 0,
    val round: Int = 0,
) {
    val activeSubject: WashSubject
        get() = DefaultWashSubjects.firstOrNull { it.id == activeSubjectId }
            ?: DefaultWashSubjects.first()

    val totalCount: Int
        get() = blobs.size

    val clearedCount: Int
        get() = blobs.count { it.cleared }

    val remainingCount: Int
        get() = blobs.count { !it.cleared }

    val clearedFraction: Float
        get() = if (blobs.isEmpty()) 1f else clearedCount.toFloat() / blobs.size.toFloat()
}

data class WashScrubResult(
    val nextState: WashAndShineState,
    val clearedBlobIds: List<Int>,
    val autoClearedBlobIds: List<Int>,
    val didComplete: Boolean,
)

/**
 * Generates a dense, staggered cluster of chunky overlapping mess blobs
 * centered over the underlying illustration inside normalized [0..1] space.
 */
fun generateMessBlobs(
    random: Random = Random.Default,
): List<MessBlob> {
    val rows = 5
    val cols = 6
    val blobs = mutableListOf<MessBlob>()
    var nextId = 1

    for (row in 0 until rows) {
        val yBase = 0.22f + (row.toFloat() / (rows - 1)) * 0.56f
        for (col in 0 until cols) {
            // Skip extreme corners so blobs hug the circular storybook subject naturally
            val isCorner = (row == 0 || row == rows - 1) && (col == 0 || col == cols - 1)
            if (isCorner) continue

            val rowOffset = if (row % 2 == 1) 0.03f else -0.02f
            val xBase = 0.18f + (col.toFloat() / (cols - 1)) * 0.64f + rowOffset
            val xJitter = (random.nextFloat() - 0.5f) * 0.045f
            val yJitter = (random.nextFloat() - 0.5f) * 0.045f
            val radius = 0.115f + random.nextFloat() * 0.040f
            blobs += MessBlob(
                id = nextId++,
                xNorm = (xBase + xJitter).coerceIn(0.14f, 0.86f),
                yNorm = (yBase + yJitter).coerceIn(0.16f, 0.84f),
                radiusNorm = radius,
                cleared = false,
                shadeVariant = random.nextInt(3),
                shapeSeed = random.nextInt(10_000),
            )
        }
    }

    // Extra chunky hero puffs right across the center for a satisfying reveal
    val centerSpots = listOf(
        0.50f to 0.50f,
        0.38f to 0.44f,
        0.62f to 0.55f,
        0.46f to 0.36f,
        0.54f to 0.64f,
    )
    centerSpots.forEach { (cx, cy) ->
        blobs += MessBlob(
            id = nextId++,
            xNorm = cx + (random.nextFloat() - 0.5f) * 0.03f,
            yNorm = cy + (random.nextFloat() - 0.5f) * 0.03f,
            radiusNorm = 0.135f + random.nextFloat() * 0.025f,
            cleared = false,
            shadeVariant = random.nextInt(3),
            shapeSeed = random.nextInt(10_000),
        )
    }

    return blobs
}

fun createInitialWashState(
    subjectId: String = DefaultWashSubjects.first().id,
    random: Random = Random.Default,
): WashAndShineState = WashAndShineState(
    activeSubjectId = subjectId,
    blobs = generateMessBlobs(random),
    isComplete = false,
    celebrationTrigger = 0,
    round = 0,
)

/**
 * Scrubs away any mess blobs within [brushRadiusNorm] (plus forgiving blob
 * overlap) around normalized coordinate ([xNorm], [yNorm]). Once cleared
 * progress reaches [WASH_COMPLETION_THRESHOLD], all remaining specks auto-pop
 * and [WashScrubResult.didComplete] fires exactly once.
 */
fun scrubAt(
    state: WashAndShineState,
    xNorm: Float,
    yNorm: Float,
    brushRadiusNorm: Float = DEFAULT_SCRUB_RADIUS_NORM,
): WashScrubResult {
    if (state.isComplete || state.blobs.isEmpty()) {
        return WashScrubResult(
            nextState = state,
            clearedBlobIds = emptyList(),
            autoClearedBlobIds = emptyList(),
            didComplete = false,
        )
    }

    val directCleared = mutableListOf<Int>()
    var updatedBlobs = state.blobs.map { blob ->
        if (blob.cleared) {
            blob
        } else {
            val dist = hypot(xNorm - blob.xNorm, yNorm - blob.yNorm)
            if (dist <= brushRadiusNorm + blob.radiusNorm * 0.65f) {
                directCleared += blob.id
                blob.copy(cleared = true)
            } else {
                blob
            }
        }
    }

    if (directCleared.isEmpty()) {
        return WashScrubResult(
            nextState = state,
            clearedBlobIds = emptyList(),
            autoClearedBlobIds = emptyList(),
            didComplete = false,
        )
    }

    val fractionAfterScrub = updatedBlobs.count { it.cleared }.toFloat() / updatedBlobs.size.toFloat()
    val shouldComplete = fractionAfterScrub >= WASH_COMPLETION_THRESHOLD
    val autoCleared = mutableListOf<Int>()

    if (shouldComplete) {
        updatedBlobs = updatedBlobs.map { blob ->
            if (blob.cleared) {
                blob
            } else {
                autoCleared += blob.id
                blob.copy(cleared = true)
            }
        }
    }

    val nextState = state.copy(
        blobs = updatedBlobs,
        isComplete = shouldComplete,
        celebrationTrigger = if (shouldComplete) state.celebrationTrigger + 1 else state.celebrationTrigger,
    )
    return WashScrubResult(
        nextState = nextState,
        clearedBlobIds = directCleared,
        autoClearedBlobIds = autoCleared,
        didComplete = shouldComplete,
    )
}

fun selectWashSubject(
    state: WashAndShineState,
    subjectId: String,
    random: Random = Random.Default,
): WashAndShineState {
    val validId = DefaultWashSubjects.firstOrNull { it.id == subjectId }?.id
        ?: DefaultWashSubjects.first().id
    return state.copy(
        activeSubjectId = validId,
        blobs = generateMessBlobs(random),
        isComplete = false,
        round = state.round + 1,
    )
}

fun playAgainWash(
    state: WashAndShineState,
    random: Random = Random.Default,
): WashAndShineState = state.copy(
    blobs = generateMessBlobs(random),
    isComplete = false,
    round = state.round + 1,
)

/**
 * Advances sequentially to the next subject in [DefaultWashSubjects]
 * (wrapping back to the first), resets mess blobs, and increments round.
 */
fun advanceWashSubject(
    state: WashAndShineState,
    random: Random = Random.Default,
): WashAndShineState {
    val currentIndex = DefaultWashSubjects.indexOfFirst { it.id == state.activeSubjectId }
    val nextIndex = if (currentIndex >= 0) (currentIndex + 1) % DefaultWashSubjects.size else 0
    return selectWashSubject(state, DefaultWashSubjects[nextIndex].id, random)
}

/**
 * Maps a pointer position inside the wash stage card to the centered square
 * coordinate space [0..1] x [0..1] containing the subject artwork and blobs.
 */
fun mapWashPointerToNorm(
    x: Float,
    y: Float,
    width: Float,
    height: Float,
): Pair<Float, Float> {
    val side = minOf(width, height)
    if (side <= 0f) return -1f to -1f
    val left = (width - side) / 2f
    val top = (height - side) / 2f
    return ((x - left) / side) to ((y - top) / side)
}
