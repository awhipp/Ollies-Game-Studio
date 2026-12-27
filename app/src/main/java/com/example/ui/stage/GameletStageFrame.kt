package com.example.ui.stage

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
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
import com.example.ui.theme.SoftBorder
import com.example.ui.theme.ToySun
import com.example.ui.theme.ToySunDeep

private val StageHeaderHeight = 68.dp

/**
 * Shared stage wrapper around every gamelet. Uses a single persistent 68dp
 * header bar across both unlocked and locked modes so controls never overlap
 * gamelet canvases and Coloring Studio never shifts vertically on lock/unlock.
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

    var isHoldHintVisible by remember(isLocked) { mutableStateOf(false) }
    val titleAlpha by animateFloatAsState(
        targetValue = when {
            isHoldHintVisible -> 0.15f
            isLocked -> 0.60f
            else -> 1f
        },
        label = "stageTitleAlpha",
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(CreamBackground, gamelet.softBgColor.copy(alpha = 0.55f)),
                ),
            )
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        // Single persistent top header bar shared across unlocked and locked states
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(StageHeaderHeight)
                .padding(horizontal = 20.dp),
        ) {
            AnimatedVisibility(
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
                            onLocked = onLockGamelet,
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
            color = SoftBorder.copy(alpha = 0.55f),
            thickness = 1.dp,
        )

        // Active gamelet body fills the remaining horizontal tablet canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            gamelet.content(audio)
        }
    }
}
