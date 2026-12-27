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

        val unlockBounds = composeTestRule.onNodeWithTag("parent_hold_to_unlock_button").getUnclippedBoundsInRoot()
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
            val bounds = composeTestRule.onNodeWithTag(tag).getUnclippedBoundsInRoot()
            assertFalse("Unlock ($unlockBounds) must not overlap $tag ($bounds)", unlockBounds.overlaps(bounds))
        }

        audioEngine.release()
    }

    @Test
    fun sillyFace_categoryCyclesSpeakBareLabels_andNoneSurpriseResetTickleAreSfxOnly() {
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

        // Hat full cycle: PARTY_HAT -> Crown -> Sun hat -> Beanie -> NONE (silent) -> Party hat
        val hatButton = composeTestRule.onNodeWithTag("sillyface_category_hat")
        hatButton.performClick()
        composeTestRule.onNodeWithText("Crown").assertIsDisplayed()
        hatButton.performClick()
        composeTestRule.onNodeWithText("Sun hat").assertIsDisplayed()
        hatButton.performClick()
        composeTestRule.onNodeWithText("Beanie").assertIsDisplayed()
        composeTestRule.onAllNodesWithText("None").assertCountEquals(1)
        hatButton.performClick() // NONE -> silent
        composeTestRule.onAllNodesWithText("None").assertCountEquals(2)
        hatButton.performClick() // Wrap to Party hat
        composeTestRule.onNodeWithText("Party hat").assertIsDisplayed()
        composeTestRule.onAllNodesWithText("None").assertCountEquals(1)

        assertEquals(listOf("Crown", "Sun hat", "Beanie", "Party hat"), fakeAudio.spokenPrompts)
        assertEquals(List(5) { SoundEffect.POP }, fakeAudio.effects)

        // Accessory full cycle verifies FaceAccessory.NONE is also silent
        val accButton = composeTestRule.onNodeWithTag("sillyface_category_accessory")
        val spokenBeforeAcc = fakeAudio.spokenPrompts.size
        repeat(FaceAccessory.entries.size) {
            accButton.performClick()
        }
        assertEquals(
            listOf("Bowtie", "Flower", "Curly hair"),
            fakeAudio.spokenPrompts.subList(spokenBeforeAcc, fakeAudio.spokenPrompts.size),
        )
        assertEquals(List(9) { SoundEffect.POP }, fakeAudio.effects)

        // Eyes, Nose, Mouth single step checks bare spoken labels
        composeTestRule.onNodeWithTag("sillyface_category_eyes").performClick()
        assertEquals("Star glasses", fakeAudio.spokenPrompts.last())
        composeTestRule.onNodeWithTag("sillyface_category_nose").performClick()
        assertEquals("Red nose", fakeAudio.spokenPrompts.last())
        composeTestRule.onNodeWithTag("sillyface_category_mouth").performClick()
        assertEquals("Surprised", fakeAudio.spokenPrompts.last())

        val spokenBeforeActions = fakeAudio.spokenPrompts.size
        val effectsBeforeActions = fakeAudio.effects.size

        // Surprise!, Reset, and character tickle are strictly SFX-only
        composeTestRule.onNodeWithTag("sillyface_surprise_button").performClick()
        composeTestRule.onNodeWithTag("sillyface_reset_button").performClick()
        composeTestRule.onNodeWithTag("sillyface_character").performClick()

        assertEquals(
            listOf(SoundEffect.SPARKLE, SoundEffect.UNDO, SoundEffect.BOING),
            fakeAudio.effects.subList(effectsBeforeActions, fakeAudio.effects.size),
        )
        assertEquals(spokenBeforeActions, fakeAudio.spokenPrompts.size)
        assertTrue(fakeAudio.spokenItems.isEmpty())
        assertTrue(fakeAudio.spokenAnimals.isEmpty())
        assertTrue(fakeAudio.notes.isEmpty())
        // Reset restores starter text
        composeTestRule.onNodeWithText("Party hat").assertIsDisplayed()
        composeTestRule.onNodeWithText("Happy eyes").assertIsDisplayed()
    }
}
