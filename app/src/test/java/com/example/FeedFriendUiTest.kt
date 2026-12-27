package com.example

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.audio.SoundEffect
import com.example.gamelets.feedfriend.FeedFriendGameletScreen
import com.example.gamelets.feedfriend.SnackKind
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
class FeedFriendUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun feedFriend_lockedUnlockButtonNeverOverlapsCounterMouthOrSnacks() {
        val audioEngine = createTestAudioEngine()
        val viewModel = StudioViewModel()

        // Pause autoAdvance because FeedFriendGameletScreen hosts LaunchFrameTicker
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
            viewModel.openGamelet("feedfriend")
            viewModel.lockCurrentGamelet()
        }
        composeTestRule.mainClock.advanceTimeBy(500L)

        // Feed one snack so feedfriend_fed_counter is composed during the overlap assertion
        composeTestRule.onNodeWithTag("feedfriend_snack_apple").performTouchInput { click() }
        repeat(14) { composeTestRule.mainClock.advanceTimeBy(50L) }
        composeTestRule.onNodeWithTag("feedfriend_fed_counter").assertIsDisplayed()

        composeTestRule.onNodeWithTag("parent_hold_to_unlock_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("stage_header_toggle_button").performClick()
        composeTestRule.mainClock.advanceTimeBy(400L)
        val overlayBounds = composeTestRule.onNodeWithTag("stage_header_overlay").getUnclippedBoundsInRoot()
        val unlockBounds = composeTestRule.onNodeWithTag("parent_hold_to_unlock_button").getUnclippedBoundsInRoot()
        assertTrue("Expected unlock inside overlay", unlockBounds.bottom <= overlayBounds.bottom)
        val tags = listOf("feedfriend_fed_counter", "feedfriend_mouth_target", "feedfriend_snack_tray") +
            SnackKind.entries.map { "feedfriend_snack_${it.id}" }
        tags.forEach { tag ->
            composeTestRule.onNodeWithTag(tag).assertExists()
        }

        audioEngine.release()
    }

    @Test
    fun feedFriend_touchTapRapidTapOutsideDropAndDragToMouth_playExpectedAudioOnly() {
        val fakeAudio = RecordingAudioCallbacks()
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            OlliesStudioTheme {
                FeedFriendGameletScreen(audio = fakeAudio)
            }
        }
        composeTestRule.mainClock.advanceTimeBy(120L)

        // Real zero-move touch tap triggers tap-to-feed arc -> CHOMP + bare label + SPARKLE
        composeTestRule.onNodeWithTag("feedfriend_snack_apple").performTouchInput { click() }
        repeat(24) { composeTestRule.mainClock.advanceTimeBy(50L) }

        assertEquals(listOf(SoundEffect.CHOMP, SoundEffect.SPARKLE), fakeAudio.effects)
        assertEquals(listOf("Apple"), fakeAudio.spokenPrompts)
        composeTestRule.onNodeWithTag("feedfriend_fed_counter").assertContentDescriptionEquals("Fed 1 snack")

        // Dragging Broccoli far from mouth and releasing emits ZERO chomp/speech and keeps count 1
        val broccoliNode = composeTestRule.onNodeWithTag("feedfriend_snack_broccoli")
        broccoliNode.performTouchInput {
            swipe(
                start = center,
                end = center + Offset(0f, -140f),
                durationMillis = 120L,
            )
        }
        repeat(8) { composeTestRule.mainClock.advanceTimeBy(50L) }
        assertEquals(listOf("Apple"), fakeAudio.spokenPrompts)
        assertEquals(listOf(SoundEffect.CHOMP, SoundEffect.SPARKLE), fakeAudio.effects)

        // Rapid double tap: Banana immediately lands when Strawberry is tapped
        composeTestRule.onNodeWithTag("feedfriend_snack_banana").performTouchInput { click() }
        composeTestRule.mainClock.advanceTimeBy(50L)
        composeTestRule.onNodeWithTag("feedfriend_snack_strawberry").performTouchInput { click() }
        repeat(24) { composeTestRule.mainClock.advanceTimeBy(50L) }
        assertEquals(listOf("Apple", "Banana", "Strawberry"), fakeAudio.spokenPrompts)
        composeTestRule.onNodeWithTag("feedfriend_fed_counter").assertContentDescriptionEquals("Fed 3 snacks")

        // Drag Carrot directly onto the Dino's mouth target
        val carrotNode = composeTestRule.onNodeWithTag("feedfriend_snack_carrot")
        val mouthBounds = composeTestRule.onNodeWithTag("feedfriend_mouth_target").fetchSemanticsNode().boundsInRoot
        val carrotBounds = carrotNode.fetchSemanticsNode().boundsInRoot
        val delta = Offset(
            mouthBounds.center.x - carrotBounds.center.x,
            mouthBounds.center.y - carrotBounds.center.y,
        )

        carrotNode.performTouchInput {
            swipe(
                start = center,
                end = center + delta,
                durationMillis = 200L,
            )
        }
        repeat(22) { composeTestRule.mainClock.advanceTimeBy(50L) }

        assertEquals(listOf("Apple", "Banana", "Strawberry", "Carrot"), fakeAudio.spokenPrompts)
        assertTrue(fakeAudio.spokenItems.isEmpty())
        assertTrue(fakeAudio.spokenAnimals.isEmpty())
        assertTrue(fakeAudio.notes.isEmpty())
        assertEquals(4, fakeAudio.effects.count { it == SoundEffect.CHOMP })
        composeTestRule.onNodeWithTag("feedfriend_fed_counter").assertContentDescriptionEquals("Fed 4 snacks")
        composeTestRule.onNodeWithText("4").assertIsDisplayed()
    }
}
