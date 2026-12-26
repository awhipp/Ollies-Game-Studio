package com.example.ui.stage

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.gamelets.GameletAudioCallbacks
import com.example.gamelets.GameletDefinition
import com.example.ui.components.HoldToUnlockButton
import com.example.ui.components.ToyPillButton
import com.example.ui.theme.CreamBackground
import com.example.ui.theme.InkNavy
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.ToyCoral
import com.example.ui.theme.ToyCoralDeep
import com.example.ui.theme.ToySun
import com.example.ui.theme.ToySunDeep

/**
 * Shared stage wrapper around every gamelet. Handles:
 * 1. Unlocked parent bar (Back to Studio + Lock for Ollie)
 * 2. Locked toddler mode (hides navigation chrome, intercepts system Back,
 *    and shows a subtle 3-second hold-to-unlock corner control).
 */
@Composable
fun GameletStageFrame(
    gamelet: GameletDefinition,
    isLocked: Boolean,
    audio: GameletAudioCallbacks,
    onBackToStudio: () -> Unit,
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
        Column(modifier = Modifier.fillMaxSize()) {
            AnimatedVisibility(
                visible = !isLocked,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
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

                    Text(
                        text = stringResource(gamelet.titleRes),
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = InkNavy,
                    )

                    ToyPillButton(
                        text = stringResource(R.string.action_lock_for_ollie),
                        onClick = onLockGamelet,
                        backgroundColor = ToyCoral,
                        shadowColor = ToyCoralDeep,
                        contentColor = PaperWhite,
                        icon = Icons.Rounded.Lock,
                        testTag = "stage_lock_for_ollie_button",
                    )
                }
            }

            // Active gamelet body fills the remaining horizontal tablet canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                gamelet.content(audio)
            }
        }

        // Subtle corner 3-second hold-to-unlock control only when locked
        if (isLocked) {
            HoldToUnlockButton(
                onUnlocked = onUnlockGamelet,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 12.dp, end = 16.dp),
            )
        }
    }
}
