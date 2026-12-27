package com.example.gamelets.stickers

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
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
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.audio.SoundEffect
import com.example.gamelets.GameletAudioCallbacks
import com.example.ui.components.SparkleBurstOverlay
import com.example.ui.theme.InkNavy
import com.example.ui.theme.InkNavyMuted
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.SoftBorder
import com.example.ui.theme.ToyCoral
import com.example.ui.theme.ToyCoralSoft
import com.example.ui.theme.ToyIndigo
import com.example.ui.theme.ToyMeadow
import com.example.ui.theme.ToyMeadowDeep
import com.example.ui.theme.ToySky
import com.example.ui.theme.ToySkyDeep
import com.example.ui.theme.ToySun
import com.example.ui.theme.ToySunDeep
import com.example.ui.theme.WarmSandSurface
import kotlin.math.roundToInt

private data class BackdropChipMeta(
    val backdrop: StickerBackdrop,
    val labelRes: Int,
    val activeColor: Color,
    val activeShadow: Color,
    val swatchColor: Color,
)

private val BackdropChips = listOf(
    BackdropChipMeta(StickerBackdrop.FARM, R.string.stickers_backdrop_farm, ToyMeadow, ToyMeadowDeep, Color(0xFF7FD3FA)),
    BackdropChipMeta(StickerBackdrop.OCEAN, R.string.stickers_backdrop_ocean, ToySky, ToySkyDeep, Color(0xFF0A97C2)),
    BackdropChipMeta(StickerBackdrop.SPACE, R.string.stickers_backdrop_space, ToyIndigo, Color(0xFF28326D), Color(0xFF1F2657)),
    BackdropChipMeta(StickerBackdrop.SUNNY_PARK, R.string.stickers_backdrop_sunny_park, ToySun, ToySunDeep, Color(0xFF6EDB6B)),
)

/**
 * Offline digital felt-board sticker gamelet. Toddlers pick a storybook
 * backdrop, choose a chunky sticker from the tray, tap anywhere to stamp it,
 * tap placed stickers to bounce/bring to front, or drag them freely around.
 */
@Composable
fun StickerSceneGameletScreen(
    audio: GameletAudioCallbacks,
    modifier: Modifier = Modifier,
) {
    val resources = LocalResources.current
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current

    var state by remember { mutableStateOf(createInitialStickerSceneState()) }
    var sceneSize by remember { mutableStateOf(IntSize.Zero) }
    var lastBurstPos by remember { mutableStateOf<Offset?>(null) }
    var burstTrigger by remember { mutableIntStateOf(0) }

    val stickerSizeDp = 88.dp
    val stickerSizePx = with(density) { stickerSizeDp.toPx() }
    val dragSlopPx = with(density) { 6.dp.toPx() }

    fun stickerLabel(stickerId: String): String = when (stickerId) {
        "dog" -> resources.getString(R.string.animal_dog)
        "cat" -> resources.getString(R.string.animal_cat)
        "cow" -> resources.getString(R.string.animal_cow)
        "duck" -> resources.getString(R.string.animal_duck)
        "lion" -> resources.getString(R.string.animal_lion)
        "elephant" -> resources.getString(R.string.animal_elephant)
        "frog" -> resources.getString(R.string.animal_frog)
        "monkey" -> resources.getString(R.string.animal_monkey)
        "dino" -> resources.getString(R.string.popup_friend_dino)
        "star" -> resources.getString(R.string.shape_star)
        "sun" -> resources.getString(R.string.stickers_item_sun)
        "cloud" -> resources.getString(R.string.stickers_item_cloud)
        "rocket" -> resources.getString(R.string.stickers_item_rocket)
        "whale" -> resources.getString(R.string.stickers_item_whale)
        "tree" -> resources.getString(R.string.stickers_item_tree)
        else -> stickerId
    }

    fun announceSticker(stickerId: String) {
        val label = stickerLabel(stickerId)
        if (isAnimalSticker(stickerId)) {
            audio.speakAnimal(stickerId, label)
        } else {
            audio.speakPrompt(label)
        }
    }

    val capScale = remember { Animatable(1f) }
    LaunchedEffect(state.capBounceTrigger) {
        if (state.capBounceTrigger > 0) {
            capScale.snapTo(0.96f)
            capScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            )
        }
    }

    val latestState by rememberUpdatedState(state)
    val latestSceneSize by rememberUpdatedState(sceneSize)
    val latestStickerSizePx by rememberUpdatedState(stickerSizePx)
    val latestDragSlopPx by rememberUpdatedState(dragSlopPx)
    val latestAnnounceSticker by rememberUpdatedState<(String) -> Unit> { id -> announceSticker(id) }
    val latestAudio by rememberUpdatedState(audio)

    val canvasDescription = stringResource(R.string.stickers_canvas_description)

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Top strip: 4 backdrop selector pills on left, Undo + one-tap Clear on right
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BackdropChips.forEach { chip ->
                    val isSelected = state.backdrop == chip.backdrop
                    val label = stringResource(chip.labelRes)
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isSelected) chip.activeColor else PaperWhite,
                        border = BorderStroke(
                            width = if (isSelected) 3.dp else 2.dp,
                            color = if (isSelected) InkNavy else SoftBorder,
                        ),
                        shadowElevation = if (isSelected) 4.dp else 1.dp,
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("stickers_backdrop_${chip.backdrop.id}")
                            .clip(RoundedCornerShape(50))
                            .clickable(role = Role.Button) {
                                state = selectBackdrop(state, chip.backdrop)
                                audio.playEffect(SoundEffect.POP)
                            }
                            .semantics { selected = isSelected },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(chip.swatchColor)
                                    .padding(1.dp),
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = when {
                                    isSelected && chip.backdrop == StickerBackdrop.SUNNY_PARK -> InkNavy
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
                val undoLabel = stringResource(R.string.stickers_undo)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (state.canUndo) PaperWhite else WarmSandSurface,
                    border = BorderStroke(2.dp, SoftBorder),
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("stickers_undo_button")
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(role = Role.Button) {
                            val (next, didUndo) = undoStickerAction(state)
                            if (didUndo) {
                                state = next
                                audio.playEffect(SoundEffect.UNDO)
                            }
                        }
                        .semantics { contentDescription = undoLabel },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Undo,
                            contentDescription = null,
                            tint = if (state.canUndo) InkNavy else InkNavyMuted.copy(alpha = 0.45f),
                            modifier = Modifier.size(22.dp),
                        )
                        Text(
                            text = undoLabel,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (state.canUndo) InkNavy else InkNavyMuted.copy(alpha = 0.45f),
                        )
                    }
                }

                val clearLabel = stringResource(R.string.stickers_clear)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (state.stickers.isNotEmpty()) ToyCoralSoft else WarmSandSurface,
                    border = BorderStroke(2.dp, if (state.stickers.isNotEmpty()) ToyCoral else SoftBorder),
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("stickers_clear_button")
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(role = Role.Button) {
                            val (next, didClear) = clearStickers(state)
                            if (didClear) {
                                state = next
                                lastBurstPos = null
                                audio.playEffect(SoundEffect.CLEAR_PAGE)
                            }
                        }
                        .semantics { contentDescription = clearLabel },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteSweep,
                            contentDescription = null,
                            tint = if (state.stickers.isNotEmpty()) ToyCoral else InkNavyMuted.copy(alpha = 0.45f),
                            modifier = Modifier.size(22.dp),
                        )
                        Text(
                            text = clearLabel,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (state.stickers.isNotEmpty()) ToyCoral else InkNavyMuted.copy(alpha = 0.45f),
                        )
                    }
                }
            }
        }

        // Center felt-board scene canvas (pointerInput never keyed on mutable state)
        Surface(
            shape = RoundedCornerShape(26.dp),
            border = BorderStroke(3.dp, SoftBorder),
            shadowElevation = 3.dp,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .scale(capScale.value),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(24.dp))
                    .testTag("stickers_canvas")
                    .semantics { contentDescription = canvasDescription }
                    .onSizeChanged { sceneSize = it }
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val size = latestSceneSize
                            if (size.width <= 0 || size.height <= 0) return@awaitEachGesture
                            down.consume()

                            val widthF = size.width.toFloat()
                            val heightF = size.height.toFloat()
                            val downXNorm = (down.position.x / widthF).coerceIn(0f, 1f)
                            val downYNorm = (down.position.y / heightF).coerceIn(0f, 1f)
                            val hitHalfW = (latestStickerSizePx * 0.56f) / widthF
                            val hitHalfH = (latestStickerSizePx * 0.56f) / heightF

                            val hit = hitTestSticker(latestState, downXNorm, downYNorm, hitHalfW, hitHalfH)
                            val activeInstanceId: Long
                            val grabOffsetX: Float
                            val grabOffsetY: Float
                            var snapshotSaved: Boolean

                            if (hit != null) {
                                activeInstanceId = hit.instanceId
                                grabOffsetX = hit.xNorm * widthF - down.position.x
                                grabOffsetY = hit.yNorm * heightF - down.position.y
                                snapshotSaved = false
                                state = bringStickerToFront(latestState, hit.instanceId, bumpBounce = true)
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                latestAudio.playEffect(SoundEffect.POP)
                                latestAnnounceSticker(hit.stickerId)
                            } else {
                                val stamp = stampSticker(latestState, downXNorm, downYNorm)
                                state = stamp.nextState
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                latestAudio.playEffect(SoundEffect.POP)
                                if (!stamp.didStamp || stamp.placedSticker == null) {
                                    return@awaitEachGesture
                                }
                                activeInstanceId = stamp.placedSticker.instanceId
                                grabOffsetX = 0f
                                grabOffsetY = 0f
                                // Stamp already pushed an undo snapshot.
                                snapshotSaved = true
                                lastBurstPos = Offset(
                                    stamp.placedSticker.xNorm * widthF,
                                    stamp.placedSticker.yNorm * heightF,
                                )
                                burstTrigger++
                                latestAnnounceSticker(stamp.placedSticker.stickerId)
                            }

                            var movedDistance = 0f
                            val startPos = down.position
                            drag(down.id) { change ->
                                change.consume()
                                val dist = (change.position - startPos).getDistance()
                                if (dist > movedDistance) movedDistance = dist
                                if (movedDistance >= latestDragSlopPx) {
                                    var next = state
                                    if (!snapshotSaved) {
                                        next = pushUndoSnapshot(next)
                                        snapshotSaved = true
                                    }
                                    val targetX = (change.position.x + grabOffsetX) / widthF
                                    val targetY = (change.position.y + grabOffsetY) / heightF
                                    state = moveSticker(next, activeInstanceId, targetX, targetY)
                                }
                            }
                        }
                    },
            ) {
                StickerBackdropCanvas(
                    backdrop = state.backdrop,
                    modifier = Modifier.fillMaxSize(),
                )

                // Placed die-cut felt stickers rendered in zOrder
                state.stickers.forEach { placed ->
                    key(placed.instanceId) {
                        PlacedStickerNode(
                            sticker = placed,
                            sceneSize = sceneSize,
                            stickerSizeDp = stickerSizeDp.value,
                            stickerSizePx = stickerSizePx,
                            label = stickerLabel(placed.stickerId),
                        )
                    }
                }

                // Localized sparkle pop at the last stamped coordinate
                val burst = lastBurstPos
                if (burst != null && burstTrigger > 0) {
                    val burstSizePx = stickerSizePx * 1.65f
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    x = (burst.x - burstSizePx / 2f).roundToInt(),
                                    y = (burst.y - burstSizePx / 2f).roundToInt(),
                                )
                            }
                            .size(with(density) { burstSizePx.toDp() })
                            .zIndex(Float.MAX_VALUE),
                    ) {
                        SparkleBurstOverlay(trigger = burstTrigger)
                    }
                }
            }
        }

        // Bottom scrollable chunky sticker tray
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = WarmSandSurface,
            border = BorderStroke(2.5.dp, SoftBorder),
            modifier = Modifier
                .fillMaxWidth()
                .height(88.dp),
        ) {
            LazyRow(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("stickers_tray_row"),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items(
                    items = DefaultStickers,
                    key = { it.id },
                ) { def ->
                    val isSelected = state.selectedStickerId == def.id
                    val name = stickerLabel(def.id)
                    val description = stringResource(R.string.stickers_tray_item_description, name)
                    val scale by animateFloatAsState(
                        targetValue = if (isSelected) 1.07f else 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium,
                        ),
                        label = "trayStickerScale",
                    )
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = PaperWhite,
                        border = BorderStroke(
                            width = if (isSelected) 4.dp else 2.dp,
                            color = if (isSelected) ToySun else SoftBorder,
                        ),
                        shadowElevation = if (isSelected) 5.dp else 1.dp,
                        modifier = Modifier
                            .size(72.dp)
                            .scale(scale)
                            .testTag("stickers_tray_item_${def.id}")
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(role = Role.Button) {
                                state = selectSticker(state, def.id)
                                audio.playEffect(SoundEffect.POP)
                            }
                            .semantics {
                                contentDescription = description
                                selected = isSelected
                            },
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(7.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            StickerArtwork(
                                stickerId = def.id,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlacedStickerNode(
    sticker: PlacedSticker,
    sceneSize: IntSize,
    stickerSizeDp: Float,
    stickerSizePx: Float,
    label: String,
) {
    val bounce = remember { Animatable(1f) }
    LaunchedEffect(sticker.bounceTrigger) {
        if (sticker.bounceTrigger > 0) {
            bounce.snapTo(1.22f)
            bounce.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            )
        }
    }

    val placedDesc = stringResource(R.string.stickers_placed_description, label)

    Surface(
        shape = CircleShape,
        color = PaperWhite,
        border = BorderStroke(3.dp, InkNavy.copy(alpha = 0.25f)),
        shadowElevation = 5.dp,
        modifier = Modifier
            .zIndex(sticker.zOrder.toFloat())
            .offset {
                val cx = sticker.xNorm * sceneSize.width.toFloat()
                val cy = sticker.yNorm * sceneSize.height.toFloat()
                IntOffset(
                    x = (cx - stickerSizePx / 2f).roundToInt(),
                    y = (cy - stickerSizePx / 2f).roundToInt(),
                )
            }
            .size(stickerSizeDp.dp)
            .scale(bounce.value)
            .testTag("stickers_placed_${sticker.instanceId}")
            .semantics { contentDescription = placedDesc },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            contentAlignment = Alignment.Center,
        ) {
            StickerArtwork(
                stickerId = sticker.stickerId,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
