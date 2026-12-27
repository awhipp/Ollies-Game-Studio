package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.audio.SoundEffect
import com.example.gamelets.GameletRegistry
import com.example.gamelets.minitown.MiniTownGameletScreen
import com.example.gamelets.stickers.StickerSceneGameletScreen
import com.example.ui.OlliesStudioApp
import com.example.ui.StudioViewModel
import com.example.ui.hub.StudioHubScreen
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
class StickersAndMiniTownUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun hub_scrollsSmoothlyWhenCatalogExceedsFourRows() {
        val base = GameletRegistry.allGamelets.first()
        val manyGamelets = (1..20).map { idx ->
            base.copy(id = "extra_$idx")
        }

        composeTestRule.setContent {
            OlliesStudioTheme {
                StudioHubScreen(
                    gamelets = manyGamelets,
                    onOpenGamelet = {},
                    onOpenSettings = {},
                )
            }
        }

        composeTestRule.onNodeWithTag("gamelet_hub_grid").performScrollToKey("extra_20")
        composeTestRule.onNodeWithTag("gamelet_card_extra_20").assertIsDisplayed()
    }

    @Test
    fun stickersAndMiniTown_lockedUnlockButtonNeverOverlapsControls() {
        val audioEngine = createTestAudioEngine()
        val viewModel = StudioViewModel()

        // Pause autoAdvance because Mini Town hosts LaunchFrameTicker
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
            viewModel.openGamelet("stickers")
            viewModel.lockCurrentGamelet()
        }
        composeTestRule.mainClock.advanceTimeBy(500L)
        composeTestRule.onNodeWithTag("parent_hold_to_unlock_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("stage_header_toggle_button").performClick()
        composeTestRule.mainClock.advanceTimeBy(400L)
        val stickersOverlay = composeTestRule.onNodeWithTag("stage_header_overlay").getUnclippedBoundsInRoot()
        val stickersUnlock = composeTestRule.onNodeWithTag("parent_hold_to_unlock_button").getUnclippedBoundsInRoot()
        assertTrue("Expected unlock inside overlay", stickersUnlock.bottom <= stickersOverlay.bottom)
        listOf(
            "stickers_backdrop_farm",
            "stickers_backdrop_ocean",
            "stickers_backdrop_space",
            "stickers_backdrop_sunny_park",
            "stickers_undo_button",
            "stickers_clear_button",
            "stickers_canvas",
            "stickers_tray_row",
        ).forEach { tag ->
            composeTestRule.onNodeWithTag(tag).assertExists()
        }

        composeTestRule.runOnIdle {
            viewModel.openGamelet("minitown")
            viewModel.lockCurrentGamelet()
        }
        composeTestRule.mainClock.advanceTimeBy(500L)
        composeTestRule.onNodeWithTag("parent_hold_to_unlock_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("stage_header_toggle_button").performClick()
        composeTestRule.mainClock.advanceTimeBy(400L)
        val miniTownOverlay = composeTestRule.onNodeWithTag("stage_header_overlay").getUnclippedBoundsInRoot()
        val miniTownUnlock = composeTestRule.onNodeWithTag("parent_hold_to_unlock_button").getUnclippedBoundsInRoot()
        assertTrue("Expected unlock inside overlay", miniTownUnlock.bottom <= miniTownOverlay.bottom)
        listOf(
            "minitown_playfield",
            "minitown_vehicle_sprite",
            "minitown_scenery_cloud",
            "minitown_scenery_tree",
            "minitown_scenery_barn_cow",
            "minitown_scenery_pond_duck",
            "minitown_scenery_crossing_gate",
            "minitown_vehicle_train",
            "minitown_vehicle_bus",
            "minitown_vehicle_fire_truck",
            "minitown_go_button",
            "minitown_honk_button",
            "minitown_cruise_toggle",
        ).forEach { tag ->
            composeTestRule.onNodeWithTag(tag).assertExists()
        }

        audioEngine.release()
    }

    @Test
    fun stickers_stampsWithProperSpeech_andBackdropTrayUndoClearAreSfxOnly() {
        val fakeAudio = RecordingAudioCallbacks()
        composeTestRule.setContent {
            OlliesStudioTheme {
                StickerSceneGameletScreen(audio = fakeAudio)
            }
        }

        // Switching backdrop & selecting tray sticker emit POP with zero speech
        composeTestRule.onNodeWithTag("stickers_backdrop_space").performClick()
        assertEquals(listOf(SoundEffect.POP), fakeAudio.effects)
        assertTrue(fakeAudio.spokenPrompts.isEmpty())
        assertTrue(fakeAudio.spokenAnimals.isEmpty())

        // Stamp default animal sticker ("cow") on canvas
        composeTestRule.onNodeWithTag("stickers_canvas").performTouchInput { click(center) }
        composeTestRule.waitForIdle()
        assertEquals(listOf("cow" to "Cow"), fakeAudio.spokenAnimals)
        composeTestRule.onNodeWithTag("stickers_placed_1").assertIsDisplayed()

        // Selecting a non-animal sticker in tray is silent POP
        composeTestRule.onNodeWithTag("stickers_tray_row").performScrollToKey("rocket")
        composeTestRule.onNodeWithTag("stickers_tray_item_rocket").performClick()
        assertEquals(0, fakeAudio.spokenPrompts.size)

        // Stamp rocket away from cow so it stamps cleanly
        composeTestRule.onNodeWithTag("stickers_canvas").performTouchInput { click(topLeft + androidx.compose.ui.geometry.Offset(120f, 120f)) }
        composeTestRule.waitForIdle()
        assertEquals(listOf("Rocket"), fakeAudio.spokenPrompts)
        composeTestRule.onNodeWithTag("stickers_placed_2").assertIsDisplayed()

        // Undo removes rocket with UNDO SFX only
        val promptsBeforeUndo = fakeAudio.spokenPrompts.size
        composeTestRule.onNodeWithTag("stickers_undo_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(fakeAudio.effects.contains(SoundEffect.UNDO))
        assertEquals(promptsBeforeUndo, fakeAudio.spokenPrompts.size)
        composeTestRule.onNodeWithTag("stickers_placed_2").assertDoesNotExist()

        // One-tap Clear removes remaining sticker with CLEAR_PAGE SFX only
        composeTestRule.onNodeWithTag("stickers_clear_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(fakeAudio.effects.contains(SoundEffect.CLEAR_PAGE))
        assertEquals(promptsBeforeUndo, fakeAudio.spokenPrompts.size)
        composeTestRule.onNodeWithTag("stickers_placed_1").assertDoesNotExist()

        // Undo restores the cleared scene
        composeTestRule.onNodeWithTag("stickers_undo_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("stickers_placed_1").assertIsDisplayed()
    }

    @Test
    fun miniTown_vehiclePillsSpeakBareNoun_actionsAndNonAnimalSceneryAreSfxOnly_andAnimalsSpeak() {
        val fakeAudio = RecordingAudioCallbacks()
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            OlliesStudioTheme {
                MiniTownGameletScreen(audio = fakeAudio)
            }
        }
        composeTestRule.mainClock.advanceTimeBy(120L)

        // Vehicle switch emits matching vehicle SFX + bare noun
        composeTestRule.onNodeWithTag("minitown_vehicle_bus").performClick()
        composeTestRule.mainClock.advanceTimeBy(80L)
        assertTrue(fakeAudio.effects.contains(SoundEffect.BUS_HONK))
        assertEquals(listOf("Bus"), fakeAudio.spokenPrompts)

        composeTestRule.onNodeWithTag("minitown_vehicle_fire_truck").performClick()
        composeTestRule.mainClock.advanceTimeBy(80L)
        assertTrue(fakeAudio.effects.contains(SoundEffect.FIRE_TRUCK_BELL))
        assertEquals(listOf("Bus", "Fire Truck"), fakeAudio.spokenPrompts)

        // Go!, Honk!, Cruise, and direct vehicle tap emit zero extra spokenPrompts and play vehicle SFX
        val promptsAfterSwitch = fakeAudio.spokenPrompts.size
        val bellsBeforeActions = fakeAudio.effects.count { it == SoundEffect.FIRE_TRUCK_BELL }
        composeTestRule.onNodeWithTag("minitown_go_button").performClick()
        composeTestRule.onNodeWithTag("minitown_honk_button").performClick()
        composeTestRule.onNodeWithTag("minitown_cruise_toggle").performClick()
        composeTestRule.onNodeWithTag("minitown_vehicle_sprite").performClick()
        composeTestRule.mainClock.advanceTimeBy(600L)
        assertEquals(promptsAfterSwitch, fakeAudio.spokenPrompts.size)
        assertEquals(
            bellsBeforeActions + 3,
            fakeAudio.effects.count { it == SoundEffect.FIRE_TRUCK_BELL },
        )
        assertTrue(fakeAudio.effects.contains(SoundEffect.POP))

        // Non-animal scenery emits SFX only
        composeTestRule.onNodeWithTag("minitown_scenery_cloud").performClick()
        composeTestRule.onNodeWithTag("minitown_scenery_tree").performClick()
        composeTestRule.onNodeWithTag("minitown_scenery_crossing_gate").performClick()
        composeTestRule.mainClock.advanceTimeBy(120L)
        assertTrue(fakeAudio.effects.contains(SoundEffect.WATER_SPRINKLE))
        assertTrue(fakeAudio.effects.contains(SoundEffect.CROSSING_DING))
        assertEquals(promptsAfterSwitch, fakeAudio.spokenPrompts.size)

        // Reused animal scenery calls speakAnimal
        composeTestRule.onNodeWithTag("minitown_scenery_barn_cow").performClick()
        composeTestRule.onNodeWithTag("minitown_scenery_pond_duck").performClick()
        composeTestRule.mainClock.advanceTimeBy(120L)
        assertEquals(
            listOf("cow" to "Cow", "duck" to "Duck"),
            fakeAudio.spokenAnimals,
        )
    }
}
