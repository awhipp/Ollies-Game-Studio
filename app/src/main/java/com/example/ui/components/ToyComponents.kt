package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.InkNavy
import com.example.ui.theme.InkNavyMuted
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.SoftBorder
import com.example.ui.theme.ToyCoral
import com.example.ui.theme.ToyCoralDeep
import com.example.ui.theme.ToyMeadow
import com.example.ui.theme.ToyOrange
import com.example.ui.theme.ToySky
import com.example.ui.theme.ToySun
import com.example.ui.theme.WarmSandSurface
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Tactile 3D wooden toy-block card with a raised bottom rim that depresses
 * smoothly on press and springs back with joyful bounce physics.
 */
@Composable
fun ToyBlockCard(
    backgroundColor: Color,
    shadowColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 26.dp,
    depth: Dp = 7.dp,
    borderColor: Color = Color.White.copy(alpha = 0.45f),
    testTag: String? = null,
    contentDescription: String? = null,
    bounceTrigger: Int = 0,
    content: @Composable BoxScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val bounceScale = remember { Animatable(1f) }
    LaunchedEffect(bounceTrigger) {
        if (bounceTrigger > 0) {
            bounceScale.snapTo(1.06f)
            bounceScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            )
        }
    }

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessHigh,
        ),
        label = "toyCardPressScale",
    )

    val topOffset by animateDpAsState(
        targetValue = if (isPressed) depth * 0.65f else 0.dp,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "toyCardPressDepth",
    )

    val shape = RoundedCornerShape(cornerRadius)
    val taggedModifier = if (testTag != null) modifier.testTag(testTag) else modifier

    Box(
        modifier = taggedModifier
            .scale(pressScale * bounceScale.value),
    ) {
        // Raised 3D toy bottom rim
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(top = depth)
                .clip(shape)
                .background(shadowColor),
        )
        // Main tactile surface
        Surface(
            shape = shape,
            color = backgroundColor,
            border = BorderStroke(2.5.dp, borderColor),
            modifier = Modifier
                .matchParentSize()
                .padding(bottom = depth)
                .offset(y = topOffset)
                .clip(shape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick,
                )
                .semantics {
                    if (contentDescription != null) {
                        this.contentDescription = contentDescription
                    }
                },
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                content = content,
            )
        }
    }
}

/**
 * Lightweight confetti & sparkle particle burst rendered over a tapped card.
 */
@Composable
fun SparkleBurstOverlay(
    trigger: Int,
    burstColors: List<Color> = listOf(ToySun, ToyCoral, ToySky, ToyMeadow, ToyOrange),
    modifier: Modifier = Modifier,
) {
    val progress = remember { Animatable(1f) }
    LaunchedEffect(trigger) {
        if (trigger > 0) {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
            )
        }
    }

    if (progress.value < 0.99f && trigger > 0) {
        Canvas(modifier = modifier.fillMaxSize()) {
            val t = progress.value
            val alpha = (1f - t).coerceIn(0f, 1f)
            val center = Offset(size.width / 2f, size.height * 0.44f)
            val maxRadius = size.minDimension * 0.48f
            val particleCount = 12
            for (i in 0 until particleCount) {
                val angle = (2.0 * PI * i / particleCount) + (trigger * 0.37)
                val dist = maxRadius * (0.22f + 0.85f * t)
                val x = center.x + (cos(angle) * dist).toFloat()
                val y = center.y + (sin(angle) * dist).toFloat()
                val radius = (size.minDimension * 0.045f) * (1f - t * 0.45f)
                val color = burstColors[i % burstColors.size].copy(alpha = alpha)
                drawCircle(
                    color = color,
                    radius = radius,
                    center = Offset(x, y),
                )
            }
        }
    }
}

/**
 * Chunky, accessible pill button with tactile depth and >= 48dp minimum touch target.
 */
@Composable
fun ToyPillButton(
    text: String,
    onClick: () -> Unit,
    backgroundColor: Color,
    shadowColor: Color,
    contentColor: Color = PaperWhite,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
    testTag: String? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressOffset by animateDpAsState(
        targetValue = if (isPressed) 3.dp else 0.dp,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "pillPressOffset",
    )
    val shape = RoundedCornerShape(50)
    val taggedModifier = if (testTag != null) modifier.testTag(testTag) else modifier

    Box(
        modifier = taggedModifier.heightIn(min = 48.dp),
        contentAlignment = Alignment.Center,
    ) {
        // Shadow base
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(top = 4.dp)
                .clip(shape)
                .background(shadowColor),
        )
        Surface(
            shape = shape,
            color = backgroundColor,
            modifier = Modifier
                .padding(bottom = 4.dp)
                .offset(y = pressOffset)
                .heightIn(min = 48.dp)
                .clip(shape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick,
                ),
        ) {
            Row(
                modifier = Modifier.padding(contentPadding),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = contentColor,
                )
            }
        }
    }
}

/**
 * Subtle parent Settings gear button (>= 48dp touch target) styled to blend
 * quietly into both the Hub header and the unlocked gamelet stage header.
 */
@Composable
fun SettingsIconButton(
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val description = stringResource(R.string.action_settings)
    Surface(
        shape = CircleShape,
        color = WarmSandSurface,
        border = BorderStroke(2.dp, SoftBorder),
        modifier = modifier
            .size(48.dp)
            .testTag(testTag)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Rounded.Settings,
                contentDescription = null,
                tint = InkNavyMuted,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

/**
 * Continuous press-and-hold gesture modifier using monotonic Compose frame
 * timing so progress is smooth across refresh rates and deterministic in tests.
 */
@Composable
fun Modifier.holdToConfirm(
    holdDurationMs: Long,
    onHoldingChanged: (Boolean) -> Unit,
    onProgressChanged: (Float) -> Unit,
    onConfirmed: () -> Unit,
    enabled: Boolean = true,
): Modifier {
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val currentOnHoldingChanged by rememberUpdatedState(onHoldingChanged)
    val currentOnProgressChanged by rememberUpdatedState(onProgressChanged)
    val currentOnConfirmed by rememberUpdatedState(onConfirmed)

    return this.pointerInput(holdDurationMs, enabled) {
        if (!enabled) return@pointerInput
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false)
            currentOnProgressChanged(0f)
            currentOnHoldingChanged(true)
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)

            var completed = false
            val timerJob: Job = scope.launch {
                val startNanos = withFrameNanos { it }
                val durationNanos = holdDurationMs * 1_000_000L
                while (isActive) {
                    val nowNanos = withFrameNanos { it }
                    val frac = ((nowNanos - startNanos).toFloat() / durationNanos.toFloat())
                        .coerceIn(0f, 1f)
                    currentOnProgressChanged(frac)
                    if (frac >= 1f) {
                        completed = true
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        currentOnConfirmed()
                        break
                    }
                }
            }

            waitForUpOrCancellation()
            timerJob.cancel()
            currentOnHoldingChanged(false)
            if (!completed) {
                currentOnProgressChanged(0f)
            }
        }
    }
}

/**
 * Parent Lock action button: requires a continuous 3-second hold with a
 * sweeping progress fill before locking the active gamelet for Ollie.
 */
@Composable
fun HoldToLockButton(
    onLocked: () -> Unit,
    modifier: Modifier = Modifier,
    holdDurationMs: Long = 3000L,
    onHoldingChanged: (Boolean) -> Unit = {},
) {
    var isHolding by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    val lockButtonDescription = stringResource(R.string.lock_button_description)
    val pressOffset by animateDpAsState(
        targetValue = if (isHolding) 3.dp else 0.dp,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "lockPillPressOffset",
    )
    val shape = RoundedCornerShape(50)

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        AnimatedVisibility(
            visible = isHolding,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(150)),
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = InkNavy.copy(alpha = 0.85f),
            ) {
                Text(
                    text = stringResource(R.string.lock_button_hold_hint),
                    style = MaterialTheme.typography.labelMedium,
                    color = PaperWhite,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("stage_lock_for_ollie_button")
                .semantics {
                    contentDescription = lockButtonDescription
                    role = Role.Button
                }
                .holdToConfirm(
                    holdDurationMs = holdDurationMs,
                    onHoldingChanged = { holding ->
                        isHolding = holding
                        onHoldingChanged(holding)
                    },
                    onProgressChanged = { progress = it },
                    onConfirmed = onLocked,
                ),
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .padding(top = 4.dp)
                    .clip(shape)
                    .background(ToyCoralDeep),
            )
            Surface(
                shape = shape,
                color = ToyCoral,
                modifier = Modifier
                    .padding(bottom = 4.dp)
                    .offset(y = pressOffset)
                    .heightIn(min = 48.dp)
                    .clip(shape),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (progress > 0f) {
                        Canvas(modifier = Modifier.matchParentSize()) {
                            drawRect(
                                color = ToySun.copy(alpha = 0.50f),
                                size = Size(size.width * progress, size.height),
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = PaperWhite,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.action_lock_for_ollie),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = PaperWhite,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Corner Parent Lock button: stays subtle and unobtrusive while locked, and
 * requires a continuous 3-second hold with a radial progress ring to unlock.
 */
@Composable
fun HoldToUnlockButton(
    onUnlocked: () -> Unit,
    modifier: Modifier = Modifier,
    holdDurationMs: Long = 3000L,
    onHoldingChanged: (Boolean) -> Unit = {},
) {
    var isHolding by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    val lockDescription = stringResource(R.string.lock_icon_description)

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        AnimatedVisibility(
            visible = isHolding,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(150)),
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = InkNavy.copy(alpha = 0.85f),
            ) {
                Text(
                    text = stringResource(R.string.lock_hold_hint),
                    style = MaterialTheme.typography.labelMedium,
                    color = PaperWhite,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(52.dp)
                .testTag("parent_hold_to_unlock_button")
                .semantics {
                    contentDescription = lockDescription
                    role = Role.Button
                }
                .clip(CircleShape)
                .background(
                    if (isHolding) InkNavy.copy(alpha = 0.85f)
                    else InkNavy.copy(alpha = 0.20f),
                )
                .holdToConfirm(
                    holdDurationMs = holdDurationMs,
                    onHoldingChanged = { holding ->
                        isHolding = holding
                        onHoldingChanged(holding)
                    },
                    onProgressChanged = { progress = it },
                    onConfirmed = onUnlocked,
                ),
        ) {
            if (progress > 0f) {
                Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
                    val strokeWidth = 4.5.dp.toPx()
                    drawArc(
                        color = PaperWhite.copy(alpha = 0.25f),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                        size = Size(size.width, size.height),
                    )
                    drawArc(
                        color = ToySun,
                        startAngle = -90f,
                        sweepAngle = 360f * progress,
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                        size = Size(size.width, size.height),
                    )
                }
            }
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = if (isHolding) ToySun else InkNavy.copy(alpha = 0.55f),
                modifier = Modifier.size(24.dp),
            )
        }
    }
}
