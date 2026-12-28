package com.example

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.audio.SoundEffect
import com.example.gamelets.paintbycolor.PaintByColorGameletScreen
import com.example.gamelets.wash.WASH_AUTO_ADVANCE_DELAY_MS
import com.example.gamelets.wash.WashAndShineGameletScreen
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
class PaintAndWashUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun paintByColorAndWash_lockedUnlockButtonNeverOverlapsControls() {
        val audioEngine = createTestAudioEngine()
        val viewModel = StudioViewModel()

        // Pause autoAdvance because Wash & Shine hosts LaunchFrameTicker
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
            viewModel.openGamelet("paintbycolor")
            viewModel.lockCurrentGamelet()
        }
        composeTestRule.mainClock.advanceTimeBy(500L)
        composeTestRule.onNodeWithTag("parent_hold_to_unlock_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("stage_header_toggle_button").performClick()
        composeTestRule.mainClock.advanceTimeBy(400L)
        val paintOverlay = composeTestRule.onNodeWithTag("stage_header_overlay").getUnclippedBoundsInRoot()
        val paintUnlock = composeTestRule.onNodeWithTag("parent_hold_to_unlock_button").getUnclippedBoundsInRoot()
        assertTrue("Expected unlock inside overlay", paintUnlock.bottom <= paintOverlay.bottom)
        listOf(
            "paintbycolor_canvas",
            "paintbycolor_color_red",
            "paintbycolor_color_black",
            "paintbycolor_undo_button",
            "paintbycolor_clear_button",
            "paintbycolor_template_dino",
            "paintbycolor_template_rainbow",
            "paintbycolor_template_rocket",
            "paintbycolor_template_whale",
            "paintbycolor_template_butterfly",
        ).forEach { tag ->
            composeTestRule.onNodeWithTag(tag).assertExists()
        }

        composeTestRule.runOnIdle {
            viewModel.openGamelet("wash")
            viewModel.lockCurrentGamelet()
        }
        composeTestRule.mainClock.advanceTimeBy(500L)
        composeTestRule.onNodeWithTag("parent_hold_to_unlock_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("stage_header_toggle_button").performClick()
        composeTestRule.mainClock.advanceTimeBy(400L)
        val washOverlay = composeTestRule.onNodeWithTag("stage_header_overlay").getUnclippedBoundsInRoot()
        val washUnlock = composeTestRule.onNodeWithTag("parent_hold_to_unlock_button").getUnclippedBoundsInRoot()
        assertTrue("Expected unlock inside overlay", washUnlock.bottom <= washOverlay.bottom)
        listOf(
            "wash_progress_bar",
            "wash_canvas",
            "wash_subject_dog",
            "wash_subject_duck",
            "wash_subject_dino",
            "wash_subject_rocket",
            "wash_subject_whale",
            "wash_play_again_button",
        ).forEach { tag ->
            composeTestRule.onNodeWithTag(tag).assertExists()
        }

        audioEngine.release()
    }

    @Test
    fun paintByColor_speaksColorOnSwatchOnly_playsNoteOnFill_andUndoClearAreSfxOnly() {
        val fakeAudio = RecordingAudioCallbacks()
        composeTestRule.setContent {
            OlliesStudioTheme {
                PaintByColorGameletScreen(audio = fakeAudio)
            }
        }

        // Color swatch speaks bare color name
        composeTestRule.onNodeWithTag("paintbycolor_color_blue").performClick()
        assertEquals(listOf("Blue" to 5), fakeAudio.spokenItems)
        assertTrue(fakeAudio.spokenPrompts.isEmpty())

        // Tapping center of Dino canvas fills with Blue using marimba note only (no repeated speech)
        composeTestRule.onNodeWithTag("paintbycolor_canvas").performTouchInput { click(center) }
        composeTestRule.waitForIdle()
        assertEquals(1, fakeAudio.spokenItems.size)
        assertEquals(listOf(5), fakeAudio.notes)
        assertTrue(fakeAudio.spokenPrompts.isEmpty())

        // Switching template speaks bare template name
        composeTestRule.onNodeWithTag("paintbycolor_template_rainbow").performClick()
        assertEquals("Rainbow", fakeAudio.spokenItems.last().first)
        composeTestRule.onNodeWithTag("paintbycolor_template_dino").performClick()
        val spokenBeforeActions = fakeAudio.spokenItems.size

        // One-tap Clear and Undo are strictly SFX-only
        composeTestRule.onNodeWithTag("paintbycolor_clear_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(fakeAudio.effects.contains(SoundEffect.CLEAR_PAGE))
        assertEquals(spokenBeforeActions, fakeAudio.spokenItems.size)
        assertTrue(fakeAudio.spokenPrompts.isEmpty())

        composeTestRule.onNodeWithTag("paintbycolor_undo_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(fakeAudio.effects.contains(SoundEffect.UNDO))
        assertEquals(spokenBeforeActions, fakeAudio.spokenItems.size)
        assertTrue(fakeAudio.spokenPrompts.isEmpty())
    }

    @Test
    fun wash_scrubsToCleanWithSparkleAndBanner_withNoSpokenCelebration() {
        val fakeAudio = RecordingAudioCallbacks()
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            OlliesStudioTheme {
                WashAndShineGameletScreen(audio = fakeAudio)
            }
        }
        composeTestRule.mainClock.advanceTimeBy(120L)

        // Switching subject speaks bare animal sound or noun
        composeTestRule.onNodeWithTag("wash_subject_duck").performClick()
        composeTestRule.mainClock.advanceTimeBy(80L)
        assertEquals(listOf("duck" to "Duck"), fakeAudio.spokenAnimals)

        composeTestRule.onNodeWithTag("wash_subject_rocket").performClick()
        composeTestRule.mainClock.advanceTimeBy(80L)
        assertEquals(listOf("Rocket"), fakeAudio.spokenPrompts)

        // Sweep across the canvas to scrub past 85% completion
        val promptsBeforeScrub = fakeAudio.spokenPrompts.size
        val node = composeTestRule.onNodeWithTag("wash_canvas")
        for (row in 0..5) {
            val yFrac = 0.14f + row * 0.14f
            node.performTouchInput {
                swipe(
                    start = Offset(left + width * 0.12f, top + height * yFrac),
                    end = Offset(left + width * 0.88f, top + height * yFrac),
                    durationMillis = 120L,
                )
            }
            composeTestRule.mainClock.advanceTimeBy(160L)
        }
        composeTestRule.mainClock.advanceTimeBy(500L)

        assertTrue(fakeAudio.effects.contains(SoundEffect.POP))
        assertTrue(fakeAudio.effects.contains(SoundEffect.SPARKLE))
        // Animated "All Clean!" visual banner and prominent Play Again button show with zero extra spoken prompts
        composeTestRule.onNodeWithTag("wash_clean_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("wash_clean_play_again_button").assertIsDisplayed()
        assertEquals(promptsBeforeScrub, fakeAudio.spokenPrompts.size)

        // Play Again emits WATER_SPRINKLE with zero speech and hides banner
        composeTestRule.onNodeWithTag("wash_play_again_button").performClick()
        composeTestRule.mainClock.advanceTimeBy(800L)
        assertTrue(fakeAudio.effects.contains(SoundEffect.WATER_SPRINKLE))
        assertEquals(promptsBeforeScrub, fakeAudio.spokenPrompts.size)
        composeTestRule.onNodeWithTag("wash_clean_banner").assertDoesNotExist()
        composeTestRule.onNodeWithTag("wash_clean_play_again_button").assertDoesNotExist()
    }

    private fun scrubCanvasToClean() {
        val node = composeTestRule.onNodeWithTag("wash_canvas")
        for (row in 0..5) {
            val yFrac = 0.14f + row * 0.14f
            node.performTouchInput {
                swipe(
                    start = Offset(left + width * 0.12f, top + height * yFrac),
                    end = Offset(left + width * 0.88f, top + height * yFrac),
                    durationMillis = 120L,
                )
            }
            composeTestRule.mainClock.advanceTimeBy(160L)
        }
        composeTestRule.mainClock.advanceTimeBy(500L)
    }

    @Test
    fun wash_autoAdvancesToNextSubjectAfterDelay_withSfxOnly() {
        val fakeAudio = RecordingAudioCallbacks()
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            OlliesStudioTheme {
                WashAndShineGameletScreen(audio = fakeAudio)
            }
        }
        composeTestRule.mainClock.advanceTimeBy(120L)

        composeTestRule.onNodeWithTag("wash_subject_rocket").performClick()
        composeTestRule.mainClock.advanceTimeBy(80L)
        val promptsBefore = fakeAudio.spokenPrompts.size
        val animalsBefore = fakeAudio.spokenAnimals.size

        scrubCanvasToClean()
        composeTestRule.onNodeWithTag("wash_clean_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("wash_clean_play_again_button").assertIsDisplayed()

        // Halfway through the delay, rocket is still celebrating
        composeTestRule.mainClock.advanceTimeBy(1_500L)
        composeTestRule.onNodeWithTag("wash_subject_rocket").assertIsSelected()
        composeTestRule.onNodeWithTag("wash_clean_banner").assertIsDisplayed()

        // After the full 3s delay, advances to whale with WATER_SPRINKLE and zero speech
        composeTestRule.mainClock.advanceTimeBy(WASH_AUTO_ADVANCE_DELAY_MS)
        composeTestRule.onNodeWithTag("wash_subject_whale").assertIsSelected()
        composeTestRule.onNodeWithTag("wash_clean_banner").assertDoesNotExist()
        composeTestRule.onNodeWithTag("wash_clean_play_again_button").assertDoesNotExist()
        assertTrue(fakeAudio.effects.contains(SoundEffect.WATER_SPRINKLE))
        assertEquals(promptsBefore, fakeAudio.spokenPrompts.size)
        assertEquals(animalsBefore, fakeAudio.spokenAnimals.size)
    }

    @Test
    fun wash_prominentPlayAgainDuringPause_resetsCurrentAndCancelsAutoAdvance() {
        val fakeAudio = RecordingAudioCallbacks()
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            OlliesStudioTheme {
                WashAndShineGameletScreen(audio = fakeAudio)
            }
        }
        composeTestRule.mainClock.advanceTimeBy(120L)

        scrubCanvasToClean()
        composeTestRule.onNodeWithTag("wash_subject_dog").assertIsSelected()
        composeTestRule.onNodeWithTag("wash_clean_play_again_button").assertIsDisplayed()

        val promptsBefore = fakeAudio.spokenPrompts.size
        val animalsBefore = fakeAudio.spokenAnimals.size
        composeTestRule.mainClock.advanceTimeBy(1_000L)
        composeTestRule.onNodeWithTag("wash_clean_play_again_button").performClick()
        composeTestRule.mainClock.advanceTimeBy(500L)

        composeTestRule.onNodeWithTag("wash_clean_banner").assertDoesNotExist()
        composeTestRule.onNodeWithTag("wash_clean_play_again_button").assertDoesNotExist()
        assertTrue(fakeAudio.effects.contains(SoundEffect.WATER_SPRINKLE))

        // Wait past the original auto-advance window and confirm dog stays selected
        composeTestRule.mainClock.advanceTimeBy(WASH_AUTO_ADVANCE_DELAY_MS + 500L)
        composeTestRule.onNodeWithTag("wash_subject_dog").assertIsSelected()
        assertEquals(promptsBefore, fakeAudio.spokenPrompts.size)
        assertEquals(animalsBefore, fakeAudio.spokenAnimals.size)
    }

    @Test
    fun wash_manualSubjectSwitchDuringPause_cancelsAutoAdvance() {
        val fakeAudio = RecordingAudioCallbacks()
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            OlliesStudioTheme {
                WashAndShineGameletScreen(audio = fakeAudio)
            }
        }
        composeTestRule.mainClock.advanceTimeBy(120L)

        scrubCanvasToClean()
        composeTestRule.mainClock.advanceTimeBy(1_000L)

        composeTestRule.onNodeWithTag("wash_subject_dino").performClick()
        composeTestRule.mainClock.advanceTimeBy(WASH_AUTO_ADVANCE_DELAY_MS + 500L)

        composeTestRule.onNodeWithTag("wash_subject_dino").assertIsSelected()
        composeTestRule.onNodeWithTag("wash_clean_banner").assertDoesNotExist()
    }
}
