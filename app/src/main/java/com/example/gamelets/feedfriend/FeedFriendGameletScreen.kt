package com.example.gamelets.feedfriend

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.SoundEffect
import com.example.gamelets.GameletAudioCallbacks
import com.example.gamelets.LaunchFrameTicker
import com.example.ui.components.SparkleBurstOverlay
import com.example.ui.theme.CreamBackground
import com.example.ui.theme.InkNavy
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.SoftBorder
import com.example.ui.theme.ToyBerry
import com.example.ui.theme.ToyCoral
import com.example.ui.theme.ToyEmerald
import com.example.ui.theme.ToyEmeraldSoft
import com.example.ui.theme.ToyMeadow
import com.example.ui.theme.ToyOrange
import com.example.ui.theme.ToyPink
import com.example.ui.theme.ToySky
import com.example.ui.theme.ToySun
import com.example.ui.theme.WarmSandSurface
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

private val TRAY_RESERVED_DP = 150.dp

/**
 * Offline pretend-play feeding gamelet. Toddlers either drag chunky snacks to
 * the Dino's generous magnetic mouth or simply tap any snack to watch it arc
 * right in for a playful CHOMP sound, bare food name, belly bounce, and sparkles.
 */
@Composable
fun FeedFriendGameletScreen(
    audio: GameletAudioCallbacks,
    modifier: Modifier = Modifier,
) {
    val resources = LocalResources.current
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current

    // MutableState boxes allow pointer gestures and ticker frames to read/write
    // live state synchronously without losing updates between recompositions.
    val stateHolder = remember { mutableStateOf(createInitialFeedFriendState()) }
    val state = stateHolder.value
    val stageRootOffsetHolder = remember { mutableStateOf(Offset.Zero) }
    val stageSizeHolder = remember { mutableStateOf(IntSize.Zero) }

    fun snackLabelRes(snack: SnackKind): Int = when (snack) {
        SnackKind.APPLE -> R.string.feedfriend_snack_apple
        SnackKind.BANANA -> R.string.feedfriend_snack_banana
        SnackKind.CARROT -> R.string.feedfriend_snack_carrot
        SnackKind.BROCCOLI -> R.string.feedfriend_snack_broccoli
        SnackKind.WATERMELON -> R.string.feedfriend_snack_watermelon
        SnackKind.COOKIE -> R.string.feedfriend_snack_cookie
        SnackKind.STRAWBERRY -> R.string.feedfriend_snack_strawberry
    }

    fun playChompAndLabel(snack: SnackKind) {
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        audio.playEffect(SoundEffect.CHOMP)
        audio.speakPrompt(resources.getString(snackLabelRes(snack)))
    }

    val latestPlayChomp by rememberUpdatedState<(SnackKind) -> Unit> { playChompAndLabel(it) }
    val latestAudio by rememberUpdatedState(audio)

    val bottomReservedPx = with(density) { TRAY_RESERVED_DP.toPx() }
    val latestBottomReservedPx by rememberUpdatedState(bottomReservedPx)
    val dragSlopPx by rememberUpdatedState(with(density) { 10.dp.toPx() })
    val floatingSnackDp = 96.dp
    val floatingSnackPx = with(density) { floatingSnackDp.toPx() }
    val mouthTargetDp = 136.dp

    // Advance flying snacks, jaw chewing, belly bounce, and sparkle transitions
    LaunchFrameTicker { dtSec ->
        val sz = stageSizeHolder.value
        val mouthNormY = if (sz.height > 0) {
            val metrics = computeDinoMetrics(sz.width.toFloat(), sz.height.toFloat(), latestBottomReservedPx)
            metrics.mouthY / sz.height.toFloat()
        } else {
            MOUTH_CENTER_NORM_Y
        }
        val current = stateHolder.value
        val result = stepFeedFriend(current, dtSec, mouthNormY = mouthNormY)
        if (result.state != current) {
            stateHolder.value = result.state
        }
        result.landedSnack?.let { snack ->
            latestPlayChomp(snack)
        }
        if (result.enteredHappy) {
            latestAudio.playEffect(SoundEffect.SPARKLE)
        }
    }

    fun toNorm(rootOffset: Offset): Pair<Float, Float>? {
        val sz = stageSizeHolder.value
        if (sz.width <= 0 || sz.height <= 0) return null
        val local = rootOffset - stageRootOffsetHolder.value
        return (local.x / sz.width.toFloat()).coerceIn(0f, 1f) to
            (local.y / sz.height.toFloat()).coerceIn(0f, 1f)
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("feedfriend_stage")
            .onGloballyPositioned { coords -> stageRootOffsetHolder.value = coords.positionInRoot() }
            .onSizeChanged { size -> stageSizeHolder.value = size }
            .background(
                Brush.verticalGradient(
                    colors = listOf(CreamBackground, ToyEmeraldSoft),
                ),
            ),
    ) {
        val maxWidthPx = constraints.maxWidth.toFloat()
        val maxHeightPx = constraints.maxHeight.toFloat()
        val dinoMetrics = computeDinoMetrics(maxWidthPx, maxHeightPx, bottomReservedPx)
        val mouthNormY = if (maxHeightPx > 0f) dinoMetrics.mouthY / maxHeightPx else MOUTH_CENTER_NORM_Y

        // Gentle storybook hills backdrop
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = ToySun.copy(alpha = 0.25f),
                radius = size.minDimension * 0.28f,
                center = Offset(size.width * 0.14f, size.height * 0.18f),
            )
            drawCircle(
                color = ToySky.copy(alpha = 0.20f),
                radius = size.minDimension * 0.24f,
                center = Offset(size.width * 0.88f, size.height * 0.16f),
            )
            drawOval(
                color = ToyMeadow.copy(alpha = 0.22f),
                topLeft = Offset(-size.width * 0.1f, size.height * 0.62f),
                size = Size(size.width * 1.2f, size.height * 0.55f),
            )
        }

        // Friendly oversized Dino centered in stage above the snack tray
        val friendDescription = stringResource(R.string.feedfriend_friend_description)
        HungryFriendCanvas(
            state = state,
            bottomReservedPx = bottomReservedPx,
            modifier = Modifier
                .fillMaxSize()
                .testTag("feedfriend_friend")
                .semantics { contentDescription = friendDescription },
        )

        // Semantic mouth target accurately centered on Dino's mouth
        val mouthTargetDescription = stringResource(R.string.feedfriend_mouth_description)
        val mouthTargetPx = with(density) { mouthTargetDp.toPx() }
        val mouthLeftPx = (dinoMetrics.centerX - mouthTargetPx / 2f).roundToInt()
        val mouthTopPx = (dinoMetrics.mouthY - mouthTargetPx / 2f).roundToInt()
        Box(
            modifier = Modifier
                .offset { IntOffset(mouthLeftPx, mouthTopPx) }
                .size(mouthTargetDp)
                .testTag("feedfriend_mouth_target")
                .semantics { contentDescription = mouthTargetDescription },
        ) {
            SparkleBurstOverlay(
                trigger = state.sparkleTrigger,
                burstColors = listOf(ToySun, ToyCoral, ToyPink, ToyMeadow, ToySky),
            )
        }

        // Subtle joyful snacks-fed badge (top-left, clear of right-side HoldToUnlockButton)
        if (state.snacksFedCount > 0) {
            val counterDesc = pluralStringResource(
                R.plurals.feedfriend_fed_counter_description,
                state.snacksFedCount,
                state.snacksFedCount,
            )
            Surface(
                shape = CircleShape,
                color = ToySun,
                border = BorderStroke(2.5.dp, InkNavy),
                shadowElevation = 3.dp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 24.dp, top = 16.dp)
                    .testTag("feedfriend_fed_counter")
                    .semantics(mergeDescendants = true) { contentDescription = counterDesc },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = null,
                        tint = ToyCoral,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = state.snacksFedCount.toString(),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = InkNavy,
                    )
                }
            }
        }

        // Bottom chunky snack tray holding all 7 snacks
        Surface(
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
            color = WarmSandSurface,
            border = BorderStroke(3.dp, SoftBorder),
            shadowElevation = 6.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .testTag("feedfriend_snack_tray"),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SnackKind.entries.forEach { snack ->
                    val label = stringResource(snackLabelRes(snack))
                    val tileDesc = stringResource(R.string.feedfriend_snack_description, label)
                    val accent = snackAccentColor(snack)
                    val tileCenterRootHolder = remember { mutableStateOf<Offset?>(null) }
                    val isBeingDragged = state.draggedSnack == snack

                    fun triggerTapFeed() {
                        val centerRoot = tileCenterRootHolder.value
                        val norm = if (centerRoot != null) toNorm(centerRoot) else (0.5f to 0.88f)
                        val (sx, sy) = norm ?: (0.5f to 0.88f)
                        val tapResult = tapToFeedSnack(stateHolder.value, snack, sx, sy)
                        stateHolder.value = tapResult.state
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        tapResult.immediatelyFedSnack?.let { prev ->
                            latestPlayChomp(prev)
                        }
                    }

                    val latestTriggerTap by rememberUpdatedState<() -> Unit> { triggerTapFeed() }

                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = if (isBeingDragged) accent.copy(alpha = 0.25f) else PaperWhite,
                        border = BorderStroke(3.dp, if (isBeingDragged) accent else InkNavy),
                        shadowElevation = if (isBeingDragged) 0.dp else 4.dp,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 116.dp)
                            .testTag("feedfriend_snack_${snack.id}")
                            .onGloballyPositioned { coords ->
                                val pos = coords.positionInRoot()
                                tileCenterRootHolder.value = Offset(
                                    pos.x + coords.size.width / 2f,
                                    pos.y + coords.size.height / 2f,
                                )
                            }
                            .semantics(mergeDescendants = true) {
                                contentDescription = tileDesc
                                role = Role.Button
                                onClick(label = tileDesc) {
                                    latestTriggerTap()
                                    true
                                }
                            }
                            .pointerInput(Unit) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    var startedDrag = false

                                    val finishedCleanly = drag(down.id) { change ->
                                        val centerRoot = tileCenterRootHolder.value ?: return@drag
                                        val displacement = hypot(
                                            change.position.x - down.position.x,
                                            change.position.y - down.position.y,
                                        )
                                        val pointerRoot = centerRoot +
                                            (change.position - Offset(size.width / 2f, size.height / 2f))
                                        val norm = toNorm(pointerRoot) ?: return@drag
                                        val (nx, ny) = norm
                                        val sz = stageSizeHolder.value
                                        val metrics = computeDinoMetrics(
                                            sz.width.toFloat(),
                                            sz.height.toFloat(),
                                            latestBottomReservedPx,
                                        )
                                        val curMouthNormY = if (sz.height > 0) {
                                            metrics.mouthY / sz.height.toFloat()
                                        } else {
                                            MOUTH_CENTER_NORM_Y
                                        }
                                        val mouthOpen = computeAnticipationMouthOpenPx(
                                            nx,
                                            ny,
                                            sz.width.toFloat(),
                                            sz.height.toFloat(),
                                            metrics,
                                        )
                                        if (!startedDrag && displacement > dragSlopPx) {
                                            startedDrag = true
                                            stateHolder.value = startDraggingSnack(
                                                state = stateHolder.value,
                                                snack = snack,
                                                normX = nx,
                                                normY = ny,
                                                pointerId = down.id.value,
                                            )
                                            change.consume()
                                        } else if (startedDrag) {
                                            stateHolder.value = updateDragPosition(
                                                state = stateHolder.value,
                                                normX = nx,
                                                normY = ny,
                                                pointerId = down.id.value,
                                                mouthNormY = curMouthNormY,
                                                mouthOpenOverride = mouthOpen,
                                            )
                                            change.consume()
                                        }
                                    }

                                    if (startedDrag) {
                                        val sz = stageSizeHolder.value
                                        val metrics = computeDinoMetrics(
                                            sz.width.toFloat(),
                                            sz.height.toFloat(),
                                            latestBottomReservedPx,
                                        )
                                        val cur = stateHolder.value
                                        val insideCircle = isInsideMouthSnapCircle(
                                            normX = cur.dragNormX,
                                            normY = cur.dragNormY,
                                            stageWidthPx = sz.width.toFloat(),
                                            stageHeightPx = sz.height.toFloat(),
                                            metrics = metrics,
                                        )
                                        val release = releaseDraggedSnack(
                                            state = cur,
                                            pointerId = down.id.value,
                                            cancelled = !finishedCleanly,
                                            isInsideSnap = insideCircle,
                                        )
                                        stateHolder.value = release.state
                                        release.fedSnack?.let { fed ->
                                            latestPlayChomp(fed)
                                        }
                                    } else if (finishedCleanly) {
                                        latestTriggerTap()
                                    }
                                }
                            },
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                        ) {
                            SnackIllustration(
                                snack = snack,
                                modifier = Modifier.size(64.dp),
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = InkNavy,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        // Floating dragged snack following toddler's finger
        val dragged = state.draggedSnack
        if (dragged != null && maxWidthPx > 0f && maxHeightPx > 0f) {
            val dx = (state.dragNormX * maxWidthPx - floatingSnackPx / 2f).roundToInt()
            val dy = (state.dragNormY * maxHeightPx - floatingSnackPx / 2f).roundToInt()
            SnackIllustration(
                snack = dragged,
                modifier = Modifier
                    .offset { IntOffset(dx, dy) }
                    .size(floatingSnackDp)
                    .testTag("feedfriend_dragged_snack"),
            )
        }

        // Floating tapped snack arcing smoothly into the Dino's mouth
        val flying = state.flyingSnack
        if (flying != null && maxWidthPx > 0f && maxHeightPx > 0f) {
            val p = flying.progress.coerceIn(0f, 1f)
            val normX = flying.startNormX + (MOUTH_CENTER_NORM_X - flying.startNormX) * p
            val linearY = flying.startNormY + (mouthNormY - flying.startNormY) * p
            val arcLift = 0.14f * sin(p * Math.PI.toFloat())
            val normY = linearY - arcLift
            val scale = (1f - 0.38f * p).coerceIn(0.55f, 1f)
            val sizeDp = floatingSnackDp * scale
            val sizePx = with(density) { sizeDp.toPx() }
            val fx = (normX * maxWidthPx - sizePx / 2f).roundToInt()
            val fy = (normY * maxHeightPx - sizePx / 2f).roundToInt()
            SnackIllustration(
                snack = flying.snack,
                modifier = Modifier
                    .offset { IntOffset(fx, fy) }
                    .size(sizeDp)
                    .testTag("feedfriend_flying_snack"),
            )
        }
    }
}

private fun snackAccentColor(snack: SnackKind): Color = when (snack) {
    SnackKind.APPLE -> ToyCoral
    SnackKind.BANANA -> ToySun
    SnackKind.CARROT -> ToyOrange
    SnackKind.BROCCOLI -> ToyMeadow
    SnackKind.WATERMELON -> ToyPink
    SnackKind.COOKIE -> ToyBerry
    SnackKind.STRAWBERRY -> ToyCoral
}
