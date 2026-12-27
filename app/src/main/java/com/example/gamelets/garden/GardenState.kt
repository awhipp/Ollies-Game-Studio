package com.example.gamelets.garden

import kotlin.random.Random

const val GARDEN_PLOT_COUNT: Int = 5

enum class GardenStage {
    EMPTY,
    SEEDED,
    SPROUTED,
    BLOOMED,
}

enum class GardenPlantKind {
    FLOWER,
    SUNFLOWER,
    STRAWBERRY,
    PUMPKIN,
    TULIP,
}

enum class GardenTool {
    SEED,
    WATER,
    SUN,
}

enum class PlotEffectKind {
    NONE,
    WATER,
    SUN,
}

enum class GardenActionOutcome {
    NONE,
    PLANTED,
    WATERED,
    BLOOMED,
    WIGGLE_BLOOMED,
}

data class GardenPlotState(
    val slotIndex: Int,
    val stage: GardenStage,
    val plantKind: GardenPlantKind,
    val bounceTrigger: Int = 0,
    val effectTrigger: Int = 0,
    val lastEffectKind: PlotEffectKind = PlotEffectKind.NONE,
)

data class GardenState(
    val plots: List<GardenPlotState>,
    val round: Int = 0,
) {
    val bloomedCount: Int
        get() = plots.count { it.stage == GardenStage.BLOOMED }

    val allBloomed: Boolean
        get() = plots.isNotEmpty() && plots.all { it.stage == GardenStage.BLOOMED }

    val hasEmpty: Boolean
        get() = plots.any { it.stage == GardenStage.EMPTY }

    val hasSeeded: Boolean
        get() = plots.any { it.stage == GardenStage.SEEDED }

    val hasSprouted: Boolean
        get() = plots.any { it.stage == GardenStage.SPROUTED }

    fun isToolReady(tool: GardenTool): Boolean = when (tool) {
        GardenTool.SEED -> hasEmpty
        GardenTool.WATER -> hasSeeded
        GardenTool.SUN -> hasSprouted
    }
}

data class GardenActionResult(
    val nextState: GardenState,
    val outcome: GardenActionOutcome,
    val slotIndex: Int,
    val plantKind: GardenPlantKind?,
    val noteIndex: Int?,
)

/**
 * Builds an initial garden with 5 empty soil mounds assigned distinct shuffled
 * plant varieties from [GardenPlantKind].
 */
fun createInitialGardenState(
    random: Random = Random.Default,
): GardenState {
    val varieties = GardenPlantKind.entries.shuffled(random).take(GARDEN_PLOT_COUNT)
    val plots = varieties.mapIndexed { index, kind ->
        GardenPlotState(
            slotIndex = index,
            stage = GardenStage.EMPTY,
            plantKind = kind,
        )
    }
    return GardenState(plots = plots, round = 0)
}

/**
 * Advances a plot by one forgiving step:
 * EMPTY -> SEEDED -> SPROUTED -> BLOOMED.
 * Tapping an already bloomed plant replays a joyful wiggle without regressing.
 */
fun tapGardenPlot(
    state: GardenState,
    slotIndex: Int,
): GardenActionResult {
    val plot = state.plots.getOrNull(slotIndex)
        ?: return GardenActionResult(
            nextState = state,
            outcome = GardenActionOutcome.NONE,
            slotIndex = -1,
            plantKind = null,
            noteIndex = null,
        )

    return when (plot.stage) {
        GardenStage.EMPTY -> {
            val updatedPlot = plot.copy(
                stage = GardenStage.SEEDED,
                bounceTrigger = plot.bounceTrigger + 1,
                lastEffectKind = PlotEffectKind.NONE,
            )
            GardenActionResult(
                nextState = state.replacePlot(updatedPlot),
                outcome = GardenActionOutcome.PLANTED,
                slotIndex = slotIndex,
                plantKind = updatedPlot.plantKind,
                noteIndex = 0,
            )
        }

        GardenStage.SEEDED -> {
            val updatedPlot = plot.copy(
                stage = GardenStage.SPROUTED,
                bounceTrigger = plot.bounceTrigger + 1,
                effectTrigger = plot.effectTrigger + 1,
                lastEffectKind = PlotEffectKind.WATER,
            )
            GardenActionResult(
                nextState = state.replacePlot(updatedPlot),
                outcome = GardenActionOutcome.WATERED,
                slotIndex = slotIndex,
                plantKind = updatedPlot.plantKind,
                noteIndex = 2,
            )
        }

        GardenStage.SPROUTED -> {
            val risingNote = (state.bloomedCount + 3).coerceIn(3, 9)
            val updatedPlot = plot.copy(
                stage = GardenStage.BLOOMED,
                bounceTrigger = plot.bounceTrigger + 1,
                effectTrigger = plot.effectTrigger + 1,
                lastEffectKind = PlotEffectKind.SUN,
            )
            GardenActionResult(
                nextState = state.replacePlot(updatedPlot),
                outcome = GardenActionOutcome.BLOOMED,
                slotIndex = slotIndex,
                plantKind = updatedPlot.plantKind,
                noteIndex = risingNote,
            )
        }

        GardenStage.BLOOMED -> {
            val updatedPlot = plot.copy(
                bounceTrigger = plot.bounceTrigger + 1,
            )
            GardenActionResult(
                nextState = state.replacePlot(updatedPlot),
                outcome = GardenActionOutcome.WIGGLE_BLOOMED,
                slotIndex = slotIndex,
                plantKind = updatedPlot.plantKind,
                noteIndex = (slotIndex + 3).coerceIn(3, 9),
            )
        }
    }
}

/**
 * Applies a chunky tool button (Seed / Rain / Sun) to the first eligible plot.
 * If no plot matches that stage, returns [GardenActionOutcome.NONE] so the UI
 * can give gentle wiggle feedback with zero fail states or error buzzers.
 */
fun applyGardenTool(
    state: GardenState,
    tool: GardenTool,
): GardenActionResult {
    val targetStage = when (tool) {
        GardenTool.SEED -> GardenStage.EMPTY
        GardenTool.WATER -> GardenStage.SEEDED
        GardenTool.SUN -> GardenStage.SPROUTED
    }
    val matchIndex = state.plots.indexOfFirst { it.stage == targetStage }
    if (matchIndex < 0) {
        return GardenActionResult(
            nextState = state,
            outcome = GardenActionOutcome.NONE,
            slotIndex = -1,
            plantKind = null,
            noteIndex = null,
        )
    }
    return tapGardenPlot(state, matchIndex)
}

/**
 * Clears all plots back to EMPTY with a fresh shuffled assignment of plant
 * varieties, avoiding repeating the exact previous layout.
 */
fun resetGarden(
    state: GardenState,
    random: Random = Random.Default,
): GardenState {
    val previousKinds = state.plots.map { it.plantKind }
    var nextKinds = GardenPlantKind.entries.shuffled(random).take(GARDEN_PLOT_COUNT)
    if (nextKinds.size > 1) {
        var attempts = 0
        while (nextKinds == previousKinds && attempts < 10) {
            nextKinds = GardenPlantKind.entries.shuffled(random).take(GARDEN_PLOT_COUNT)
            attempts++
        }
        if (nextKinds == previousKinds) {
            nextKinds = nextKinds.drop(1) + nextKinds.first()
        }
    }
    val nextPlots = nextKinds.mapIndexed { index, kind ->
        GardenPlotState(
            slotIndex = index,
            stage = GardenStage.EMPTY,
            plantKind = kind,
        )
    }
    return GardenState(plots = nextPlots, round = state.round + 1)
}

private fun GardenState.replacePlot(updated: GardenPlotState): GardenState =
    copy(plots = plots.map { if (it.slotIndex == updated.slotIndex) updated else it })
