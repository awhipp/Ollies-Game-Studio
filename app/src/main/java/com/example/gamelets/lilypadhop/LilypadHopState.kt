package com.example.gamelets.lilypadhop

import kotlin.math.PI
import kotlin.math.sin

const val POND_RESET_DELAY_SEC: Float = 1.15f
const val MAX_WATER_RIPPLES: Int = 10

enum class PondSceneryId(val id: String) {
    DUCK("duck"),
    DRAGONFLY("dragonfly"),
    CATTAILS("cattails"),
    CLOUD("cloud"),
}

data class LilypadNode(
    val index: Int,
    val xNorm: Float,
    val yNorm: Float,
    val radiusFrac: Float,
    val notchAngleDeg: Float,
    val hasLotus: Boolean = false,
)

data class WaterRipple(
    val id: Long,
    val xNorm: Float,
    val yNorm: Float,
    val progress: Float,
)

data class LilypadHopState(
    val layoutIndex: Int = 0,
    val pads: List<LilypadNode> = LilypadLayouts.first(),
    val currentPadIndex: Int = 0,
    val frogFromPadIndex: Int = 0,
    val frogHopProgress: Float = 1f,
    val isResetting: Boolean = false,
    val resetTimerSec: Float = 0f,
    val hopsCompleted: Int = 0,
    val pondsCompleted: Int = 0,
    val ripples: List<WaterRipple> = emptyList(),
    val sceneryBounces: Map<PondSceneryId, Int> = emptyMap(),
    val nextRippleId: Long = 1L,
    val elapsedSec: Float = 0f,
) {
    val nextPadIndex: Int?
        get() = if (isResetting || currentPadIndex >= pads.lastIndex) null else currentPadIndex + 1

    val isFrogHopping: Boolean
        get() = frogHopProgress < 1f

    fun sceneryBounceCount(id: PondSceneryId): Int = sceneryBounces[id] ?: 0

    fun frogPositionNorm(): Pair<Float, Float> {
        val fromPad = pads.getOrElse(frogFromPadIndex) { pads.first() }
        val toPad = pads.getOrElse(currentPadIndex) { pads.last() }
        val t = frogHopProgress.coerceIn(0f, 1f)
        val eased = 1f - (1f - t) * (1f - t)
        val arcLift = if (frogFromPadIndex == currentPadIndex) 0f else sin(t * PI.toFloat()) * 0.13f
        val x = fromPad.xNorm + (toPad.xNorm - fromPad.xNorm) * eased
        val y = (fromPad.yNorm + (toPad.yNorm - fromPad.yNorm) * eased) - arcLift
        return x to y
    }
}

data class LilypadTapResult(
    val nextState: LilypadHopState,
    val didAdvance: Boolean,
    val reachedLotus: Boolean,
    val noteIndex: Int,
)

val LilypadLayouts: List<List<LilypadNode>> = listOf(
    listOf(
        LilypadNode(0, xNorm = 0.14f, yNorm = 0.66f, radiusFrac = 0.088f, notchAngleDeg = 22f),
        LilypadNode(1, xNorm = 0.28f, yNorm = 0.44f, radiusFrac = 0.084f, notchAngleDeg = -34f),
        LilypadNode(2, xNorm = 0.43f, yNorm = 0.64f, radiusFrac = 0.086f, notchAngleDeg = 140f),
        LilypadNode(3, xNorm = 0.58f, yNorm = 0.39f, radiusFrac = 0.084f, notchAngleDeg = -120f),
        LilypadNode(4, xNorm = 0.72f, yNorm = 0.60f, radiusFrac = 0.086f, notchAngleDeg = 48f),
        LilypadNode(5, xNorm = 0.86f, yNorm = 0.44f, radiusFrac = 0.098f, notchAngleDeg = 190f, hasLotus = true),
    ),
    listOf(
        LilypadNode(0, xNorm = 0.15f, yNorm = 0.44f, radiusFrac = 0.088f, notchAngleDeg = -20f),
        LilypadNode(1, xNorm = 0.29f, yNorm = 0.66f, radiusFrac = 0.085f, notchAngleDeg = 60f),
        LilypadNode(2, xNorm = 0.44f, yNorm = 0.46f, radiusFrac = 0.085f, notchAngleDeg = -140f),
        LilypadNode(3, xNorm = 0.59f, yNorm = 0.66f, radiusFrac = 0.085f, notchAngleDeg = 15f),
        LilypadNode(4, xNorm = 0.73f, yNorm = 0.41f, radiusFrac = 0.084f, notchAngleDeg = 110f),
        LilypadNode(5, xNorm = 0.86f, yNorm = 0.60f, radiusFrac = 0.098f, notchAngleDeg = -60f, hasLotus = true),
    ),
    listOf(
        LilypadNode(0, xNorm = 0.14f, yNorm = 0.55f, radiusFrac = 0.088f, notchAngleDeg = 35f),
        LilypadNode(1, xNorm = 0.27f, yNorm = 0.37f, radiusFrac = 0.084f, notchAngleDeg = -55f),
        LilypadNode(2, xNorm = 0.41f, yNorm = 0.36f, radiusFrac = 0.084f, notchAngleDeg = 120f),
        LilypadNode(3, xNorm = 0.55f, yNorm = 0.58f, radiusFrac = 0.086f, notchAngleDeg = -15f),
        LilypadNode(4, xNorm = 0.71f, yNorm = 0.67f, radiusFrac = 0.084f, notchAngleDeg = 165f),
        LilypadNode(5, xNorm = 0.86f, yNorm = 0.46f, radiusFrac = 0.098f, notchAngleDeg = 75f, hasLotus = true),
    ),
)

fun createInitialLilypadHopState(layoutIndex: Int = 0): LilypadHopState {
    val safeLayout = Math.floorMod(layoutIndex, LilypadLayouts.size)
    return LilypadHopState(
        layoutIndex = safeLayout,
        pads = LilypadLayouts[safeLayout],
    )
}

fun tapLilypad(
    state: LilypadHopState,
    padIndex: Int,
): LilypadTapResult {
    val pad = state.pads.getOrNull(padIndex) ?: return LilypadTapResult(state, false, false, 0)
    val ripple = WaterRipple(
        id = state.nextRippleId,
        xNorm = pad.xNorm,
        yNorm = pad.yNorm,
        progress = 0f,
    )
    val nextRipples = (state.ripples + ripple).takeLast(MAX_WATER_RIPPLES)
    val isNext = state.nextPadIndex == padIndex

    if (!isNext) {
        return LilypadTapResult(
            nextState = state.copy(
                ripples = nextRipples,
                nextRippleId = state.nextRippleId + 1L,
            ),
            didAdvance = false,
            reachedLotus = false,
            noteIndex = padIndex % 10,
        )
    }

    val reachedLotus = padIndex == state.pads.lastIndex
    return LilypadTapResult(
        nextState = state.copy(
            currentPadIndex = padIndex,
            frogFromPadIndex = state.currentPadIndex,
            frogHopProgress = 0f,
            isResetting = reachedLotus,
            resetTimerSec = if (reachedLotus) POND_RESET_DELAY_SEC else 0f,
            hopsCompleted = state.hopsCompleted + 1,
            pondsCompleted = state.pondsCompleted + if (reachedLotus) 1 else 0,
            ripples = nextRipples,
            nextRippleId = state.nextRippleId + 1L,
        ),
        didAdvance = true,
        reachedLotus = reachedLotus,
        noteIndex = padIndex % 10,
    )
}

fun tapPondScenery(
    state: LilypadHopState,
    sceneryId: PondSceneryId,
): LilypadHopState = state.copy(
    sceneryBounces = state.sceneryBounces + (sceneryId to (state.sceneryBounceCount(sceneryId) + 1)),
)

fun tickLilypadHopState(
    state: LilypadHopState,
    dtSec: Float,
): LilypadHopState {
    val safeDt = dtSec.coerceIn(0f, 0.05f)
    if (safeDt <= 0f) return state

    val nextHop = if (state.frogHopProgress < 1f) {
        (state.frogHopProgress + safeDt * 2.4f).coerceAtMost(1f)
    } else {
        1f
    }

    val nextRipples = state.ripples.mapNotNull { ripple ->
        val p = ripple.progress + safeDt * 0.9f
        if (p >= 1f) null else ripple.copy(progress = p)
    }

    if (state.isResetting) {
        val nextReset = state.resetTimerSec - safeDt
        if (nextReset <= 0f) {
            val nextLayout = (state.layoutIndex + 1) % LilypadLayouts.size
            return LilypadHopState(
                layoutIndex = nextLayout,
                pads = LilypadLayouts[nextLayout],
                hopsCompleted = state.hopsCompleted,
                pondsCompleted = state.pondsCompleted,
                ripples = nextRipples,
                sceneryBounces = state.sceneryBounces,
                nextRippleId = state.nextRippleId,
                elapsedSec = state.elapsedSec + safeDt,
            )
        }
        return state.copy(
            frogHopProgress = nextHop,
            resetTimerSec = nextReset,
            ripples = nextRipples,
            elapsedSec = state.elapsedSec + safeDt,
        )
    }

    return state.copy(
        frogHopProgress = nextHop,
        ripples = nextRipples,
        elapsedSec = state.elapsedSec + safeDt,
    )
}
