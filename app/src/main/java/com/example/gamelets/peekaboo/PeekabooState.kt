package com.example.gamelets.peekaboo

import kotlin.random.Random

/**
 * Distinct storybook hiding spot illustrations arranged in the 3x2 landscape grid.
 */
enum class HidingSpotStyle {
    BARN,
    BUSH,
    CLOUD,
    GIFT,
    COTTAGE,
    TENT,
}

data class PeekabooDoorState(
    val slotIndex: Int,
    val style: HidingSpotStyle,
    val animalId: String,
    val isRevealed: Boolean = false,
    val bounceTrigger: Int = 0,
)

data class PeekabooBoardState(
    val doors: List<PeekabooDoorState>,
    val round: Int = 0,
) {
    val allRevealed: Boolean
        get() = doors.isNotEmpty() && doors.all { it.isRevealed }

    val revealedCount: Int
        get() = doors.count { it.isRevealed }
}

data class DoorTapResult(
    val nextState: PeekabooBoardState,
    val animalId: String,
    val wasNewlyRevealed: Boolean,
)

const val PEEKABOO_DOOR_COUNT: Int = 6

/**
 * Builds an initial closed board of 6 distinct storybook doors concealing 6
 * distinct animals shuffled from [animalPool].
 */
fun createInitialPeekabooState(
    animalPool: List<String>,
    random: Random = Random.Default,
): PeekabooBoardState {
    val styles = HidingSpotStyle.entries.take(PEEKABOO_DOOR_COUNT)
    val chosenAnimals = animalPool.shuffled(random).take(styles.size)
    val doors = styles.zip(chosenAnimals).mapIndexed { index, (style, animalId) ->
        PeekabooDoorState(
            slotIndex = index,
            style = style,
            animalId = animalId,
            isRevealed = false,
            bounceTrigger = 0,
        )
    }
    return PeekabooBoardState(doors = doors, round = 0)
}

/**
 * Taps door at [slotIndex]. Closed doors swing open and mark
 * [DoorTapResult.wasNewlyRevealed] as true; open doors replay a happy bounce.
 */
fun tapDoor(
    state: PeekabooBoardState,
    slotIndex: Int,
): DoorTapResult {
    val target = state.doors.getOrNull(slotIndex)
        ?: return DoorTapResult(nextState = state, animalId = "", wasNewlyRevealed = false)
    val newlyRevealed = !target.isRevealed
    val updatedDoors = state.doors.map { door ->
        if (door.slotIndex == slotIndex) {
            door.copy(
                isRevealed = true,
                bounceTrigger = door.bounceTrigger + 1,
            )
        } else {
            door
        }
    }
    return DoorTapResult(
        nextState = state.copy(doors = updatedDoors),
        animalId = target.animalId,
        wasNewlyRevealed = newlyRevealed,
    )
}

/**
 * Closes all doors and reshuffles a fresh set of distinct animals from
 * [animalPool], avoiding repeating the exact previous round layout.
 */
fun hideAgain(
    state: PeekabooBoardState,
    animalPool: List<String>,
    random: Random = Random.Default,
): PeekabooBoardState {
    val styles = HidingSpotStyle.entries.take(PEEKABOO_DOOR_COUNT)
    val previousAssignment = state.doors.map { it.animalId }
    var nextAssignment = animalPool.shuffled(random).take(styles.size)
    if (animalPool.size > 1 && nextAssignment.size > 1) {
        var attempts = 0
        while (nextAssignment == previousAssignment && attempts < 10) {
            nextAssignment = animalPool.shuffled(random).take(styles.size)
            attempts++
        }
        if (nextAssignment == previousAssignment) {
            nextAssignment = nextAssignment.drop(1) + nextAssignment.first()
        }
    }
    val nextDoors = styles.zip(nextAssignment).mapIndexed { index, (style, animalId) ->
        PeekabooDoorState(
            slotIndex = index,
            style = style,
            animalId = animalId,
            isRevealed = false,
            bounceTrigger = 0,
        )
    }
    return PeekabooBoardState(doors = nextDoors, round = state.round + 1)
}
