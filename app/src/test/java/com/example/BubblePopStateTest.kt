package com.example

import com.example.gamelets.bubbles.BUBBLE_SPAWN_INTERVAL_SEC
import com.example.gamelets.bubbles.BubbleEntity
import com.example.gamelets.bubbles.BubbleKind
import com.example.gamelets.bubbles.BubblePaletteColor
import com.example.gamelets.bubbles.BubblePopSimulationState
import com.example.gamelets.bubbles.BubbleTapOutcome
import com.example.gamelets.bubbles.GIANT_BUBBLE_TAPS_REQUIRED
import com.example.gamelets.bubbles.GIANT_SPAWN_INTERVAL
import com.example.gamelets.bubbles.MAX_ACTIVE_BUBBLES
import com.example.gamelets.bubbles.createInitialBubblePopState
import com.example.gamelets.bubbles.stepBubbleSimulation
import com.example.gamelets.bubbles.tapBubbleField
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class BubblePopStateTest {

    @Test
    fun initialState_seedsSixProminentVisibleBubblesInBounds() {
        val state = createInitialBubblePopState(Random(42))

        assertEquals(6, state.bubbles.size)
        assertEquals(0, state.popCount)
        assertEquals(0, state.totalPopped)
        state.bubbles.forEach { b ->
            assertEquals(BubbleKind.NORMAL, b.kind)
            assertTrue("Expected prominent bubble radius >= 0.10, got ${b.radiusFrac}", b.radiusFrac >= 0.10f)
            assertTrue("Expected x inside bounds, got ${b.displayX()}", b.displayX() in 0.09f..0.91f)
            assertTrue("Expected y inside bounds, got ${b.y}", b.y in 0.1f..1.0f)
        }
    }

    @Test
    fun stepBubbleSimulation_driftsUp_cleansOffScreen_capsSpawns_andSpawnsGiant() {
        val random = Random(7)
        var state = createInitialBubblePopState(random)
        val startY = state.bubbles.first().y
        val startX = state.bubbles.first().displayX()

        state = stepBubbleSimulation(state, 0.05f, random)
        assertTrue(state.bubbles.first().y < startY)
        assertTrue("Expected sway or movement", state.bubbles.first().displayX() != startX)

        repeat(240) {
            state = stepBubbleSimulation(state, 0.05f, random)
            assertTrue(
                "Expected bubble count <= $MAX_ACTIVE_BUBBLES, got ${state.bubbles.size}",
                state.bubbles.size <= MAX_ACTIVE_BUBBLES,
            )
        }

        val readyForGiant = BubblePopSimulationState(
            bubbles = emptyList(),
            nextId = 10L,
            spawnAccumulatorSec = BUBBLE_SPAWN_INTERVAL_SEC,
            normalSpawnsSinceGiant = GIANT_SPAWN_INTERVAL,
        )
        val afterGiant = stepBubbleSimulation(readyForGiant, 0.01f, random)
        assertEquals(1, afterGiant.bubbles.size)
        assertEquals(BubbleKind.GIANT, afterGiant.bubbles.single().kind)
        assertTrue(afterGiant.bubbles.single().radiusFrac >= 0.16f)
        assertEquals(0, afterGiant.normalSpawnsSinceGiant)

        val nearTop = BubblePopSimulationState(
            bubbles = listOf(
                BubbleEntity(
                    id = 1L,
                    kind = BubbleKind.NORMAL,
                    baseX = 0.5f,
                    y = -0.35f,
                    radiusFrac = 0.11f,
                    speedY = 0.1f,
                    swayAmplitude = 0.01f,
                    swayFrequencyRad = 1f,
                    swayPhase = 0f,
                    color = BubblePaletteColor.SKY,
                ),
            ),
            nextId = 2L,
        )
        val cleaned = stepBubbleSimulation(nearTop, 0.05f, random)
        assertTrue(cleaned.bubbles.isEmpty())
        assertEquals(0, cleaned.totalPopped)
    }

    @Test
    fun tapBubbleField_generousHitTesting_andMissReturnsUnchanged() {
        val state = BubblePopSimulationState(
            bubbles = listOf(
                BubbleEntity(
                    id = 1L,
                    kind = BubbleKind.NORMAL,
                    baseX = 0.5f,
                    y = 0.5f,
                    radiusFrac = 0.12f,
                    speedY = 0.08f,
                    swayAmplitude = 0f,
                    swayFrequencyRad = 1f,
                    swayPhase = 0f,
                    color = BubblePaletteColor.PINK,
                ),
            ),
            nextId = 2L,
        )
        val w = 1000f
        val h = 600f
        val miss = tapBubbleField(state, touchX = 100f, touchY = 100f, widthPx = w, heightPx = h)
        assertEquals(BubbleTapOutcome.MISS, miss.outcome)
        assertNull(miss.spokenCount)
        assertEquals(state, miss.nextState)

        // Slightly outside visual edge (radius=72, hitR=90, dx=84) still pops
        val edgePop = tapBubbleField(state, touchX = 584f, touchY = 300f, widthPx = w, heightPx = h)
        assertEquals(BubbleTapOutcome.POPPED, edgePop.outcome)
        assertEquals(1, edgePop.spokenCount)
        assertEquals(1, edgePop.nextState.totalPopped)
        assertTrue(edgePop.nextState.bubbles.isEmpty())
    }

    @Test
    fun giantBubble_wobblesAndGrowsAcrossTaps_thenSplitsIntoThreeMinis() {
        val initialRadius = 0.165f
        var state = BubblePopSimulationState(
            bubbles = listOf(
                BubbleEntity(
                    id = 1L,
                    kind = BubbleKind.GIANT,
                    baseX = 0.5f,
                    y = 0.5f,
                    radiusFrac = initialRadius,
                    speedY = 0.05f,
                    swayAmplitude = 0f,
                    swayFrequencyRad = 1f,
                    swayPhase = 0f,
                    color = BubblePaletteColor.SUN,
                    tapsRequired = GIANT_BUBBLE_TAPS_REQUIRED,
                ),
            ),
            nextId = 2L,
        )

        val tap1 = tapBubbleField(state, 500f, 300f, 1000f, 600f, Random(1))
        assertEquals(BubbleTapOutcome.GIANT_WOBBLE, tap1.outcome)
        assertNull(tap1.spokenCount)
        state = tap1.nextState
        assertEquals(1, state.bubbles.single().tapsTaken)
        assertTrue(state.bubbles.single().radiusFrac > initialRadius)
        assertTrue(state.bubbles.single().wobbleTimerSec > 0f)

        val radiusAfterTap1 = state.bubbles.single().radiusFrac
        val tap2 = tapBubbleField(state, 500f, 300f, 1000f, 600f, Random(1))
        assertEquals(BubbleTapOutcome.GIANT_WOBBLE, tap2.outcome)
        state = tap2.nextState
        assertEquals(2, state.bubbles.single().tapsTaken)
        assertTrue(state.bubbles.single().radiusFrac > radiusAfterTap1)

        val tap3 = tapBubbleField(state, 500f, 300f, 1000f, 600f, Random(1))
        assertEquals(BubbleTapOutcome.GIANT_BURST, tap3.outcome)
        assertEquals(1, tap3.spokenCount)
        state = tap3.nextState
        assertEquals(3, state.bubbles.size)
        assertTrue(state.bubbles.all { it.kind == BubbleKind.MINI })
        assertFalse(state.bubbles.any { it.id == 1L })
    }

    @Test
    fun popCount_countsEndlesslyPastTen() {
        var state = BubblePopSimulationState(popCount = 9, totalPopped = 9, nextId = 4L)
        state = state.copy(
            bubbles = listOf(
                BubbleEntity(1L, BubbleKind.NORMAL, 0.5f, 0.5f, 0.12f, 0.05f, 0f, 1f, 0f, BubblePaletteColor.MINT),
                BubbleEntity(2L, BubbleKind.NORMAL, 0.5f, 0.5f, 0.12f, 0.05f, 0f, 1f, 0f, BubblePaletteColor.CORAL),
                BubbleEntity(3L, BubbleKind.NORMAL, 0.5f, 0.5f, 0.12f, 0.05f, 0f, 1f, 0f, BubblePaletteColor.SKY),
            ),
        )
        val tenth = tapBubbleField(state, 500f, 300f, 1000f, 600f)
        assertEquals(10, tenth.spokenCount)
        val eleventh = tapBubbleField(tenth.nextState, 500f, 300f, 1000f, 600f)
        assertEquals(11, eleventh.spokenCount)
        assertEquals(11, eleventh.nextState.popCount)
        val twelfth = tapBubbleField(eleventh.nextState, 500f, 300f, 1000f, 600f)
        assertEquals(12, twelfth.spokenCount)
        assertEquals(12, twelfth.nextState.totalPopped)
    }

    @Test
    fun stepBubbleSimulation_spawnsAtFasterCadence() {
        val random = Random(123)
        var state = BubblePopSimulationState(bubbles = emptyList(), nextId = 1L)
        repeat(40) {
            state = stepBubbleSimulation(state, 0.05f, random)
        }
        assertTrue("Expected >= 3 bubbles spawned in 2.0s (got ${state.bubbles.size})", state.bubbles.size >= 3)
        assertTrue(state.bubbles.size <= MAX_ACTIVE_BUBBLES)
    }
}
