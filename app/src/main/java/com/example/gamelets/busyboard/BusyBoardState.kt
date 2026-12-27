package com.example.gamelets.busyboard

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.floor

const val MAX_GEAR_VELOCITY_DEG_PER_SEC: Float = 720f
const val GEAR_TAP_IMPULSE_DEG_PER_SEC: Float = 320f
const val GEAR_CLICK_STEP_DEG: Float = 36f
const val DOORBELL_GLOW_DURATION_SEC: Float = 0.90f
const val ZIPPER_STEP_BUCKETS: Int = 5

/**
 * Immutable pure-Kotlin state for the 6 Montessori-inspired gadgets on Toddler Busy Board.
 */
data class BusyBoardState(
    val lightOn: Boolean = true,
    val doorbellPressCount: Int = 0,
    val doorbellGlowSec: Float = 0f,
    val gearAngleDeg: Float = 0f,
    val gearAngularVelocityDegPerSec: Float = 0f,
    val springWobbleCount: Int = 0,
    val springEnergy: Float = 0f,
    val springPhase: Float = 0f,
    val zipperProgress: Float = 0f,
    val latchOpen: Boolean = false,
    val latchSlideProgress: Float = 0f,
)

private const val GEAR_ANGLE_WRAP_DEG = 3600f

fun createInitialBusyBoardState(): BusyBoardState = BusyBoardState()

fun toggleLightSwitch(state: BusyBoardState): BusyBoardState =
    state.copy(lightOn = !state.lightOn)

fun pressDoorbell(state: BusyBoardState): BusyBoardState =
    state.copy(
        doorbellPressCount = state.doorbellPressCount + 1,
        doorbellGlowSec = DOORBELL_GLOW_DURATION_SEC,
    )

fun tapSpinGears(state: BusyBoardState): BusyBoardState {
    val nextVelocity = (state.gearAngularVelocityDegPerSec + GEAR_TAP_IMPULSE_DEG_PER_SEC)
        .coerceIn(-MAX_GEAR_VELOCITY_DEG_PER_SEC, MAX_GEAR_VELOCITY_DEG_PER_SEC)
    return state.copy(gearAngularVelocityDegPerSec = nextVelocity)
}

/**
 * Rotates the interlocked gears by [deltaAngleDeg] and returns `true` when the
 * drag crosses a tooth-click boundary.
 */
fun dragSpinGears(
    state: BusyBoardState,
    deltaAngleDeg: Float,
    deltaTimeSec: Float = 1f / 60f,
): Pair<BusyBoardState, Boolean> {
    if (!deltaAngleDeg.isFinite()) return state to false
    val clampedDelta = deltaAngleDeg.coerceIn(-120f, 120f)
    val prevBucket = floor(state.gearAngleDeg / GEAR_CLICK_STEP_DEG).toInt()
    val rawNextAngle = state.gearAngleDeg + clampedDelta
    val nextBucket = floor(rawNextAngle / GEAR_CLICK_STEP_DEG).toInt()
    val wrappedAngle = wrapGearAngle(rawNextAngle)
    val dt = if (deltaTimeSec.isFinite()) deltaTimeSec.coerceIn(0.008f, 0.05f) else 1f / 60f
    val nextVelocity = (clampedDelta * 0.30f / dt)
        .coerceIn(-MAX_GEAR_VELOCITY_DEG_PER_SEC, MAX_GEAR_VELOCITY_DEG_PER_SEC)
    val updated = state.copy(
        gearAngleDeg = wrappedAngle,
        gearAngularVelocityDegPerSec = nextVelocity,
    )
    return updated to (prevBucket != nextBucket)
}

fun pressSpringButton(state: BusyBoardState): BusyBoardState =
    state.copy(
        springWobbleCount = state.springWobbleCount + 1,
        springEnergy = 1f,
        springPhase = 0f,
    )

/**
 * Slides the zipper pull clamped to `0f..1f` and returns `true` when crossing a
 * tooth-zip bucket boundary so tactile feedback ticks softly without flooding audio.
 */
fun dragZipper(
    state: BusyBoardState,
    targetProgress: Float,
): Pair<BusyBoardState, Boolean> {
    if (!targetProgress.isFinite()) return state to false
    val clamped = targetProgress.coerceIn(0f, 1f)
    val prevBucket = (state.zipperProgress * ZIPPER_STEP_BUCKETS).toInt()
    val nextBucket = (clamped * ZIPPER_STEP_BUCKETS).toInt()
    val crossed = prevBucket != nextBucket
    return state.copy(zipperProgress = clamped) to crossed
}

fun toggleZipperTapFallback(state: BusyBoardState): BusyBoardState =
    state.copy(zipperProgress = if (state.zipperProgress < 0.5f) 1f else 0f)

fun dragLatch(
    state: BusyBoardState,
    targetProgress: Float,
): BusyBoardState {
    if (!targetProgress.isFinite()) return state
    return state.copy(latchSlideProgress = targetProgress.coerceIn(0f, 1f))
}

/**
 * Snaps the sliding wooden latch open or closed across the `0.5f` midpoint on release.
 * On gesture cancellation, restores the previous settled [BusyBoardState.latchOpen] position.
 */
fun releaseLatch(
    state: BusyBoardState,
    cancelled: Boolean = false,
): Pair<BusyBoardState, Boolean> {
    if (cancelled) {
        val settled = if (state.latchOpen) 1f else 0f
        return state.copy(latchSlideProgress = settled) to false
    }
    val nextOpen = state.latchSlideProgress >= 0.5f
    val changed = nextOpen != state.latchOpen
    return state.copy(
        latchOpen = nextOpen,
        latchSlideProgress = if (nextOpen) 1f else 0f,
    ) to changed
}

fun toggleLatchTapFallback(state: BusyBoardState): BusyBoardState {
    val nextOpen = !state.latchOpen
    return state.copy(
        latchOpen = nextOpen,
        latchSlideProgress = if (nextOpen) 1f else 0f,
    )
}

/**
 * Advances gear coasting friction, doorbell chime glow, and damped spring wobble.
 * Pass [integrateGears] = `false` while the user is actively dragging the gears so
 * coasting velocity never double-advances on top of finger motion.
 */
fun stepBusyBoard(
    state: BusyBoardState,
    rawDtSec: Float,
    integrateGears: Boolean = true,
): BusyBoardState {
    if (!rawDtSec.isFinite() || rawDtSec <= 0f) return state
    val dt = rawDtSec.coerceAtMost(0.05f)
    val shouldIntegrateGears = integrateGears && abs(state.gearAngularVelocityDegPerSec) > 0.5f
    if (state.doorbellGlowSec == 0f && !shouldIntegrateGears && state.springEnergy == 0f) {
        return state
    }

    val nextGlow = (state.doorbellGlowSec - dt).coerceAtLeast(0f)

    var nextGearAngle = state.gearAngleDeg
    var nextGearVel = state.gearAngularVelocityDegPerSec
    if (shouldIntegrateGears) {
        nextGearAngle = wrapGearAngle(nextGearAngle + nextGearVel * dt)
        nextGearVel *= exp(-dt * 2.2f)
        if (abs(nextGearVel) <= 0.5f) {
            nextGearVel = 0f
        }
    }

    var nextSpringEnergy = state.springEnergy
    var nextSpringPhase = state.springPhase
    if (nextSpringEnergy > 0.01f) {
        nextSpringPhase += dt * 22f
        nextSpringEnergy *= exp(-dt * 3.1f)
        if (nextSpringEnergy <= 0.01f) {
            nextSpringEnergy = 0f
            nextSpringPhase = 0f
        }
    }

    return state.copy(
        doorbellGlowSec = nextGlow,
        gearAngleDeg = nextGearAngle,
        gearAngularVelocityDegPerSec = nextGearVel,
        springEnergy = nextSpringEnergy,
        springPhase = nextSpringPhase,
    )
}

private fun wrapGearAngle(angleDeg: Float): Float =
    ((angleDeg % GEAR_ANGLE_WRAP_DEG) + GEAR_ANGLE_WRAP_DEG) % GEAR_ANGLE_WRAP_DEG
