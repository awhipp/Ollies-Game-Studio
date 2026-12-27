package com.example.gamelets.minitown

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.SoundEffect
import com.example.gamelets.GameletAudioCallbacks
import com.example.gamelets.LaunchFrameTicker
import com.example.ui.components.ToyPillButton
import com.example.ui.theme.InkNavy
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.SoftBorder
import com.example.ui.theme.ToyCobalt
import com.example.ui.theme.ToyCoral
import com.example.ui.theme.ToyCoralDeep
import com.example.ui.theme.ToyMeadow
import com.example.ui.theme.ToyMeadowDeep
import com.example.ui.theme.ToyOrange
import com.example.ui.theme.ToyOrangeDeep
import com.example.ui.theme.ToySky
import com.example.ui.theme.ToySun
import com.example.ui.theme.WarmSandSurface
import kotlin.math.roundToInt
import kotlin.math.sin

private data class VehicleButtonMeta(
    val type: VehicleType,
    val labelRes: Int,
    val activeColor: Color,
)

private val VehicleButtons = listOf(
    VehicleButtonMeta(VehicleType.TRAIN, R.string.minitown_vehicle_train, ToyCobalt),
    VehicleButtonMeta(VehicleType.BUS, R.string.minitown_vehicle_bus, ToySun),
    VehicleButtonMeta(VehicleType.FIRE_TRUCK, R.string.minitown_vehicle_fire_truck, ToyCoral),
)

/**
 * Offline Beep-Beep Track / Mini Town gamelet featuring a looping wooden track
 * / sunny road, 3 selectable vehicles, auto-cruise mode, and 5 interactive
 * scenery landmarks reusing studio animal friends and offline synthesized SFX.
 */
@Composable
fun MiniTownGameletScreen(
    audio: GameletAudioCallbacks,
    modifier: Modifier = Modifier,
) {
    val resources = LocalResources.current
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current

    var state by remember { mutableStateOf(createInitialMiniTownState()) }
    var playfieldSize by remember { mutableStateOf(IntSize.Zero) }

    LaunchFrameTicker { dtSec ->
        state = advanceMiniTown(state, dtSec)
    }

    fun vehicleLabel(type: VehicleType): String = when (type) {
        VehicleType.TRAIN -> resources.getString(R.string.minitown_vehicle_train)
        VehicleType.BUS -> resources.getString(R.string.minitown_vehicle_bus)
        VehicleType.FIRE_TRUCK -> resources.getString(R.string.minitown_vehicle_fire_truck)
    }

    val vehicleBounce = remember { Animatable(1f) }
    LaunchedEffect(state.vehicleBounceTrigger) {
        if (state.vehicleBounceTrigger > 0) {
            vehicleBounce.snapTo(1.18f)
            vehicleBounce.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Main town & looping track playfield
        Surface(
            shape = RoundedCornerShape(26.dp),
            border = BorderStroke(3.dp, SoftBorder),
            shadowElevation = 3.dp,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(24.dp))
                    .testTag("minitown_playfield")
                    .onSizeChanged { playfieldSize = it },
            ) {
                MiniTownTrackBackdrop(
                    vehicle = state.selectedVehicle,
                    modifier = Modifier.fillMaxSize(),
                )

                // 5 clickable town scenery landmarks
                SceneryHotspot(
                    sceneryId = SceneryId.CLOUD,
                    playfieldSize = playfieldSize,
                    hotspotSize = 112.dp,
                    crossingGateDown = state.crossingGateDown,
                    bounceCount = state.bounceCount(SceneryId.CLOUD),
                    description = stringResource(R.string.minitown_scenery_cloud_description),
                    onTap = {
                        state = tapScenery(state, SceneryId.CLOUD).first
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        audio.playEffect(SoundEffect.WATER_SPRINKLE)
                    },
                )
                SceneryHotspot(
                    sceneryId = SceneryId.TREE,
                    playfieldSize = playfieldSize,
                    hotspotSize = 108.dp,
                    crossingGateDown = state.crossingGateDown,
                    bounceCount = state.bounceCount(SceneryId.TREE),
                    description = stringResource(R.string.minitown_scenery_tree_description),
                    onTap = {
                        state = tapScenery(state, SceneryId.TREE).first
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        audio.playEffect(SoundEffect.POP)
                    },
                )
                SceneryHotspot(
                    sceneryId = SceneryId.BARN_COW,
                    playfieldSize = playfieldSize,
                    hotspotSize = 112.dp,
                    crossingGateDown = state.crossingGateDown,
                    bounceCount = state.bounceCount(SceneryId.BARN_COW),
                    description = stringResource(R.string.minitown_scenery_barn_cow_description),
                    onTap = {
                        state = tapScenery(state, SceneryId.BARN_COW).first
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        audio.speakAnimal("cow", resources.getString(R.string.animal_cow))
                    },
                )
                SceneryHotspot(
                    sceneryId = SceneryId.POND_DUCK,
                    playfieldSize = playfieldSize,
                    hotspotSize = 116.dp,
                    crossingGateDown = state.crossingGateDown,
                    bounceCount = state.bounceCount(SceneryId.POND_DUCK),
                    description = stringResource(R.string.minitown_scenery_pond_duck_description),
                    onTap = {
                        state = tapScenery(state, SceneryId.POND_DUCK).first
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        audio.speakAnimal("duck", resources.getString(R.string.animal_duck))
                    },
                )
                SceneryHotspot(
                    sceneryId = SceneryId.CROSSING_GATE,
                    playfieldSize = playfieldSize,
                    hotspotSize = 112.dp,
                    crossingGateDown = state.crossingGateDown,
                    bounceCount = state.bounceCount(SceneryId.CROSSING_GATE),
                    description = stringResource(
                        if (state.crossingGateDown) {
                            R.string.minitown_scenery_crossing_gate_down_description
                        } else {
                            R.string.minitown_scenery_crossing_gate_up_description
                        },
                    ),
                    onTap = {
                        state = tapScenery(state, SceneryId.CROSSING_GATE).first
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        audio.playEffect(SoundEffect.CROSSING_DING)
                    },
                )

                // Smoke puffs and cheerful sparkles
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawPuffParticles(this, state.puffs)
                }

                // Moving chunky vehicle sprite on the loop
                val pose = sampleTrackPose(state.trackProgress)
                val vehicleW = 112.dp
                val vehicleH = 82.dp
                val vehicleWPx = with(density) { vehicleW.toPx() }
                val vehicleHPx = with(density) { vehicleH.toPx() }
                val bobPx = if (state.isMoving) {
                    sin(state.elapsedSec * 14f) * with(density) { 4.dp.toPx() }
                } else {
                    0f
                }
                val vehicleDesc = stringResource(
                    R.string.minitown_vehicle_description,
                    vehicleLabel(state.selectedVehicle),
                )
                val interactionSource = remember { MutableInteractionSource() }

                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = (pose.xNorm * playfieldSize.width - vehicleWPx / 2f).roundToInt(),
                                y = (pose.yNorm * playfieldSize.height - vehicleHPx / 2f + bobPx).roundToInt(),
                            )
                        }
                        .size(vehicleW, vehicleH)
                        .graphicsLayer {
                            scaleX = (if (pose.facingLeft) -1f else 1f) * vehicleBounce.value
                            scaleY = vehicleBounce.value
                        }
                        .testTag("minitown_vehicle_sprite")
                        .semantics {
                            contentDescription = vehicleDesc
                            role = Role.Button
                        }
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = {
                                state = triggerHonk(triggerGo(state))
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                audio.playEffect(state.selectedVehicle.soundEffect)
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    VehicleIllustration(
                        vehicle = state.selectedVehicle,
                        wheelPhaseRad = state.wheelPhaseRad,
                        sirenActive = state.isSirenActive,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }

        // Bottom control bar: Vehicle selector pills (left) | Go!, Honk!, Cruise (right)
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = WarmSandSurface,
            border = BorderStroke(2.5.dp, SoftBorder),
            modifier = Modifier
                .fillMaxWidth()
                .height(80.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    VehicleButtons.forEach { item ->
                        val isSelected = state.selectedVehicle == item.type
                        val label = stringResource(item.labelRes)
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isSelected) item.activeColor else PaperWhite,
                            border = BorderStroke(
                                width = if (isSelected) 3.dp else 2.dp,
                                color = if (isSelected) InkNavy else SoftBorder,
                            ),
                            shadowElevation = if (isSelected) 4.dp else 1.dp,
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("minitown_vehicle_${item.type.id}")
                                .clip(RoundedCornerShape(50))
                                .clickable(role = Role.Button) {
                                    state = selectVehicle(state, item.type)
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    audio.playEffect(item.type.soundEffect)
                                    audio.speakPrompt(label)
                                }
                                .semantics { selected = isSelected },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                VehicleIllustration(
                                    vehicle = item.type,
                                    wheelPhaseRad = 0f,
                                    sirenActive = false,
                                    modifier = Modifier.size(40.dp, 30.dp),
                                )
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = when {
                                        isSelected && item.type == VehicleType.BUS -> InkNavy
                                        isSelected -> PaperWhite
                                        else -> InkNavy
                                    },
                                )
                            }
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ToyPillButton(
                        text = stringResource(R.string.minitown_go),
                        onClick = {
                            state = triggerGo(state)
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            audio.playEffect(state.selectedVehicle.soundEffect)
                        },
                        backgroundColor = ToyMeadow,
                        shadowColor = ToyMeadowDeep,
                        icon = Icons.Rounded.PlayArrow,
                        testTag = "minitown_go_button",
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                    )
                    ToyPillButton(
                        text = stringResource(R.string.minitown_honk),
                        onClick = {
                            state = triggerHonk(state)
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            audio.playEffect(state.selectedVehicle.soundEffect)
                        },
                        backgroundColor = ToyOrange,
                        shadowColor = ToyOrangeDeep,
                        icon = Icons.Rounded.Campaign,
                        testTag = "minitown_honk_button",
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                    )

                    val cruiseLabel = stringResource(R.string.minitown_cruise)
                    val cruiseDesc = stringResource(
                        if (state.isAutoCruising) {
                            R.string.minitown_cruise_on_description
                        } else {
                            R.string.minitown_cruise_off_description
                        },
                    )
                    ToyPillButton(
                        text = cruiseLabel,
                        onClick = {
                            state = toggleAutoCruise(state)
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            audio.playEffect(SoundEffect.POP)
                        },
                        backgroundColor = if (state.isAutoCruising) ToyCoral else ToySky,
                        shadowColor = if (state.isAutoCruising) ToyCoralDeep else ToyCobalt,
                        icon = if (state.isAutoCruising) Icons.Rounded.Pause else Icons.Rounded.Loop,
                        testTag = "minitown_cruise_toggle",
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                        modifier = Modifier.semantics {
                            contentDescription = cruiseDesc
                            selected = state.isAutoCruising
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun SceneryHotspot(
    sceneryId: SceneryId,
    playfieldSize: IntSize,
    hotspotSize: Dp,
    crossingGateDown: Boolean,
    bounceCount: Int,
    description: String,
    onTap: () -> Unit,
) {
    val density = LocalDensity.current
    val sizePx = with(density) { hotspotSize.toPx() }
    val bounce = remember { Animatable(1f) }
    val sway = remember { Animatable(0f) }

    LaunchedEffect(bounceCount) {
        if (bounceCount > 0) {
            bounce.snapTo(1.16f)
            if (sceneryId == SceneryId.TREE) {
                sway.snapTo(12f)
            }
            bounce.animateTo(1f, spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMedium))
            if (sceneryId == SceneryId.TREE) {
                sway.animateTo(0f, spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMedium))
            }
        }
    }

    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .offset {
                IntOffset(
                    x = (sceneryId.xNorm * playfieldSize.width - sizePx / 2f).roundToInt(),
                    y = (sceneryId.yNorm * playfieldSize.height - sizePx / 2f).roundToInt(),
                )
            }
            .size(hotspotSize)
            .scale(bounce.value)
            .rotate(sway.value)
            .testTag("minitown_scenery_${sceneryId.id}")
            .semantics {
                contentDescription = description
                role = Role.Button
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onTap,
            ),
        contentAlignment = Alignment.Center,
    ) {
        SceneryLandmarkArtwork(
            sceneryId = sceneryId,
            crossingGateDown = crossingGateDown,
            modifier = Modifier.fillMaxSize(),
        )
    }
}
