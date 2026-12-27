package com.example.gamelets.countingjar

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.SoundEffect
import com.example.gamelets.GameletAudioCallbacks
import com.example.gamelets.LaunchFrameTicker
import com.example.gamelets.formatCountForSpeech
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

private fun itemDotColor(item: JarItem): Color =
    if (item.kind == JarItemTheme.DUCKS) ToySun else ItemPalette[item.colorIndex % ItemPalette.size]

/**
 * Offline hands-on 1–10 physics Counting Jar gamelet. Tapping anywhere across
 * the clear glass jar drops a chunky star, marble, or rubber duck at that X
 * coordinate to tumble, bounce, and jostle with existing toys. Switching the
 * picker changes only future drops so toddlers can mix and match freely.
 */
@Composable
fun CountingJarGameletScreen(
    audio: GameletAudioCallbacks,
    modifier: Modifier = Modifier,
) {
    val resources = LocalResources.current
    val haptics = LocalHapticFeedback.current

    var state by remember { mutableStateOf(createInitialCountingJarState()) }
    var dropZoneSize by remember { mutableStateOf(IntSize.Zero) }

    val handleDropAt by rememberUpdatedState<(Float?) -> Unit> { xFrac ->
        val result = dropJarItem(state, dropXFrac = xFrac)
        state = result.nextState
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        val word = formatCountForSpeech(resources, result.newCount)
        when (result.outcome) {
            DropJarOutcome.DROPPED -> {
                audio.speakItem(text = word, noteIndex = result.newCount - 1)
            }
            DropJarOutcome.MILESTONE_TEN -> {
                audio.playEffect(SoundEffect.SPARKLE)
                audio.speakItem(text = word, noteIndex = result.newCount - 1)
            }
        }
    }

    val handleDump by rememberUpdatedState<() -> Unit> {
        if (state.items.isEmpty() || state.phase == JarPhase.DUMPING) return@rememberUpdatedState
        state = dumpJar(state)
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        audio.playEffect(SoundEffect.CLEAR_PAGE)
    }

    val handleSelectTheme by rememberUpdatedState<(JarItemTheme) -> Unit> { theme ->
        if (state.selectedTheme == theme) return@rememberUpdatedState
        state = selectJarTheme(state, theme)
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        audio.playEffect(SoundEffect.POP)
    }

    LaunchFrameTicker { dtSec ->
        state = stepCountingJar(state, dtSec)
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

    val itemNoun = when (state.selectedTheme) {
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
        // Left zone: giant bouncy numeric badge + rolling 2x5 ten-frame matching each group of 10
        Column(
            modifier = Modifier
                .width(204.dp)
                .fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            val badgeFontSize = when {
                state.count >= 1000 -> 44.sp
                state.count >= 100 -> 58.sp
                else -> 84.sp
            }
            Surface(
                shape = RoundedCornerShape(34.dp),
                color = PaperWhite,
                border = BorderStroke(5.dp, if (state.isAtMilestone) ToyMeadow else ToySun),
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
                            fontSize = badgeFontSize,
                            lineHeight = badgeFontSize * 1.08f,
                        ),
                        maxLines = 1,
                        fontWeight = FontWeight.Bold,
                        color = if (state.isAtMilestone) ToyMeadow else InkNavy,
                    )
                }
            }

            // Rolling 2x5 ten-frame showing the active group of 10 items (1..10, 11..20, ...)
            val pageStart = if (state.count == 0) {
                0
            } else {
                ((state.count - 1) / JAR_TEN_FRAME_COUNT) * JAR_TEN_FRAME_COUNT
            }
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
                                val itemIdx = pageStart + row * 5 + col
                                val item = if (state.phase == JarPhase.FILLING) state.items.getOrNull(itemIdx) else null
                                val filled = item != null
                                val dotColor = if (filled) itemDotColor(item) else SoftBorder.copy(alpha = 0.65f)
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

        // Center hero: clear rounded jar & physical drop zone (tap X to aim!)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clipToBounds()
                .onSizeChanged { dropZoneSize = it }
                .testTag("countingjar_drop_zone")
                .semantics {
                    contentDescription = dropZoneDescription
                    role = Role.Button
                    onClick(label = dropZoneDescription) {
                        handleDropAt(null)
                        true
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val w = dropZoneSize.width.toFloat().coerceAtLeast(1f)
                        val h = dropZoneSize.height.toFloat().coerceAtLeast(1f)
                        val jarW = min(w * 0.72f, (h * 0.78f) / JAR_ASPECT_RATIO)
                        val jarLeft = (w - jarW) / 2f
                        val xFrac = ((offset.x - jarLeft) / jarW).coerceIn(0f, 1f)
                        handleDropAt(xFrac)
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val jarW = min(size.width * 0.72f, (size.height * 0.78f) / JAR_ASPECT_RATIO)
                val jarH = jarW * JAR_ASPECT_RATIO
                val jarLeft = (size.width - jarW) / 2f
                val jarTop = size.height * 0.16f
                val pivot = Offset(jarLeft + jarW / 2f, jarTop + jarH * 0.52f)
                val outline = Stroke(
                    width = (jarW * 0.024f).coerceIn(4f, 8f),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                )

                rotate(degrees = state.tiltDeg, pivot = pivot) {
                    val bodyRadius = CornerRadius(jarW * 0.14f, jarW * 0.14f)

                    // Consistent sparkling glass interior so mixed Stars, Marbles & Ducks pop
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                PaperWhite.copy(alpha = 0.88f),
                                ToySkySoft.copy(alpha = 0.55f),
                            ),
                            startY = jarTop,
                            endY = jarTop + jarH,
                        ),
                        topLeft = Offset(jarLeft, jarTop),
                        size = Size(jarW, jarH),
                        cornerRadius = bodyRadius,
                    )

                    // Subtle "next up" floating preview peeking above mouth during filling
                    if (state.phase == JarPhase.FILLING) {
                        val previewR = jarW * radiusFracForItemCount(state.items.size + 1) * 0.78f
                        drawJarItemGraphic(
                            kind = state.selectedTheme,
                            cx = jarLeft + jarW * 0.5f,
                            cy = jarTop - previewR * 1.45f,
                            radius = previewR,
                            fill = ItemPalette[state.items.size % ItemPalette.size],
                        )
                    }

                    // Render each physical item with its own preserved kind
                    state.items.forEach { item ->
                        val ix = jarLeft + item.xFrac * jarW
                        val iy = jarTop + item.yFrac * jarH
                        val itemRadius = jarW * item.radiusFrac
                        rotate(degrees = item.rotationDeg, pivot = Offset(ix, iy)) {
                            drawJarItemGraphic(
                                kind = item.kind,
                                cx = ix,
                                cy = iy,
                                radius = itemRadius,
                                fill = ItemPalette[item.colorIndex % ItemPalette.size],
                            )
                        }
                    }

                    // Glass rim outline + glossy reflection strips
                    drawRoundRect(
                        color = ToySkyDeep.copy(alpha = 0.65f),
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

                    // Open cork/wood collar around jar mouth (leaving center visually open)
                    val rimW = jarW * 0.86f
                    val rimH = jarH * 0.082f
                    val rimLeft = jarLeft + (jarW - rimW) / 2f
                    val rimTop = jarTop - rimH * 0.42f
                    val rimCorner = CornerRadius(rimH * 0.42f, rimH * 0.42f)
                    drawRoundRect(ToyBrownDeep, Offset(rimLeft, rimTop + 5f), Size(rimW, rimH), rimCorner)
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

        // Right zone: mix-and-match item pickers + Dump! button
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
                selected = state.selectedTheme == JarItemTheme.STARS,
                onClick = { handleSelectTheme(JarItemTheme.STARS) },
                testTag = "countingjar_theme_stars",
            )
            ThemePillButton(
                text = stringResource(R.string.countingjar_theme_marbles),
                icon = Icons.Rounded.Circle,
                selected = state.selectedTheme == JarItemTheme.MARBLES,
                onClick = { handleSelectTheme(JarItemTheme.MARBLES) },
                testTag = "countingjar_theme_marbles",
            )
            ThemePillButton(
                text = stringResource(R.string.countingjar_theme_ducks),
                icon = Icons.Rounded.WaterDrop,
                selected = state.selectedTheme == JarItemTheme.DUCKS,
                onClick = { handleSelectTheme(JarItemTheme.DUCKS) },
                testTag = "countingjar_theme_ducks",
            )

            ToyPillButton(
                text = stringResource(R.string.countingjar_dump_button),
                onClick = { handleDump() },
                backgroundColor = if (state.isAtMilestone) ToyCoral else ToyOrange,
                shadowColor = if (state.isAtMilestone) ToyCoralDeep else ToySunDeep,
                icon = Icons.Rounded.DeleteSweep,
                testTag = "countingjar_dump_button",
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
                    .alpha(if (state.count > 0) 1f else 0.55f),
            )
        }
    }
}

private fun DrawScope.drawJarItemGraphic(
    kind: JarItemTheme,
    cx: Float,
    cy: Float,
    radius: Float,
    fill: Color,
) {
    when (kind) {
        JarItemTheme.STARS -> drawJarStar(
            cx = cx,
            cy = cy,
            radius = radius * 1.04f,
            fill = fill,
        )
        JarItemTheme.MARBLES -> drawJarMarble(
            cx = cx,
            cy = cy,
            radius = radius * 0.96f,
            fill = fill,
        )
        JarItemTheme.DUCKS -> drawJarDuck(
            cx = cx,
            cy = cy,
            radius = radius * 0.98f,
        )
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
    drawPath(path, InkNavy, style = Stroke(width = (radius * 0.11f).coerceAtLeast(1.5f), join = StrokeJoin.Round))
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
        style = Stroke(width = (radius * 0.11f).coerceAtLeast(1.5f)),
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
        width = (radius * 0.11f).coerceAtLeast(1.5f),
        cap = StrokeCap.Round,
        join = StrokeJoin.Round,
    )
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
    val headCenter = Offset(cx - radius * 0.22f, cy - radius * 0.28f)
    drawCircle(ToySun, radius * 0.52f, headCenter)
    drawCircle(InkNavy, radius * 0.52f, headCenter, style = outline)
    val bill = Path().apply {
        moveTo(headCenter.x - radius * 0.42f, headCenter.y - radius * 0.06f)
        lineTo(headCenter.x - radius * 0.86f, headCenter.y + radius * 0.08f)
        lineTo(headCenter.x - radius * 0.38f, headCenter.y + radius * 0.22f)
        close()
    }
    drawPath(bill, ToyOrange)
    drawPath(bill, InkNavy, style = outline)
    drawArc(
        color = ToyOrange.copy(alpha = 0.72f),
        startAngle = 15f,
        sweepAngle = 155f,
        useCenter = false,
        topLeft = Offset(cx - radius * 0.18f, cy + radius * 0.14f),
        size = Size(radius * 0.78f, radius * 0.42f),
        style = Stroke(width = (radius * 0.12f).coerceAtLeast(1.5f), cap = StrokeCap.Round),
    )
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

        drawRoundRect(
            color = ToySkySoft,
            topLeft = Offset(jarLeft, jarTop),
            size = Size(jarW, jarH),
            cornerRadius = CornerRadius(u * 0.28f),
        )

        drawJarStar(cx - u * 0.30f, jarTop + jarH * 0.68f, u * 0.28f, ToySun)
        drawJarStar(cx + u * 0.30f, jarTop + jarH * 0.66f, u * 0.27f, ToyCoral)
        drawJarMarble(cx, jarTop + jarH * 0.36f, u * 0.24f, ToyTeal)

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
