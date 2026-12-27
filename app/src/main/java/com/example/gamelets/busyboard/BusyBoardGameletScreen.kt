package com.example.gamelets.busyboard

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.SoundEffect
import com.example.gamelets.GameletAudioCallbacks
import com.example.gamelets.LaunchFrameTicker
import com.example.ui.components.SparkleBurstOverlay
import com.example.ui.theme.InkNavy
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.ToyBerry
import com.example.ui.theme.ToyCoral
import com.example.ui.theme.ToyHoney
import com.example.ui.theme.ToyMeadow
import com.example.ui.theme.ToySky
import com.example.ui.theme.ToySun
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.hypot

private val BirchBoardDay = Color(0xFFF6DFB0)
private val BirchFrameDay = Color(0xFFD5A86A)
private val TwilightBoardNight = Color(0xFF233058)
private val TwilightFrameNight = Color(0xFF17203D)
private val TileDaySurface = PaperWhite.copy(alpha = 0.96f)
private val TileNightSurface = Color(0xFFDFE8F6)
private val TileBorderNight = Color(0xFFCAD8F2)
private val GADGET_CANVAS_PADDING = 14.dp
private const val DRAG_SFX_COOLDOWN_MS = 55L
private const val SIM_TIME_WRAP_SEC = 1000f

/**
 * Offline Montessori-inspired Toddler Busy Board featuring 6 oversized tactile
 * gadgets (light switch, doorbell, interlocked gears, springy boing button,
 * zipper pull, sliding latch) with pure synthesized SFX and ZERO TTS chatter.
 */
@Composable
fun BusyBoardGameletScreen(
    audio: GameletAudioCallbacks,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current

    // MutableState holder ensures rapid drag gestures read uncommitted updates synchronously
    val stateHolder = remember { mutableStateOf(createInitialBusyBoardState()) }
    val state = stateHolder.value
    val gearsDraggingHolder = remember { mutableStateOf(false) }
    var simTimeSec by remember { mutableFloatStateOf(0f) }

    val latestAudio by rememberUpdatedState(audio)
    val dragSlopPx by rememberUpdatedState(with(density) { 8.dp.toPx() })
    val gearDeadzonePx by rememberUpdatedState(with(density) { 20.dp.toPx() })
    val canvasPadPx by rememberUpdatedState(with(density) { GADGET_CANVAS_PADDING.toPx() })

    LaunchFrameTicker { dtSec ->
        val current = stateHolder.value
        if (!current.lightOn) {
            simTimeSec = (simTimeSec + dtSec) % SIM_TIME_WRAP_SEC
        }
        val stepped = stepBusyBoard(
            state = current,
            rawDtSec = dtSec,
            integrateGears = !gearsDraggingHolder.value,
        )
        if (stepped != current) {
            stateHolder.value = stepped
        }
    }

    val boardBg by animateColorAsState(
        targetValue = if (state.lightOn) BirchBoardDay else TwilightBoardNight,
        animationSpec = tween(durationMillis = 360),
        label = "busyBoardBg",
    )
    val frameBorder by animateColorAsState(
        targetValue = if (state.lightOn) BirchFrameDay else TwilightFrameNight,
        animationSpec = tween(durationMillis = 360),
        label = "busyBoardFrame",
    )
    val tileSurface by animateColorAsState(
        targetValue = if (state.lightOn) TileDaySurface else TileNightSurface,
        animationSpec = tween(durationMillis = 360),
        label = "busyBoardTile",
    )
    val tileBorder by animateColorAsState(
        targetValue = if (state.lightOn) InkNavy else TileBorderNight,
        animationSpec = tween(durationMillis = 360),
        label = "busyBoardTileBorder",
    )

    val switchDesc = stringResource(
        if (state.lightOn) R.string.busyboard_switch_on_description else R.string.busyboard_switch_off_description,
    )
    val doorbellDesc = stringResource(R.string.busyboard_doorbell_description)
    val gearsDesc = stringResource(R.string.busyboard_gears_description)
    val springDesc = stringResource(R.string.busyboard_spring_description)
    val zipperDesc = stringResource(
        if (state.zipperProgress >= 0.5f) R.string.busyboard_zipper_open_description else R.string.busyboard_zipper_closed_description,
    )
    val latchDesc = stringResource(
        if (state.latchOpen) R.string.busyboard_latch_open_description else R.string.busyboard_latch_closed_description,
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(34.dp),
            color = boardBg,
            border = BorderStroke(6.dp, frameBorder),
            shadowElevation = 6.dp,
            modifier = Modifier
                .fillMaxSize()
                .testTag("busyboard_stage"),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                BusyBoardBackdropCanvas(
                    lightOn = state.lightOn,
                    simTimeSec = if (state.lightOn) 0f else simTimeSec,
                    modifier = Modifier.fillMaxSize(),
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 26.dp, vertical = 22.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    // Row 1: Light Switch, Doorbell, Spinning Gears
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                    ) {
                        // 1. Light switch
                        GadgetPanel(
                            surfaceColor = tileSurface,
                            borderColor = tileBorder,
                            accentColor = ToyHoney,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .testTag("busyboard_light_switch")
                                .clearAndSetSemantics {
                                    contentDescription = switchDesc
                                    role = Role.Button
                                    onClick(label = switchDesc) {
                                        stateHolder.value = toggleLightSwitch(stateHolder.value)
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        latestAudio.playEffect(SoundEffect.SWITCH_CLICK)
                                        true
                                    }
                                }
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {
                                        stateHolder.value = toggleLightSwitch(stateHolder.value)
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        latestAudio.playEffect(SoundEffect.SWITCH_CLICK)
                                    },
                                ),
                        ) {
                            LightSwitchGadgetCanvas(
                                lightOn = state.lightOn,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = GADGET_CANVAS_PADDING, vertical = 18.dp),
                            )
                        }

                        // 2. Doorbell
                        GadgetPanel(
                            surfaceColor = tileSurface,
                            borderColor = tileBorder,
                            accentColor = ToyCoral,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .testTag("busyboard_doorbell")
                                .clearAndSetSemantics {
                                    contentDescription = doorbellDesc
                                    role = Role.Button
                                    onClick(label = doorbellDesc) {
                                        stateHolder.value = pressDoorbell(stateHolder.value)
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        latestAudio.playEffect(SoundEffect.DOORBELL_CHIME)
                                        true
                                    }
                                }
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {
                                        stateHolder.value = pressDoorbell(stateHolder.value)
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        latestAudio.playEffect(SoundEffect.DOORBELL_CHIME)
                                    },
                                ),
                        ) {
                            DoorbellGadgetCanvas(
                                glowFraction = state.doorbellGlowSec / DOORBELL_GLOW_DURATION_SEC,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(GADGET_CANVAS_PADDING),
                            )
                            SparkleBurstOverlay(
                                trigger = state.doorbellPressCount,
                                burstColors = listOf(ToySun, ToyCoral, PaperWhite),
                            )
                        }

                        // 3. Spinning gears (tap impulse OR circular drag)
                        GadgetPanel(
                            surfaceColor = tileSurface,
                            borderColor = tileBorder,
                            accentColor = ToySky,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .testTag("busyboard_gears")
                                .clearAndSetSemantics {
                                    contentDescription = gearsDesc
                                    role = Role.Button
                                    onClick(label = gearsDesc) {
                                        stateHolder.value = tapSpinGears(stateHolder.value)
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        latestAudio.playEffect(SoundEffect.GEAR_CLICK)
                                        true
                                    }
                                }
                                .pointerInput(Unit) {
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        val centerX = size.width / 2f
                                        val centerY = size.height / 2f
                                        var prevAngle = atan2(down.position.y - centerY, down.position.x - centerX)
                                        var prevUptimeMs = down.uptimeMillis
                                        var lastSfxMs = -DRAG_SFX_COOLDOWN_MS
                                        var dragged = false

                                        try {
                                            val finishedCleanly = drag(down.id) { change ->
                                                val disp = hypot(
                                                    change.position.x - down.position.x,
                                                    change.position.y - down.position.y,
                                                )
                                                if (!dragged && disp > dragSlopPx) {
                                                    dragged = true
                                                    gearsDraggingHolder.value = true
                                                }
                                                if (dragged) {
                                                    val dx = change.position.x - centerX
                                                    val dy = change.position.y - centerY
                                                    val radius = hypot(dx, dy)
                                                    val curAngle = atan2(dy, dx)
                                                    if (radius >= gearDeadzonePx) {
                                                        var deltaRad = curAngle - prevAngle
                                                        if (deltaRad > PI) deltaRad -= (2.0 * PI).toFloat()
                                                        if (deltaRad < -PI) deltaRad += (2.0 * PI).toFloat()
                                                        val deltaDeg = (deltaRad * 180.0 / PI).toFloat()
                                                        val dtSec = ((change.uptimeMillis - prevUptimeMs) / 1000f)
                                                            .coerceIn(0.008f, 0.05f)
                                                        val (next, shouldClick) = dragSpinGears(
                                                            state = stateHolder.value,
                                                            deltaAngleDeg = deltaDeg,
                                                            deltaTimeSec = dtSec,
                                                        )
                                                        stateHolder.value = next
                                                        if (shouldClick && change.uptimeMillis - lastSfxMs >= DRAG_SFX_COOLDOWN_MS) {
                                                            lastSfxMs = change.uptimeMillis
                                                            latestAudio.playEffect(SoundEffect.GEAR_CLICK)
                                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        }
                                                    }
                                                    prevAngle = curAngle
                                                    prevUptimeMs = change.uptimeMillis
                                                    change.consume()
                                                }
                                            }
                                            if (!dragged && finishedCleanly) {
                                                stateHolder.value = tapSpinGears(stateHolder.value)
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                latestAudio.playEffect(SoundEffect.GEAR_CLICK)
                                            }
                                        } finally {
                                            gearsDraggingHolder.value = false
                                        }
                                    }
                                },
                        ) {
                            GearsGadgetCanvas(
                                gearAngleDeg = state.gearAngleDeg,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(12.dp),
                            )
                        }
                    }

                    // Row 2: Springy Boing Button, Zipper Pull, Sliding Latch
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                    ) {
                        // 4. Springy boing button
                        GadgetPanel(
                            surfaceColor = tileSurface,
                            borderColor = tileBorder,
                            accentColor = ToyBerry,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .testTag("busyboard_spring_button")
                                .clearAndSetSemantics {
                                    contentDescription = springDesc
                                    role = Role.Button
                                    onClick(label = springDesc) {
                                        stateHolder.value = pressSpringButton(stateHolder.value)
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        latestAudio.playEffect(SoundEffect.BOING)
                                        true
                                    }
                                }
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {
                                        stateHolder.value = pressSpringButton(stateHolder.value)
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        latestAudio.playEffect(SoundEffect.BOING)
                                    },
                                ),
                        ) {
                            SpringButtonGadgetCanvas(
                                springEnergy = state.springEnergy,
                                springPhase = state.springPhase,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(GADGET_CANVAS_PADDING),
                            )
                            SparkleBurstOverlay(
                                trigger = state.springWobbleCount,
                                burstColors = listOf(ToyBerry, ToySun, ToySky, PaperWhite),
                            )
                        }

                        // 5. Zipper pull (forgiving relative drag matching canvas track OR tap fallback)
                        GadgetPanel(
                            surfaceColor = tileSurface,
                            borderColor = tileBorder,
                            accentColor = ToyMeadow,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .testTag("busyboard_zipper")
                                .clearAndSetSemantics {
                                    contentDescription = zipperDesc
                                    role = Role.Button
                                    onClick(label = zipperDesc) {
                                        stateHolder.value = toggleZipperTapFallback(stateHolder.value)
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        latestAudio.playEffect(SoundEffect.ZIPPER_ZIP)
                                        true
                                    }
                                }
                                .pointerInput(Unit) {
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        val startProgress = stateHolder.value.zipperProgress
                                        var lastSfxMs = -DRAG_SFX_COOLDOWN_MS
                                        var dragged = false

                                        val finishedCleanly = drag(down.id) { change ->
                                            val disp = hypot(
                                                change.position.x - down.position.x,
                                                change.position.y - down.position.y,
                                            )
                                            if (!dragged && disp > dragSlopPx) {
                                                dragged = true
                                            }
                                            if (dragged && size.width > 0) {
                                                val canvasW = (size.width - canvasPadPx * 2f).coerceAtLeast(1f)
                                                val span = (canvasW * (ZIPPER_RIGHT_FRAC - ZIPPER_LEFT_FRAC)).coerceAtLeast(1f)
                                                val progress = startProgress + (change.position.x - down.position.x) / span
                                                val (next, crossed) = dragZipper(stateHolder.value, progress)
                                                stateHolder.value = next
                                                if (crossed && change.uptimeMillis - lastSfxMs >= DRAG_SFX_COOLDOWN_MS) {
                                                    lastSfxMs = change.uptimeMillis
                                                    latestAudio.playEffect(SoundEffect.ZIPPER_ZIP)
                                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                                change.consume()
                                            }
                                        }
                                        if (!dragged && finishedCleanly) {
                                            stateHolder.value = toggleZipperTapFallback(stateHolder.value)
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            latestAudio.playEffect(SoundEffect.ZIPPER_ZIP)
                                        }
                                    }
                                },
                        ) {
                            ZipperGadgetCanvas(
                                progress = state.zipperProgress,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(GADGET_CANVAS_PADDING),
                            )
                        }

                        // 6. Sliding wooden latch (1:1 relative drag matching bolt travel OR tap fallback)
                        GadgetPanel(
                            surfaceColor = tileSurface,
                            borderColor = tileBorder,
                            accentColor = ToyHoney,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .testTag("busyboard_latch")
                                .clearAndSetSemantics {
                                    contentDescription = latchDesc
                                    role = Role.Button
                                    onClick(label = latchDesc) {
                                        stateHolder.value = toggleLatchTapFallback(stateHolder.value)
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        latestAudio.playEffect(SoundEffect.LATCH_SNAP)
                                        true
                                    }
                                }
                                .pointerInput(Unit) {
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        val startProgress = stateHolder.value.latchSlideProgress
                                        var dragged = false

                                        val finishedCleanly = drag(down.id) { change ->
                                            val disp = hypot(
                                                change.position.x - down.position.x,
                                                change.position.y - down.position.y,
                                            )
                                            if (!dragged && disp > dragSlopPx) {
                                                dragged = true
                                            }
                                            if (dragged && size.width > 0) {
                                                val canvasW = (size.width - canvasPadPx * 2f).coerceAtLeast(1f)
                                                val span = (canvasW * (LATCH_BOLT_MAX_X_FRAC - LATCH_BOLT_MIN_X_FRAC)).coerceAtLeast(1f)
                                                val progress = startProgress + (change.position.x - down.position.x) / span
                                                stateHolder.value = dragLatch(stateHolder.value, progress)
                                                change.consume()
                                            }
                                        }
                                        if (dragged) {
                                            val (next, changed) = releaseLatch(
                                                state = stateHolder.value,
                                                cancelled = !finishedCleanly,
                                            )
                                            stateHolder.value = next
                                            if (changed) {
                                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                latestAudio.playEffect(SoundEffect.LATCH_SNAP)
                                            }
                                        } else if (finishedCleanly) {
                                            stateHolder.value = toggleLatchTapFallback(stateHolder.value)
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            latestAudio.playEffect(SoundEffect.LATCH_SNAP)
                                        }
                                    }
                                },
                        ) {
                            LatchGadgetCanvas(
                                slideProgress = state.latchSlideProgress,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(GADGET_CANVAS_PADDING),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GadgetPanel(
    surfaceColor: Color,
    borderColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = surfaceColor,
        border = BorderStroke(3.dp, borderColor),
        shadowElevation = 4.dp,
        modifier = modifier,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Crisp bottom accent strip tying each gadget into the toybox palette without washing contrast
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(10.dp)
                    .background(accentColor),
            )
            content()
        }
    }
}
