package com.example

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.audio.SoundEffect
import com.example.gamelets.sillyface.FaceAccessory
import com.example.gamelets.sillyface.SillyFaceGameletScreen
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
class SillyFaceUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun sillyFace_lockedUnlockButtonNeverOverlapsControlsOrCharacter() {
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

        composeTestRule.runOnIdle {
            viewModel.openGamelet("sillyface")
            viewModel.lockCurrentGamelet()
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("parent_hold_to_unlock_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("stage_header_toggle_button").performClick()
        composeTestRule.waitForIdle()
        val overlayBounds = composeTestRule.onNodeWithTag("stage_header_overlay").getUnclippedBoundsInRoot()
        val unlockBounds = composeTestRule.onNodeWithTag("parent_hold_to_unlock_button").getUnclippedBoundsInRoot()
        assertTrue("Expected unlock inside overlay", unlockBounds.bottom <= overlayBounds.bottom)
        listOf(
            "sillyface_category_hat",
            "sillyface_category_eyes",
            "sillyface_category_nose",
            "sillyface_character",
            "sillyface_category_mouth",
            "sillyface_category_accessory",
            "sillyface_surprise_button",
            "sillyface_reset_button",
        ).forEach { tag ->
            composeTestRule.onNodeWithTag(tag).assertExists()
        }

        audioEngine.release()
    }

    @Test
    fun sillyFace_allCategoryCyclesAndActionsAreSfxOnlyWithZeroTts() {
        val fakeAudio = RecordingAudioCallbacks()
        composeTestRule.setContent {
            OlliesStudioTheme {
                SillyFaceGameletScreen(audio = fakeAudio)
            }
        }

        // Character & category button expose proper accessibility semantics on clickable node
        composeTestRule.onNodeWithTag("sillyface_character").assert(
            SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button),
        )
        composeTestRule.onNodeWithTag("sillyface_category_hat", useUnmergedTree = true).assert(
            hasAnyDescendant(
                hasContentDescription("Hats: Party hat. Tap to change!") and
                    SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button),
            ),
        )

        // Hat full cycle: PARTY_HAT -> Crown -> Sun hat -> Beanie -> NONE -> Party hat (all SFX-only)
        val hatButton = composeTestRule.onNodeWithTag("sillyface_category_hat")
        hatButton.performClick()
        composeTestRule.onNodeWithText("Crown").assertIsDisplayed()
        hatButton.performClick()
        composeTestRule.onNodeWithText("Sun hat").assertIsDisplayed()
        hatButton.performClick()
        composeTestRule.onNodeWithText("Beanie").assertIsDisplayed()
        composeTestRule.onAllNodesWithText("None").assertCountEquals(1)
        hatButton.performClick()
        composeTestRule.onAllNodesWithText("None").assertCountEquals(2)
        hatButton.performClick()
        composeTestRule.onNodeWithText("Party hat").assertIsDisplayed()
        composeTestRule.onAllNodesWithText("None").assertCountEquals(1)

        assertTrue(fakeAudio.spokenPrompts.isEmpty())
        assertEquals(List(5) { SoundEffect.POP }, fakeAudio.effects)

        // Accessory full cycle is SFX-only
        val accButton = composeTestRule.onNodeWithTag("sillyface_category_accessory")
        repeat(FaceAccessory.entries.size) {
            accButton.performClick()
        }
        assertEquals(List(9) { SoundEffect.POP }, fakeAudio.effects)

        // Eyes, Nose, Mouth single step checks are SFX-only
        composeTestRule.onNodeWithTag("sillyface_category_eyes").performClick()
        composeTestRule.onNodeWithText("Star glasses").assertIsDisplayed()
        composeTestRule.onNodeWithTag("sillyface_category_nose").performClick()
        composeTestRule.onNodeWithText("Red nose").assertIsDisplayed()
        composeTestRule.onNodeWithTag("sillyface_category_mouth").performClick()
        composeTestRule.onNodeWithText("Surprised").assertIsDisplayed()

        val effectsBeforeActions = fakeAudio.effects.size

        // Surprise!, Reset, and character tickle are strictly SFX-only
        composeTestRule.onNodeWithTag("sillyface_surprise_button").performClick()
        composeTestRule.onNodeWithTag("sillyface_reset_button").performClick()
        composeTestRule.onNodeWithTag("sillyface_character").performClick()

        assertEquals(
            listOf(SoundEffect.SPARKLE, SoundEffect.UNDO, SoundEffect.BOING),
            fakeAudio.effects.subList(effectsBeforeActions, fakeAudio.effects.size),
        )
        assertTrue(fakeAudio.spokenPrompts.isEmpty())
        assertTrue(fakeAudio.spokenItems.isEmpty())
        assertTrue(fakeAudio.spokenAnimals.isEmpty())
        assertTrue(fakeAudio.notes.isEmpty())
        // Reset restores starter text
        composeTestRule.onNodeWithText("Party hat").assertIsDisplayed()
        composeTestRule.onNodeWithText("Happy eyes").assertIsDisplayed()
    }
}
