package com.example

import com.example.gamelets.blocks.AddBlockOutcome
import com.example.gamelets.blocks.BlockShape
import com.example.gamelets.blocks.MAX_TOWER_BLOCKS
import com.example.gamelets.blocks.TOPPLE_AUTO_CLEAR_SEC
import com.example.gamelets.blocks.TowerPhase
import com.example.gamelets.blocks.addBlock
import com.example.gamelets.blocks.crashTower
import com.example.gamelets.blocks.createInitialBlockTowerState
import com.example.gamelets.blocks.resetTower
import com.example.gamelets.blocks.stepBlockTower
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class BlockTowerStateTest {

    @Test
    fun addBlock_stacksVariedShapesWithoutAdjacentDuplicateColors_andCapsWithTopper() {
        val random = Random(99)
        var state = createInitialBlockTowerState(maxHeight = MAX_TOWER_BLOCKS)
        assertEquals(0, state.count)
        assertFalse(state.isFull)

        for (step in 1 until MAX_TOWER_BLOCKS) {
            val res = addBlock(state, random)
            assertEquals(AddBlockOutcome.ADDED, res.outcome)
            assertEquals(step, res.newCount)
            state = res.nextState
            if (step >= 2) {
                val prev = state.blocks[state.blocks.size - 2]
                val curr = state.blocks.last()
                assertNotEquals("Adjacent blocks should differ in color", prev.color, curr.color)
            }
        }

        val finalRes = addBlock(state, random)
        assertEquals(AddBlockOutcome.REACHED_MAX, finalRes.outcome)
        assertEquals(MAX_TOWER_BLOCKS, finalRes.newCount)
        state = finalRes.nextState
        assertTrue(state.isFull)
        assertEquals(BlockShape.TRIANGLE_TOPPER, state.blocks.last().shape)
        assertEquals(1, state.celebrationTrigger)

        val extra = addBlock(state, random)
        assertEquals(AddBlockOutcome.ALREADY_FULL, extra.outcome)
        assertEquals(MAX_TOWER_BLOCKS, extra.nextState.blocks.size)
        assertEquals(2, extra.nextState.celebrationTrigger)
    }

    @Test
    fun crashTower_appliesSwipeDirection_autoClears_andAllowsZeroWaitRestack() {
        val random = Random(12)
        var state = createInitialBlockTowerState()

        // Crashing empty tower is a safe no-op
        assertEquals(state, crashTower(state))

        repeat(4) {
            state = addBlock(state, random).nextState
        }
        val crashedRight = crashTower(state, direction = 1f, random = random)
        assertEquals(TowerPhase.TOPPLING, crashedRight.phase)
        assertEquals(0, crashedRight.count)
        assertEquals(1, crashedRight.crashTrigger)
        assertTrue("Expected blocks biased right on +1 swipe", crashedRight.blocks.all { it.vx > 0f })

        val crashedLeft = crashTower(state, direction = -1f, random = random)
        assertTrue("Expected blocks biased left on -1 swipe", crashedLeft.blocks.all { it.vx < 0f })

        // Stepping integrates motion and auto-clears after TOPPLE_AUTO_CLEAR_SEC
        val midTopple = stepBlockTower(crashedRight, 0.05f)
        assertEquals(TowerPhase.TOPPLING, midTopple.phase)
        assertTrue(midTopple.blocks.any { it.tumbleAngleDeg != 0f })

        // Zero-wait addBlock during toppling immediately starts block #1 of next tower
        val instantRestart = addBlock(midTopple, random)
        assertEquals(TowerPhase.BUILDING, instantRestart.nextState.phase)
        assertEquals(1, instantRestart.newCount)
        assertEquals(1, instantRestart.nextState.blocks.size)

        // Full auto-clear path
        var cleared = crashedRight
        val steps = (TOPPLE_AUTO_CLEAR_SEC / 0.04f).toInt() + 2
        repeat(steps) {
            cleared = stepBlockTower(cleared, 0.04f)
        }
        assertEquals(TowerPhase.BUILDING, cleared.phase)
        assertTrue(cleared.blocks.isEmpty())
    }

    @Test
    fun stepBlockTower_settlesDropProgress_andResetClears() {
        var state = addBlock(createInitialBlockTowerState(), Random(5)).nextState
        assertEquals(0f, state.blocks.single().dropProgress, 0.001f)

        repeat(15) {
            state = stepBlockTower(state, 0.04f)
        }
        assertEquals(1f, state.blocks.single().dropProgress, 0.001f)

        val reset = resetTower(state)
        assertTrue(reset.blocks.isEmpty())
        assertEquals(TowerPhase.BUILDING, reset.phase)
    }
}
