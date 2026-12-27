package com.example.ui.stage

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.gamelets.GameletAudioCallbacks
import com.example.gamelets.GameletDefinition
import com.example.ui.components.HoldToLockButton
import com.example.ui.components.HoldToUnlockButton
import com.example.ui.components.SettingsIconButton
import com.example.ui.components.ToyPillButton
import com.example.ui.theme.CreamBackground
import com.example.ui.theme.InkNavy
import com.example.ui.theme.InkNavyMuted
import com.example.ui.theme.SoftBorder
import com.example.ui.theme.ToySun
import com.example.ui.theme.ToySunDeep

private val StageHeaderHeight = 68.dp

/**
 * Shared stage wrapper around every gamelet. Gives gamelets 100% of the safe-drawing
 * viewport by keeping the 68dp header bar hidden by default behind a compact top-center
 * pull-tab overlay so toggling never shifts or resizes gamelet canvases. Clips all
 * gamelet drawing strictly to stage bounds and preserves the 3s Parent Lock hold.
 */
@Composable
fun GameletStageFrame(
    gamelet: GameletDefinition,
    isLocked: Boolean,
    audio: GameletAudioCallbacks,
    onBackToStudio: () -> Unit,
    onOpenSettings: () -> Unit,
    onLockGamelet: () -> Unit,
    onUnlockGamelet: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Intercept hardware/gesture Back: locked swallows it; unlocked returns cleanly to Hub.
    BackHandler(enabled = true) {
        if (!isLocked) {
            onBackToStudio()
        }
    }

    var isHeaderExpanded by remember(gamelet.id) { mutableStateOf(false) }
    var isHoldHintVisible by remember(isLocked, isHeaderExpanded) { mutableStateOf(false) }
    val titleAlpha by animateFloatAsState(
        targetValue = when {
            isHoldHintVisible -> 0.15f
            isLocked -> 0.60f
            else -> 1f
        },
        label = "stageTitleAlpha",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(CreamBackground, gamelet.softBgColor.copy(alpha = 0.55f)),
                ),
            )
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        // Active gamelet fills the full safe-drawing stage and clips strictly to bounds
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clipToBounds()
                .testTag("stage_gamelet_content"),
        ) {
            gamelet.content(audio)
        }

        // Floating top header overlay + centered pull-tab handle
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AnimatedVisibility(
                visible = isHeaderExpanded,
                enter = slideInVertically { -it } + fadeIn(),
                exit = slideOutVertically { -it } + fadeOut(),
            ) {
                Surface(
                    color = CreamBackground.copy(alpha = 0.96f),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("stage_header_overlay")
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Main)
                                    event.changes.forEach { it.consume() }
                                }
                            }
                        },
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(StageHeaderHeight)
                                .padding(horizontal = 20.dp),
                        ) {
                            androidx.compose.animation.AnimatedVisibility(
                                visible = !isLocked,
                                enter = fadeIn(),
                                exit = fadeOut(),
                                modifier = Modifier.align(Alignment.CenterStart),
                            ) {
                                ToyPillButton(
                                    text = stringResource(R.string.action_back_to_studio),
                                    onClick = onBackToStudio,
                                    backgroundColor = ToySun,
                                    shadowColor = ToySunDeep,
                                    contentColor = InkNavy,
                                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                                    testTag = "stage_back_to_studio_button",
                                )
                            }

                            Text(
                                text = stringResource(gamelet.titleRes),
                                style = MaterialTheme.typography.headlineLarge,
                                fontWeight = FontWeight.Bold,
                                color = InkNavy,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(horizontal = 180.dp)
                                    .alpha(titleAlpha),
                            )

                            AnimatedContent(
                                targetState = isLocked,
                                transitionSpec = { fadeIn() togetherWith fadeOut() },
                                label = "stageHeaderEndControls",
                                modifier = Modifier.align(Alignment.CenterEnd),
                            ) { locked ->
                                if (!locked) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        SettingsIconButton(
                                            onClick = onOpenSettings,
                                            testTag = "stage_settings_button",
                                        )

                                        HoldToLockButton(
                                            onLocked = {
                                                isHeaderExpanded = false
                                                onLockGamelet()
                                            },
                                            onHoldingChanged = { isHoldHintVisible = it },
                                        )
                                    }
                                } else {
                                    HoldToUnlockButton(
                                        onUnlocked = onUnlockGamelet,
                                        onHoldingChanged = { isHoldHintVisible = it },
                                    )
                                }
                            }
                        }

                        HorizontalDivider(
                            color = SoftBorder.copy(alpha = 0.7f),
                            thickness = 1.dp,
                        )
                    }
                }
            }

            StageHeaderToggleTab(
                isExpanded = isHeaderExpanded,
                isLocked = isLocked,
                onToggle = { isHeaderExpanded = !isHeaderExpanded },
            )
        }
    }
}

@Composable
private fun StageHeaderToggleTab(
    isExpanded: Boolean,
    isLocked: Boolean,
    onToggle: () -> Unit,
) {
    val description = stringResource(
        if (isExpanded) R.string.stage_header_hide else R.string.stage_header_show,
    )
    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = Modifier
            .widthIn(min = 84.dp)
            .heightIn(min = 48.dp)
            .testTag("stage_header_toggle_button")
            .semantics {
                contentDescription = description
                selected = isExpanded
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClickLabel = description,
                onClick = onToggle,
            ),
    ) {
        Surface(
            shape = RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp),
            color = when {
                isExpanded -> CreamBackground
                isLocked -> CreamBackground.copy(alpha = 0.68f)
                else -> CreamBackground.copy(alpha = 0.86f)
            },
            border = BorderStroke(
                width = 1.5.dp,
                color = if (isExpanded) InkNavy.copy(alpha = 0.35f) else SoftBorder,
            ),
            shadowElevation = if (isExpanded) 4.dp else 2.dp,
            modifier = Modifier
                .width(72.dp)
                .height(24.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!isExpanded && isLocked) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = InkNavy.copy(alpha = 0.60f),
                        modifier = Modifier.size(13.dp),
                    )
                }
                Icon(
                    imageVector = if (isExpanded) {
                        Icons.Rounded.KeyboardArrowUp
                    } else {
                        Icons.Rounded.KeyboardArrowDown
                    },
                    contentDescription = null,
                    tint = when {
                        isExpanded -> InkNavy
                        isLocked -> InkNavy.copy(alpha = 0.60f)
                        else -> InkNavyMuted
                    },
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}
