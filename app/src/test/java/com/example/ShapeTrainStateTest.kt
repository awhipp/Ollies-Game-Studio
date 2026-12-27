package com.example

import com.example.gamelets.shapetrain.TrainPhase
import com.example.gamelets.shapetrain.attemptPlaceBlock
import com.example.gamelets.shapetrain.createInitialShapeTrainState
import com.example.gamelets.shapetrain.selectTrayBlock
import com.example.gamelets.shapetrain.tickShapeTrainState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ShapeTrainStateTest {

    @Test
    fun mismatch_bouncesWithoutPenaltyAndMatchCompletesTrain() {
        var state = createInitialShapeTrainState(Random(42))
        assertEquals(TrainPhase.WAITING, state.phase)

        val firstSlot = state.slots[0]
        val wrongBlock = state.trayBlocks.first { it.shape != firstSlot.shape }
        state = selectTrayBlock(state, wrongBlock.id)
        val wrongRes = attemptPlaceBlock(state, firstSlot.index)
        assertFalse(wrongRes.matched)
        assertEquals(1, wrongRes.nextState.wrongBounceTrigger)
        assertEquals(firstSlot.index, wrongRes.nextState.lastWrongSlotIndex)
        state = wrongRes.nextState

        state.slots.forEachIndexed { idx, slot ->
            val block = state.trayBlocks.first { it.shape == slot.shape }
            val res = attemptPlaceBlock(state, idx, block.id)
            assertTrue(res.matched)
            assertEquals(idx == state.slots.lastIndex, res.trainCompleted)
            state = res.nextState
        }

        assertEquals(TrainPhase.DEPARTING, state.phase)
        assertEquals(1, state.trainsCompleted)

        repeat(80) { state = tickShapeTrainState(state, 0.05f, Random(it)) }
        assertEquals(TrainPhase.WAITING, state.phase)
        assertEquals(1, state.trainsCompleted)
        assertEquals(0, state.filledCount)
    }
}
