package com.example.gamelets.feedfriend

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Seven bright, toddler-friendly snacks for Feed the Hungry Friend.
 * Zero "wrong" foods or fail states.
 */
enum class SnackKind(
    val id: String,
) {
    APPLE("apple"),
    BANANA("banana"),
    CARROT("carrot"),
    BROCCOLI("broccoli"),
    WATERMELON("watermelon"),
    COOKIE("cookie"),
    STRAWBERRY("strawberry"),
}

enum class FriendMood {
    IDLE,
    ANTICIPATING,
    CHOMPING,
    HAPPY,
}

data class FlyingSnack(
    val snack: SnackKind,
    val startNormX: Float,
    val startNormY: Float,
    val progress: Float = 0f,
)

/**
 * Shared Dino geometry calculated from stage size and bottom tray reservation
 * so artwork, dashed magnetic ring, hit testing, and mouth target align exactly
 * across tablet resolutions and aspect ratios.
 */
data class DinoMetrics(
    val centerX: Float,
    val mouthY: Float,
    val unit: Float,
    val snapRadiusPx: Float,
    val anticipateRadiusPx: Float,
)

const val MOUTH_CENTER_NORM_X: Float = 0.50f
const val MOUTH_CENTER_NORM_Y: Float = 0.41f
const val MOUTH_SNAP_RADIUS_NORM: Float = 0.21f
const val ANTICIPATE_RADIUS_NORM: Float = 0.48f

const val FLY_DURATION_SEC: Float = 0.26f
const val CHOMP_DURATION_SEC: Float = 0.72f
const val HAPPY_DURATION_SEC: Float = 0.65f
const val BELLY_BOUNCE_DURATION_SEC: Float = 0.46f

fun computeDinoMetrics(
    stageWidthPx: Float,
    stageHeightPx: Float,
    bottomReservedPx: Float,
): DinoMetrics {
    val availableHeight = (stageHeightPx - bottomReservedPx).coerceAtLeast(1f)
    val unit = minOf(availableHeight * 0.30f, stageWidthPx * 0.22f).coerceAtLeast(18f)
    val centerX = stageWidthPx * MOUTH_CENTER_NORM_X
    val mouthY = (availableHeight * 0.47f).coerceAtLeast(unit * 1.15f)
    return DinoMetrics(
        centerX = centerX,
        mouthY = mouthY,
        unit = unit,
        snapRadiusPx = unit * 0.64f,
        anticipateRadiusPx = unit * 1.65f,
    )
}

data class FeedFriendState(
    val mood: FriendMood = FriendMood.IDLE,
    val moodTimerSec: Float = 0f,
    val mouthOpenFraction: Float = 0f,
    val chewPhase: Float = 0f,
    val bellyBounceSec: Float = 0f,
    val gazeTargetX: Float = 0f,
    val gazeTargetY: Float = 0.25f,
    val draggedSnack: SnackKind? = null,
    val dragOwnerPointerId: Long? = null,
    val dragNormX: Float = 0.5f,
    val dragNormY: Float = 0.85f,
    val flyingSnack: FlyingSnack? = null,
    val snacksFedCount: Int = 0,
    val lastFedSnack: SnackKind? = null,
    val sparkleTrigger: Int = 0,
)

data class DragReleaseResult(
    val state: FeedFriendState,
    val fedSnack: SnackKind?,
)

data class TapFeedResult(
    val state: FeedFriendState,
    val immediatelyFedSnack: SnackKind?,
)

data class FeedStepResult(
    val state: FeedFriendState,
    val landedSnack: SnackKind?,
    val enteredHappy: Boolean,
)

fun createInitialFeedFriendState(): FeedFriendState = FeedFriendState()

fun isInsideMouthSnapZone(
    normX: Float,
    normY: Float,
    mouthX: Float = MOUTH_CENTER_NORM_X,
    mouthY: Float = MOUTH_CENTER_NORM_Y,
    snapRadius: Float = MOUTH_SNAP_RADIUS_NORM,
): Boolean {
    if (snapRadius <= 0f) return false
    return hypot(normX - mouthX, normY - mouthY) <= snapRadius
}

/**
 * Aspect-true circular pixel hit test matching the dashed magnetic ring drawn around Dino's mouth.
 */
fun isInsideMouthSnapCircle(
    normX: Float,
    normY: Float,
    stageWidthPx: Float,
    stageHeightPx: Float,
    metrics: DinoMetrics,
): Boolean {
    if (stageWidthPx <= 0f || stageHeightPx <= 0f || metrics.snapRadiusPx <= 0f) return false
    val dx = normX * stageWidthPx - metrics.centerX
    val dy = normY * stageHeightPx - metrics.mouthY
    return hypot(dx, dy) <= metrics.snapRadiusPx
}

/**
 * Returns a smooth 0..1 mouth-open target ramping wide as a snack gets closer.
 */
fun computeAnticipationMouthOpen(
    normX: Float,
    normY: Float,
    mouthX: Float = MOUTH_CENTER_NORM_X,
    mouthY: Float = MOUTH_CENTER_NORM_Y,
    anticipateRadius: Float = ANTICIPATE_RADIUS_NORM,
): Float {
    if (anticipateRadius <= 0f) return 0.28f
    val dist = hypot(normX - mouthX, normY - mouthY)
    if (dist >= anticipateRadius) return 0.28f
    val closeness = (1f - (dist / anticipateRadius).coerceIn(0f, 1f))
    return (0.28f + 0.72f * closeness).coerceIn(0f, 1f)
}

fun computeAnticipationMouthOpenPx(
    normX: Float,
    normY: Float,
    stageWidthPx: Float,
    stageHeightPx: Float,
    metrics: DinoMetrics,
): Float {
    if (stageWidthPx <= 0f || stageHeightPx <= 0f || metrics.anticipateRadiusPx <= 0f) return 0.28f
    val dist = hypot(normX * stageWidthPx - metrics.centerX, normY * stageHeightPx - metrics.mouthY)
    if (dist >= metrics.anticipateRadiusPx) return 0.28f
    val closeness = (1f - (dist / metrics.anticipateRadiusPx).coerceIn(0f, 1f))
    return (0.28f + 0.72f * closeness).coerceIn(0f, 1f)
}

private fun computeGaze(normX: Float, normY: Float, mouthNormY: Float = MOUTH_CENTER_NORM_Y): Pair<Float, Float> {
    val dx = ((normX - MOUTH_CENTER_NORM_X) * 2.2f).coerceIn(-1f, 1f)
    val dy = ((normY - (mouthNormY - 0.14f)) * 2.0f).coerceIn(-1f, 1f)
    return dx to dy
}

private fun beginChomp(
    state: FeedFriendState,
    snack: SnackKind,
    clearDrag: Boolean,
): FeedFriendState = state.copy(
    mood = FriendMood.CHOMPING,
    moodTimerSec = CHOMP_DURATION_SEC,
    mouthOpenFraction = 0.85f,
    chewPhase = 0f,
    bellyBounceSec = BELLY_BOUNCE_DURATION_SEC,
    gazeTargetX = if (clearDrag || state.draggedSnack == null) 0f else state.gazeTargetX,
    gazeTargetY = if (clearDrag || state.draggedSnack == null) 0.35f else state.gazeTargetY,
    draggedSnack = if (clearDrag) null else state.draggedSnack,
    dragOwnerPointerId = if (clearDrag) null else state.dragOwnerPointerId,
    flyingSnack = null,
    snacksFedCount = state.snacksFedCount + 1,
    lastFedSnack = snack,
)

fun startDraggingSnack(
    state: FeedFriendState,
    snack: SnackKind,
    normX: Float,
    normY: Float,
    pointerId: Long = 0L,
): FeedFriendState {
    // Ignore secondary finger drags while another pointer owns the active drag
    if (state.draggedSnack != null && state.dragOwnerPointerId != pointerId) return state
    val cx = normX.coerceIn(0f, 1f)
    val cy = normY.coerceIn(0f, 1f)
    val (gx, gy) = computeGaze(cx, cy)
    val nextMood = if (state.mood == FriendMood.CHOMPING || state.mood == FriendMood.HAPPY) {
        state.mood
    } else {
        FriendMood.ANTICIPATING
    }
    val nextOpen = if (nextMood == FriendMood.ANTICIPATING) {
        computeAnticipationMouthOpen(cx, cy)
    } else {
        state.mouthOpenFraction
    }
    return state.copy(
        mood = nextMood,
        mouthOpenFraction = nextOpen,
        gazeTargetX = gx,
        gazeTargetY = gy,
        draggedSnack = snack,
        dragOwnerPointerId = pointerId,
        dragNormX = cx,
        dragNormY = cy,
    )
}

fun updateDragPosition(
    state: FeedFriendState,
    normX: Float,
    normY: Float,
    pointerId: Long = 0L,
    mouthNormY: Float = MOUTH_CENTER_NORM_Y,
    mouthOpenOverride: Float? = null,
): FeedFriendState {
    if (state.draggedSnack == null || state.dragOwnerPointerId != pointerId) return state
    val cx = normX.coerceIn(0f, 1f)
    val cy = normY.coerceIn(0f, 1f)
    val (gx, gy) = computeGaze(cx, cy, mouthNormY)
    val anticipating = state.mood != FriendMood.CHOMPING && state.mood != FriendMood.HAPPY
    return state.copy(
        mood = if (anticipating) FriendMood.ANTICIPATING else state.mood,
        mouthOpenFraction = if (anticipating) {
            mouthOpenOverride ?: computeAnticipationMouthOpen(cx, cy, mouthY = mouthNormY)
        } else {
            state.mouthOpenFraction
        },
        gazeTargetX = gx,
        gazeTargetY = gy,
        dragNormX = cx,
        dragNormY = cy,
    )
}

fun releaseDraggedSnack(
    state: FeedFriendState,
    pointerId: Long = 0L,
    cancelled: Boolean = false,
    isInsideSnap: Boolean = isInsideMouthSnapZone(state.dragNormX, state.dragNormY),
): DragReleaseResult {
    val snack = state.draggedSnack ?: return DragReleaseResult(state, null)
    if (state.dragOwnerPointerId != pointerId) return DragReleaseResult(state, null)

    return if (!cancelled && isInsideSnap) {
        DragReleaseResult(
            state = beginChomp(state, snack, clearDrag = true),
            fedSnack = snack,
        )
    } else {
        val hasFlying = state.flyingSnack != null
        val nextMood = when {
            state.mood == FriendMood.CHOMPING || state.mood == FriendMood.HAPPY -> state.mood
            hasFlying -> FriendMood.ANTICIPATING
            else -> FriendMood.IDLE
        }
        val nextOpen = when (nextMood) {
            FriendMood.IDLE -> 0f
            else -> state.mouthOpenFraction
        }
        DragReleaseResult(
            state = state.copy(
                mood = nextMood,
                mouthOpenFraction = nextOpen,
                draggedSnack = null,
                dragOwnerPointerId = null,
                gazeTargetX = 0f,
                gazeTargetY = 0.25f,
            ),
            fedSnack = null,
        )
    }
}

/**
 * Launches a tapped snack along an arc straight into the friend's mouth without
 * disturbing any active finger drag. Under rapid tapping, any previously flying
 * snack lands immediately so zero taps are ever dropped or deadlocked.
 */
fun tapToFeedSnack(
    state: FeedFriendState,
    snack: SnackKind,
    startNormX: Float,
    startNormY: Float,
): TapFeedResult {
    val prevFlying = state.flyingSnack?.snack
    val base = if (prevFlying != null) {
        state.copy(
            snacksFedCount = state.snacksFedCount + 1,
            lastFedSnack = prevFlying,
            bellyBounceSec = BELLY_BOUNCE_DURATION_SEC,
        )
    } else {
        state
    }
    val sx = startNormX.coerceIn(0f, 1f)
    val sy = startNormY.coerceIn(0f, 1f)
    val (gx, gy) = computeGaze(sx, sy)
    val keepMood = base.mood == FriendMood.CHOMPING || base.mood == FriendMood.HAPPY
    val nextState = base.copy(
        mood = if (keepMood) base.mood else FriendMood.ANTICIPATING,
        mouthOpenFraction = if (keepMood) base.mouthOpenFraction else 0.85f,
        gazeTargetX = if (base.draggedSnack == null) gx else base.gazeTargetX,
        gazeTargetY = if (base.draggedSnack == null) gy else base.gazeTargetY,
        flyingSnack = FlyingSnack(
            snack = snack,
            startNormX = sx,
            startNormY = sy,
            progress = 0f,
        ),
    )
    return TapFeedResult(state = nextState, immediatelyFedSnack = prevFlying)
}

/**
 * Advances flying snacks, jaw chomp cycles, belly bounce decay, and happy sparkles.
 * Preserves any active dragged snack when a flying snack lands.
 */
fun stepFeedFriend(
    state: FeedFriendState,
    rawDtSec: Float,
    mouthNormY: Float = MOUTH_CENTER_NORM_Y,
): FeedStepResult {
    val dtSec = rawDtSec.coerceIn(0f, 0.05f)
    if (dtSec == 0f) return FeedStepResult(state, null, false)

    var current = state
    var landedSnack: SnackKind? = null
    var enteredHappy = false

    if (current.bellyBounceSec > 0f) {
        current = current.copy(bellyBounceSec = (current.bellyBounceSec - dtSec).coerceAtLeast(0f))
    }

    val flying = current.flyingSnack
    if (flying != null) {
        val nextProgress = flying.progress + dtSec / FLY_DURATION_SEC
        val clamped = nextProgress.coerceIn(0f, 1f)
        val curX = flying.startNormX + (MOUTH_CENTER_NORM_X - flying.startNormX) * clamped
        val linearY = flying.startNormY + (mouthNormY - flying.startNormY) * clamped
        val curY = linearY - 0.14f * sin(clamped * PI.toFloat())
        if (nextProgress >= 1f) {
            landedSnack = flying.snack
            current = beginChomp(current, flying.snack, clearDrag = false)
        } else {
            val isDragging = current.draggedSnack != null
            val (gx, gy) = computeGaze(curX, curY, mouthNormY)
            val nextMood = if (current.mood == FriendMood.CHOMPING || current.mood == FriendMood.HAPPY) {
                current.mood
            } else {
                FriendMood.ANTICIPATING
            }
            val nextOpen = if (!isDragging && nextMood == FriendMood.ANTICIPATING) {
                computeAnticipationMouthOpen(curX, curY, mouthY = mouthNormY).coerceAtLeast(0.7f)
            } else {
                current.mouthOpenFraction
            }
            current = current.copy(
                mood = nextMood,
                flyingSnack = flying.copy(progress = nextProgress),
                gazeTargetX = if (!isDragging) gx else current.gazeTargetX,
                gazeTargetY = if (!isDragging) gy else current.gazeTargetY,
                mouthOpenFraction = nextOpen,
            )
        }
    }

    when (current.mood) {
        FriendMood.CHOMPING -> {
            val remaining = (current.moodTimerSec - dtSec).coerceAtLeast(0f)
            val nextPhase = current.chewPhase + dtSec * 14f
            if (remaining <= 0f) {
                enteredHappy = true
                current = current.copy(
                    mood = FriendMood.HAPPY,
                    moodTimerSec = HAPPY_DURATION_SEC,
                    mouthOpenFraction = 0.2f,
                    chewPhase = nextPhase,
                    sparkleTrigger = current.sparkleTrigger + 1,
                )
            } else {
                val chewOpen = 0.15f + 0.72f * abs(sin(nextPhase))
                current = current.copy(
                    moodTimerSec = remaining,
                    chewPhase = nextPhase,
                    mouthOpenFraction = chewOpen,
                )
            }
        }
        FriendMood.HAPPY -> {
            val remaining = (current.moodTimerSec - dtSec).coerceAtLeast(0f)
            if (remaining <= 0f) {
                val dragging = current.draggedSnack != null
                val hasFlying = current.flyingSnack != null
                current = current.copy(
                    mood = if (dragging || hasFlying) FriendMood.ANTICIPATING else FriendMood.IDLE,
                    moodTimerSec = 0f,
                    mouthOpenFraction = when {
                        dragging -> computeAnticipationMouthOpen(current.dragNormX, current.dragNormY, mouthY = mouthNormY)
                        hasFlying -> 0.75f
                        else -> 0f
                    },
                    gazeTargetX = if (dragging) computeGaze(current.dragNormX, current.dragNormY, mouthNormY).first else 0f,
                    gazeTargetY = if (dragging) computeGaze(current.dragNormX, current.dragNormY, mouthNormY).second else 0.25f,
                )
            } else {
                current = current.copy(moodTimerSec = remaining)
            }
        }
        FriendMood.ANTICIPATING, FriendMood.IDLE -> Unit
    }

    return FeedStepResult(
        state = current,
        landedSnack = landedSnack,
        enteredHappy = enteredHappy,
    )
}
