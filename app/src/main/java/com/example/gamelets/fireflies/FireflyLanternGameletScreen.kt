package com.example.gamelets.fireflies

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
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
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.SoundEffect
import com.example.gamelets.GameletAudioCallbacks
import com.example.gamelets.LaunchFrameTicker
import com.example.gamelets.formatCountForSpeech
import com.example.gamelets.popup.PopupFriendIllustration
import com.example.ui.components.SparkleBurstOverlay
import com.example.ui.theme.InkNavy
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.ToyCoral
import com.example.ui.theme.ToyHoney
import com.example.ui.theme.ToyLime
import com.example.ui.theme.ToySun
import com.example.ui.theme.ToySunDeep
import com.example.ui.theme.ToyTeal
import com.example.ui.theme.ToyTwilight
import com.example.ui.theme.ToyTwilightDeep
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private data class FireflyBurst(
    val id: Long,
    val centerX: Float,
    val centerY: Float,
    val sizePx: Float,
    val color: Color,
)

private fun fireflyColor(palette: FireflyPalette): Color = when (palette) {
    FireflyPalette.AMBER -> ToySun
    FireflyPalette.AQUA -> ToyTeal
    FireflyPalette.CORAL -> ToyCoral
    FireflyPalette.LIME -> ToyLime
}

private val DuskTop = Color(0xFF1E294E)
private val DuskMid = Color(0xFF33477E)
private val DuskHorizon = Color(0xFF2B5266)
private val MeadowBack = Color(0xFF1F5447)
private val MeadowFront = Color(0xFF18423A)

/**
 * Calm dusk-meadow sensory gamelet inspired by Bubble Pop. Slow-drifting
 * glowing fireflies float gently into a glass lantern when tapped, speaking
 * bare endless counts ("One", "Two", ..., "11", ...). Tapping the lantern
 * releases a calm swirling ribbon of light with SFX only.
 */
@Composable
fun FireflyLanternGameletScreen(
    audio: GameletAudioCallbacks,
    modifier: Modifier = Modifier,
) {
    val resources = LocalResources.current
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current

    var simState by remember { mutableStateOf(createInitialFireflyState()) }
    var playfieldSize by remember { mutableStateOf(IntSize.Zero) }
    var nextBurstId by remember { mutableLongStateOf(1L) }
    val activeBursts = remember { mutableStateListOf<FireflyBurst>() }

    val handleCatchResult by rememberUpdatedState<(FireflyTapResult) -> Unit> { result ->
        if (!result.hit) return@rememberUpdatedState
        simState = result.nextState
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        audio.playEffect(SoundEffect.SPARKLE)
        val count = result.spokenCount
        if (count != null) {
            audio.speakItem(formatCountForSpeech(resources, count), result.noteIndex)
        }
        val color = result.hitPalette?.let(::fireflyColor) ?: ToySun
        val burstId = nextBurstId++
        activeBursts += FireflyBurst(
            id = burstId,
            centerX = result.hitXPx,
            centerY = result.hitYPx,
            sizePx = with(density) { 128.dp.toPx() },
            color = color,
        )
    }

    LaunchFrameTicker { dtSec ->
        simState = tickFireflyState(simState, dtSec)
    }

    val latestState by rememberUpdatedState(simState)
    val latestSize by rememberUpdatedState(playfieldSize)
    val playfieldDescription = stringResource(R.string.fireflies_playfield_description)
    val lanternDescription = stringResource(R.string.fireflies_lantern_description)
    val moonDescription = stringResource(R.string.fireflies_scenery_moon_description)
    val owlDescription = stringResource(R.string.fireflies_scenery_owl_description)
    val reedsDescription = stringResource(R.string.fireflies_scenery_reeds_description)

    val badgeScale = remember { Animatable(1f) }
    LaunchedEffect(simState.caughtCount) {
        if (simState.caughtCount > 0) {
            badgeScale.snapTo(1.16f)
            badgeScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            )
        }
    }

    val lanternScale = remember { Animatable(1f) }
    LaunchedEffect(simState.lanternBounceTrigger) {
        if (simState.lanternBounceTrigger > 0) {
            lanternScale.snapTo(1.12f)
            lanternScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .background(
                Brush.verticalGradient(
                    colors = listOf(DuskTop, DuskMid, DuskHorizon),
                ),
            ),
    ) {
        // Full playfield canvas with multi-touch firefly tapping
        Box(
            modifier = Modifier
                .fillMaxSize()
                .testTag("fireflies_playfield")
                .semantics {
                    contentDescription = playfieldDescription
                    onClick(label = playfieldDescription) {
                        val size = latestSize
                        val target = latestState.fireflies.firstOrNull() ?: return@onClick false
                        val res = tapFireflyAt(
                            state = latestState,
                            xPx = target.centerXPx(size.width.coerceAtLeast(1).toFloat()),
                            yPx = target.centerYPx(size.height.coerceAtLeast(1).toFloat()),
                            widthPx = size.width.coerceAtLeast(1).toFloat(),
                            heightPx = size.height.coerceAtLeast(1).toFloat(),
                        )
                        handleCatchResult(res)
                        res.hit
                    }
                }
                .onSizeChanged { playfieldSize = it }
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Main)
                            for (change in event.changes) {
                                if (change.pressed && !change.previousPressed) {
                                    val size = latestSize
                                    val res = tapFireflyAt(
                                        state = latestState,
                                        xPx = change.position.x,
                                        yPx = change.position.y,
                                        widthPx = size.width.toFloat(),
                                        heightPx = size.height.toFloat(),
                                    )
                                    if (res.hit) {
                                        handleCatchResult(res)
                                        change.consume()
                                    }
                                }
                            }
                        }
                    }
                },
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawDuskMeadowBackdrop(simState.elapsedSec)

                // Release swirl particles
                simState.releaseSwirls.forEach { swirl ->
                    drawGlowingFireflyDot(
                        center = Offset(
                            x = swirl.currentXNorm() * size.width,
                            y = swirl.currentYNorm() * size.height,
                        ),
                        radius = min(size.width, size.height) * 0.028f,
                        glowColor = fireflyColor(swirl.palette),
                        pulse = 0.9f,
                    )
                }

                // Caught fireflies flying into the lantern
                simState.flyingToLantern.forEach { flight ->
                    drawGlowingFireflyDot(
                        center = Offset(
                            x = flight.currentXNorm() * size.width,
                            y = flight.currentYNorm() * size.height,
                        ),
                        radius = min(size.width, size.height) * 0.032f,
                        glowColor = fireflyColor(flight.palette),
                        pulse = 1f,
                    )
                }

                // Free-drifting high-contrast fireflies
                simState.fireflies.forEach { firefly ->
                    val center = Offset(
                        x = firefly.centerXPx(size.width),
                        y = firefly.centerYPx(size.height),
                    )
                    val r = firefly.radiusPx(size.width, size.height)
                    val pulse = 0.82f + 0.18f * sin(simState.elapsedSec * 2.1f + firefly.glowPhase)
                    drawFirefly(
                        center = center,
                        radius = r,
                        glowColor = fireflyColor(firefly.palette),
                        wingFlap = sin(simState.elapsedSec * 9f + firefly.glowPhase),
                        pulse = pulse,
                    )
                }
            }

            // Sparkle bursts on catch
            activeBursts.forEach { burst ->
                androidx.compose.runtime.key(burst.id) {
                    LaunchedEffect(burst.id) {
                        delay(560L)
                        activeBursts.remove(burst)
                    }
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    x = (burst.centerX - burst.sizePx / 2f).roundToInt(),
                                    y = (burst.centerY - burst.sizePx / 2f).roundToInt(),
                                )
                            }
                            .size(with(density) { burst.sizePx.toDp() }),
                    ) {
                        SparkleBurstOverlay(
                            trigger = 1,
                            burstColors = listOf(burst.color, PaperWhite, ToySun, ToyTeal),
                        )
                    }
                }
            }
        }

        // Calm scenery: smiling moon (top-left)
        SceneryBouncer(
            bounceTrigger = simState.sceneryBounceCount(MeadowSceneryId.MOON),
            onClick = {
                simState = tapMeadowScenery(simState, MeadowSceneryId.MOON)
                audio.playNote(7)
            },
            contentDescription = moonDescription,
            testTag = "fireflies_scenery_moon",
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 24.dp, top = 16.dp)
                .size(84.dp),
        ) {
            SmilingMoonArtwork(modifier = Modifier.fillMaxSize())
        }

        // Calm scenery: sleepy owl perched on left hill
        SceneryBouncer(
            bounceTrigger = simState.sceneryBounceCount(MeadowSceneryId.OWL),
            onClick = {
                simState = tapMeadowScenery(simState, MeadowSceneryId.OWL)
                audio.playNote(2)
            },
            contentDescription = owlDescription,
            testTag = "fireflies_scenery_owl",
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 26.dp, bottom = 22.dp)
                .size(92.dp),
        ) {
            PopupFriendIllustration(
                friendId = "owl",
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Calm scenery: swaying meadow reeds
        SceneryBouncer(
            bounceTrigger = simState.sceneryBounceCount(MeadowSceneryId.REEDS),
            onClick = {
                simState = tapMeadowScenery(simState, MeadowSceneryId.REEDS)
                audio.playNote(4)
            },
            contentDescription = reedsDescription,
            testTag = "fireflies_scenery_reeds",
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 14.dp, end = 100.dp)
                .size(width = 110.dp, height = 84.dp),
        ) {
            MeadowReedsArtwork(
                swayRad = sin(simState.elapsedSec * 1.4f) * 0.06f,
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Endless caught-count badge
        val countDesc = pluralStringResource(
            R.plurals.fireflies_count_description,
            simState.caughtCount,
            simState.caughtCount,
        )
        Surface(
            shape = RoundedCornerShape(50),
            color = PaperWhite.copy(alpha = 0.94f),
            border = BorderStroke(3.dp, InkNavy),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 24.dp, end = 52.dp)
                .scale(badgeScale.value)
                .widthIn(min = 78.dp)
                .heightIn(min = 52.dp)
                .testTag("fireflies_count_badge")
                .semantics { contentDescription = countDesc },
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
            ) {
                Text(
                    text = simState.caughtCount.toString(),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = InkNavy,
                )
            }
        }

        // Right-side chunky glass lantern: tap to release swirling fireflies
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 26.dp)
                .scale(lanternScale.value)
                .size(width = 132.dp, height = 184.dp)
                .testTag("fireflies_lantern")
                .semantics {
                    contentDescription = lanternDescription
                    role = Role.Button
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Button,
                    onClick = {
                        val release = tapLantern(simState)
                        simState = release.nextState
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        if (release.releasedCount > 0) {
                            audio.playEffect(SoundEffect.SPARKLE)
                        } else {
                            audio.playNote(5)
                        }
                    },
                ),
        ) {
            GlassLanternArtwork(
                dots = simState.lanternDots,
                elapsedSec = simState.elapsedSec,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun SceneryBouncer(
    bounceTrigger: Int,
    onClick: () -> Unit,
    contentDescription: String,
    testTag: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val scale = remember { Animatable(1f) }
    LaunchedEffect(bounceTrigger) {
        if (bounceTrigger > 0) {
            scale.snapTo(1.18f)
            scale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            )
        }
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .scale(scale.value)
            .testTag(testTag)
            .semantics {
                this.contentDescription = contentDescription
                role = Role.Button
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
    ) {
        content()
    }
}

private fun DrawScope.drawDuskMeadowBackdrop(elapsedSec: Float) {
    // Calm soft non-flashing distant stars
    val stars = listOf(
        Triple(0.22f, 0.14f, 0.008f),
        Triple(0.36f, 0.09f, 0.006f),
        Triple(0.52f, 0.16f, 0.007f),
        Triple(0.68f, 0.11f, 0.009f),
        Triple(0.80f, 0.18f, 0.006f),
        Triple(0.28f, 0.25f, 0.005f),
        Triple(0.60f, 0.24f, 0.006f),
        Triple(0.75f, 0.28f, 0.005f),
    )
    stars.forEachIndexed { idx, (fx, fy, fr) ->
        val twinkle = 0.55f + 0.30f * sin(elapsedSec * 0.9f + idx * 1.3f)
        drawCircle(
            color = PaperWhite.copy(alpha = twinkle),
            radius = size.minDimension * fr,
            center = Offset(fx * size.width, fy * size.height),
        )
    }

    // Back rolling hill
    val backHill = Path().apply {
        moveTo(0f, size.height * 0.78f)
        cubicTo(
            size.width * 0.26f, size.height * 0.68f,
            size.width * 0.58f, size.height * 0.84f,
            size.width, size.height * 0.72f,
        )
        lineTo(size.width, size.height)
        lineTo(0f, size.height)
        close()
    }
    drawPath(backHill, MeadowBack)

    // Front meadow hill
    val frontHill = Path().apply {
        moveTo(0f, size.height * 0.86f)
        cubicTo(
            size.width * 0.32f, size.height * 0.79f,
            size.width * 0.70f, size.height * 0.90f,
            size.width, size.height * 0.82f,
        )
        lineTo(size.width, size.height)
        lineTo(0f, size.height)
        close()
    }
    drawPath(frontHill, MeadowFront)
}

private fun DrawScope.drawGlowingFireflyDot(
    center: Offset,
    radius: Float,
    glowColor: Color,
    pulse: Float,
) {
    drawCircle(
        color = glowColor.copy(alpha = 0.32f * pulse),
        radius = radius * 2.1f,
        center = center,
    )
    drawCircle(
        color = glowColor,
        radius = radius,
        center = center,
    )
    drawCircle(
        color = PaperWhite.copy(alpha = 0.85f),
        radius = radius * 0.42f,
        center = center + Offset(-radius * 0.2f, -radius * 0.2f),
    )
}

private fun DrawScope.drawFirefly(
    center: Offset,
    radius: Float,
    glowColor: Color,
    wingFlap: Float,
    pulse: Float,
) {
    val outline = Stroke(
        width = (radius * 0.14f).coerceAtLeast(3f),
        cap = StrokeCap.Round,
        join = StrokeJoin.Round,
    )

    // Soft outer halo (high contrast on dusk backdrop without strobing)
    drawCircle(
        color = glowColor.copy(alpha = 0.24f * pulse),
        radius = radius * 1.65f,
        center = center,
    )
    drawCircle(
        color = glowColor.copy(alpha = 0.45f * pulse),
        radius = radius * 1.15f,
        center = center,
    )

    // Fluttering wings
    val wingDeg = 22f + wingFlap * 14f
    rotate(-wingDeg, pivot = center + Offset(-radius * 0.18f, -radius * 0.2f)) {
        drawOval(
            color = PaperWhite.copy(alpha = 0.88f),
            topLeft = Offset(center.x - radius * 0.92f, center.y - radius * 0.72f),
            size = Size(radius * 0.78f, radius * 0.48f),
        )
        drawOval(
            color = InkNavy,
            topLeft = Offset(center.x - radius * 0.92f, center.y - radius * 0.72f),
            size = Size(radius * 0.78f, radius * 0.48f),
            style = outline,
        )
    }
    rotate(wingDeg, pivot = center + Offset(radius * 0.18f, -radius * 0.2f)) {
        drawOval(
            color = PaperWhite.copy(alpha = 0.88f),
            topLeft = Offset(center.x + radius * 0.14f, center.y - radius * 0.72f),
            size = Size(radius * 0.78f, radius * 0.48f),
        )
        drawOval(
            color = InkNavy,
            topLeft = Offset(center.x + radius * 0.14f, center.y - radius * 0.72f),
            size = Size(radius * 0.78f, radius * 0.48f),
            style = outline,
        )
    }

    // Glowing lantern tail
    drawOval(
        color = glowColor,
        topLeft = Offset(center.x - radius * 0.42f, center.y - radius * 0.10f),
        size = Size(radius * 0.84f, radius * 0.76f),
    )
    drawCircle(
        color = PaperWhite.copy(alpha = 0.65f),
        radius = radius * 0.18f,
        center = Offset(center.x - radius * 0.12f, center.y + radius * 0.16f),
    )
    drawOval(
        color = InkNavy,
        topLeft = Offset(center.x - radius * 0.42f, center.y - radius * 0.10f),
        size = Size(radius * 0.84f, radius * 0.76f),
        style = outline,
    )

    // Friendly head with crisp eyes
    drawCircle(
        color = InkNavy,
        radius = radius * 0.34f,
        center = Offset(center.x, center.y - radius * 0.28f),
    )
    drawCircle(
        color = PaperWhite,
        radius = radius * 0.08f,
        center = Offset(center.x - radius * 0.11f, center.y - radius * 0.31f),
    )
    drawCircle(
        color = PaperWhite,
        radius = radius * 0.08f,
        center = Offset(center.x + radius * 0.11f, center.y - radius * 0.31f),
    )
}

@Composable
private fun SmilingMoonArtwork(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension * 0.42f
        val outline = Stroke(width = (r * 0.12f).coerceAtLeast(3f), cap = StrokeCap.Round)
        drawCircle(ToySun.copy(alpha = 0.22f), r * 1.25f, Offset(cx, cy))
        drawCircle(ToySun, r, Offset(cx, cy))
        drawCircle(InkNavy, r, Offset(cx, cy), style = outline)
        drawCircle(InkNavy, r * 0.09f, Offset(cx - r * 0.30f, cy - r * 0.12f))
        drawCircle(InkNavy, r * 0.09f, Offset(cx + r * 0.30f, cy - r * 0.12f))
        val smile = Path().apply {
            moveTo(cx - r * 0.28f, cy + r * 0.14f)
            quadraticTo(cx, cy + r * 0.42f, cx + r * 0.28f, cy + r * 0.14f)
        }
        drawPath(smile, InkNavy, style = outline)
    }
}

@Composable
private fun MeadowReedsArtwork(
    swayRad: Float,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val stroke = Stroke(width = 7f, cap = StrokeCap.Round)
        val positions = listOf(0.22f to 0.72f, 0.44f to 0.88f, 0.65f to 0.78f, 0.84f to 0.64f)
        positions.forEachIndexed { idx, (fx, heightFrac) ->
            val bx = fx * size.width
            val by = size.height * 0.96f
            val tipX = bx + sin(swayRad + idx * 0.6f) * 14f
            val tipY = by - size.height * heightFrac
            drawLine(
                color = ToyLime,
                start = Offset(bx, by),
                end = Offset(tipX, tipY),
                strokeWidth = stroke.width,
                cap = StrokeCap.Round,
            )
            drawRoundRect(
                color = ToyHoney,
                topLeft = Offset(tipX - 6f, tipY - 8f),
                size = Size(12f, 22f),
                cornerRadius = CornerRadius(6f, 6f),
            )
        }
    }
}

@Composable
private fun GlassLanternArtwork(
    dots: List<FireflyPalette>,
    elapsedSec: Float,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val glassTop = size.height * 0.24f
        val glassBottom = size.height * 0.86f
        val glassLeft = size.width * 0.14f
        val glassWidth = size.width * 0.72f
        val glassHeight = glassBottom - glassTop
        val outline = Stroke(width = 5f, cap = StrokeCap.Round, join = StrokeJoin.Round)

        // Outer ambient warm glow scaled by dots inside
        if (dots.isNotEmpty()) {
            val glowAlpha = (0.16f + dots.size * 0.025f).coerceAtMost(0.45f)
            drawCircle(
                color = ToySun.copy(alpha = glowAlpha),
                radius = size.width * 0.62f,
                center = Offset(cx, (glassTop + glassBottom) / 2f),
            )
        }

        // Top wire handle
        val handle = Path().apply {
            moveTo(cx - glassWidth * 0.28f, glassTop - 4f)
            cubicTo(
                cx - glassWidth * 0.28f, size.height * 0.03f,
                cx + glassWidth * 0.28f, size.height * 0.03f,
                cx + glassWidth * 0.28f, glassTop - 4f,
            )
        }
        drawPath(handle, InkNavy, style = outline)

        // Glass body
        drawRoundRect(
            color = ToyTwilight.copy(alpha = 0.36f),
            topLeft = Offset(glassLeft, glassTop),
            size = Size(glassWidth, glassHeight),
            cornerRadius = CornerRadius(28f, 28f),
        )
        drawRoundRect(
            color = PaperWhite.copy(alpha = 0.22f),
            topLeft = Offset(glassLeft + 10f, glassTop + 12f),
            size = Size(14f, glassHeight - 24f),
            cornerRadius = CornerRadius(8f, 8f),
        )

        // Glowing caught fireflies gently bobbing inside the jar
        dots.forEachIndexed { idx, palette ->
            val col = idx % 3
            val row = idx / 3
            val baseX = glassLeft + glassWidth * (0.24f + col * 0.26f)
            val baseY = glassBottom - 26f - (row * 22f).coerceAtMost(glassHeight - 40f)
            val dx = sin(elapsedSec * 1.9f + idx * 1.1f) * 8f
            val dy = cos(elapsedSec * 1.6f + idx * 0.9f) * 6f
            drawGlowingFireflyDot(
                center = Offset(baseX + dx, baseY + dy),
                radius = 9f,
                glowColor = fireflyColor(palette),
                pulse = 0.95f,
            )
        }

        drawRoundRect(
            color = InkNavy,
            topLeft = Offset(glassLeft, glassTop),
            size = Size(glassWidth, glassHeight),
            cornerRadius = CornerRadius(28f, 28f),
            style = outline,
        )

        // Cap & base rim
        drawRoundRect(
            color = ToyHoney,
            topLeft = Offset(glassLeft - 8f, glassTop - 16f),
            size = Size(glassWidth + 16f, 24f),
            cornerRadius = CornerRadius(12f, 12f),
        )
        drawRoundRect(
            color = InkNavy,
            topLeft = Offset(glassLeft - 8f, glassTop - 16f),
            size = Size(glassWidth + 16f, 24f),
            cornerRadius = CornerRadius(12f, 12f),
            style = outline,
        )
        drawRoundRect(
            color = ToyHoney,
            topLeft = Offset(glassLeft - 8f, glassBottom - 8f),
            size = Size(glassWidth + 16f, 22f),
            cornerRadius = CornerRadius(11f, 11f),
        )
        drawRoundRect(
            color = InkNavy,
            topLeft = Offset(glassLeft - 8f, glassBottom - 8f),
            size = Size(glassWidth + 16f, 22f),
            cornerRadius = CornerRadius(11f, 11f),
            style = outline,
        )
    }
}

/**
 * Hub emblem showing a warm glowing glass lantern with two orbiting fireflies.
 */
@Composable
fun FireflyLanternBadgeIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val u = size.minDimension * 0.42f
        val outline = Stroke(
            width = (u * 0.11f).coerceAtLeast(3f),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        )

        drawCircle(ToySun.copy(alpha = 0.28f), u * 0.96f, Offset(cx, cy))

        // Lantern jar
        val lw = u * 0.92f
        val lh = u * 1.04f
        val top = cy - lh * 0.42f
        drawRoundRect(
            color = ToyTwilightDeep,
            topLeft = Offset(cx - lw / 2f, top),
            size = Size(lw, lh),
            cornerRadius = CornerRadius(u * 0.20f, u * 0.20f),
        )
        drawCircle(ToySun, u * 0.20f, Offset(cx - u * 0.12f, cy + u * 0.08f))
        drawCircle(ToyTeal, u * 0.16f, Offset(cx + u * 0.18f, cy - u * 0.04f))
        drawCircle(ToyLime, u * 0.13f, Offset(cx + u * 0.04f, cy + u * 0.28f))
        drawRoundRect(
            color = InkNavy,
            topLeft = Offset(cx - lw / 2f, top),
            size = Size(lw, lh),
            cornerRadius = CornerRadius(u * 0.20f, u * 0.20f),
            style = outline,
        )

        // Brass lid
        drawRoundRect(
            color = ToySunDeep,
            topLeft = Offset(cx - lw * 0.56f, top - u * 0.22f),
            size = Size(lw * 1.12f, u * 0.26f),
            cornerRadius = CornerRadius(u * 0.10f, u * 0.10f),
        )
        drawRoundRect(
            color = InkNavy,
            topLeft = Offset(cx - lw * 0.56f, top - u * 0.22f),
            size = Size(lw * 1.12f, u * 0.26f),
            cornerRadius = CornerRadius(u * 0.10f, u * 0.10f),
            style = outline,
        )

        // Orbiting firefly dots
        drawCircle(ToySun, u * 0.14f, Offset(cx - u * 0.72f, cy - u * 0.34f))
        drawCircle(InkNavy, u * 0.14f, Offset(cx - u * 0.72f, cy - u * 0.34f), style = outline)
        drawCircle(ToyCoral, u * 0.12f, Offset(cx + u * 0.74f, cy - u * 0.42f))
        drawCircle(InkNavy, u * 0.12f, Offset(cx + u * 0.74f, cy - u * 0.42f), style = outline)
    }
}
