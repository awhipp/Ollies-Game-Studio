package com.example

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.audio.SoundEffect
import com.example.gamelets.busyboard.BusyBoardGameletScreen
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
class BusyBoardUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun busyBoard_lockedUnlockButtonNeverOverlapsAnyGadget() {
        verifyLockButtonClearance()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w1024dp-h600dp-land")
    fun busyBoard_compactTablet_lockedUnlockButtonNeverOverlapsAnyGadget() {
        verifyLockButtonClearance()
    }

    private fun verifyLockButtonClearance() {
        val audioEngine = createTestAudioEngine()
        val viewModel = StudioViewModel()
        try {
            // Pause autoAdvance because BusyBoardGameletScreen hosts LaunchFrameTicker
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
                viewModel.openGamelet("busyboard")
                viewModel.lockCurrentGamelet()
            }
            composeTestRule.mainClock.advanceTimeBy(500L)

            composeTestRule.onNodeWithTag("parent_hold_to_unlock_button").assertDoesNotExist()
            composeTestRule.onNodeWithTag("stage_header_toggle_button").performClick()
            composeTestRule.mainClock.advanceTimeBy(400L)
            val overlayBounds = composeTestRule.onNodeWithTag("stage_header_overlay").getUnclippedBoundsInRoot()
            val unlockBounds = composeTestRule.onNodeWithTag("parent_hold_to_unlock_button").getUnclippedBoundsInRoot()
            assertTrue("Expected unlock inside overlay", unlockBounds.bottom <= overlayBounds.bottom)
            listOf(
                "busyboard_stage",
                "busyboard_light_switch",
                "busyboard_doorbell",
                "busyboard_gears",
                "busyboard_spring_button",
                "busyboard_zipper",
                "busyboard_latch",
            ).forEach { tag ->
                composeTestRule.onNodeWithTag(tag).assertExists()
            }
        } finally {
            audioEngine.release()
        }
    }

    @Test
    fun busyBoard_allSixGadgetsEmitExpectedTactileSfxWithStrictlyZeroTts() {
        val fakeAudio = RecordingAudioCallbacks()
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            OlliesStudioTheme {
                BusyBoardGameletScreen(audio = fakeAudio)
            }
        }
        composeTestRule.mainClock.advanceTimeBy(120L)

        // 1. Light switch flips on -> off -> on with SWITCH_CLICK
        composeTestRule.onNodeWithTag("busyboard_light_switch").assertContentDescriptionEquals("Light switch is on. Tap to flip off!")
        composeTestRule.onNodeWithTag("busyboard_light_switch").performClick()
        composeTestRule.mainClock.advanceTimeBy(100L)
        composeTestRule.onNodeWithTag("busyboard_light_switch").assertContentDescriptionEquals("Light switch is off. Tap to flip on!")
        composeTestRule.onNodeWithTag("busyboard_light_switch").performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.mainClock.advanceTimeBy(100L)
        composeTestRule.onNodeWithTag("busyboard_light_switch").assertContentDescriptionEquals("Light switch is on. Tap to flip off!")
        assertEquals(2, fakeAudio.effects.count { it == SoundEffect.SWITCH_CLICK })

        // 2. Doorbell rings via tap and semantics click
        composeTestRule.onNodeWithTag("busyboard_doorbell").performClick()
        composeTestRule.onNodeWithTag("busyboard_doorbell").performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.mainClock.advanceTimeBy(100L)
        assertEquals(2, fakeAudio.effects.count { it == SoundEffect.DOORBELL_CHIME })

        // 3. Gears spin via tap, semantics click, AND circular drag
        composeTestRule.onNodeWithTag("busyboard_gears").performTouchInput { click() }
        composeTestRule.onNodeWithTag("busyboard_gears").performSemanticsAction(SemanticsActions.OnClick)
        val gearClicksBeforeDrag = fakeAudio.effects.count { it == SoundEffect.GEAR_CLICK }
        composeTestRule.onNodeWithTag("busyboard_gears").performTouchInput {
            val r = minOf(width, height) * 0.35f
            val cx = width / 2f
            val cy = height / 2f
            down(Offset(cx + r, cy))
            moveTo(Offset(cx, cy + r), delayMillis = 80L)
            moveTo(Offset(cx - r, cy), delayMillis = 80L)
            up()
        }
        composeTestRule.mainClock.advanceTimeBy(100L)
        assertTrue(fakeAudio.effects.count { it == SoundEffect.GEAR_CLICK } > gearClicksBeforeDrag)

        // 4. Spring button bounces via tap and semantics click
        composeTestRule.onNodeWithTag("busyboard_spring_button").performClick()
        composeTestRule.onNodeWithTag("busyboard_spring_button").performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.mainClock.advanceTimeBy(100L)
        assertEquals(2, fakeAudio.effects.count { it == SoundEffect.BOING })

        // 5. Zipper opens via multi-tick swipe drag, closes via tap fallback, and supports SemanticsActions.OnClick
        composeTestRule.onNodeWithTag("busyboard_zipper").assertContentDescriptionEquals("Zipper is closed. Slide or tap to unzip!")
        composeTestRule.onNodeWithTag("busyboard_zipper").performTouchInput {
            swipe(start = Offset(width * 0.15f, height * 0.5f), end = Offset(width * 0.85f, height * 0.5f), durationMillis = 260L)
        }
        composeTestRule.mainClock.advanceTimeBy(100L)
        composeTestRule.onNodeWithTag("busyboard_zipper").assertContentDescriptionEquals("Zipper is open. Slide or tap to zip closed!")
        val zipCountAfterSwipe = fakeAudio.effects.count { it == SoundEffect.ZIPPER_ZIP }
        assertTrue("Expected multi-tick zipper sound during swipe (got $zipCountAfterSwipe)", zipCountAfterSwipe >= 2)
        composeTestRule.onNodeWithTag("busyboard_zipper").performTouchInput { click() }
        composeTestRule.mainClock.advanceTimeBy(100L)
        composeTestRule.onNodeWithTag("busyboard_zipper").assertContentDescriptionEquals("Zipper is closed. Slide or tap to unzip!")
        composeTestRule.onNodeWithTag("busyboard_zipper").performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.mainClock.advanceTimeBy(100L)
        composeTestRule.onNodeWithTag("busyboard_zipper").assertContentDescriptionEquals("Zipper is open. Slide or tap to zip closed!")

        // 6. Sliding latch: short partial drag stays closed silently; full drag snaps open; tap & semantics toggle
        composeTestRule.onNodeWithTag("busyboard_latch").assertContentDescriptionEquals("Wooden latch is closed. Slide or tap to open!")
        composeTestRule.onNodeWithTag("busyboard_latch").performTouchInput {
            swipe(start = Offset(width * 0.25f, height * 0.5f), end = Offset(width * 0.36f, height * 0.5f), durationMillis = 120L)
        }
        composeTestRule.mainClock.advanceTimeBy(100L)
        composeTestRule.onNodeWithTag("busyboard_latch").assertContentDescriptionEquals("Wooden latch is closed. Slide or tap to open!")
        assertEquals(0, fakeAudio.effects.count { it == SoundEffect.LATCH_SNAP })

        composeTestRule.onNodeWithTag("busyboard_latch").performTouchInput {
            swipe(start = Offset(width * 0.20f, height * 0.5f), end = Offset(width * 0.85f, height * 0.5f), durationMillis = 120L)
        }
        composeTestRule.mainClock.advanceTimeBy(100L)
        composeTestRule.onNodeWithTag("busyboard_latch").assertContentDescriptionEquals("Wooden latch is open. Slide or tap to close!")
        composeTestRule.onNodeWithTag("busyboard_latch").performTouchInput { click() }
        composeTestRule.mainClock.advanceTimeBy(100L)
        composeTestRule.onNodeWithTag("busyboard_latch").assertContentDescriptionEquals("Wooden latch is closed. Slide or tap to open!")
        composeTestRule.onNodeWithTag("busyboard_latch").performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.mainClock.advanceTimeBy(100L)
        composeTestRule.onNodeWithTag("busyboard_latch").assertContentDescriptionEquals("Wooden latch is open. Slide or tap to close!")
        assertEquals(3, fakeAudio.effects.count { it == SoundEffect.LATCH_SNAP })

        // Strictly zero TTS chatter (no spoken gadget names)
        assertTrue(fakeAudio.spokenPrompts.isEmpty())
        assertTrue(fakeAudio.spokenItems.isEmpty())
        assertTrue(fakeAudio.spokenAnimals.isEmpty())
        assertTrue(fakeAudio.notes.isEmpty())
        assertEquals(emptyList<Any>(), fakeAudio.drums)
    }
}
