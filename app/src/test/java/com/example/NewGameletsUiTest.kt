package com.example

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.DpRect
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.audio.SoundEffect
import com.example.audio.StudioAudioEngine
import com.example.audio.TtsBackend
import com.example.gamelets.GameletAudioCallbacks
import com.example.gamelets.blocks.BlockTowerGameletScreen
import com.example.gamelets.bubbles.BubblePopGameletScreen
import com.example.gamelets.countingjar.CountingJarGameletScreen
import com.example.ui.OlliesStudioApp
import com.example.ui.StudioViewModel
import com.example.ui.theme.OlliesStudioTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "w1280dp-h800dp-land")
class NewGameletsUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private class NoOpTtsBackend : TtsBackend {
        override fun configureDefaults() = Unit
        override fun setSpeechRate(speechRate: Float) = Unit
        override fun setPitch(pitch: Float) = Unit
        override fun speak(text: String, utteranceId: String) = Unit
        override fun stop() = Unit
        override fun shutdown() = Unit
    }

    private class RecordingAudioCallbacks : GameletAudioCallbacks {
        val spokenItems = mutableListOf<Pair<String, Int>>()
        val spokenPrompts = mutableListOf<String>()
        val effects = mutableListOf<SoundEffect>()
        val notes = mutableListOf<Int>()
        val spokenAnimals = mutableListOf<Triple<String, String, Int>>()

        override fun speakItem(text: String, noteIndex: Int) {
            spokenItems += text to noteIndex
        }

        override fun speakPrompt(text: String) {
            spokenPrompts += text
        }

        override fun playEffect(effect: SoundEffect) {
            effects += effect
        }

        override fun playNote(noteIndex: Int) {
            notes += noteIndex
        }

        override fun speakAnimal(animalId: String, text: String, noteIndex: Int) {
            spokenAnimals += Triple(animalId, text, noteIndex)
        }
    }

    private fun createTestAudioEngine(): StudioAudioEngine =
        StudioAudioEngine(
            onPlayMarimba = {},
            onPlayEffect = {},
            onReleaseSynth = {},
            ttsFactory = { onReady ->
                onReady()
                NoOpTtsBackend()
            },
        )

    private fun DpRect.overlaps(other: DpRect): Boolean =
        left < other.right && right > other.left && top < other.bottom && bottom > other.top

    @Test
    fun hub_scrollsToShowAllThreeNewGamelets_andOpensUnlocked() {
        val audioEngine = createTestAudioEngine()
        val viewModel = StudioViewModel()

        composeTestRule.setContent {
            OlliesStudioTheme {
                OlliesStudioApp(
                    audioEngine = audioEngine,
                    onLockedStateChanged = {},
                    viewModel = viewModel,
                )
            }
        }

        // Default autoAdvance=true lets LazyVerticalGrid settle during performScrollToNode
        listOf("countingjar", "blocks", "bubbles").forEach { id ->
            composeTestRule.onNodeWithTag("gamelet_hub_grid")
                .performScrollToNode(hasTestTag("gamelet_card_$id"))
            composeTestRule.onNodeWithTag("gamelet_card_$id").assertIsDisplayed()
        }

        // Pause autoAdvance before entering Bubble Pop's continuous withFrameNanos loop
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.onNodeWithTag("gamelet_card_bubbles").performClick()
        composeTestRule.mainClock.advanceTimeBy(500L)
        assertEquals("bubbles", viewModel.uiState.value.activeGameletId)
        assertFalse(viewModel.uiState.value.isLocked)

        audioEngine.release()
    }

    @Test
    fun newGamelets_lockedUnlockButtonNeverOverlapsPlayfieldOrControls() {
        val audioEngine = createTestAudioEngine()
        val viewModel = StudioViewModel()

        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            OlliesStudioTheme {
                OlliesStudioApp(
                    audioEngine = audioEngine,
                    onLockedStateChanged = {},
                    viewModel = viewModel,
                )
            }
        }
        composeTestRule.mainClock.advanceTimeBy(300L)

        // Bubble Pop clearance
        composeTestRule.runOnIdle {
            viewModel.openGamelet("bubbles")
            viewModel.lockCurrentGamelet()
        }
        composeTestRule.mainClock.advanceTimeBy(500L)
        val bubblesUnlock = composeTestRule.onNodeWithTag("parent_hold_to_unlock_button").getUnclippedBoundsInRoot()
        val bubblesField = composeTestRule.onNodeWithTag("bubbles_playfield").getUnclippedBoundsInRoot()
        assertFalse("Unlock ($bubblesUnlock) must not overlap bubbles_playfield ($bubblesField)", bubblesUnlock.overlaps(bubblesField))

        // Block Tower clearance
        composeTestRule.runOnIdle {
            viewModel.openGamelet("blocks")
            viewModel.lockCurrentGamelet()
        }
        composeTestRule.mainClock.advanceTimeBy(500L)
        val blocksUnlock = composeTestRule.onNodeWithTag("parent_hold_to_unlock_button").getUnclippedBoundsInRoot()
        val blocksField = composeTestRule.onNodeWithTag("blocks_playfield").getUnclippedBoundsInRoot()
        val blocksAdd = composeTestRule.onNodeWithTag("blocks_add_button").getUnclippedBoundsInRoot()
        val blocksCrash = composeTestRule.onNodeWithTag("blocks_crash_button").getUnclippedBoundsInRoot()
        assertFalse(blocksUnlock.overlaps(blocksField))
        assertFalse(blocksUnlock.overlaps(blocksAdd))
        assertFalse(blocksUnlock.overlaps(blocksCrash))

        // Counting Jar clearance
        composeTestRule.runOnIdle {
            viewModel.openGamelet("countingjar")
            viewModel.lockCurrentGamelet()
        }
        composeTestRule.mainClock.advanceTimeBy(500L)
        val jarUnlock = composeTestRule.onNodeWithTag("parent_hold_to_unlock_button").getUnclippedBoundsInRoot()
        val jarDrop = composeTestRule.onNodeWithTag("countingjar_drop_zone").getUnclippedBoundsInRoot()
        val jarStars = composeTestRule.onNodeWithTag("countingjar_theme_stars").getUnclippedBoundsInRoot()
        val jarDump = composeTestRule.onNodeWithTag("countingjar_dump_button").getUnclippedBoundsInRoot()
        assertFalse(jarUnlock.overlaps(jarDrop))
        assertFalse(jarUnlock.overlaps(jarStars))
        assertFalse(jarUnlock.overlaps(jarDump))

        audioEngine.release()
    }

    @Test
    fun bubbles_tapPopsWithPopSoundAndCountingSpeech() {
        val fakeAudio = RecordingAudioCallbacks()
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            OlliesStudioTheme {
                BubblePopGameletScreen(audio = fakeAudio)
            }
        }
        composeTestRule.mainClock.advanceTimeBy(100L)

        composeTestRule.onNodeWithTag("bubbles_playfield")
            .performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.mainClock.advanceTimeBy(100L)
        assertTrue(fakeAudio.effects.contains(SoundEffect.POP))
        assertEquals(listOf("One"), fakeAudio.spokenPrompts)

        composeTestRule.onNodeWithTag("bubbles_playfield")
            .performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.mainClock.advanceTimeBy(100L)
        assertEquals(listOf("One", "Two"), fakeAudio.spokenPrompts)
    }

    @Test
    fun blocks_addStacksWithDropSoundAndNotes_andCrashPlaysCrashSound() {
        val fakeAudio = RecordingAudioCallbacks()
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            OlliesStudioTheme {
                BlockTowerGameletScreen(audio = fakeAudio)
            }
        }
        composeTestRule.mainClock.advanceTimeBy(100L)

        composeTestRule.onNodeWithTag("blocks_add_button").performClick()
        composeTestRule.onNodeWithTag("blocks_add_button").performClick()
        composeTestRule.mainClock.advanceTimeBy(100L)

        assertEquals(listOf(0, 1), fakeAudio.notes)
        assertEquals(2, fakeAudio.effects.count { it == SoundEffect.BLOCK_DROP })

        composeTestRule.onNodeWithTag("blocks_crash_button").performClick()
        composeTestRule.mainClock.advanceTimeBy(100L)
        assertTrue(fakeAudio.effects.contains(SoundEffect.TOWER_CRASH))
        assertTrue(fakeAudio.spokenPrompts.contains("Crash!"))
    }

    @Test
    fun countingJar_countsOneToTen_staysFull_switchesThemes_andDumps() {
        val fakeAudio = RecordingAudioCallbacks()
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            OlliesStudioTheme {
                CountingJarGameletScreen(audio = fakeAudio)
            }
        }
        composeTestRule.mainClock.advanceTimeBy(100L)

        repeat(10) {
            composeTestRule.onNodeWithTag("countingjar_drop_zone").performClick()
        }
        composeTestRule.mainClock.advanceTimeBy(200L)

        assertEquals((0..9).toList(), fakeAudio.spokenItems.map { it.second })
        assertEquals("One", fakeAudio.spokenItems.first().first)
        assertEquals("Nine", fakeAudio.spokenItems[8].first)
        assertEquals("Ten! Yay!", fakeAudio.spokenItems.last().first)
        assertTrue(fakeAudio.effects.contains(SoundEffect.SPARKLE))

        // Switch theme mid-full
        composeTestRule.onNodeWithTag("countingjar_theme_marbles").performClick()
        composeTestRule.onNodeWithTag("countingjar_theme_ducks").performClick()
        composeTestRule.mainClock.advanceTimeBy(100L)
        assertTrue(fakeAudio.spokenPrompts.contains("Marbles"))
        assertTrue(fakeAudio.spokenPrompts.contains("Ducks"))

        // Explicit Dump! clears with CLEAR_PAGE effect and Dump! announcement
        composeTestRule.onNodeWithTag("countingjar_dump_button").performClick()
        composeTestRule.mainClock.advanceTimeBy(100L)
        assertTrue(fakeAudio.effects.contains(SoundEffect.CLEAR_PAGE))
        assertTrue(fakeAudio.spokenPrompts.contains("Dump!"))
    }
}
