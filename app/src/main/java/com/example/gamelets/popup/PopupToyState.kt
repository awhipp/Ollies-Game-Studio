package com.example.gamelets.popup

import kotlin.math.PI
import kotlin.math.abs
import kotlin.random.Random

const val POPUP_STEPS_TO_OPEN: Int = 6
const val POPUP_RESOLVE_NOTE_INDEX: Int = 5
const val DEFAULT_CRANK_STEP_RADIANS: Float = 2.0f // ~115° per wind-up turn

/**
 * Playful ascending C-major pentatonic buildup (C5, D5, E5, G5, A5) played
 * across turns 1..5 before turn 6 flips the lid with resolve note C6 (index 5).
 */
val PopupMelodyNotes: List<Int> = listOf(0, 1, 2, 3, 4)

val AnimalPopupFriendIds: Set<String> = setOf(
    "dog",
    "cat",
    "cow",
    "duck",
    "lion",
    "elephant",
    "frog",
    "monkey",
)

val DefaultPopupFriendIds: List<String> = listOf(
    "dog",
    "cat",
    "cow",
    "duck",
    "lion",
    "elephant",
    "frog",
    "monkey",
    "dino",
    "star",
    "rainbow_owl",
)

fun isAnimalPopupFriend(friendId: String): Boolean = friendId in AnimalPopupFriendIds

data class PopupToyState(
    val turnCount: Int,
    val isPopped: Boolean,
    val currentFriendId: String,
    val remainingQueue: List<String>,
    val wobbleTrigger: Int = 0,
    val bounceTrigger: Int = 0,
    val sparkleTrigger: Int = 0,
    val round: Int = 0,
) {
    val stepsRemaining: Int
        get() = (POPUP_STEPS_TO_OPEN - turnCount).coerceAtLeast(0)

    val buildupFraction: Float
        get() = (turnCount.toFloat() / POPUP_STEPS_TO_OPEN.toFloat()).coerceIn(0f, 1f)
}

data class CrankStepResult(
    val nextState: PopupToyState,
    val didPop: Boolean,
    val noteIndex: Int,
    val friendId: String,
)

/**
 * Builds an initial closed Pop-Up box backed by a shuffled non-repeating queue
 * of surprise friends drawn from [friendPool].
 */
fun createInitialPopupToyState(
    friendPool: List<String> = DefaultPopupFriendIds,
    random: Random = Random.Default,
): PopupToyState {
    val pool = friendPool.ifEmpty { DefaultPopupFriendIds }
    val shuffled = pool.shuffled(random)
    return PopupToyState(
        turnCount = 0,
        isPopped = false,
        currentFriendId = shuffled.first(),
        remainingQueue = shuffled.drop(1),
        round = 0,
    )
}

/**
 * Advances the wind-up handle by one turn. Turns 1..5 emit buildup notes and
 * escalate box wobble; turn 6 pops the lid open and reveals the surprise friend.
 * If already popped, gently bounces the visible friend instead of resetting.
 */
fun crankStep(state: PopupToyState): CrankStepResult {
    if (state.isPopped) {
        val bounced = state.copy(bounceTrigger = state.bounceTrigger + 1)
        return CrankStepResult(
            nextState = bounced,
            didPop = false,
            noteIndex = POPUP_RESOLVE_NOTE_INDEX,
            friendId = bounced.currentFriendId,
        )
    }

    val nextTurn = state.turnCount + 1
    return if (nextTurn >= POPUP_STEPS_TO_OPEN) {
        val popped = state.copy(
            turnCount = POPUP_STEPS_TO_OPEN,
            isPopped = true,
            wobbleTrigger = state.wobbleTrigger + 1,
            bounceTrigger = state.bounceTrigger + 1,
            sparkleTrigger = state.sparkleTrigger + 1,
        )
        CrankStepResult(
            nextState = popped,
            didPop = true,
            noteIndex = POPUP_RESOLVE_NOTE_INDEX,
            friendId = popped.currentFriendId,
        )
    } else {
        val noteIndex = PopupMelodyNotes[(nextTurn - 1).coerceIn(0, PopupMelodyNotes.lastIndex)]
        val wound = state.copy(
            turnCount = nextTurn,
            wobbleTrigger = state.wobbleTrigger + 1,
        )
        CrankStepResult(
            nextState = wound,
            didPop = false,
            noteIndex = noteIndex,
            friendId = wound.currentFriendId,
        )
    }
}

/**
 * Bounces the popped friend happily without hiding or resetting the box.
 */
fun tapPoppedFriend(state: PopupToyState): PopupToyState =
    if (state.isPopped) {
        state.copy(bounceTrigger = state.bounceTrigger + 1)
    } else {
        state
    }

/**
 * Closes the box lid back to turn 0 and selects the next friend from the
 * shuffle bag, reshuffling when exhausted without immediately repeating.
 */
fun tuckBackIn(
    state: PopupToyState,
    friendPool: List<String> = DefaultPopupFriendIds,
    random: Random = Random.Default,
): PopupToyState {
    val pool = friendPool.ifEmpty { DefaultPopupFriendIds }
    val queue = if (state.remainingQueue.isNotEmpty()) {
        state.remainingQueue
    } else {
        reshuffleAvoiding(pool, state.currentFriendId, random)
    }
    val nextFriend = queue.first()
    val nextQueue = queue.drop(1)
    return PopupToyState(
        turnCount = 0,
        isPopped = false,
        currentFriendId = nextFriend,
        remainingQueue = nextQueue,
        wobbleTrigger = 0,
        bounceTrigger = 0,
        sparkleTrigger = 0,
        round = state.round + 1,
    )
}

private fun reshuffleAvoiding(
    pool: List<String>,
    previousFriendId: String,
    random: Random,
): List<String> {
    var shuffled = pool.shuffled(random)
    if (shuffled.size > 1 && shuffled.first() == previousFriendId) {
        val swapIndex = shuffled.indexOfFirst { it != previousFriendId }
        if (swapIndex > 0) {
            shuffled = shuffled.toMutableList().apply {
                val first = this[0]
                this[0] = this[swapIndex]
                this[swapIndex] = first
            }
        }
    }
    return shuffled
}

/**
 * Tracks circular pointer movement around the crank pivot, handling -pi..+pi
 * wraparound and accepting either clockwise or counter-clockwise spinning so
 * toddlers never get stuck turning the "wrong" way.
 */
class DragCrankTracker(
    private val stepRadians: Float = DEFAULT_CRANK_STEP_RADIANS,
) {
    private var lastAngleRad: Float? = null
    private var accumulatedRad: Float = 0f

    fun onDown(angleRad: Float) {
        lastAngleRad = angleRad
        accumulatedRad = 0f
    }

    /**
     * Updates the tracker with the current pointer angle and returns how many
     * full crank steps were crossed since the last update.
     */
    fun onMove(angleRad: Float): Int {
        val prev = lastAngleRad ?: run {
            lastAngleRad = angleRad
            return 0
        }
        lastAngleRad = angleRad
        var delta = angleRad - prev
        while (delta > PI) delta -= (2.0 * PI).toFloat()
        while (delta < -PI) delta += (2.0 * PI).toFloat()

        accumulatedRad += abs(delta)
        val steps = (accumulatedRad / stepRadians).toInt()
        if (steps > 0) {
            accumulatedRad -= steps * stepRadians
        }
        return steps
    }

    fun onUp() {
        lastAngleRad = null
        accumulatedRad = 0f
    }
}
