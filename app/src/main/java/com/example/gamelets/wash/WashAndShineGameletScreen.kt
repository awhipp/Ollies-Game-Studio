package com.example.gamelets.wash

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.SoundEffect
import com.example.gamelets.GameletAudioCallbacks
import com.example.gamelets.LaunchFrameTicker
import com.example.gamelets.stickers.StickerArtwork
import com.example.ui.components.SparkleBurstOverlay
import com.example.ui.components.ToyPillButton
import com.example.ui.theme.InkNavy
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.SoftBorder
import com.example.ui.theme.ToyAqua
import com.example.ui.theme.ToyAquaDeep
import com.example.ui.theme.ToyAquaSoft
import com.example.ui.theme.ToyMeadow
import com.example.ui.theme.ToySky
import com.example.ui.theme.ToySkySoft
import com.example.ui.theme.ToySun
import com.example.ui.theme.ToySunDeep
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private const val POP_SFX_COOLDOWN_MS = 85L
private const val BLOB_POP_DURATION_SEC = 0.24f

private data class PoppingBlobAnim(
    val blob: MessBlob,
    val messKind: MessKind,
    val ageSec: Float = 0f,
)

/**
 * Scrub-to-clean reveal gamelet. Toddlers wipe or tap away chunky mud, soapy
 * foam, or cosmic dust blobs covering beloved studio illustrations. Crossing
 * 85% cleared auto-pops remaining specks and celebrates with SFX-only sparkles
 * plus an animated "All Clean!" visual banner.
 */
@Composable
fun WashAndShineGameletScreen(
    audio: GameletAudioCallbacks,
    modifier: Modifier = Modifier,
) {
    val resources = LocalResources.current
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current

    var state by remember { mutableStateOf(createInitialWashState()) }
    var stageSize by remember { mutableStateOf(IntSize.Zero) }
    var activeFingerPos by remember { mutableStateOf<Offset?>(null) }
    var lastPopSfxMs by remember { mutableLongStateOf(0L) }
    var simTimeMs by remember { mutableFloatStateOf(0f) }

    val poppingBlobs = remember { mutableStateListOf<PoppingBlobAnim>() }

    // Advance shrinking pop animations and track throttled scrub audio clock
    LaunchFrameTicker { dtSec ->
        simTimeMs += dtSec * 1000f
        if (poppingBlobs.isNotEmpty()) {
            var idx = poppingBlobs.lastIndex
            while (idx >= 0) {
                val updated = poppingBlobs[idx].copy(ageSec = poppingBlobs[idx].ageSec + dtSec)
                if (updated.ageSec >= BLOB_POP_DURATION_SEC) {
                    poppingBlobs.removeAt(idx)
                } else {
                    poppingBlobs[idx] = updated
                }
                idx -= 1
            }
        }
    }

    // Play a cheerful ascending pentatonic chime flourish (SFX-only, no TTS) on completion
    LaunchedEffect(state.celebrationTrigger) {
        if (state.celebrationTrigger > 0) {
            audio.playEffect(SoundEffect.SPARKLE)
            delay(110L)
            audio.playNote(4)
            delay(95L)
            audio.playNote(5)
            delay(95L)
            audio.playNote(7)
        }
    }

    fun subjectLabel(subjectId: String): String = when (subjectId) {
        "dog" -> resources.getString(R.string.animal_dog)
        "duck" -> resources.getString(R.string.animal_duck)
        "dino" -> resources.getString(R.string.popup_friend_dino)
        "rocket" -> resources.getString(R.string.stickers_item_rocket)
        "whale" -> resources.getString(R.string.stickers_item_whale)
        else -> subjectId
    }

    fun queuePopAnims(previousBlobs: List<MessBlob>, clearedIds: List<Int>, messKind: MessKind) {
        if (clearedIds.isEmpty()) return
        val idSet = clearedIds.toSet()
        previousBlobs.forEach { blob ->
            if (blob.id in idSet) {
                poppingBlobs.add(PoppingBlobAnim(blob = blob, messKind = messKind))
            }
        }
        // Cap simultaneous pop animations so wild multi-touch stays silky smooth
        while (poppingBlobs.size > 40) {
            poppingBlobs.removeAt(0)
        }
    }

    val latestState by rememberUpdatedState(state)
    val latestStageSize by rememberUpdatedState(stageSize)

    // Auto-advance sequentially to the next friend after a short celebration pause (SFX-only)
    LaunchedEffect(state.isComplete, state.round) {
        if (state.isComplete) {
            delay(WASH_AUTO_ADVANCE_DELAY_MS)
            poppingBlobs.clear()
            state = advanceWashSubject(latestState)
            audio.playEffect(SoundEffect.WATER_SPRINKLE)
        }
    }
    val spongeRadiusPx = with(density) { 26.dp.toPx() }
    val canvasDesc = stringResource(R.string.wash_canvas_description)
    val cleanPercent = (state.clearedFraction * 100f).roundToInt().coerceIn(0, 100)
    val animatedProgress by animateFloatAsState(
        targetValue = state.clearedFraction.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "washProgressBar",
    )
    val progressDesc = stringResource(R.string.wash_progress_description, cleanPercent)

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Slim clean-progress meter bar right beneath the stage header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(22.dp)
                    .testTag("wash_progress_bar")
                    .semantics { contentDescription = progressDesc }
                    .clip(RoundedCornerShape(50))
                    .background(PaperWhite)
                    .padding(3.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(animatedProgress)
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(ToyAqua, ToySky, ToyMeadow),
                            ),
                        ),
                )
            }

            Surface(
                shape = CircleShape,
                color = if (state.isComplete) ToySun else ToyAquaSoft,
                border = BorderStroke(2.dp, if (state.isComplete) InkNavy else ToyAqua),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = if (state.isComplete) InkNavy else ToyAquaDeep,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "$cleanPercent%",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (state.isComplete) InkNavy else ToyAquaDeep,
                    )
                }
            }
        }

        // Main scrub-to-clean interactive stage card
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = PaperWhite,
            border = BorderStroke(4.dp, if (state.isComplete) ToySun else SoftBorder),
            shadowElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .testTag("wash_canvas")
                .semantics { contentDescription = canvasDesc },
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(26.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                ToySkySoft.copy(alpha = 0.55f),
                                PaperWhite,
                                ToyAquaSoft.copy(alpha = 0.45f),
                            ),
                        ),
                    )
                    .onSizeChanged { stageSize = it }
                    .pointerInput(Unit) {
                        fun applyScrub(position: Offset) {
                            val sizeSnapshot = latestStageSize
                            if (sizeSnapshot.width <= 0 || sizeSnapshot.height <= 0) return
                            val (xNorm, yNorm) = mapWashPointerToNorm(
                                x = position.x,
                                y = position.y,
                                width = sizeSnapshot.width.toFloat(),
                                height = sizeSnapshot.height.toFloat(),
                            )
                            val current = latestState
                            val result = scrubAt(current, xNorm, yNorm)
                            if (result.clearedBlobIds.isNotEmpty() || result.autoClearedBlobIds.isNotEmpty()) {
                                queuePopAnims(
                                    previousBlobs = current.blobs,
                                    clearedIds = result.clearedBlobIds + result.autoClearedBlobIds,
                                    messKind = current.activeSubject.messKind,
                                )
                                state = result.nextState
                                val nowMs = simTimeMs.toLong()
                                if (result.didComplete) {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                } else if (nowMs - lastPopSfxMs >= POP_SFX_COOLDOWN_MS) {
                                    lastPopSfxMs = nowMs
                                    audio.playEffect(SoundEffect.POP)
                                }
                            }
                        }

                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            if (latestState.isComplete) return@awaitEachGesture
                            down.consume()
                            activeFingerPos = down.position
                            applyScrub(down.position)
                            drag(down.id) { change ->
                                change.consume()
                                activeFingerPos = change.position
                                applyScrub(change.position)
                            }
                            activeFingerPos = null
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                // Underlying shiny storybook illustration reused from studio catalog
                Box(
                    modifier = Modifier
                        .fillMaxHeight(0.76f)
                        .aspectRatio(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Crossfade(
                        targetState = state.activeSubjectId,
                        animationSpec = tween(durationMillis = 300),
                        label = "washSubjectCrossfade",
                    ) { subjectId ->
                        StickerArtwork(
                            stickerId = subjectId,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }

                // Active mess layer + shrinking pop-out blobs + floating sponge cursor
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val side = minOf(size.width, size.height)
                    val left = (size.width - side) / 2f
                    val top = (size.height - side) / 2f
                    val messKind = state.activeSubject.messKind

                    state.blobs.forEach { blob ->
                        if (!blob.cleared) {
                            drawMessBlob(
                                messKind = messKind,
                                center = Offset(left + blob.xNorm * side, top + blob.yNorm * side),
                                radius = blob.radiusNorm * side,
                                shadeVariant = blob.shadeVariant,
                                shapeSeed = blob.shapeSeed,
                            )
                        }
                    }

                    poppingBlobs.forEach { anim ->
                        val t = (anim.ageSec / BLOB_POP_DURATION_SEC).coerceIn(0f, 1f)
                        val scale = 1f + 0.16f * (1f - t) - t * 0.92f
                        drawMessBlob(
                            messKind = anim.messKind,
                            center = Offset(left + anim.blob.xNorm * side, top + anim.blob.yNorm * side),
                            radius = anim.blob.radiusNorm * side,
                            shadeVariant = anim.blob.shadeVariant,
                            shapeSeed = anim.blob.shapeSeed,
                            scale = scale.coerceAtLeast(0.05f),
                            alpha = (1f - t).coerceIn(0f, 1f),
                        )
                    }

                    activeFingerPos?.let { pos ->
                        drawSpongeCursor(center = pos, radius = spongeRadiusPx)
                    }
                }

                // Celebratory sparkle burst when the picture shines clean
                SparkleBurstOverlay(
                    trigger = state.celebrationTrigger,
                    burstColors = listOf(ToySun, ToyAqua, ToySky, ToyMeadow, PaperWhite),
                    modifier = Modifier.fillMaxSize(),
                )

                // Animated visual-only "All Clean!" celebration banner (zero TTS chatter)
                androidx.compose.animation.AnimatedVisibility(
                    visible = state.isComplete,
                    enter = scaleIn(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                    ) + fadeIn(),
                    exit = scaleOut() + fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 18.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = ToySun,
                        border = BorderStroke(3.dp, InkNavy),
                        shadowElevation = 6.dp,
                        modifier = Modifier.testTag("wash_clean_banner"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = InkNavy,
                                modifier = Modifier.size(26.dp),
                            )
                            Text(
                                text = stringResource(R.string.wash_clean_badge),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = InkNavy,
                            )
                        }
                    }
                }

                // Prominent centered Play Again button while "All Clean!" is displayed
                androidx.compose.animation.AnimatedVisibility(
                    visible = state.isComplete,
                    enter = scaleIn(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                    ) + fadeIn(),
                    exit = scaleOut() + fadeOut(),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 18.dp),
                ) {
                    ToyPillButton(
                        text = stringResource(R.string.wash_play_again),
                        onClick = {
                            poppingBlobs.clear()
                            state = playAgainWash(state)
                            audio.playEffect(SoundEffect.WATER_SPRINKLE)
                        },
                        backgroundColor = ToySun,
                        shadowColor = ToySunDeep,
                        contentColor = InkNavy,
                        icon = Icons.Rounded.Refresh,
                        contentPadding = PaddingValues(horizontal = 32.dp, vertical = 14.dp),
                        testTag = "wash_clean_play_again_button",
                    )
                }
            }
        }

        // Bottom strip: 5 picture selector pills + prominent one-tap Play Again button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(74.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DefaultWashSubjects.forEach { subject ->
                val isSelected = state.activeSubjectId == subject.id
                val label = subjectLabel(subject.id)
                val desc = stringResource(R.string.wash_subject_description, label)
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = if (isSelected) ToyAqua else PaperWhite,
                    border = BorderStroke(
                        width = if (isSelected) 3.dp else 2.dp,
                        color = if (isSelected) InkNavy else SoftBorder,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("wash_subject_${subject.id}")
                        .clip(RoundedCornerShape(22.dp))
                        .clickable(role = Role.Button) {
                            poppingBlobs.clear()
                            state = selectWashSubject(state, subject.id)
                            if (subject.isAnimal) {
                                audio.speakAnimal(subject.id, label)
                            } else {
                                audio.speakPrompt(label)
                            }
                        }
                        .semantics {
                            contentDescription = desc
                            selected = isSelected
                        },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSelected) PaperWhite.copy(alpha = 0.92f) else ToyAquaSoft.copy(alpha = 0.45f))
                                .padding(4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            StickerArtwork(
                                stickerId = subject.id,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        Text(
                            text = label,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) PaperWhite else InkNavy,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                }
            }

            ToyPillButton(
                text = stringResource(R.string.wash_play_again),
                onClick = {
                    poppingBlobs.clear()
                    state = playAgainWash(state)
                    audio.playEffect(SoundEffect.WATER_SPRINKLE)
                },
                backgroundColor = ToySun,
                shadowColor = ToySunDeep,
                contentColor = InkNavy,
                icon = Icons.Rounded.Refresh,
                testTag = "wash_play_again_button",
                modifier = Modifier.fillMaxHeight(),
            )
        }
    }
}
