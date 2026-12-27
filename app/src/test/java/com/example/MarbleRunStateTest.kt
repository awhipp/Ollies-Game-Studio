package com.example

import com.example.gamelets.marblerun.MAX_LIVE_MARBLES
import com.example.gamelets.marblerun.MarbleStyle
import com.example.gamelets.marblerun.clearMarbleTray
import com.example.gamelets.marblerun.createInitialMarbleRunState
import com.example.gamelets.marblerun.dropMarble
import com.example.gamelets.marblerun.selectMarbleStyle
import com.example.gamelets.marblerun.stepMarbleRun
import com.example.gamelets.marblerun.toggleDiverterSwitch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MarbleRunStateTest {

    @Test
    fun dropAndMixStyles_preservesPerEntityStylesAndRespectsCap() {
        var state = createInitialMarbleRunState()
        state = selectMarbleStyle(state, MarbleStyle.WOODEN)
        state = dropMarble(state)
        state = selectMarbleStyle(state, MarbleStyle.GLASS)
        state = dropMarble(state)
        state = selectMarbleStyle(state, MarbleStyle.STAR)
        state = dropMarble(state)

        assertEquals(
            listOf(MarbleStyle.WOODEN, MarbleStyle.GLASS, MarbleStyle.STAR),
            state.marbles.map { it.style },
        )

        repeat(15) { state = dropMarble(state) }
        assertEquals(MAX_LIVE_MARBLES, state.marbles.size)

        state = clearMarbleTray(state)
        assertTrue(state.marbles.isEmpty())
    }

    @Test
    fun physics_rollsMarbleDownToTrayAndRingsBellOnBothPaths() {
        for (goRight in listOf(false, true)) {
            var state = createInitialMarbleRunState()
            if (goRight) state = toggleDiverterSwitch(state)
            state = dropMarble(state)

            var sawBell = false
            var sawNote = false
            repeat(180) {
                val res = stepMarbleRun(state, 0.03f)
                state = res.nextState
                if (res.events.any { it.rangBell }) sawBell = true
                if (res.events.any { it.noteIndex != null }) sawNote = true
            }
            assertTrue("Expected bell ring for switchRight=$goRight", sawBell)
            assertTrue("Expected chime note for switchRight=$goRight", sawNote)
            assertTrue("Expected marble inside bottom half (y=${state.marbles.first().y})", state.marbles.first().y > 0.65f)
            assertEquals(1, state.bellCount)
        }
    }
}
