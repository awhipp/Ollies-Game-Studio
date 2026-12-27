package com.example

import com.example.gamelets.garden.GARDEN_PLOT_COUNT
import com.example.gamelets.garden.GardenActionOutcome
import com.example.gamelets.garden.GardenPlantKind
import com.example.gamelets.garden.GardenStage
import com.example.gamelets.garden.GardenTool
import com.example.gamelets.garden.applyGardenTool
import com.example.gamelets.garden.createInitialGardenState
import com.example.gamelets.garden.resetGarden
import com.example.gamelets.garden.tapGardenPlot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class GardenStateTest {

    @Test
    fun initialState_hasFiveEmptyPlotsWithDistinctVarieties() {
        val state = createInitialGardenState(random = Random(5))
        assertEquals(GARDEN_PLOT_COUNT, state.plots.size)
        assertTrue(state.plots.all { it.stage == GardenStage.EMPTY })
        assertEquals(GardenPlantKind.entries.toSet(), state.plots.map { it.plantKind }.toSet())
        assertTrue(state.isToolReady(GardenTool.SEED))
        assertFalse(state.isToolReady(GardenTool.WATER))
        assertFalse(state.isToolReady(GardenTool.SUN))
    }

    @Test
    fun tapGardenPlot_progressesEmptyToBloomedAndReTapWigglesWithoutRegressing() {
        var state = createInitialGardenState(random = Random(11))

        val planted = tapGardenPlot(state, 2)
        assertEquals(GardenActionOutcome.PLANTED, planted.outcome)
        assertEquals(GardenStage.SEEDED, planted.nextState.plots[2].stage)
        assertEquals(0, planted.noteIndex)
        state = planted.nextState

        val watered = tapGardenPlot(state, 2)
        assertEquals(GardenActionOutcome.WATERED, watered.outcome)
        assertEquals(GardenStage.SPROUTED, watered.nextState.plots[2].stage)
        assertEquals(2, watered.noteIndex)
        state = watered.nextState

        val bloomed = tapGardenPlot(state, 2)
        assertEquals(GardenActionOutcome.BLOOMED, bloomed.outcome)
        assertEquals(GardenStage.BLOOMED, bloomed.nextState.plots[2].stage)
        assertEquals(3, bloomed.noteIndex)
        state = bloomed.nextState

        val wiggled = tapGardenPlot(state, 2)
        assertEquals(GardenActionOutcome.WIGGLE_BLOOMED, wiggled.outcome)
        assertEquals(GardenStage.BLOOMED, wiggled.nextState.plots[2].stage)
        assertEquals(state.plots[2].bounceTrigger + 1, wiggled.nextState.plots[2].bounceTrigger)
    }

    @Test
    fun applyGardenTool_advancesOneMatchingPlotAndGivesNoneWhenNotReady() {
        var state = createInitialGardenState(random = Random(21))

        // Out-of-order water/sun before any seed yields NONE gently
        val earlyWater = applyGardenTool(state, GardenTool.WATER)
        assertEquals(GardenActionOutcome.NONE, earlyWater.outcome)
        assertNull(earlyWater.noteIndex)
        val earlySun = applyGardenTool(state, GardenTool.SUN)
        assertEquals(GardenActionOutcome.NONE, earlySun.outcome)

        // Seed advances only the first empty plot
        val seed1 = applyGardenTool(state, GardenTool.SEED)
        assertEquals(GardenActionOutcome.PLANTED, seed1.outcome)
        assertEquals(0, seed1.slotIndex)
        state = seed1.nextState
        assertEquals(GardenStage.SEEDED, state.plots[0].stage)
        assertEquals(GardenStage.EMPTY, state.plots[1].stage)

        // Water advances plot 0; second water yields NONE since only plot 0 was seeded
        val water1 = applyGardenTool(state, GardenTool.WATER)
        assertEquals(GardenActionOutcome.WATERED, water1.outcome)
        assertEquals(0, water1.slotIndex)
        state = water1.nextState
        assertEquals(GardenActionOutcome.NONE, applyGardenTool(state, GardenTool.WATER).outcome)

        // Sun advances plot 0 to bloomed
        val sun1 = applyGardenTool(state, GardenTool.SUN)
        assertEquals(GardenActionOutcome.BLOOMED, sun1.outcome)
        assertEquals(0, sun1.slotIndex)
        assertEquals(GardenStage.BLOOMED, sun1.nextState.plots[0].stage)
    }

    @Test
    fun resetGarden_clearsAllPlotsAndReshufflesDifferentOrder() {
        var state = createInitialGardenState(random = Random(31))
        val initialKinds = state.plots.map { it.plantKind }
        repeat(GARDEN_PLOT_COUNT) { idx ->
            repeat(3) { state = tapGardenPlot(state, idx).nextState }
        }
        assertTrue(state.allBloomed)

        val reset = resetGarden(state, random = Random(32))
        assertEquals(1, reset.round)
        assertTrue(reset.plots.all { it.stage == GardenStage.EMPTY })
        assertEquals(GardenPlantKind.entries.toSet(), reset.plots.map { it.plantKind }.toSet())
        assertNotEquals(initialKinds, reset.plots.map { it.plantKind })
    }
}
