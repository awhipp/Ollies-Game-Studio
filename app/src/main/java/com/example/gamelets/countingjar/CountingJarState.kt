package com.example.gamelets.countingjar

import kotlin.math.abs
import kotlin.random.Random

const val MAX_JAR_COUNT: Int = 10
const val DUMP_DURATION_SEC: Float = 1.15f
const val JAR_GRAVITY: Float = 3.6f
const val JAR_BOUNCE_RESTITUTION: Float = 0.34f
const val JAR_DUMP_GRAVITY: Float = 3.2f

enum class JarItemTheme {
    STARS,
    MARBLES,
    DUCKS,
}

enum class JarPhase {
    FILLING,
    DUMPING,
}

enum class DropJarOutcome {
    DROPPED,
    FILLED_TO_TEN,
    ALREADY_FULL,
}

/**
 * Normalized interior slot inside the counting jar (4–3–2–1 pyramid) so all
 * 10 items stay cleanly separated and countable at a glance.
 */
data class JarSlot(
    val xFrac: Float,
    val yFrac: Float,
)

val JAR_SLOTS: List<JarSlot> = listOf(
    // Bottom row (4 items)
    JarSlot(xFrac = 0.21f, yFrac = 0.85f),
    JarSlot(xFrac = 0.403f, yFrac = 0.85f),
    JarSlot(xFrac = 0.597f, yFrac = 0.85f),
    JarSlot(xFrac = 0.79f, yFrac = 0.85f),
    // Row 2 (3 items)
    JarSlot(xFrac = 0.30f, yFrac = 0.66f),
    JarSlot(xFrac = 0.50f, yFrac = 0.66f),
    JarSlot(xFrac = 0.70f, yFrac = 0.66f),
    // Row 3 (2 items)
    JarSlot(xFrac = 0.39f, yFrac = 0.47f),
    JarSlot(xFrac = 0.61f, yFrac = 0.47f),
    // Top crown (1 item)
    JarSlot(xFrac = 0.50f, yFrac = 0.28f),
)

data class JarItem(
    val index: Int,
    val slotXFrac: Float,
    val slotYFrac: Float,
    val rotationDeg: Float,
    val colorIndex: Int,
    val yFrac: Float = -0.18f,
    val vyFrac: Float = 0f,
    val settled: Boolean = false,
    val dumpXFrac: Float = 0f,
    val dumpYFrac: Float = 0f,
    val dumpVxFrac: Float = 0f,
    val dumpVyFrac: Float = 0f,
    val dumpRotDeg: Float = 0f,
    val dumpSpinDeg: Float = 0f,
)

data class CountingJarState(
    val theme: JarItemTheme = JarItemTheme.STARS,
    val phase: JarPhase = JarPhase.FILLING,
    val items: List<JarItem> = emptyList(),
    val dropTrigger: Int = 0,
    val celebrationTrigger: Int = 0,
    val dumpTrigger: Int = 0,
    val dumpElapsedSec: Float = 0f,
) {
    val count: Int
        get() = if (phase == JarPhase.DUMPING) 0 else items.size

    val isFull: Boolean
        get() = phase == JarPhase.FILLING && items.size >= MAX_JAR_COUNT
}

data class DropJarResult(
    val nextState: CountingJarState,
    val outcome: DropJarOutcome,
    val newCount: Int,
)

fun createInitialCountingJarState(
    theme: JarItemTheme = JarItemTheme.STARS,
): CountingJarState = CountingJarState(theme = theme)

/**
 * Drops the next chunky item into the jar. If a dump animation is underway,
 * resets immediately and drops item #1 (zero wait). Once the jar holds all 10
 * items, keeps them in place until the toddler explicitly taps Dump!
 */
fun dropJarItem(
    state: CountingJarState,
    random: Random = Random.Default,
): DropJarResult {
    val baseState = if (state.phase == JarPhase.DUMPING) {
        state.copy(
            phase = JarPhase.FILLING,
            items = emptyList(),
            dumpElapsedSec = 0f,
        )
    } else {
        state
    }

    if (baseState.items.size >= MAX_JAR_COUNT) {
        return DropJarResult(
            nextState = baseState.copy(celebrationTrigger = baseState.celebrationTrigger + 1),
            outcome = DropJarOutcome.ALREADY_FULL,
            newCount = MAX_JAR_COUNT,
        )
    }

    val index = baseState.items.size
    val slot = JAR_SLOTS[index]
    val newItem = JarItem(
        index = index,
        slotXFrac = slot.xFrac,
        slotYFrac = slot.yFrac,
        rotationDeg = (random.nextFloat() * 2f - 1f) * 14f,
        colorIndex = index,
        yFrac = -0.18f,
        vyFrac = 0.25f,
        settled = false,
    )
    val updatedItems = baseState.items + newItem
    val reachedTen = updatedItems.size >= MAX_JAR_COUNT
    val nextState = baseState.copy(
        phase = JarPhase.FILLING,
        items = updatedItems,
        dropTrigger = baseState.dropTrigger + 1,
        celebrationTrigger = if (reachedTen) {
            baseState.celebrationTrigger + 1
        } else {
            baseState.celebrationTrigger
        },
    )
    return DropJarResult(
        nextState = nextState,
        outcome = if (reachedTen) DropJarOutcome.FILLED_TO_TEN else DropJarOutcome.DROPPED,
        newCount = updatedItems.size,
    )
}

/**
 * Switches the item theme (Stars, Marbles, Ducks) while preserving the current
 * items and count inside the jar.
 */
fun selectJarTheme(
    state: CountingJarState,
    theme: JarItemTheme,
): CountingJarState = state.copy(theme = theme)

/**
 * Triggers a playful tumble cascade emptying all items out of the jar.
 */
fun dumpJar(
    state: CountingJarState,
    random: Random = Random.Default,
): CountingJarState {
    if (state.items.isEmpty() || state.phase == JarPhase.DUMPING) {
        return state
    }

    val tumbling = state.items.mapIndexed { idx, item ->
        val dir = if (idx % 2 == 0) 1f else 0.65f
        item.copy(
            yFrac = item.slotYFrac,
            settled = true,
            dumpXFrac = 0f,
            dumpYFrac = 0f,
            dumpVxFrac = dir * (0.45f + random.nextFloat() * 0.55f),
            dumpVyFrac = -(0.55f + random.nextFloat() * 0.45f),
            dumpRotDeg = item.rotationDeg,
            dumpSpinDeg = (180f + random.nextFloat() * 200f) * (if (idx % 2 == 0) 1f else -1f),
        )
    }

    return state.copy(
        phase = JarPhase.DUMPING,
        items = tumbling,
        dumpTrigger = state.dumpTrigger + 1,
        dumpElapsedSec = 0f,
    )
}

/**
 * Integrates falling/bounce settling during [JarPhase.FILLING] and tumble
 * cascade kinematics during [JarPhase.DUMPING]. Filled jars remain at 10
 * until [dumpJar] is explicitly invoked.
 */
fun stepCountingJar(
    state: CountingJarState,
    dtSec: Float,
): CountingJarState {
    val clampedDt = dtSec.coerceIn(0f, 0.05f)
    if (clampedDt == 0f) return state

    return when (state.phase) {
        JarPhase.FILLING -> {
            val anyMoving = state.items.any { !it.settled }
            if (!anyMoving) return state
            val updated = state.items.map { item ->
                if (item.settled) {
                    item
                } else {
                    val nextVy = item.vyFrac + JAR_GRAVITY * clampedDt
                    val nextY = item.yFrac + nextVy * clampedDt
                    if (nextY >= item.slotYFrac) {
                        val bounceVy = -nextVy * JAR_BOUNCE_RESTITUTION
                        if (abs(bounceVy) < 0.22f) {
                            item.copy(yFrac = item.slotYFrac, vyFrac = 0f, settled = true)
                        } else {
                            item.copy(yFrac = item.slotYFrac, vyFrac = bounceVy, settled = false)
                        }
                    } else {
                        item.copy(yFrac = nextY, vyFrac = nextVy)
                    }
                }
            }
            state.copy(items = updated)
        }

        JarPhase.DUMPING -> {
            val elapsed = state.dumpElapsedSec + clampedDt
            if (elapsed >= DUMP_DURATION_SEC) {
                state.copy(
                    phase = JarPhase.FILLING,
                    items = emptyList(),
                    dumpElapsedSec = 0f,
                )
            } else {
                val updated = state.items.map { item ->
                    val nextVy = item.dumpVyFrac + JAR_DUMP_GRAVITY * clampedDt
                    item.copy(
                        dumpXFrac = item.dumpXFrac + item.dumpVxFrac * clampedDt,
                        dumpYFrac = item.dumpYFrac + nextVy * clampedDt,
                        dumpVyFrac = nextVy,
                        dumpRotDeg = item.dumpRotDeg + item.dumpSpinDeg * clampedDt,
                    )
                }
                state.copy(
                    items = updated,
                    dumpElapsedSec = elapsed,
                )
            }
        }
    }
}
