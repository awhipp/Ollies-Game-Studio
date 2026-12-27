package com.example

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.audio.SoundEffect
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

    @Test
    fun hub_displaysAllThreeNewGamelets_andOpensSilentlyUnlocked() {
        val backend = NoOpTtsBackend()
        val effects = mutableListOf<SoundEffect>()
        val audioEngine = createTestAudioEngine(backend = backend, effects = effects)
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

        listOf("countingjar", "blocks", "bubbles").forEach { id ->
            composeTestRule.onNodeWithTag("gamelet_hub_grid").performScrollToKey(id)
            composeTestRule.onNodeWithTag("gamelet_card_$id").assertIsDisplayed()
        }

        // Pause autoAdvance before entering Bubble Pop's continuous frame loop
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.onNodeWithTag("gamelet_hub_grid").performScrollToKey("bubbles")
        composeTestRule.onNodeWithTag("gamelet_card_bubbles").performClick()
        composeTestRule.mainClock.advanceTimeBy(500L)
        assertEquals("bubbles", viewModel.uiState.value.activeGameletId)
        assertFalse(viewModel.uiState.value.isLocked)
        assertTrue(effects.contains(SoundEffect.SPARKLE))
        assertTrue("Opening a gamelet should not announce its title, got: ${backend.spoken}", backend.spoken.isEmpty())

        audioEngine.release()
    }

    @Test
    fun newGamelets_headerDefaultsHiddenAndRevealsUnlockInOverlay() {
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

        composeTestRule.runOnIdle {
            viewModel.openGamelet("bubbles")
            viewModel.lockCurrentGamelet()
        }
        composeTestRule.mainClock.advanceTimeBy(500L)
        composeTestRule.onNodeWithTag("parent_hold_to_unlock_button").assertDoesNotExist()
        val bubblesStage = composeTestRule.onNodeWithTag("stage_gamelet_content").getUnclippedBoundsInRoot()
        val bubblesField = composeTestRule.onNodeWithTag("bubbles_playfield").getUnclippedBoundsInRoot()
        assertEquals(bubblesStage, bubblesField)
        composeTestRule.onNodeWithTag("stage_header_toggle_button").performClick()
        composeTestRule.mainClock.advanceTimeBy(400L)
        val bubblesOverlay = composeTestRule.onNodeWithTag("stage_header_overlay").getUnclippedBoundsInRoot()
        val bubblesUnlock = composeTestRule.onNodeWithTag("parent_hold_to_unlock_button").getUnclippedBoundsInRoot()
        assertTrue("Expected unlock button inside overlay", bubblesUnlock.bottom <= bubblesOverlay.bottom)

        composeTestRule.runOnIdle {
            viewModel.openGamelet("blocks")
            viewModel.lockCurrentGamelet()
        }
        composeTestRule.mainClock.advanceTimeBy(500L)
        composeTestRule.onNodeWithTag("parent_hold_to_unlock_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("stage_header_toggle_button").performClick()
        composeTestRule.mainClock.advanceTimeBy(400L)
        val blocksOverlay = composeTestRule.onNodeWithTag("stage_header_overlay").getUnclippedBoundsInRoot()
        val blocksUnlock = composeTestRule.onNodeWithTag("parent_hold_to_unlock_button").getUnclippedBoundsInRoot()
        assertTrue("Expected unlock button inside overlay", blocksUnlock.bottom <= blocksOverlay.bottom)
        assertFalse(blocksOverlay.overlaps(composeTestRule.onNodeWithTag("blocks_rotate_button").getUnclippedBoundsInRoot()))
        assertFalse(blocksOverlay.overlaps(composeTestRule.onNodeWithTag("blocks_drop_button").getUnclippedBoundsInRoot()))
        assertFalse(blocksOverlay.overlaps(composeTestRule.onNodeWithTag("blocks_crash_button").getUnclippedBoundsInRoot()))

        composeTestRule.runOnIdle {
            viewModel.openGamelet("countingjar")
            viewModel.lockCurrentGamelet()
        }
        composeTestRule.mainClock.advanceTimeBy(500L)
        composeTestRule.onNodeWithTag("parent_hold_to_unlock_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("stage_header_toggle_button").performClick()
        composeTestRule.mainClock.advanceTimeBy(400L)
        val jarOverlay = composeTestRule.onNodeWithTag("stage_header_overlay").getUnclippedBoundsInRoot()
        val jarUnlock = composeTestRule.onNodeWithTag("parent_hold_to_unlock_button").getUnclippedBoundsInRoot()
        assertTrue("Expected unlock button inside overlay", jarUnlock.bottom <= jarOverlay.bottom)
        assertFalse(jarOverlay.overlaps(composeTestRule.onNodeWithTag("countingjar_theme_stars").getUnclippedBoundsInRoot()))
        assertFalse(jarOverlay.overlaps(composeTestRule.onNodeWithTag("countingjar_dump_button").getUnclippedBoundsInRoot()))

        audioEngine.release()
    }

    @Test
    fun bubbles_expandedHeaderOverlaySwallowsTouchesAbovePlayfield() {
        val effects = mutableListOf<SoundEffect>()
        val audioEngine = createTestAudioEngine(effects = effects)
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
        composeTestRule.runOnIdle { viewModel.openGamelet("bubbles") }
        composeTestRule.mainClock.advanceTimeBy(400L)

        // Open header overlay and advance frames so bubbles float into the top band behind the overlay
        composeTestRule.onNodeWithTag("stage_header_toggle_button").performClick()
        repeat(40) { composeTestRule.mainClock.advanceTimeBy(45L) }
        effects.clear()

        // Tapping empty space inside the header overlay across top edge must not pop bubbles underneath
        composeTestRule.onNodeWithTag("stage_header_overlay").performTouchInput {
            listOf(0.25f, 0.40f, 0.60f, 0.72f).forEach { fracX ->
                down(androidx.compose.ui.geometry.Offset(width * fracX, height * 0.5f))
                up()
            }
        }
        composeTestRule.mainClock.advanceTimeBy(120L)
        assertFalse("Header overlay must swallow taps so bubbles never pop underneath", effects.contains(SoundEffect.POP))
        composeTestRule.onNodeWithTag("bubbles_count_badge").assertDoesNotExist()

        audioEngine.release()
    }

    @Test
    fun bubbles_tapPopsWithPopSoundAndEndlessCountingPastTen() {
        val fakeAudio = RecordingAudioCallbacks()
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            OlliesStudioTheme {
                BubblePopGameletScreen(audio = fakeAudio)
            }
        }
        composeTestRule.mainClock.advanceTimeBy(100L)

        // Pop initial 6 bubbles, advance clock to let more spawn, and count past 10
        repeat(6) {
            composeTestRule.onNodeWithTag("bubbles_playfield")
                .performSemanticsAction(SemanticsActions.OnClick)
            composeTestRule.mainClock.advanceTimeBy(60L)
        }
        repeat(6) {
            // Advance 1.3s per spawn in small chunks matching max frame dt
            repeat(30) { composeTestRule.mainClock.advanceTimeBy(45L) }
            composeTestRule.onNodeWithTag("bubbles_playfield")
                .performSemanticsAction(SemanticsActions.OnClick)
            composeTestRule.mainClock.advanceTimeBy(60L)
        }

        assertTrue(fakeAudio.effects.contains(SoundEffect.POP))
        assertEquals(
            listOf("One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine", "Ten", "11", "12"),
            fakeAudio.spokenPrompts,
        )
        composeTestRule.onNodeWithTag("bubbles_count_badge").assertIsDisplayed()
    }

    @Test
    fun blocks_rotateDropAndCrashEmitSfxWithZeroSpeechChatter() {
        val fakeAudio = RecordingAudioCallbacks()
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            OlliesStudioTheme {
                BlockTowerGameletScreen(audio = fakeAudio)
            }
        }
        composeTestRule.mainClock.advanceTimeBy(100L)

        composeTestRule.onNodeWithTag("blocks_next_preview").assertIsDisplayed()
        composeTestRule.onNodeWithTag("blocks_rotate_button").performClick()
        assertTrue(fakeAudio.effects.contains(SoundEffect.POP))

        composeTestRule.onNodeWithTag("blocks_drop_button").performClick()
        composeTestRule.onNodeWithTag("blocks_drop_button").performClick()
        composeTestRule.mainClock.advanceTimeBy(100L)

        assertEquals(listOf(0, 1), fakeAudio.notes)
        assertTrue(fakeAudio.effects.count { it == SoundEffect.BLOCK_DROP } >= 2)

        composeTestRule.onNodeWithTag("blocks_crash_button").performClick()
        composeTestRule.mainClock.advanceTimeBy(100L)
        assertTrue(fakeAudio.effects.contains(SoundEffect.TOWER_CRASH))
        assertTrue("Expected zero spoken prompts in Block Tower, got: ${fakeAudio.spokenPrompts}", fakeAudio.spokenPrompts.isEmpty())
    }

    @Test
    fun blocks_dragAndDropReleasesBlockAtDraggedPositionAndHonorsOpenAirAimBesideTower() {
        val fakeAudio = RecordingAudioCallbacks()
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            OlliesStudioTheme {
                BlockTowerGameletScreen(audio = fakeAudio)
            }
        }
        composeTestRule.mainClock.advanceTimeBy(100L)

        // First block: drag from left side to right side and lift -> drops block (does NOT crash)
        composeTestRule.onNodeWithTag("blocks_playfield").performTouchInput {
            down(androidx.compose.ui.geometry.Offset(width * 0.25f, height * 0.40f))
            moveTo(androidx.compose.ui.geometry.Offset(width * 0.72f, height * 0.40f))
            up()
        }
        composeTestRule.mainClock.advanceTimeBy(150L)
        assertEquals(listOf(0), fakeAudio.notes)
        assertTrue(fakeAudio.effects.contains(SoundEffect.BLOCK_DROP))
        assertFalse(fakeAudio.effects.contains(SoundEffect.TOWER_CRASH))

        // Second block: drag in empty space on left side at tower height -> still aims & drops instead of crashing
        composeTestRule.onNodeWithTag("blocks_playfield").performTouchInput {
            down(androidx.compose.ui.geometry.Offset(width * 0.10f, height * 0.85f))
            moveTo(androidx.compose.ui.geometry.Offset(width * 0.30f, height * 0.85f))
            up()
        }
        composeTestRule.mainClock.advanceTimeBy(150L)
        assertEquals(listOf(0, 1), fakeAudio.notes)
        assertFalse(fakeAudio.effects.contains(SoundEffect.TOWER_CRASH))
        assertTrue(fakeAudio.spokenPrompts.isEmpty())
    }

    @Test
    fun countingJar_mixAndMatchCountsEndlesslyPastTen_andDumpAndThemeSwitchesStaySilent() {
        val fakeAudio = RecordingAudioCallbacks()
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            OlliesStudioTheme {
                CountingJarGameletScreen(audio = fakeAudio)
            }
        }
        composeTestRule.mainClock.advanceTimeBy(100L)

        // Drop 3 stars, switch to marbles & drop 3, switch to ducks & drop 6 (total 12)
        repeat(3) {
            composeTestRule.onNodeWithTag("countingjar_drop_zone")
                .performSemanticsAction(SemanticsActions.OnClick)
        }
        composeTestRule.onNodeWithTag("countingjar_theme_marbles").performClick()
        repeat(3) {
            composeTestRule.onNodeWithTag("countingjar_drop_zone")
                .performSemanticsAction(SemanticsActions.OnClick)
        }
        composeTestRule.onNodeWithTag("countingjar_theme_ducks").performClick()
        repeat(6) {
            composeTestRule.onNodeWithTag("countingjar_drop_zone")
                .performSemanticsAction(SemanticsActions.OnClick)
        }
        composeTestRule.mainClock.advanceTimeBy(200L)

        assertEquals((0..11).toList(), fakeAudio.spokenItems.map { it.second })
        assertEquals(
            listOf("One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine", "Ten", "11", "12"),
            fakeAudio.spokenItems.map { it.first },
        )
        assertTrue(fakeAudio.effects.contains(SoundEffect.SPARKLE))
        assertTrue("Theme switches must not emit TTS prompts, got: ${fakeAudio.spokenPrompts}", fakeAudio.spokenPrompts.isEmpty())

        // Explicit Dump! clears with CLEAR_PAGE effect and zero TTS announcement
        composeTestRule.onNodeWithTag("countingjar_dump_button").performClick()
        composeTestRule.mainClock.advanceTimeBy(100L)
        assertTrue(fakeAudio.effects.contains(SoundEffect.CLEAR_PAGE))
        assertTrue("Dump must not announce speech, got: ${fakeAudio.spokenPrompts}", fakeAudio.spokenPrompts.isEmpty())
    }
}
