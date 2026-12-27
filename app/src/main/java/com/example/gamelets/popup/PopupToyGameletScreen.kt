package com.example.gamelets.popup

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.SoundEffect
import com.example.gamelets.GameletAudioCallbacks
import com.example.gamelets.learn.AnimalCards
import com.example.ui.components.SparkleBurstOverlay
import com.example.ui.components.ToyPillButton
import com.example.ui.theme.CreamBackground
import com.example.ui.theme.ToyCoral
import com.example.ui.theme.ToyIndigo
import com.example.ui.theme.ToyIndigoDeep
import com.example.ui.theme.ToyIndigoSoft
import com.example.ui.theme.ToyMeadow
import com.example.ui.theme.ToyMeadowDeep
import com.example.ui.theme.ToySky
import com.example.ui.theme.ToySun
import com.example.ui.theme.ToySunSoft
import kotlin.math.PI
import kotlin.math.atan2

/**
 * Offline Jack-in-the-Box surprise gamelet. Toddlers tap or spin the oversized
 * crank handle (or tap the closed box) to build anticipation note-by-note along
 * the pentatonic scale until BOING! — a springy surprise friend pops out.
 */
@Composable
fun PopupToyGameletScreen(
    audio: GameletAudioCallbacks,
    modifier: Modifier = Modifier,
) {
    val resources = LocalResources.current
    val haptics = LocalHapticFeedback.current
    val animalsById = remember { AnimalCards.associateBy { it.id } }

    var state by remember { mutableStateOf(createInitialPopupToyState()) }
    var crankAngleDeg by remember { mutableFloatStateOf(0f) }

    fun friendLabel(friendId: String): String {
        val animal = animalsById[friendId]
        return when {
            animal != null -> resources.getString(animal.labelRes)
            friendId == "dino" -> resources.getString(R.string.popup_friend_dino)
            friendId == "star" -> resources.getString(R.string.popup_friend_star)
            friendId == "rainbow_owl" -> resources.getString(R.string.popup_friend_owl)
            else -> resources.getString(R.string.popup_friend_star)
        }
    }

    fun speakFriend(friendId: String) {
        val label = friendLabel(friendId)
        if (isAnimalPopupFriend(friendId)) {
            audio.speakAnimal(animalId = friendId, text = label)
        } else {
            audio.speakPrompt(label)
        }
    }

    val handleCrank by rememberUpdatedState<() -> Unit> {
        val result = crankStep(state)
        state = result.nextState
        crankAngleDeg += 60f
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (result.didPop) {
            audio.playEffect(SoundEffect.BOING)
            audio.playEffect(SoundEffect.SPARKLE)
            speakFriend(result.friendId)
        } else if (result.nextState.isPopped) {
            // Cranked after already popped -> playful bounce on friend
            audio.playEffect(SoundEffect.BOING)
            speakFriend(result.friendId)
        } else {
            audio.playNote(result.noteIndex)
        }
    }

    val handleFriendTap by rememberUpdatedState<() -> Unit> {
        if (!state.isPopped) return@rememberUpdatedState
        state = tapPoppedFriend(state)
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        audio.playEffect(SoundEffect.BOING)
        speakFriend(state.currentFriendId)
    }

    val handleTuckIn by rememberUpdatedState<() -> Unit> {
        if (!state.isPopped && state.turnCount == 0) return@rememberUpdatedState
        state = tuckBackIn(state)
        crankAngleDeg = 0f
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        audio.playEffect(SoundEffect.UNDO)
    }

    val boxWobble = remember { Animatable(0f) }
    LaunchedEffect(state.wobbleTrigger) {
        if (state.wobbleTrigger > 0 && !state.isPopped) {
            val amplitude = 2.5f + state.turnCount * 1.6f
            val dir = if (state.wobbleTrigger % 2 == 0) 1f else -1f
            boxWobble.snapTo(dir * amplitude)
            boxWobble.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            )
        } else if (state.isPopped) {
            boxWobble.snapTo(0f)
        }
    }

    val friendBounce = remember { Animatable(1f) }
    LaunchedEffect(state.bounceTrigger) {
        if (state.bounceTrigger > 0 && state.isPopped) {
            friendBounce.snapTo(1.22f)
            friendBounce.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
        }
    }

    val lidAngleDeg by animateFloatAsState(
        targetValue = when {
            state.isPopped -> -118f
            state.turnCount == POPUP_STEPS_TO_OPEN - 1 -> -16f
            state.turnCount >= POPUP_STEPS_TO_OPEN - 2 -> -6f
            else -> 0f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "popupLidAngle",
    )

    val crankDisplayAngle by animateFloatAsState(
        targetValue = crankAngleDeg,
        animationSpec = spring(
            dampingRatio = 0.65f,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "popupCrankAngle",
    )

    val tuckButtonScale = remember { Animatable(1f) }
    LaunchedEffect(state.isPopped) {
        if (state.isPopped) {
            tuckButtonScale.snapTo(1.12f)
            tuckButtonScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            )
        }
    }

    val currentLabel = friendLabel(state.currentFriendId)
    val crankDescription = stringResource(R.string.popup_crank_description)
    val boxDescription = pluralStringResource(
        R.plurals.popup_box_description,
        POPUP_STEPS_TO_OPEN,
        state.turnCount,
        POPUP_STEPS_TO_OPEN,
    )
    val lidDescription = if (state.isPopped) {
        stringResource(R.string.popup_lid_open_description)
    } else {
        boxDescription
    }
    val friendDescription = stringResource(R.string.popup_friend_description, currentLabel)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(CreamBackground, ToyIndigoSoft, ToySunSoft.copy(alpha = 0.55f)),
                ),
            )
            .padding(horizontal = 24.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // Main stage: centered toybox + popped friend + oversized side crank handle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(36.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.Bottom,
        ) {
            // Surprise box assembly (friend + spring + hinged lid + decorated body)
            Box(
                modifier = Modifier
                    .width(340.dp)
                    .height(480.dp)
                    .graphicsLayer {
                        rotationZ = boxWobble.value
                        transformOrigin = TransformOrigin(0.5f, 0.96f)
                    },
                contentAlignment = Alignment.BottomCenter,
            ) {
                // Popped spring + surprise character behind the top rim
                androidx.compose.animation.AnimatedVisibility(
                    visible = state.isPopped,
                    enter = fadeIn() + scaleIn(
                        initialScale = 0.25f,
                        transformOrigin = TransformOrigin(0.5f, 1f),
                    ),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 6.dp),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(216.dp)
                                .scale(friendBounce.value)
                                .clip(CircleShape)
                                .testTag("popup_friend")
                                .semantics {
                                    contentDescription = friendDescription
                                    role = Role.Button
                                }
                                .clickable(role = Role.Button, onClick = { handleFriendTap() }),
                        ) {
                            PopupFriendIllustration(
                                friendId = state.currentFriendId,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        PopupSpringCanvas(
                            modifier = Modifier
                                .width(84.dp)
                                .height(68.dp),
                        )
                    }
                }

                // Celebration sparkle burst centered over the reveal area
                SparkleBurstOverlay(
                    trigger = state.sparkleTrigger,
                    burstColors = listOf(ToySun, ToyCoral, ToySky, ToyMeadow, ToyIndigo),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .size(280.dp),
                )

                // Hinged lid perched above the toybox body
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .offset(y = (-216).dp)
                        .width(284.dp)
                        .height(44.dp)
                        .graphicsLayer {
                            rotationZ = lidAngleDeg
                            transformOrigin = TransformOrigin(0.06f, 0.85f)
                        }
                        .testTag("popup_lid")
                        .semantics {
                            contentDescription = lidDescription
                            role = Role.Button
                        }
                        .clickable(
                            role = Role.Button,
                            onClick = {
                                if (state.isPopped) handleTuckIn() else handleCrank()
                            },
                        ),
                ) {
                    PopupToyboxLidCanvas(modifier = Modifier.fillMaxSize())
                }

                // Main decorated toybox body (tapping while closed also winds one turn)
                Surface(
                    color = androidx.compose.ui.graphics.Color.Transparent,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .width(268.dp)
                        .height(222.dp)
                        .testTag("popup_box")
                        .semantics {
                            contentDescription = boxDescription
                            role = Role.Button
                        }
                        .clickable(
                            role = Role.Button,
                            onClick = {
                                if (state.isPopped) handleFriendTap() else handleCrank()
                            },
                        ),
                ) {
                    PopupToyboxFrontCanvas(
                        turnCount = state.turnCount,
                        totalSteps = POPUP_STEPS_TO_OPEN,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            // Oversized chunky crank handle (supports both tap-crank & spin-crank)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .padding(bottom = 28.dp)
                    .size(224.dp)
                    .clip(CircleShape)
                    .testTag("popup_crank_handle")
                    .semantics {
                        contentDescription = crankDescription
                        role = Role.Button
                        onClick(label = crankDescription) {
                            handleCrank()
                            true
                        }
                    }
                    .pointerInput(Unit) {
                        val tracker = DragCrankTracker()
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val startAngle = atan2(down.position.y - cy, down.position.x - cx)
                            tracker.onDown(startAngle)
                            var triggeredDragSteps = 0

                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) {
                                    if (triggeredDragSteps == 0) {
                                        handleCrank()
                                    }
                                    tracker.onUp()
                                    break
                                }
                                val angle = atan2(change.position.y - cy, change.position.x - cx)
                                val steps = tracker.onMove(angle)
                                if (steps > 0) {
                                    triggeredDragSteps += steps
                                    repeat(steps.coerceAtMost(2)) {
                                        handleCrank()
                                    }
                                    change.consume()
                                }
                            }
                        }
                    },
            ) {
                PopupCrankKnobCanvas(
                    angleDeg = crankDisplayAngle,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        // Bottom control rail: SFX-only Tuck Back In! button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.Center,
        ) {
            ToyPillButton(
                text = stringResource(R.string.popup_tuck_in),
                onClick = { handleTuckIn() },
                backgroundColor = if (state.isPopped) ToyMeadow else ToyIndigo,
                shadowColor = if (state.isPopped) ToyMeadowDeep else ToyIndigoDeep,
                icon = Icons.Rounded.Replay,
                testTag = "popup_tuck_in_button",
                contentPadding = PaddingValues(horizontal = 30.dp, vertical = 14.dp),
                modifier = Modifier.scale(tuckButtonScale.value),
            )
        }
    }
}
