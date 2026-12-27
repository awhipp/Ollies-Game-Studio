package com.example

import android.content.Context
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.audio.SoundEffect
import com.example.ui.OlliesStudioApp
import com.example.ui.SharedPreferencesStudioStore
import com.example.ui.StudioViewModel
import com.example.ui.theme.OlliesStudioTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "w1280dp-h800dp-land")
class StudioHubOrganizationUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun favoriteStarAndFilterChips_haveAccessibleSemanticsTouchTargetsAndZeroTts() {
        val backend = NoOpTtsBackend()
        val effects = mutableListOf<SoundEffect>()
        val audioEngine = createTestAudioEngine(backend = backend, effects = effects)
        val viewModel = StudioViewModel()
        try {
            composeTestRule.setContent {
                OlliesStudioTheme {
                    OlliesStudioApp(
                        audioEngine = audioEngine,
                        onLockedStateChanged = {},
                        viewModel = viewModel,
                    )
                }
            }

            // Default All filter shows NO category section headers and NO recent strip, with 3 large tiles per row
            val allChipBounds = composeTestRule.onNodeWithTag("hub_filter_all").getUnclippedBoundsInRoot()
            assertTrue(
                "Expected hub_filter_all height >= 48dp, got ${allChipBounds.bottom - allChipBounds.top}",
                (allChipBounds.bottom - allChipBounds.top) >= 48.dp,
            )
            composeTestRule.onNodeWithTag("hub_filter_all").assertIsSelected()

            // Re-tapping already-selected chip must NOT emit redundant POP SFX
            effects.clear()
            composeTestRule.onNodeWithTag("hub_filter_all").performSemanticsAction(SemanticsActions.OnClick)
            composeTestRule.waitForIdle()
            assertTrue("Expected no redundant POP on re-tap, got $effects", effects.isEmpty())

            listOf("art", "learn", "music_sensory", "play_surprise").forEach { catId ->
                composeTestRule.onNodeWithTag("hub_section_$catId").assertDoesNotExist()
            }
            composeTestRule.onNodeWithTag("hub_recent_strip").assertDoesNotExist()
            composeTestRule.onNodeWithTag("hub_header_tray_toggle").assertDoesNotExist()

            // Verify 3-column layout and larger tile size on 1280x800
            val card0 = composeTestRule.onNodeWithTag("gamelet_card_coloring").getUnclippedBoundsInRoot()
            val card1 = composeTestRule.onNodeWithTag("gamelet_card_animals").getUnclippedBoundsInRoot()
            val card2 = composeTestRule.onNodeWithTag("gamelet_card_colors").getUnclippedBoundsInRoot()
            val card3 = composeTestRule.onNodeWithTag("gamelet_card_shapes").getUnclippedBoundsInRoot()
            assertEquals("Expected first 3 cards on the same row", card0.top, card1.top)
            assertEquals("Expected first 3 cards on the same row", card1.top, card2.top)
            assertTrue("Expected card 3 on the next row", card3.top > card0.bottom)
            assertTrue("Expected wide 3-col card >= 380dp on 1280x800, got ${card0.right - card0.left}", (card0.right - card0.left) >= 380.dp)
            assertTrue("Expected tall toddler tile >= 196dp, got ${card0.bottom - card0.top}", (card0.bottom - card0.top) >= 196.dp)

            // Empty Favorites & Recent show warm friendly cards and emit POP via SemanticsActions.OnClick
            effects.clear()
            composeTestRule.onNodeWithTag("hub_filter_favorites").performSemanticsAction(SemanticsActions.OnClick)
            composeTestRule.waitForIdle()
            assertEquals(listOf(SoundEffect.POP), effects)
            composeTestRule.onNodeWithTag("hub_filter_favorites").assertIsSelected()
            composeTestRule.onNodeWithTag("hub_empty_favorites").assertIsDisplayed()

            effects.clear()
            composeTestRule.onNodeWithTag("hub_filter_recent").performSemanticsAction(SemanticsActions.OnClick)
            composeTestRule.waitForIdle()
            assertEquals(listOf(SoundEffect.POP), effects)
            composeTestRule.onNodeWithTag("hub_empty_recent").assertIsDisplayed()
            composeTestRule.onNodeWithTag("hub_filter_all").performClick()

            // Favorite star semantics flip cleanly and never launch the gamelet
            composeTestRule.onNodeWithTag("gamelet_hub_grid").performScrollToKey("coloring")
            composeTestRule.onNodeWithTag("gamelet_favorite_coloring")
                .assertIsNotSelected()
                .assertContentDescriptionEquals("Add Coloring Studio to favorites")
            effects.clear()
            composeTestRule.onNodeWithTag("gamelet_favorite_coloring").performClick()
            composeTestRule.waitForIdle()
            assertNull(viewModel.uiState.value.activeGameletId)
            assertEquals(setOf("coloring"), viewModel.uiState.value.favoriteGameletIds)
            assertEquals(listOf(SoundEffect.SPARKLE), effects)
            composeTestRule.onNodeWithTag("gamelet_favorite_coloring")
                .assertIsSelected()
                .assertContentDescriptionEquals("Remove Coloring Studio from favorites")

            // Switching to Favorites via the scrolled header tray closes tray, resets to top, and displays Coloring Studio
            composeTestRule.onNodeWithTag("hub_header_tray_toggle").performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("hub_filter_favorites").performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("hub_filter_favorites").assertIsSelected()
            composeTestRule.onNodeWithTag("gamelet_card_coloring").assertIsDisplayed()

            // Unstarring emits POP, keeps gamelet closed, and restores empty state
            effects.clear()
            composeTestRule.onNodeWithTag("gamelet_favorite_coloring").performClick()
            composeTestRule.waitForIdle()
            assertNull(viewModel.uiState.value.activeGameletId)
            assertTrue(viewModel.uiState.value.favoriteGameletIds.isEmpty())
            assertEquals(listOf(SoundEffect.POP), effects)
            composeTestRule.onNodeWithTag("hub_empty_favorites").assertIsDisplayed()

            // Strictly zero TTS chatter across all filter and favorite interactions
            assertTrue("Expected zero hub TTS chatter, got: ${backend.spoken}", backend.spoken.isEmpty())
        } finally {
            audioEngine.release()
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "w1024dp-h600dp-land")
    fun compactTablet_rendersRoomyCardsAndIsolatedFavoriteStar() {
        val audioEngine = createTestAudioEngine()
        val viewModel = StudioViewModel()
        try {
            composeTestRule.setContent {
                OlliesStudioTheme {
                    OlliesStudioApp(
                        audioEngine = audioEngine,
                        onLockedStateChanged = {},
                        viewModel = viewModel,
                    )
                }
            }

            val chipBounds = composeTestRule.onNodeWithTag("hub_filter_favorites").getUnclippedBoundsInRoot()
            assertTrue(
                "Expected compact chip height >= 48dp, got ${chipBounds.bottom - chipBounds.top}",
                (chipBounds.bottom - chipBounds.top) >= 48.dp,
            )

            val card0 = composeTestRule.onNodeWithTag("gamelet_card_coloring").getUnclippedBoundsInRoot()
            val card1 = composeTestRule.onNodeWithTag("gamelet_card_animals").getUnclippedBoundsInRoot()
            val card2 = composeTestRule.onNodeWithTag("gamelet_card_colors").getUnclippedBoundsInRoot()
            val card3 = composeTestRule.onNodeWithTag("gamelet_card_shapes").getUnclippedBoundsInRoot()
            val cardWidth = card0.right - card0.left
            assertEquals("Expected 3 cards per row on 1024x600", card0.top, card1.top)
            assertEquals("Expected 3 cards per row on 1024x600", card1.top, card2.top)
            assertTrue("Expected card 3 on the next row on 1024x600", card3.top > card0.bottom)
            assertTrue("Expected spacious 3-col card width >= 300dp on 1024x600, got $cardWidth", cardWidth >= 300.dp)

            composeTestRule.onNodeWithTag("gamelet_favorite_coloring").performClick()
            composeTestRule.waitForIdle()
            assertNull(viewModel.uiState.value.activeGameletId)
            assertEquals(setOf("coloring"), viewModel.uiState.value.favoriteGameletIds)
        } finally {
            audioEngine.release()
        }
    }

    @Test
    fun headerTrayAndCategoryFilters_collapseOnScrollAndRenderNewestFirst() {
        val backend = NoOpTtsBackend()
        val audioEngine = createTestAudioEngine(backend = backend)
        val viewModel = StudioViewModel()
        try {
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
                viewModel.openGamelet("drums")
                viewModel.closeGamelet()
                viewModel.openGamelet("coloring")
                viewModel.closeGamelet()
            }
            composeTestRule.waitForIdle()

            // Flat All tab hides the Recent strip even when recents exist
            composeTestRule.onNodeWithTag("hub_recent_strip").assertDoesNotExist()
            composeTestRule.onNodeWithTag("hub_header_tray_toggle").assertDoesNotExist()

            // Scroll past item 0 -> header scrolls off and floating tray toggle appears
            composeTestRule.onNodeWithTag("gamelet_hub_grid").performScrollToKey("feedfriend")
            composeTestRule.waitForIdle()
            val trayToggleBounds = composeTestRule.onNodeWithTag("hub_header_tray_toggle").getUnclippedBoundsInRoot()
            assertTrue(
                "Expected hub_header_tray_toggle height >= 48dp, got ${trayToggleBounds.bottom - trayToggleBounds.top}",
                (trayToggleBounds.bottom - trayToggleBounds.top) >= 48.dp,
            )
            composeTestRule.onNodeWithTag("hub_header_tray").assertDoesNotExist()

            // Tapping toggle opens floating tray overlay; selecting Music & Sensory closes tray and resets to top
            composeTestRule.onNodeWithTag("hub_header_tray_toggle").performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("hub_header_tray").assertIsDisplayed()

            composeTestRule.onNodeWithTag("hub_filter_bar").performScrollToKey("filter_music_sensory")
            composeTestRule.onNodeWithTag("hub_filter_category_music_sensory").performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("hub_header_tray").assertDoesNotExist()
            composeTestRule.onNodeWithTag("hub_header_tray_toggle").assertDoesNotExist()
            listOf("xylophone", "bubbles", "drums", "busyboard").forEach { id ->
                composeTestRule.onNodeWithTag("gamelet_card_$id").assertIsDisplayed()
            }
            composeTestRule.onNodeWithTag("gamelet_card_coloring").assertDoesNotExist()

            // Recent filter grid renders newest-first visually
            composeTestRule.onNodeWithTag("hub_filter_bar").performScrollToKey("filter_recent")
            composeTestRule.onNodeWithTag("hub_filter_recent").performClick()
            val gridColoring = composeTestRule.onNodeWithTag("gamelet_card_coloring").getUnclippedBoundsInRoot()
            val gridDrums = composeTestRule.onNodeWithTag("gamelet_card_drums").getUnclippedBoundsInRoot()
            assertTrue(
                "Expected coloring ($gridColoring) before drums ($gridDrums) in Recent grid",
                gridColoring.left < gridDrums.left,
            )

            // Tapping a card on Recent opens it unlocked without TTS
            composeTestRule.onNodeWithTag("gamelet_card_drums").performClick()
            composeTestRule.waitForIdle()
            assertEquals("drums", viewModel.uiState.value.activeGameletId)
            assertFalse(viewModel.uiState.value.isLocked)
            assertTrue(backend.spoken.isEmpty())
            assertEquals(listOf("drums", "coloring"), viewModel.uiState.value.recentGameletIds)
        } finally {
            audioEngine.release()
        }
    }

    @Test
    fun sharedPreferencesStore_roundTripsFavoritesCsvEdgeCasesAndPrunesUnknownIds() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("ollies_studio_preferences", Context.MODE_PRIVATE)
        val store = SharedPreferencesStudioStore(context)

        // Empty CSV loads cleanly
        prefs.edit().putString("recent_gamelet_ids", "").commit()
        assertTrue(store.loadRecentGameletIds().isEmpty())

        // Messy CSV with empty entries, double commas, whitespace, duplicates, and unknown IDs
        prefs.edit().putString("recent_gamelet_ids", ",  drums , ,stale_id, coloring ,drums,").commit()
        store.saveFavoriteGameletIds(setOf("coloring", "drums", "removed_id"))

        val reloaded = StudioViewModel(preferencesStore = store)
        assertEquals(setOf("coloring", "drums"), reloaded.uiState.value.favoriteGameletIds)
        assertEquals(listOf("drums", "coloring"), reloaded.uiState.value.recentGameletIds)
    }

    @Test
    fun hub_preservesScrollPositionOnBackAndResetsOnFilterChange() {
        val audioEngine = createTestAudioEngine()
        val viewModel = StudioViewModel()
        try {
            composeTestRule.setContent {
                OlliesStudioTheme {
                    OlliesStudioApp(
                        audioEngine = audioEngine,
                        onLockedStateChanged = {},
                        viewModel = viewModel,
                    )
                }
            }

            // Pause autoAdvance because Feed the Friend and Mini Town run continuous frame tickers
            composeTestRule.mainClock.autoAdvance = false
            // First launch from far down the grid (header is scrolled off)
            composeTestRule.onNodeWithTag("gamelet_hub_grid").performScrollToKey("feedfriend")
            composeTestRule.mainClock.advanceTimeBy(120L)
            composeTestRule.onNodeWithTag("gamelet_card_feedfriend").assertIsDisplayed()
            composeTestRule.onNodeWithTag("gamelet_card_feedfriend").performClick()
            composeTestRule.mainClock.advanceTimeBy(500L)
            assertEquals("feedfriend", viewModel.uiState.value.activeGameletId)

            // Open collapsed stage header overlay and return via Studio Back button -> scrolled spot remains visible
            composeTestRule.onNodeWithTag("stage_header_toggle_button").performClick()
            composeTestRule.mainClock.advanceTimeBy(400L)
            composeTestRule.onNodeWithTag("stage_back_to_studio_button").performClick()
            composeTestRule.mainClock.advanceTimeBy(500L)
            composeTestRule.onNodeWithTag("gamelet_card_feedfriend").assertIsDisplayed()
            composeTestRule.onNodeWithTag("hub_header_tray_toggle").assertIsDisplayed()

            // Re-open another lower card and return -> still stays scrolled down
            composeTestRule.onNodeWithTag("gamelet_card_minitown").assertIsDisplayed()
            composeTestRule.onNodeWithTag("gamelet_card_minitown").performClick()
            composeTestRule.mainClock.advanceTimeBy(500L)
            composeTestRule.onNodeWithTag("stage_header_toggle_button").performClick()
            composeTestRule.mainClock.advanceTimeBy(400L)
            composeTestRule.onNodeWithTag("stage_back_to_studio_button").performClick()
            composeTestRule.mainClock.advanceTimeBy(500L)
            composeTestRule.onNodeWithTag("gamelet_card_minitown").assertIsDisplayed()

            // Opening the floating tray and switching filters resets scroll back to top and auto-dismisses tray
            composeTestRule.onNodeWithTag("hub_header_tray_toggle").performClick()
            composeTestRule.mainClock.advanceTimeBy(300L)
            composeTestRule.onNodeWithTag("hub_filter_category_art").performClick()
            composeTestRule.mainClock.advanceTimeBy(300L)
            composeTestRule.onNodeWithTag("hub_header_tray").assertDoesNotExist()
            composeTestRule.onNodeWithTag("hub_header_and_filters").assertIsDisplayed()

            composeTestRule.onNodeWithTag("hub_filter_all").performClick()
            composeTestRule.mainClock.advanceTimeBy(300L)
            composeTestRule.onNodeWithTag("hub_header_and_filters").assertIsDisplayed()
            composeTestRule.onNodeWithTag("hub_header_tray_toggle").assertDoesNotExist()
        } finally {
            audioEngine.release()
        }
    }

    @Test
    fun hub_scrollingBackToTopAutoDismissesOpenHeaderTray() {
        val audioEngine = createTestAudioEngine()
        val viewModel = StudioViewModel()
        try {
            composeTestRule.setContent {
                OlliesStudioTheme {
                    OlliesStudioApp(
                        audioEngine = audioEngine,
                        onLockedStateChanged = {},
                        viewModel = viewModel,
                    )
                }
            }

            composeTestRule.onNodeWithTag("gamelet_hub_grid").performScrollToKey("feedfriend")
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("hub_header_tray_toggle").performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("hub_header_tray").assertIsDisplayed()

            composeTestRule.onNodeWithTag("gamelet_hub_grid").performScrollToKey(com.example.ui.hub.HUB_HEADER_ITEM_KEY)
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("hub_header_tray").assertDoesNotExist()
            composeTestRule.onNodeWithTag("hub_header_tray_toggle").assertDoesNotExist()
            composeTestRule.onNodeWithTag("hub_header_and_filters").assertIsDisplayed()
        } finally {
            audioEngine.release()
        }
    }
}
