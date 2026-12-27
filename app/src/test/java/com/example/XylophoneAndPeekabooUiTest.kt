package com.example

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.DpRect
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.audio.SoundEffect
import com.example.audio.StudioAudioEngine
import com.example.audio.TtsBackend
import com.example.gamelets.GameletAudioCallbacks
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
    fun hub_displaysAllSixGamelets_andLockButtonNeverOverlapsXylophoneOrPeekaboo() {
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

        listOf("coloring", "animals", "colors", "shapes", "xylophone", "peekaboo").forEach { id ->
            composeTestRule.onNodeWithTag("gamelet_card_$id").assertIsDisplayed()
        }

        // Open Rainbow Xylophone unlocked, then lock and check top-right bar clearance
        composeTestRule.onNodeWithTag("gamelet_card_xylophone").performClick()
        assertFalse(viewModel.uiState.value.isLocked)
        composeTestRule.runOnIdle { viewModel.lockCurrentGamelet() }
        composeTestRule.waitForIdle()

        val xyloUnlock = composeTestRule.onNodeWithTag("parent_hold_to_unlock_button").getUnclippedBoundsInRoot()
        val lastBar = composeTestRule.onNodeWithTag("xylophone_bar_7").getUnclippedBoundsInRoot()
        assertFalse("Unlock button ($xyloUnlock) must not overlap xylophone_bar_7 ($lastBar)", xyloUnlock.overlaps(lastBar))

        // Switch to Peek-a-Boo Doors locked and check top-right door + Hide Again clearance
        composeTestRule.runOnIdle {
            viewModel.openGamelet("peekaboo")
            viewModel.lockCurrentGamelet()
        }
        composeTestRule.waitForIdle()

        val peekUnlock = composeTestRule.onNodeWithTag("parent_hold_to_unlock_button").getUnclippedBoundsInRoot()
        val topRightDoor = composeTestRule.onNodeWithTag("peekaboo_door_2").getUnclippedBoundsInRoot()
        val hideAgain = composeTestRule.onNodeWithTag("peekaboo_hide_again_button").getUnclippedBoundsInRoot()
        assertFalse("Unlock button ($peekUnlock) must not overlap peekaboo_door_2 ($topRightDoor)", peekUnlock.overlaps(topRightDoor))
        assertFalse("Unlock button ($peekUnlock) must not overlap Hide Again ($hideAgain)", peekUnlock.overlaps(hideAgain))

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
        assertEquals(emptyList<Pair<String, Int>>(), fakeAudio.spokenItems)
        assertEquals(emptyList<String>(), fakeAudio.spokenPrompts)
        assertEquals(emptyList<Triple<String, String, Int>>(), fakeAudio.spokenAnimals)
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
        assertEquals(listOf(Triple("cow", "Cow", 2)), animalsAudio.spokenAnimals)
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
    fun peekaboo_revealAnnouncesPeekaboo_retapAnnouncesName_andHideAgainResets() {
        val fakeAudio = RecordingAudioCallbacks()

        composeTestRule.setContent {
            OlliesStudioTheme {
                PeekabooGameletScreen(audio = fakeAudio)
            }
        }

        // First tap reveals door 0 with "Peek-a-boo! <Animal>!"
        composeTestRule.onNodeWithTag("peekaboo_door_0").performClick()
        assertEquals(1, fakeAudio.spokenAnimals.size)
        val (firstId, firstText, firstNote) = fakeAudio.spokenAnimals[0]
        assertTrue("Expected Peek-a-boo announcement, got: $firstText", firstText.startsWith("Peek-a-boo! "))

        // Re-tap already-open door 0 replays just the animal name + same animalId
        composeTestRule.onNodeWithTag("peekaboo_door_0").performClick()
        assertEquals(2, fakeAudio.spokenAnimals.size)
        val (secondId, secondText, secondNote) = fakeAudio.spokenAnimals[1]
        assertEquals(firstId, secondId)
        assertEquals(firstNote, secondNote)
        assertFalse("Expected name only on re-tap, got: $secondText", secondText.startsWith("Peek-a-boo!"))
        assertEquals("Peek-a-boo! $secondText!", firstText)

        // Hide Again closes all doors, plays POP, and announces Hide again!
        composeTestRule.onNodeWithTag("peekaboo_hide_again_button").performClick()
        assertTrue(fakeAudio.effects.contains(SoundEffect.POP))
        assertTrue(fakeAudio.spokenPrompts.contains("Hide again!"))

        // Tapping door 0 after Hide Again announces Peek-a-boo! again (proves door closed)
        composeTestRule.onNodeWithTag("peekaboo_door_0").performClick()
        assertEquals(3, fakeAudio.spokenAnimals.size)
        assertTrue(fakeAudio.spokenAnimals[2].second.startsWith("Peek-a-boo! "))
    }
}
