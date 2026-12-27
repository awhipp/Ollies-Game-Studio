package com.example.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.BuildConfig
import com.example.R
import com.example.audio.DrumInstrument
import com.example.audio.SoundEffect
import com.example.audio.StudioAudioEngine
import com.example.audio.VoiceMode
import com.example.gamelets.GameletAudioCallbacks
import com.example.gamelets.GameletRegistry
import com.example.ui.components.LATEST_RELEASES_URL
import com.example.ui.components.StudioSettingsDialog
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
    val context = LocalContext.current
    var showSettingsDialog by remember { mutableStateOf(false) }
    var savedHubScrollIndex by rememberSaveable { mutableIntStateOf(0) }
    var savedHubScrollOffset by rememberSaveable { mutableIntStateOf(0) }
    var savedHubScrollAnchorKey by rememberSaveable { mutableStateOf<String?>(null) }

    // Sync audio engine settings with parent toggles
    LaunchedEffect(uiState.soundEffectsEnabled) {
        audioEngine.soundEffectsEnabled = uiState.soundEffectsEnabled
    }
    LaunchedEffect(uiState.voiceMode) {
        audioEngine.voiceMode = uiState.voiceMode
    }
    // Sync Activity immersive mode with lock state and ensure Settings closes when locked
    LaunchedEffect(uiState.isLocked) {
        if (uiState.isLocked) {
            showSettingsDialog = false
        }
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

            override fun playNote(noteIndex: Int) {
                audioEngine.playNote(noteIndex)
            }

            override fun speakAnimal(animalId: String, text: String) {
                audioEngine.speakAnimal(animalId, text)
            }

            override fun playDrum(instrument: DrumInstrument) {
                audioEngine.playDrum(instrument)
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
                selectedFilter = uiState.selectedHubFilter,
                favoriteIds = uiState.favoriteGameletIds,
                recentIds = uiState.recentGameletIds,
                initialScrollIndex = savedHubScrollIndex,
                initialScrollOffset = savedHubScrollOffset,
                initialScrollAnchorKey = savedHubScrollAnchorKey,
                onSaveScrollPosition = { index, offset, anchorKey ->
                    savedHubScrollIndex = index
                    savedHubScrollOffset = offset
                    savedHubScrollAnchorKey = anchorKey
                },
                onSelectFilter = { filter ->
                    if (viewModel.selectHubFilter(filter)) {
                        savedHubScrollIndex = 0
                        savedHubScrollOffset = 0
                        savedHubScrollAnchorKey = null
                        audioEngine.playEffect(SoundEffect.POP)
                    }
                },
                onToggleFavorite = { id ->
                    val isNowFavorite = viewModel.toggleFavoriteGamelet(id)
                    audioEngine.playEffect(if (isNowFavorite) SoundEffect.SPARKLE else SoundEffect.POP)
                },
                onOpenGamelet = { id ->
                    viewModel.openGamelet(id)
                    audioEngine.playEffect(SoundEffect.SPARKLE)
                },
                onOpenSettings = { showSettingsDialog = true },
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
                onOpenSettings = {
                    if (!uiState.isLocked) {
                        showSettingsDialog = true
                    }
                },
                onLockGamelet = {
                    showSettingsDialog = false
                    audioEngine.playEffect(SoundEffect.LOCK)
                    viewModel.lockCurrentGamelet()
                },
                onUnlockGamelet = {
                    audioEngine.playEffect(SoundEffect.UNLOCK)
                    viewModel.unlockCurrentGamelet()
                },
            )
        }
    }

    if (showSettingsDialog && !uiState.isLocked) {
        StudioSettingsDialog(
            soundEffectsEnabled = uiState.soundEffectsEnabled,
            voiceMode = uiState.voiceMode,
            versionName = BuildConfig.VERSION_NAME,
            versionCode = BuildConfig.VERSION_CODE,
            onToggleSoundEffects = {
                val nextEnabled = !uiState.soundEffectsEnabled
                viewModel.toggleSoundEffects()
                audioEngine.soundEffectsEnabled = nextEnabled
                if (nextEnabled) {
                    audioEngine.playEffect(SoundEffect.SPARKLE)
                }
            },
            onCycleVoiceMode = {
                val nextMode = uiState.voiceMode.next()
                viewModel.cycleVoiceMode()
                audioEngine.voiceMode = nextMode
                when (nextMode) {
                    VoiceMode.GENTLE -> audioEngine.speakPrompt(
                        resources.getString(R.string.action_speech_gentle),
                    )
                    VoiceMode.NORMAL -> audioEngine.speakPrompt(
                        resources.getString(R.string.action_speech_normal),
                    )
                    VoiceMode.OFF -> Unit
                }
            },
            onCheckForUpdates = {
                val intent = Intent(Intent.ACTION_VIEW, LATEST_RELEASES_URL.toUri())
                try {
                    context.startActivity(intent)
                } catch (_: ActivityNotFoundException) {
                    Toast.makeText(
                        context,
                        resources.getString(R.string.settings_no_browser),
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            },
            onDismiss = { showSettingsDialog = false },
        )
    }
}
