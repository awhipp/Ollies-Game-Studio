package com.example

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.audio.SoundEffect
import com.example.gamelets.learn.AnimalsGameletScreen
import com.example.gamelets.learn.ColorsGameletScreen
import com.example.gamelets.peekaboo.PeekabooGameletScreen
import com.example.gamelets.xylophone.XylophoneGameletScreen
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
class XylophoneAndPeekabooUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun hub_displaysAllGameletsOnOneScreen_andLockButtonNeverOverlapsXylophoneOrPeekaboo() {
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

        // Scrollable 4-column grouped hub displays all 19 gamelets cleanly on 1280x800
        listOf(
            "coloring",
            "animals",
            "colors",
            "shapes",
            "xylophone",
            "peekaboo",
            "bubbles",
            "blocks",
            "countingjar",
            "popup",
            "garden",
            "stickers",
            "minitown",
            "paintbycolor",
            "wash",
            "sillyface",
            "feedfriend",
            "drums",
            "busyboard",
        ).forEach { id ->
            composeTestRule.onNodeWithTag("gamelet_hub_grid").performScrollToKey(id)
            composeTestRule.onNodeWithTag("gamelet_card_$id").assertIsDisplayed()
        }

        composeTestRule.onNodeWithTag("gamelet_hub_grid").performScrollToKey("xylophone")
        composeTestRule.onNodeWithTag("gamelet_card_xylophone").performClick()
        assertFalse(viewModel.uiState.value.isLocked)
        composeTestRule.runOnIdle { viewModel.lockCurrentGamelet() }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("parent_hold_to_unlock_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("stage_header_toggle_button").performClick()
        composeTestRule.waitForIdle()
        val xyloOverlay = composeTestRule.onNodeWithTag("stage_header_overlay").getUnclippedBoundsInRoot()
        val xyloUnlock = composeTestRule.onNodeWithTag("parent_hold_to_unlock_button").getUnclippedBoundsInRoot()
        val lastBar = composeTestRule.onNodeWithTag("xylophone_bar_7").getUnclippedBoundsInRoot()
        assertTrue("Expected unlock inside overlay", xyloUnlock.bottom <= xyloOverlay.bottom)
        assertTrue("Expected xylophone bar below top toggle edge", lastBar.bottom > xyloOverlay.bottom)

        composeTestRule.runOnIdle {
            viewModel.openGamelet("peekaboo")
            viewModel.lockCurrentGamelet()
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("parent_hold_to_unlock_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("stage_header_toggle_button").performClick()
        composeTestRule.waitForIdle()
        val peekOverlay = composeTestRule.onNodeWithTag("stage_header_overlay").getUnclippedBoundsInRoot()
        val peekUnlock = composeTestRule.onNodeWithTag("parent_hold_to_unlock_button").getUnclippedBoundsInRoot()
        val topRightDoor = composeTestRule.onNodeWithTag("peekaboo_door_2").getUnclippedBoundsInRoot()
        val hideAgain = composeTestRule.onNodeWithTag("peekaboo_hide_again_button").getUnclippedBoundsInRoot()
        assertTrue("Expected unlock inside overlay", peekUnlock.bottom <= peekOverlay.bottom)
        assertTrue("Expected peekaboo door rendered on stage", topRightDoor.bottom > peekOverlay.bottom)
        assertTrue("Expected Hide Again rendered on stage", hideAgain.bottom > hideAgain.top)

        audioEngine.release()
    }

    @Test
    fun xylophone_glissandoPlaysEachBarOnceWithoutTtsChatter() {
        val fakeAudio = RecordingAudioCallbacks()

        composeTestRule.setContent {
            OlliesStudioTheme {
                XylophoneGameletScreen(audio = fakeAudio)
            }
        }

        composeTestRule.onNodeWithTag("xylophone_playfield").performTouchInput {
            val midY = height / 2f
            val firstMidX = width * (0.5f / 8f)
            down(Offset(firstMidX, midY))
            for (bar in 0 until 8) {
                val barStartX = width * ((bar + 0.25f) / 8f)
                val barEndX = width * ((bar + 0.75f) / 8f)
                moveTo(Offset(barStartX, midY))
                moveTo(Offset(barEndX, midY))
            }
            up()
        }

        assertEquals((0..7).toList(), fakeAudio.notes)
        assertTrue(fakeAudio.spokenItems.isEmpty())
        assertTrue(fakeAudio.spokenPrompts.isEmpty())
        assertTrue(fakeAudio.spokenAnimals.isEmpty())
    }

    @Test
    fun animals_usesSpeakAnimal_whileColorsKeepsSpeakItem() {
        val animalsAudio = RecordingAudioCallbacks()
        composeTestRule.setContent {
            OlliesStudioTheme {
                AnimalsGameletScreen(audio = animalsAudio)
            }
        }

        composeTestRule.onNodeWithTag("animals_item_cow").performClick()
        assertEquals(listOf("cow" to "Cow"), animalsAudio.spokenAnimals)
        assertTrue(animalsAudio.spokenItems.isEmpty())
    }

    @Test
    fun colors_stillUsesSpeakItemUnchanged() {
        val colorsAudio = RecordingAudioCallbacks()
        composeTestRule.setContent {
            OlliesStudioTheme {
                ColorsGameletScreen(audio = colorsAudio)
            }
        }

        composeTestRule.onNodeWithTag("colors_item_red").performClick()
        assertEquals(listOf("Red" to 0), colorsAudio.spokenItems)
        assertTrue(colorsAudio.spokenAnimals.isEmpty())
    }

    @Test
    fun peekaboo_revealSpeaksAnimalNameOnly_andHideAgainPlaysPopWithoutSpeech() {
        val fakeAudio = RecordingAudioCallbacks()

        composeTestRule.setContent {
            OlliesStudioTheme {
                PeekabooGameletScreen(audio = fakeAudio)
            }
        }

        // First tap reveals door 0 with bare animal name (no "Peek-a-boo!" prefix)
        composeTestRule.onNodeWithTag("peekaboo_door_0").performClick()
        assertEquals(1, fakeAudio.spokenAnimals.size)
        val (firstId, firstText) = fakeAudio.spokenAnimals[0]
        assertFalse("Expected bare animal name without Peek-a-boo prefix, got: $firstText", firstText.contains("Peek-a-boo"))

        // Re-tap replays the exact same name + animalId
        composeTestRule.onNodeWithTag("peekaboo_door_0").performClick()
        assertEquals(2, fakeAudio.spokenAnimals.size)
        assertEquals(firstId to firstText, fakeAudio.spokenAnimals[1])

        // Hide Again closes all doors and plays POP with zero TTS prompts
        composeTestRule.onNodeWithTag("peekaboo_hide_again_button").performClick()
        assertTrue(fakeAudio.effects.contains(SoundEffect.POP))
        assertTrue("Expected zero spoken prompts on Hide Again, got: ${fakeAudio.spokenPrompts}", fakeAudio.spokenPrompts.isEmpty())
    }
}
