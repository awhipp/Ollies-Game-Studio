package com.example.gamelets.countingjar

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Circle
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.SoundEffect
import com.example.gamelets.GameletAudioCallbacks
import com.example.gamelets.numberWordResId
import com.example.ui.components.SparkleBurstOverlay
import com.example.ui.components.ToyPillButton
import com.example.ui.theme.CreamBackground
import com.example.ui.theme.InkNavy
import com.example.ui.theme.InkNavyMuted
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.SoftBorder
import com.example.ui.theme.ToyBerry
import com.example.ui.theme.ToyBrown
import com.example.ui.theme.ToyBrownDeep
import com.example.ui.theme.ToyCoral
import com.example.ui.theme.ToyCoralDeep
import com.example.ui.theme.ToyMeadow
import com.example.ui.theme.ToyOrange
import com.example.ui.theme.ToyPink
import com.example.ui.theme.ToySky
import com.example.ui.theme.ToySkyDeep
import com.example.ui.theme.ToySkySoft
import com.example.ui.theme.ToySun
import com.example.ui.theme.ToySunDeep
import com.example.ui.theme.ToySunSoft
import com.example.ui.theme.ToyTeal
import com.example.ui.theme.WarmSandSurface
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private val ItemPalette = listOf(
    ToySun,
    ToyCoral,
    ToySky,
    ToyMeadow,
    ToyBerry,
    ToyOrange,
    ToyPink,
    ToyTeal,
)

/**
 * Offline hands-on 1–10 Counting Jar gamelet. Tapping the clear jar drops a
 * chunky star, marble, or rubber duck into a countable 4–3–2–1 layout with a
 * rising 10-note pentatonic chime and spoken number. All 10 items remain in the
 * jar after celebrating until the toddler taps Dump!
 */
@Composable
fun CountingJarGameletScreen(
    audio: GameletAudioCallbacks,
    modifier: Modifier = Modifier,
) {
    val resources = LocalResources.current
    val haptics = LocalHapticFeedback.current

    var state by remember { mutableStateOf(createInitialCountingJarState()) }

    val handleDrop by rememberUpdatedState<() -> Unit> {
        val result = dropJarItem(state)
        state = result.nextState
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        when (result.outcome) {
            DropJarOutcome.DROPPED -> {
                val word = resources.getString(numberWordResId(result.newCount))
                audio.speakItem(text = word, noteIndex = result.newCount - 1)
            }
            DropJarOutcome.FILLED_TO_TEN -> {
                audio.playEffect(SoundEffect.SPARKLE)
                audio.speakItem(
                    text = resources.getString(R.string.countingjar_full_announcement),
                    noteIndex = MAX_JAR_COUNT - 1,
                )
            }
            DropJarOutcome.ALREADY_FULL -> {
                audio.playEffect(SoundEffect.SPARKLE)
                audio.speakPrompt(resources.getString(R.string.number_10))
            }
        }
    }

    val handleDump by rememberUpdatedState<() -> Unit> {
        if (state.items.isEmpty() || state.phase == JarPhase.DUMPING) return@rememberUpdatedState
        state = dumpJar(state)
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        audio.playEffect(SoundEffect.CLEAR_PAGE)
        audio.speakPrompt(resources.getString(R.string.countingjar_dump_announcement))
    }

    val handleSelectTheme by rememberUpdatedState<(JarItemTheme) -> Unit> { theme ->
        if (state.theme == theme) return@rememberUpdatedState
        state = selectJarTheme(state, theme)
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        audio.playEffect(SoundEffect.POP)
        val labelRes = when (theme) {
            JarItemTheme.STARS -> R.string.countingjar_theme_stars
            JarItemTheme.MARBLES -> R.string.countingjar_theme_marbles
            JarItemTheme.DUCKS -> R.string.countingjar_theme_ducks
        }
        audio.speakPrompt(resources.getString(labelRes))
    }

    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            val nowNanos = withFrameNanos { it }
            if (lastNanos != 0L) {
                val dtSec = ((nowNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                state = stepCountingJar(state, dtSec)
            }
            lastNanos = nowNanos
        }
    }

    val badgeBounce = remember { Animatable(1f) }
    LaunchedEffect(state.count, state.celebrationTrigger) {
        if (state.count > 0) {
            badgeBounce.snapTo(1.18f)
            badgeBounce.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            )
        }
    }

    val dumpTiltDeg by animateFloatAsState(
        targetValue = if (state.phase == JarPhase.DUMPING) 28f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "jarDumpTilt",
    )

    val itemNoun = when (state.theme) {
        JarItemTheme.STARS -> stringResource(R.string.countingjar_item_star)
        JarItemTheme.MARBLES -> stringResource(R.string.countingjar_item_marble)
        JarItemTheme.DUCKS -> stringResource(R.string.countingjar_item_duck)
    }
    val dropZoneDescription = stringResource(R.string.countingjar_drop_zone_description, itemNoun)
    val counterDescription = stringResource(R.string.countingjar_counter_description, state.count)

    Row(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(CreamBackground, ToySunSoft.copy(alpha = 0.72f)),
                ),
            )
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Left zone: giant bouncy numeric badge + 10-dot ten-frame strip
        Column(
            modifier = Modifier
                .width(204.dp)
                .fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Surface(
                shape = RoundedCornerShape(34.dp),
                color = PaperWhite,
                border = BorderStroke(5.dp, if (state.isFull) ToyMeadow else ToySun),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .size(156.dp)
                    .scale(badgeBounce.value)
                    .testTag("countingjar_counter_badge")
                    .semantics { contentDescription = counterDescription },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = state.count.toString(),
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 84.sp,
                            lineHeight = 90.sp,
                        ),
                        fontWeight = FontWeight.Bold,
                        color = if (state.isFull) ToyMeadow else InkNavy,
                    )
                }
            }

            // Mini 2x5 ten-frame reinforcing 1-to-1 correspondence
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = WarmSandSurface,
                border = BorderStroke(2.5.dp, SoftBorder),
                modifier = Modifier.padding(top = 18.dp),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    for (row in 0 until 2) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (col in 0 until 5) {
                                val dotNumber = row * 5 + col + 1
                                val filled = dotNumber <= state.count
                                val dotColor = if (filled) {
                                    if (state.theme == JarItemTheme.DUCKS) ToySun
                                    else ItemPalette[(dotNumber - 1) % ItemPalette.size]
                                } else {
                                    SoftBorder.copy(alpha = 0.65f)
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = dotColor,
                                    border = BorderStroke(
                                        1.5.dp,
                                        if (filled) InkNavy.copy(alpha = 0.5f) else SoftBorder,
                                    ),
                                    modifier = Modifier.size(22.dp),
                                ) {}
                            }
                        }
                    }
                }
            }
        }

        // Center hero: huge clear rounded jar & drop zone
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .testTag("countingjar_drop_zone")
                .semantics {
                    contentDescription = dropZoneDescription
                    role = Role.Button
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Button,
                    onClick = { handleDrop() },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val jarW = min(size.width * 0.72f, size.height * 0.76f)
                val jarH = size.height * 0.78f
                val jarLeft = (size.width - jarW) / 2f
                val jarTop = size.height * 0.16f
                val pivot = Offset(jarLeft + jarW / 2f, jarTop + jarH * 0.58f)
                val outline = Stroke(
                    width = (jarW * 0.022f).coerceIn(4f, 8f),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                )

                rotate(degrees = dumpTiltDeg, pivot = pivot) {
                    val bodyRadius = CornerRadius(jarW * 0.16f, jarW * 0.16f)

                    // Glass jar interior backdrop (gentle pond tint for ducks!)
                    val glassFill = if (state.theme == JarItemTheme.DUCKS) {
                        ToySkySoft.copy(alpha = 0.85f)
                    } else {
                        PaperWhite.copy(alpha = 0.76f)
                    }
                    drawRoundRect(
                        color = glassFill,
                        topLeft = Offset(jarLeft, jarTop),
                        size = Size(jarW, jarH),
                        cornerRadius = bodyRadius,
                    )

                    // Calm water wave line near top inside duck pond jar
                    if (state.theme == JarItemTheme.DUCKS) {
                        drawRoundRect(
                            color = ToySky.copy(alpha = 0.20f),
                            topLeft = Offset(jarLeft + 6f, jarTop + jarH * 0.50f),
                            size = Size(jarW - 12f, jarH * 0.48f),
                            cornerRadius = bodyRadius,
                        )
                    }

                    // Render items inside jar (or tumbling out during DUMPING)
                    val itemRadius = jarW * 0.092f
                    state.items.forEach { item ->
                        val ix = jarLeft + (item.slotXFrac + item.dumpXFrac) * jarW
                        val iy = jarTop + (item.yFrac + item.dumpYFrac) * jarH
                        val rot = if (state.phase == JarPhase.DUMPING) item.dumpRotDeg else item.rotationDeg
                        rotate(degrees = rot, pivot = Offset(ix, iy)) {
                            when (state.theme) {
                                JarItemTheme.STARS -> drawJarStar(
                                    cx = ix,
                                    cy = iy,
                                    radius = itemRadius * 1.12f,
                                    fill = ItemPalette[item.colorIndex % ItemPalette.size],
                                )
                                JarItemTheme.MARBLES -> drawJarMarble(
                                    cx = ix,
                                    cy = iy,
                                    radius = itemRadius * 0.96f,
                                    fill = ItemPalette[item.colorIndex % ItemPalette.size],
                                )
                                JarItemTheme.DUCKS -> drawJarDuck(
                                    cx = ix,
                                    cy = iy,
                                    radius = itemRadius * 1.08f,
                                )
                            }
                        }
                    }

                    // Glass rim outline + glossy reflection strips
                    drawRoundRect(
                        color = ToySkyDeep.copy(alpha = 0.60f),
                        topLeft = Offset(jarLeft, jarTop),
                        size = Size(jarW, jarH),
                        cornerRadius = bodyRadius,
                        style = outline,
                    )
                    drawRoundRect(
                        color = PaperWhite.copy(alpha = 0.58f),
                        topLeft = Offset(jarLeft + jarW * 0.06f, jarTop + jarH * 0.14f),
                        size = Size(jarW * 0.055f, jarH * 0.66f),
                        cornerRadius = CornerRadius(jarW * 0.03f),
                    )
                    drawCircle(
                        color = PaperWhite.copy(alpha = 0.65f),
                        radius = jarW * 0.025f,
                        center = Offset(jarLeft + jarW * 0.088f, jarTop + jarH * 0.09f),
                    )

                    // Chunky wooden/cork rim collar around jar mouth
                    val rimW = jarW * 0.78f
                    val rimH = jarH * 0.095f
                    val rimLeft = jarLeft + (jarW - rimW) / 2f
                    val rimTop = jarTop - rimH * 0.45f
                    val rimCorner = CornerRadius(rimH * 0.42f, rimH * 0.42f)
                    drawRoundRect(ToyBrownDeep, Offset(rimLeft, rimTop + 6f), Size(rimW, rimH), rimCorner)
                    drawRoundRect(ToyBrown, Offset(rimLeft, rimTop), Size(rimW, rimH), rimCorner)
                    drawRoundRect(
                        color = InkNavy.copy(alpha = 0.65f),
                        topLeft = Offset(rimLeft, rimTop),
                        size = Size(rimW, rimH),
                        cornerRadius = rimCorner,
                        style = Stroke(width = (outline.width * 0.8f).coerceAtLeast(3f)),
                    )
                }
            }

            SparkleBurstOverlay(
                trigger = state.dropTrigger + state.celebrationTrigger * 2,
                burstColors = listOf(ToySun, ToyCoral, ToySky, ToyMeadow, ToyBerry),
            )
        }

        // Right zone: theme switcher pills + Dump! button
        Column(
            modifier = Modifier
                .width(210.dp)
                .fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        ) {
            ThemePillButton(
                text = stringResource(R.string.countingjar_theme_stars),
                icon = Icons.Rounded.AutoAwesome,
                selected = state.theme == JarItemTheme.STARS,
                onClick = { handleSelectTheme(JarItemTheme.STARS) },
                testTag = "countingjar_theme_stars",
            )
            ThemePillButton(
                text = stringResource(R.string.countingjar_theme_marbles),
                icon = Icons.Rounded.Circle,
                selected = state.theme == JarItemTheme.MARBLES,
                onClick = { handleSelectTheme(JarItemTheme.MARBLES) },
                testTag = "countingjar_theme_marbles",
            )
            ThemePillButton(
                text = stringResource(R.string.countingjar_theme_ducks),
                icon = Icons.Rounded.WaterDrop,
                selected = state.theme == JarItemTheme.DUCKS,
                onClick = { handleSelectTheme(JarItemTheme.DUCKS) },
                testTag = "countingjar_theme_ducks",
            )

            ToyPillButton(
                text = stringResource(R.string.countingjar_dump_button),
                onClick = { handleDump() },
                backgroundColor = if (state.isFull) ToyCoral else ToyOrange,
                shadowColor = if (state.isFull) ToyCoralDeep else ToySunDeep,
                icon = Icons.Rounded.DeleteSweep,
                testTag = "countingjar_dump_button",
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
                    .alpha(if (state.count > 0 || state.isFull) 1f else 0.55f),
            )
        }
    }
}

@Composable
private fun ThemePillButton(
    text: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    ToyPillButton(
        text = text,
        onClick = onClick,
        backgroundColor = if (selected) ToySky else WarmSandSurface,
        shadowColor = if (selected) ToySkyDeep else SoftBorder,
        contentColor = if (selected) PaperWhite else InkNavyMuted,
        icon = icon,
        testTag = testTag,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        modifier = Modifier.fillMaxWidth(),
    )
}

private fun DrawScope.drawJarStar(
    cx: Float,
    cy: Float,
    radius: Float,
    fill: Color,
) {
    val inner = radius * 0.48f
    val path = Path()
    for (i in 0 until 10) {
        val angle = -PI / 2.0 + i * PI / 5.0
        val rad = if (i % 2 == 0) radius else inner
        val x = cx + (cos(angle) * rad).toFloat()
        val y = cy + (sin(angle) * rad).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, fill)
    drawPath(path, InkNavy, style = Stroke(width = (radius * 0.11f).coerceAtLeast(2.5f), join = StrokeJoin.Round))
    drawCircle(
        color = PaperWhite.copy(alpha = 0.72f),
        radius = radius * 0.16f,
        center = Offset(cx - radius * 0.18f, cy - radius * 0.18f),
    )
}

private fun DrawScope.drawJarMarble(
    cx: Float,
    cy: Float,
    radius: Float,
    fill: Color,
) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(PaperWhite, fill, fill.copy(alpha = 0.90f)),
            center = Offset(cx - radius * 0.28f, cy - radius * 0.28f),
            radius = radius * 1.4f,
        ),
        radius = radius,
        center = Offset(cx, cy),
    )
    val swirl = Path().apply {
        moveTo(cx - radius * 0.55f, cy + radius * 0.28f)
        quadraticTo(cx, cy - radius * 0.35f, cx + radius * 0.52f, cy + radius * 0.18f)
    }
    drawPath(
        path = swirl,
        color = PaperWhite.copy(alpha = 0.65f),
        style = Stroke(width = (radius * 0.22f).coerceAtLeast(3f), cap = StrokeCap.Round),
    )
    drawCircle(
        color = InkNavy,
        radius = radius,
        center = Offset(cx, cy),
        style = Stroke(width = (radius * 0.11f).coerceAtLeast(2.5f)),
    )
    drawCircle(
        color = PaperWhite.copy(alpha = 0.88f),
        radius = radius * 0.22f,
        center = Offset(cx - radius * 0.32f, cy - radius * 0.32f),
    )
}

private fun DrawScope.drawJarDuck(
    cx: Float,
    cy: Float,
    radius: Float,
) {
    val outline = Stroke(
        width = (radius * 0.11f).coerceAtLeast(2.5f),
        cap = StrokeCap.Round,
        join = StrokeJoin.Round,
    )
    // Plump yellow body
    drawOval(
        color = ToySun,
        topLeft = Offset(cx - radius * 0.88f, cy - radius * 0.05f),
        size = Size(radius * 1.72f, radius * 0.92f),
    )
    drawOval(
        color = InkNavy,
        topLeft = Offset(cx - radius * 0.88f, cy - radius * 0.05f),
        size = Size(radius * 1.72f, radius * 0.92f),
        style = outline,
    )
    // Cute round head
    val headCenter = Offset(cx - radius * 0.22f, cy - radius * 0.28f)
    drawCircle(ToySun, radius * 0.52f, headCenter)
    drawCircle(InkNavy, radius * 0.52f, headCenter, style = outline)
    // Orange bill
    val bill = Path().apply {
        moveTo(headCenter.x - radius * 0.42f, headCenter.y - radius * 0.06f)
        lineTo(headCenter.x - radius * 0.86f, headCenter.y + radius * 0.08f)
        lineTo(headCenter.x - radius * 0.38f, headCenter.y + radius * 0.22f)
        close()
    }
    drawPath(bill, ToyOrange)
    drawPath(bill, InkNavy, style = outline)
    // Wing arc
    drawArc(
        color = ToyOrange.copy(alpha = 0.72f),
        startAngle = 15f,
        sweepAngle = 155f,
        useCenter = false,
        topLeft = Offset(cx - radius * 0.18f, cy + radius * 0.14f),
        size = Size(radius * 0.78f, radius * 0.42f),
        style = Stroke(width = (radius * 0.12f).coerceAtLeast(2.5f), cap = StrokeCap.Round),
    )
    // Cute eye
    drawCircle(InkNavy, radius * 0.11f, Offset(headCenter.x - radius * 0.14f, headCenter.y - radius * 0.08f))
    drawCircle(PaperWhite, radius * 0.04f, Offset(headCenter.x - radius * 0.18f, headCenter.y - radius * 0.12f))
}

/**
 * Vector hub badge showing a clear rounded jar holding three bright golden stars.
 */
@Composable
fun CountingJarBadgeIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val u = size.minDimension * 0.42f
        val jarW = u * 1.48f
        val jarH = u * 1.56f
        val jarLeft = cx - jarW / 2f
        val jarTop = size.height * 0.24f
        val outline = Stroke(
            width = (u * 0.10f).coerceAtLeast(2.5f),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        )

        // Clear jar fill
        drawRoundRect(
            color = ToySkySoft,
            topLeft = Offset(jarLeft, jarTop),
            size = Size(jarW, jarH),
            cornerRadius = CornerRadius(u * 0.28f),
        )

        // Three bright stars inside
        drawJarStar(cx - u * 0.30f, jarTop + jarH * 0.68f, u * 0.28f, ToySun)
        drawJarStar(cx + u * 0.30f, jarTop + jarH * 0.66f, u * 0.27f, ToyCoral)
        drawJarStar(cx, jarTop + jarH * 0.36f, u * 0.29f, ToySun)

        // Jar outline + highlight
        drawRoundRect(
            color = InkNavy,
            topLeft = Offset(jarLeft, jarTop),
            size = Size(jarW, jarH),
            cornerRadius = CornerRadius(u * 0.28f),
            style = outline,
        )
        drawRoundRect(
            color = PaperWhite.copy(alpha = 0.72f),
            topLeft = Offset(jarLeft + u * 0.12f, jarTop + u * 0.24f),
            size = Size(u * 0.10f, jarH * 0.56f),
            cornerRadius = CornerRadius(u * 0.05f),
        )

        // Cork/wood collar rim
        val rimW = jarW * 0.80f
        val rimH = u * 0.28f
        drawRoundRect(
            color = ToyBrown,
            topLeft = Offset(cx - rimW / 2f, jarTop - rimH * 0.55f),
            size = Size(rimW, rimH),
            cornerRadius = CornerRadius(u * 0.10f),
        )
        drawRoundRect(
            color = InkNavy,
            topLeft = Offset(cx - rimW / 2f, jarTop - rimH * 0.55f),
            size = Size(rimW, rimH),
            cornerRadius = CornerRadius(u * 0.10f),
            style = outline,
        )
    }
}
