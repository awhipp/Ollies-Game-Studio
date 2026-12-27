package com.example

import com.example.gamelets.lilypadhop.LilypadLayouts
import com.example.gamelets.lilypadhop.PondSceneryId
import com.example.gamelets.lilypadhop.createInitialLilypadHopState
import com.example.gamelets.lilypadhop.tapLilypad
import com.example.gamelets.lilypadhop.tapPondScenery
import com.example.gamelets.lilypadhop.tickLilypadHopState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LilypadHopStateTest {

    @Test
    fun tapNextPad_advancesSequentiallyAndResetsAfterLotus() {
        var state = createInitialLilypadHopState(0)
        assertEquals(1, state.nextPadIndex)

        // Tapping non-next pad spawns ripple with zero penalty
        val offOrder = tapLilypad(state, 3)
        assertFalse(offOrder.didAdvance)
        assertEquals(0, offOrder.nextState.currentPadIndex)
        assertEquals(1, offOrder.nextState.ripples.size)
        state = offOrder.nextState

        for (nextIdx in 1..state.pads.lastIndex) {
            val res = tapLilypad(state, nextIdx)
            assertTrue(res.didAdvance)
            assertEquals(nextIdx == state.pads.lastIndex, res.reachedLotus)
            state = res.nextState
            repeat(15) { state = tickLilypadHopState(state, 0.05f) }
        }
        assertEquals(5, state.hopsCompleted)
        assertEquals(1, state.pondsCompleted)
        assertTrue(state.isResetting)

        repeat(40) { state = tickLilypadHopState(state, 0.05f) }
        assertFalse(state.isResetting)
        assertEquals(1 % LilypadLayouts.size, state.layoutIndex)
        assertEquals(0, state.currentPadIndex)
        assertEquals(5, state.hopsCompleted)
    }

    @Test
    fun tapPondScenery_incrementsOnlyTargetBounceCounter() {
        val state = createInitialLilypadHopState()
        val updated = tapPondScenery(state, PondSceneryId.DRAGONFLY)
        assertEquals(1, updated.sceneryBounceCount(PondSceneryId.DRAGONFLY))
        assertEquals(0, updated.sceneryBounceCount(PondSceneryId.DUCK))
    }
}
