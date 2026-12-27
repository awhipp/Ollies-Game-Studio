package com.example

import com.example.gamelets.pegboard.PEGBOARD_COLS
import com.example.gamelets.pegboard.PEGBOARD_ROWS
import com.example.gamelets.pegboard.PegColor
import com.example.gamelets.pegboard.PegPattern
import com.example.gamelets.pegboard.clearPegboard
import com.example.gamelets.pegboard.createInitialPegboardState
import com.example.gamelets.pegboard.patternGuideColor
import com.example.gamelets.pegboard.selectPegColor
import com.example.gamelets.pegboard.selectPegPattern
import com.example.gamelets.pegboard.tapPegCell
import com.example.gamelets.pegboard.undoPegboard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PegboardStateTest {

    @Test
    fun tapSwapRemoveUndoAndClear_workCleanly() {
        var state = createInitialPegboardState()
        assertEquals(PEGBOARD_ROWS * PEGBOARD_COLS, state.cells.size)

        val putRed = tapPegCell(state, 1, 2)
        assertTrue(putRed.placed)
        assertEquals(PegColor.RED, putRed.nextState.cellAt(1, 2))
        state = putRed.nextState

        // Swap color on same cell
        state = selectPegColor(state, PegColor.BLUE)
        val swapBlue = tapPegCell(state, 1, 2)
        assertTrue(swapBlue.placed)
        assertEquals(PegColor.BLUE, swapBlue.nextState.cellAt(1, 2))
        state = swapBlue.nextState

        // Tapping same color pops peg out
        val popOut = tapPegCell(state, 1, 2)
        assertFalse(popOut.placed)
        assertNull(popOut.nextState.cellAt(1, 2))
        state = popOut.nextState

        // Undo restores Blue
        state = undoPegboard(state)
        assertEquals(PegColor.BLUE, state.cellAt(1, 2))

        // Clear + Undo restores Blue
        state = clearPegboard(state)
        assertEquals(0, state.filledCount)
        state = undoPegboard(state)
        assertEquals(PegColor.BLUE, state.cellAt(1, 2))
    }

    @Test
    fun patterns_provideOptionalGuideColors() {
        val state = selectPegPattern(createInitialPegboardState(), PegPattern.HEART)
        assertEquals(PegPattern.HEART, state.activePattern)
        assertNotNull(patternGuideColor(PegPattern.HEART, 1, 2))
        assertNull(patternGuideColor(PegPattern.BLANK, 1, 2))
    }
}
