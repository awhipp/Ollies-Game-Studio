package com.example.gamelets.garden

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.SoundEffect
import com.example.gamelets.GameletAudioCallbacks
import com.example.ui.components.SparkleBurstOverlay
import com.example.ui.components.ToyBlockCard
import com.example.ui.components.ToyPillButton
import com.example.ui.theme.InkNavy
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.ToyCoral
import com.example.ui.theme.ToyLime
import com.example.ui.theme.ToyLimeDeep
import com.example.ui.theme.ToyMeadow
import com.example.ui.theme.ToyMeadowDeep
import com.example.ui.theme.ToyMeadowSoft
import com.example.ui.theme.ToyOrange
import com.example.ui.theme.ToyOrangeDeep
import com.example.ui.theme.ToyOrangeSoft
import com.example.ui.theme.ToySky
import com.example.ui.theme.ToySkyDeep
import com.example.ui.theme.ToySkySoft
import com.example.ui.theme.ToySun
import com.example.ui.theme.ToySunDeep
import com.example.ui.theme.ToySunSoft

/**
 * Offline 3-step Garden Grow gamelet: Seed -> Rain -> Sun -> Bloom across 5
 * chunky soil mounds. Both direct plot taps and the big tool cards advance
 * plots one step at a time with zero fail states or timers.
 */
@Composable
fun GardenGameletScreen(
    audio: GameletAudioCallbacks,
    modifier: Modifier = Modifier,
) {
    val resources = LocalResources.current
    val haptics = LocalHapticFeedback.current

    var state by remember { mutableStateOf(createInitialGardenState()) }
    var seedWiggle by remember { mutableIntStateOf(0) }
    var waterWiggle by remember { mutableIntStateOf(0) }
    var sunWiggle by remember { mutableIntStateOf(0) }

    fun plantName(kind: GardenPlantKind): String = when (kind) {
        GardenPlantKind.FLOWER -> resources.getString(R.string.garden_plant_flower)
        GardenPlantKind.SUNFLOWER -> resources.getString(R.string.garden_plant_sunflower)
        GardenPlantKind.STRAWBERRY -> resources.getString(R.string.garden_plant_strawberry)
        GardenPlantKind.PUMPKIN -> resources.getString(R.string.garden_plant_pumpkin)
        GardenPlantKind.TULIP -> resources.getString(R.string.garden_plant_tulip)
    }

    val handleResult by rememberUpdatedState<(GardenActionResult, GardenTool?) -> Unit> { result, sourceTool ->
        state = result.nextState
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        when (result.outcome) {
            GardenActionOutcome.PLANTED -> {
                audio.playEffect(SoundEffect.BLOCK_DROP)
                result.noteIndex?.let { audio.playNote(it) }
            }
            GardenActionOutcome.WATERED -> {
                audio.playEffect(SoundEffect.WATER_SPRINKLE)
                result.noteIndex?.let { audio.playNote(it) }
            }
            GardenActionOutcome.BLOOMED -> {
                audio.playEffect(SoundEffect.SPARKLE)
                result.noteIndex?.let { audio.playNote(it) }
                result.plantKind?.let { audio.speakPrompt(plantName(it)) }
            }
            GardenActionOutcome.WIGGLE_BLOOMED -> {
                audio.playEffect(SoundEffect.POP)
                result.plantKind?.let { audio.speakPrompt(plantName(it)) }
            }
            GardenActionOutcome.NONE -> {
                audio.playEffect(SoundEffect.POP)
                when (sourceTool) {
                    GardenTool.SEED -> seedWiggle++
                    GardenTool.WATER -> waterWiggle++
                    GardenTool.SUN -> sunWiggle++
                    null -> Unit
                }
            }
        }
    }

    val resetScale = remember { Animatable(1f) }
    LaunchedEffect(state.allBloomed) {
        if (state.allBloomed) {
            resetScale.snapTo(1.14f)
            resetScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to ToySkySoft,
                        0.52f to Color(0xFFF3FBFF),
                        0.53f to ToyMeadowSoft,
                        1.0f to ToyLime.copy(alpha = 0.35f),
                    ),
                ),
            ),
    ) {
        // Soft sunlit clouds & meadow hill backdrop
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawGardenBackdrop()
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top tool shelf in natural left-to-right story order: Seed -> Rain -> Sun
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(124.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GardenToolButton(
                    tool = GardenTool.SEED,
                    label = stringResource(R.string.garden_tool_seed),
                    contentDesc = stringResource(R.string.garden_tool_seed_description),
                    isReady = state.isToolReady(GardenTool.SEED),
                    wiggleTrigger = seedWiggle,
                    bgColor = ToySunSoft,
                    borderColor = ToySun,
                    shadowColor = ToySunDeep,
                    testTag = "garden_tool_seed",
                    onClick = { handleResult(applyGardenTool(state, GardenTool.SEED), GardenTool.SEED) },
                    modifier = Modifier.size(width = 240.dp, height = 116.dp),
                )
                GardenToolButton(
                    tool = GardenTool.WATER,
                    label = stringResource(R.string.garden_tool_water),
                    contentDesc = stringResource(R.string.garden_tool_water_description),
                    isReady = state.isToolReady(GardenTool.WATER),
                    wiggleTrigger = waterWiggle,
                    bgColor = ToySkySoft,
                    borderColor = ToySky,
                    shadowColor = ToySkyDeep,
                    testTag = "garden_tool_water",
                    onClick = { handleResult(applyGardenTool(state, GardenTool.WATER), GardenTool.WATER) },
                    modifier = Modifier.size(width = 240.dp, height = 116.dp),
                )
                GardenToolButton(
                    tool = GardenTool.SUN,
                    label = stringResource(R.string.garden_tool_sun),
                    contentDesc = stringResource(R.string.garden_tool_sun_description),
                    isReady = state.isToolReady(GardenTool.SUN),
                    wiggleTrigger = sunWiggle,
                    bgColor = ToyOrangeSoft,
                    borderColor = ToyOrange,
                    shadowColor = ToyOrangeDeep,
                    testTag = "garden_tool_sun",
                    onClick = { handleResult(applyGardenTool(state, GardenTool.SUN), GardenTool.SUN) },
                    modifier = Modifier.size(width = 240.dp, height = 116.dp),
                )
            }

            // Single horizontal bed of 5 huge tactile soil mounds
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                state.plots.forEach { plot ->
                    GardenPlotCard(
                        plot = plot,
                        plantLabel = plantName(plot.plantKind),
                        onClick = { handleResult(tapGardenPlot(state, plot.slotIndex), null) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                }
            }

            // SFX-only Fresh Garden reset button
            ToyPillButton(
                text = stringResource(R.string.garden_reset_button),
                onClick = {
                    state = resetGarden(state)
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    audio.playEffect(SoundEffect.CLEAR_PAGE)
                },
                backgroundColor = if (state.allBloomed) ToyMeadow else ToyLime,
                shadowColor = if (state.allBloomed) ToyMeadowDeep else ToyLimeDeep,
                contentColor = if (state.allBloomed) PaperWhite else InkNavy,
                icon = Icons.Rounded.Refresh,
                testTag = "garden_reset_button",
                contentPadding = PaddingValues(horizontal = 28.dp, vertical = 12.dp),
                modifier = Modifier.scale(resetScale.value),
            )
        }
    }
}

@Composable
private fun GardenToolButton(
    tool: GardenTool,
    label: String,
    contentDesc: String,
    isReady: Boolean,
    wiggleTrigger: Int,
    bgColor: Color,
    borderColor: Color,
    shadowColor: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val wiggle = remember { Animatable(0f) }
    LaunchedEffect(wiggleTrigger) {
        if (wiggleTrigger > 0) {
            wiggle.snapTo(if (wiggleTrigger % 2 == 0) 6f else -6f)
            wiggle.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            )
        }
    }

    ToyBlockCard(
        backgroundColor = if (isReady) bgColor else PaperWhite.copy(alpha = 0.85f),
        shadowColor = if (isReady) shadowColor else shadowColor.copy(alpha = 0.45f),
        borderColor = if (isReady) borderColor else borderColor.copy(alpha = 0.40f),
        cornerRadius = 26.dp,
        depth = 7.dp,
        testTag = testTag,
        onClick = onClick,
        modifier = modifier
            .rotate(wiggle.value)
            .scale(if (isReady) 1.03f else 0.96f)
            .semantics { contentDescription = contentDesc },
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        ) {
            GardenToolIcon(
                tool = tool,
                modifier = Modifier.size(68.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = InkNavy,
            )
        }
    }
}

@Composable
private fun GardenPlotCard(
    plot: GardenPlotState,
    plantLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val slotNumber = plot.slotIndex + 1
    val accessibilityText = when (plot.stage) {
        GardenStage.EMPTY -> stringResource(R.string.garden_plot_empty_description, slotNumber)
        GardenStage.SEEDED -> stringResource(R.string.garden_plot_seeded_description, slotNumber)
        GardenStage.SPROUTED -> stringResource(R.string.garden_plot_sprouted_description, slotNumber)
        GardenStage.BLOOMED -> stringResource(R.string.garden_plot_bloomed_description, plantLabel, slotNumber)
    }

    val wiggle = remember(plot.slotIndex) { Animatable(0f) }
    LaunchedEffect(plot.bounceTrigger) {
        if (plot.bounceTrigger > 0) {
            wiggle.snapTo(if (plot.bounceTrigger % 2 == 0) 6f else -6f)
            wiggle.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            )
        }
    }

    val effectProgress = remember(plot.slotIndex) { Animatable(1f) }
    LaunchedEffect(plot.effectTrigger) {
        if (plot.effectTrigger > 0 && plot.lastEffectKind != PlotEffectKind.NONE) {
            effectProgress.snapTo(0f)
            effectProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 620),
            )
        }
    }

    ToyBlockCard(
        backgroundColor = PaperWhite.copy(alpha = 0.80f),
        shadowColor = if (plot.stage == GardenStage.BLOOMED) ToyLimeDeep else ToyMeadowDeep.copy(alpha = 0.45f),
        borderColor = if (plot.stage == GardenStage.BLOOMED) ToySun else ToyMeadow.copy(alpha = 0.55f),
        cornerRadius = 28.dp,
        depth = 8.dp,
        bounceTrigger = plot.bounceTrigger,
        testTag = "garden_plot_${plot.slotIndex}",
        onClick = onClick,
        modifier = modifier
            .rotate(wiggle.value)
            .semantics { contentDescription = accessibilityText },
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            GardenPlotIllustration(
                stage = plot.stage,
                plantKind = plot.plantKind,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp, vertical = 14.dp),
            )

            GardenPlotWeatherOverlay(
                effectKind = plot.lastEffectKind,
                progress = effectProgress.value,
                modifier = Modifier.fillMaxSize(),
            )

            if (plot.stage == GardenStage.BLOOMED) {
                SparkleBurstOverlay(
                    trigger = plot.effectTrigger,
                    burstColors = listOf(ToySun, ToyCoral, ToySky, ToyMeadow, ToyOrange),
                )
            }
        }
    }
}

private fun DrawScope.drawGardenBackdrop() {
    val w = size.width
    val h = size.height
    val cloudColor = PaperWhite.copy(alpha = 0.65f)
    listOf(
        Triple(w * 0.12f, h * 0.16f, size.minDimension * 0.065f),
        Triple(w * 0.88f, h * 0.18f, size.minDimension * 0.072f),
    ).forEach { (cx, cy, r) ->
        drawCircle(cloudColor, r, Offset(cx, cy))
        drawCircle(cloudColor, r * 0.78f, Offset(cx - r * 0.82f, cy + r * 0.20f))
        drawCircle(cloudColor, r * 0.72f, Offset(cx + r * 0.82f, cy + r * 0.22f))
    }
    // Gentle rolling sunny hillside in the lower half
    drawCircle(
        color = ToyMeadow.copy(alpha = 0.18f),
        radius = w * 0.42f,
        center = Offset(w * 0.22f, h * 1.15f),
    )
    drawCircle(
        color = ToyLime.copy(alpha = 0.22f),
        radius = w * 0.46f,
        center = Offset(w * 0.80f, h * 1.18f),
    )
}
