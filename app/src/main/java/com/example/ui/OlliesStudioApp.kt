package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.audio.SoundEffect
import com.example.audio.StudioAudioEngine
import com.example.gamelets.GameletAudioCallbacks
import com.example.gamelets.GameletRegistry
import com.example.ui.hub.StudioHubScreen
import com.example.ui.stage.GameletStageFrame

@Composable
fun OlliesStudioApp(
    audioEngine: StudioAudioEngine,
    onLockedStateChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: StudioViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val resources = LocalResources.current

    // Sync audio engine settings with parent toggles
    LaunchedEffect(uiState.soundEffectsEnabled) {
        audioEngine.soundEffectsEnabled = uiState.soundEffectsEnabled
    }
    LaunchedEffect(uiState.gentleSpeechPace) {
        audioEngine.gentleSpeechPace = uiState.gentleSpeechPace
    }
    // Sync Activity immersive mode with lock state
    LaunchedEffect(uiState.isLocked) {
        onLockedStateChanged(uiState.isLocked)
    }

    val audioCallbacks = remember(audioEngine) {
        object : GameletAudioCallbacks {
            override fun speakItem(text: String, noteIndex: Int) {
                audioEngine.speakItem(text, noteIndex)
            }

            override fun speakPrompt(text: String) {
                audioEngine.speakPrompt(text)
            }

            override fun playEffect(effect: SoundEffect) {
                audioEngine.playEffect(effect)
            }
        }
    }

    val activeGamelet = remember(uiState.activeGameletId) {
        GameletRegistry.findById(uiState.activeGameletId)
    }

    AnimatedContent(
        targetState = activeGamelet,
        transitionSpec = {
            (fadeIn() + scaleIn(initialScale = 0.96f)) togetherWith fadeOut()
        },
        label = "studioScreenTransition",
        modifier = modifier.fillMaxSize(),
    ) { gamelet ->
        if (gamelet == null) {
            StudioHubScreen(
                gamelets = GameletRegistry.allGamelets,
                soundEffectsEnabled = uiState.soundEffectsEnabled,
                gentleSpeechPace = uiState.gentleSpeechPace,
                onOpenGamelet = { id, startLocked ->
                    val target = GameletRegistry.findById(id)
                    viewModel.openGamelet(id, startLocked = startLocked)
                    if (startLocked) {
                        audioEngine.playEffect(SoundEffect.LOCK)
                    } else {
                        audioEngine.playEffect(SoundEffect.SPARKLE)
                    }
                    if (target != null) {
                        audioEngine.speakPrompt(resources.getString(target.titleRes))
                    }
                },
                onToggleSoundEffects = {
                    viewModel.toggleSoundEffects()
                    if (!uiState.soundEffectsEnabled) {
                        // Turning ON — give immediate confirmation chime
                        audioEngine.soundEffectsEnabled = true
                        audioEngine.playEffect(SoundEffect.SPARKLE)
                    }
                },
                onToggleGentleSpeechPace = {
                    viewModel.toggleGentleSpeechPace()
                    val nextGentle = !uiState.gentleSpeechPace
                    audioEngine.gentleSpeechPace = nextGentle
                    audioEngine.speakPrompt(
                        resources.getString(
                            if (nextGentle) R.string.action_speech_gentle
                            else R.string.action_speech_normal,
                        ),
                    )
                },
            )
        } else {
            GameletStageFrame(
                gamelet = gamelet,
                isLocked = uiState.isLocked,
                audio = audioCallbacks,
                onBackToStudio = {
                    audioEngine.playEffect(SoundEffect.POP)
                    viewModel.closeGamelet()
                },
                onLockGamelet = {
                    audioEngine.playEffect(SoundEffect.LOCK)
                    audioEngine.speakPrompt(resources.getString(R.string.lock_status_locked))
                    viewModel.lockCurrentGamelet()
                },
                onUnlockGamelet = {
                    audioEngine.playEffect(SoundEffect.UNLOCK)
                    audioEngine.speakPrompt(resources.getString(R.string.lock_status_unlocked))
                    viewModel.unlockCurrentGamelet()
                },
            )
        }
    }
}
