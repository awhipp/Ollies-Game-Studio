package com.example.gamelets.shapetrain

import kotlin.random.Random

const val SLOTS_PER_TRAIN: Int = 3

enum class TrainPhase {
    ARRIVING,
    WAITING,
    DEPARTING,
}

enum class TrainShapeSpec(val id: String, val noteIndex: Int) {
    CIRCLE("circle", 0),
    SQUARE("square", 1),
    TRIANGLE("triangle", 2),
    STAR("star", 3),
    HEART("heart", 4),
    RECTANGLE("rectangle", 5),
    OVAL("oval", 6),
    DIAMOND("diamond", 7),
}

data class CargoSlot(
    val index: Int,
    val shape: TrainShapeSpec,
    val filled: Boolean = false,
)

data class TrayBlock(
    val id: String,
    val shape: TrainShapeSpec,
    val placed: Boolean = false,
)

data class ShapeTrainState(
    val phase: TrainPhase = TrainPhase.ARRIVING,
    val trainOffsetX: Float = -1.05f,
    val slots: List<CargoSlot> = emptyList(),
    val trayBlocks: List<TrayBlock> = emptyList(),
    val selectedBlockId: String? = null,
    val trainsCompleted: Int = 0,
    val engineBounceTrigger: Int = 0,
    val wrongBounceTrigger: Int = 0,
    val lastWrongSlotIndex: Int? = null,
    val elapsedSec: Float = 0f,
) {
    val filledCount: Int
        get() = slots.count { it.filled }

    val selectedBlock: TrayBlock?
        get() = trayBlocks.firstOrNull { it.id == selectedBlockId && !it.placed }
}

data class SlotAttemptResult(
    val nextState: ShapeTrainState,
    val matched: Boolean,
    val trainCompleted: Boolean,
    val matchedShape: TrainShapeSpec? = null,
)

fun createTrainLoad(
    trainsCompleted: Int,
    random: Random = Random.Default,
    startWaiting: Boolean = false,
): ShapeTrainState {
    val chosen = TrainShapeSpec.entries.shuffled(random).take(SLOTS_PER_TRAIN)
    val slots = chosen.mapIndexed { idx, spec -> CargoSlot(index = idx, shape = spec) }
    val tray = chosen.shuffled(random).map { spec -> TrayBlock(id = spec.id, shape = spec) }
    return ShapeTrainState(
        phase = if (startWaiting) TrainPhase.WAITING else TrainPhase.ARRIVING,
        trainOffsetX = if (startWaiting) 0f else -1.05f,
        slots = slots,
        trayBlocks = tray,
        trainsCompleted = trainsCompleted,
    )
}

fun createInitialShapeTrainState(
    random: Random = Random.Default,
): ShapeTrainState = createTrainLoad(trainsCompleted = 0, random = random, startWaiting = true)

fun selectTrayBlock(
    state: ShapeTrainState,
    blockId: String,
): ShapeTrainState {
    val target = state.trayBlocks.firstOrNull { it.id == blockId && !it.placed } ?: return state
    return state.copy(selectedBlockId = target.id)
}

fun attemptPlaceBlock(
    state: ShapeTrainState,
    slotIndex: Int,
    blockId: String? = state.selectedBlockId,
): SlotAttemptResult {
    if (state.phase != TrainPhase.WAITING || blockId == null) {
        return SlotAttemptResult(state, matched = false, trainCompleted = false)
    }
    val slot = state.slots.getOrNull(slotIndex)
        ?: return SlotAttemptResult(state, matched = false, trainCompleted = false)
    val block = state.trayBlocks.firstOrNull { it.id == blockId && !it.placed }
        ?: return SlotAttemptResult(state, matched = false, trainCompleted = false)

    if (slot.filled || slot.shape != block.shape) {
        return SlotAttemptResult(
            nextState = state.copy(
                wrongBounceTrigger = state.wrongBounceTrigger + 1,
                lastWrongSlotIndex = slotIndex,
            ),
            matched = false,
            trainCompleted = false,
        )
    }

    val nextSlots = state.slots.map {
        if (it.index == slotIndex) it.copy(filled = true) else it
    }
    val nextTray = state.trayBlocks.map {
        if (it.id == block.id) it.copy(placed = true) else it
    }
    val allFilled = nextSlots.all { it.filled }
    return SlotAttemptResult(
        nextState = state.copy(
            slots = nextSlots,
            trayBlocks = nextTray,
            selectedBlockId = null,
            phase = if (allFilled) TrainPhase.DEPARTING else TrainPhase.WAITING,
            trainsCompleted = state.trainsCompleted + if (allFilled) 1 else 0,
            lastWrongSlotIndex = null,
        ),
        matched = true,
        trainCompleted = allFilled,
        matchedShape = slot.shape,
    )
}

fun tapTrainEngine(state: ShapeTrainState): ShapeTrainState =
    state.copy(engineBounceTrigger = state.engineBounceTrigger + 1)

fun tickShapeTrainState(
    state: ShapeTrainState,
    dtSec: Float,
    random: Random = Random.Default,
): ShapeTrainState {
    val safeDt = dtSec.coerceIn(0f, 0.05f)
    if (safeDt <= 0f) return state
    val nextElapsed = state.elapsedSec + safeDt
    return when (state.phase) {
        TrainPhase.ARRIVING -> {
            val nextOffset = (state.trainOffsetX + safeDt * 1.15f).coerceAtMost(0f)
            state.copy(
                trainOffsetX = nextOffset,
                phase = if (nextOffset >= 0f) TrainPhase.WAITING else TrainPhase.ARRIVING,
                elapsedSec = nextElapsed,
            )
        }
        TrainPhase.WAITING -> state.copy(elapsedSec = nextElapsed)
        TrainPhase.DEPARTING -> {
            val nextOffset = state.trainOffsetX + safeDt * 1.05f
            if (nextOffset >= 1.20f) {
                createTrainLoad(trainsCompleted = state.trainsCompleted, random = random)
                    .copy(
                        engineBounceTrigger = state.engineBounceTrigger,
                        elapsedSec = nextElapsed,
                    )
            } else {
                state.copy(trainOffsetX = nextOffset, elapsedSec = nextElapsed)
            }
        }
    }
}
