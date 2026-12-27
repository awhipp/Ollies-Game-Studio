package com.example

import com.example.gamelets.blocks.BlockPaletteColor
import com.example.gamelets.blocks.BlockPattern
import com.example.gamelets.blocks.BlockShape
import com.example.gamelets.blocks.PLAYMAT_HALF_WIDTH
import com.example.gamelets.blocks.PendingBlock
import com.example.gamelets.blocks.TowerBlock
import com.example.gamelets.blocks.crashTower
import com.example.gamelets.blocks.createInitialBlockTowerState
import com.example.gamelets.blocks.dropPendingBlock
import com.example.gamelets.blocks.movePendingBlock
import com.example.gamelets.blocks.resetTower
import com.example.gamelets.blocks.rotatePendingBlock
import com.example.gamelets.blocks.stepBlockTower
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.random.Random

class BlockTowerStateTest {

    @Test
    fun pendingAndNext_moveClamps_rotateTurns90_andDropPromotesNext() {
        val random = Random(99)
        var state = createInitialBlockTowerState(random)
        val firstShape = state.pendingBlock.shape
        val secondBlock = state.nextBlock
        assertNotEquals(state.pendingBlock.color, secondBlock.color)

        // Move far outside right bound clamps cleanly inside playmat
        state = movePendingBlock(state, 99f)
        assertTrue(state.pendingBlock.xUnits < PLAYMAT_HALF_WIDTH)
        assertTrue(state.pendingBlock.xUnits > 0f)

        // Rotate cycles quarterTurns 0 -> 1 -> 2 -> 3 -> 0
        state = rotatePendingBlock(state)
        assertEquals(1, state.pendingBlock.quarterTurns)
        state = rotatePendingBlock(state)
        assertEquals(2, state.pendingBlock.quarterTurns)

        val dropped = dropPendingBlock(state, random)
        assertEquals(1, dropped.droppedCount)
        assertEquals(firstShape, dropped.nextState.blocks.single().shape)
        assertEquals(secondBlock.shape, dropped.nextState.pendingBlock.shape)
        assertEquals(secondBlock.color, dropped.nextState.pendingBlock.color)
        assertNotEquals(dropped.nextState.pendingBlock.color, dropped.nextState.nextBlock.color)
        assertEquals(0, dropped.nextState.pendingBlock.quarterTurns)
    }

    @Test
    fun physics_dropsAndSettlesOnFloor_andStacksSecondBlockAboveFirst() {
        var state = createInitialBlockTowerState(Random(5)).copy(
            pendingBlock = PendingBlock(BlockShape.PLANK, BlockPattern.PLAIN, BlockPaletteColor.ORANGE, 0f, 0),
            nextBlock = PendingBlock(BlockShape.CUBE, BlockPattern.DOTS, BlockPaletteColor.SKY, 0f, 0),
        )
        state = dropPendingBlock(state, Random(5)).nextState

        repeat(80) {
            state = stepBlockTower(state, 0.03f)
        }
        val first = state.blocks.single()
        assertFalse(first.x.isNaN() || first.y.isNaN() || first.angleRad.isNaN())
        assertTrue("Expected plank bottom resting near floor (y≈0.42), got ${first.y}", first.y in 0.35f..0.52f)
        assertTrue("Expected plank nearly level, got ${first.angleRad}", abs(first.angleRad) < 0.08f)

        // Drop a cube directly on top
        state = movePendingBlock(state, 0f)
        state = dropPendingBlock(state, Random(6)).nextState
        repeat(100) {
            state = stepBlockTower(state, 0.03f)
        }
        assertEquals(2, state.blocks.size)
        val topCube = state.blocks.last()
        assertFalse(topCube.x.isNaN() || topCube.y.isNaN() || topCube.angleRad.isNaN())
        assertTrue("Expected cube supported above plank (y≈1.43), got ${topCube.y}", topCube.y > 1.2f)
    }

    @Test
    fun physics_offCenterDropTipsPhysicallyWithTorque() {
        var state = createInitialBlockTowerState(Random(7)).copy(
            blocks = listOf(
                TowerBlock(
                    id = 1L,
                    shape = BlockShape.CUBE,
                    pattern = BlockPattern.PLAIN,
                    color = BlockPaletteColor.TEAL,
                    x = 0f,
                    y = 0.59f,
                ),
            ),
            pendingBlock = PendingBlock(BlockShape.PLANK, BlockPattern.PLAIN, BlockPaletteColor.CORAL, 1.15f, 0),
            nextId = 2L,
        )
        state = dropPendingBlock(state, Random(7)).nextState
        repeat(90) {
            state = stepBlockTower(state, 0.03f)
        }
        val plank = state.blocks.first { it.id == 2L }
        assertTrue(
            "Expected off-center plank to tilt/tip physically, angle=${plank.angleRad}, x=${plank.x}",
            abs(plank.angleRad) > 0.12f || plank.x > 1.3f,
        )
    }

    @Test
    fun crashTower_appliesDirectionalImpulse_andResetClears() {
        val random = Random(12)
        var state = createInitialBlockTowerState(random)
        assertEquals(state, crashTower(state))

        state = dropPendingBlock(state, random).nextState
        state = dropPendingBlock(state, random).nextState
        val crashedRight = crashTower(state, direction = 1f, swipeYUnits = 2.0f, random = random)
        assertEquals(1, crashedRight.crashTrigger)
        assertTrue(crashedRight.blocks.all { it.vx > 0f && !it.isSleeping })

        val crashedLeft = crashTower(state, direction = -1f, swipeYUnits = 2.0f, random = random)
        assertTrue(crashedLeft.blocks.all { it.vx < 0f && !it.isSleeping })

        val reset = resetTower(crashedRight)
        assertTrue(reset.blocks.isEmpty())
        assertEquals(0, reset.count)
    }

    @Test
    fun isPointOnTower_checksBothHorizontalSpanAndVerticalHeight() {
        val block = TowerBlock(
            id = 1L,
            shape = BlockShape.CUBE,
            pattern = BlockPattern.PLAIN,
            color = BlockPaletteColor.TEAL,
            x = 0f,
            y = 0.5f,
        )
        assertFalse(
            com.example.gamelets.blocks.isPointOnTower(
                blocks = emptyList(),
                xUnits = 0f,
                yUnits = 0.5f,
                towerHeightUnits = 0f,
            ),
        )
        // Inside tower & inside generous horizontal margin
        assertTrue(
            com.example.gamelets.blocks.isPointOnTower(
                blocks = listOf(block),
                xUnits = 0f,
                yUnits = 0.5f,
                towerHeightUnits = 1.0f,
            ),
        )
        assertTrue(
            com.example.gamelets.blocks.isPointOnTower(
                blocks = listOf(block),
                xUnits = 1.8f,
                yUnits = 0.5f,
                towerHeightUnits = 1.0f,
            ),
        )
        // Empty air far to left/right or well above tower must NOT register as on tower
        assertFalse(
            com.example.gamelets.blocks.isPointOnTower(
                blocks = listOf(block),
                xUnits = 3.5f,
                yUnits = 0.5f,
                towerHeightUnits = 1.0f,
            ),
        )
        assertFalse(
            com.example.gamelets.blocks.isPointOnTower(
                blocks = listOf(block),
                xUnits = -3.5f,
                yUnits = 0.5f,
                towerHeightUnits = 1.0f,
            ),
        )
        assertFalse(
            com.example.gamelets.blocks.isPointOnTower(
                blocks = listOf(block),
                xUnits = 0f,
                yUnits = 2.5f,
                towerHeightUnits = 1.0f,
            ),
        )
    }
}
