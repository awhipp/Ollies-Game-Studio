package com.example

import com.example.gamelets.GameletCategory
import com.example.gamelets.GameletRegistry
import com.example.ui.hub.HubFilter
import com.example.ui.hub.MAX_RECENT_GAMELETS
import com.example.ui.hub.filterHubGamelets
import com.example.ui.hub.groupGameletsByCategory
import com.example.ui.hub.recordRecentGameletId
import com.example.ui.hub.sanitizeFavoriteIds
import com.example.ui.hub.sanitizeRecentIds
import com.example.ui.hub.toggleFavoriteId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StudioHubCatalogTest {

    private val allGamelets = GameletRegistry.allGamelets
    private val validIds = allGamelets.map { it.id }.toSet()

    @Test
    fun registry_assignsAllGameletsIntoBalancedCategories() {
        assertEquals(27, allGamelets.size)
        val sections = groupGameletsByCategory(allGamelets)
        assertEquals(GameletCategory.entries, sections.map { it.category })
        assertEquals(
            mapOf(
                GameletCategory.ART to listOf("coloring", "stickers", "paintbycolor", "wash", "sillyface", "pegboard", "lettertrace"),
                GameletCategory.LEARN to listOf("animals", "colors", "shapes", "countingjar", "garden", "shapetrain", "abcsoundboard"),
                GameletCategory.MUSIC_SENSORY to listOf("xylophone", "bubbles", "drums", "busyboard", "fireflies", "lilypadhop"),
                GameletCategory.PLAY_SURPRISE to listOf("peekaboo", "blocks", "popup", "minitown", "feedfriend", "marblerun", "abcsoup"),
            ),
            sections.associate { section -> section.category to section.gamelets.map { it.id } },
        )
    }

    @Test
    fun sanitizeAndToggle_pruneUnknownIdsAndRespectMaxRecentCap() {
        assertEquals(setOf("coloring", "drums"), sanitizeFavoriteIds(setOf("coloring", "bogus", "drums", ""), validIds))
        assertEquals(
            listOf("drums", "busyboard", "sillyface"),
            sanitizeRecentIds(listOf("drums", "bogus", "drums", "busyboard", "sillyface", "bogus2"), validIds),
        )

        val (starred, added) = toggleFavoriteId(emptySet(), "drums", validIds)
        assertTrue(added)
        assertEquals(setOf("drums"), starred)

        val (unstarred, addedAgain) = toggleFavoriteId(starred, "drums", validIds)
        assertFalse(addedAgain)
        assertTrue(unstarred.isEmpty())

        val (ignored, addedUnknown) = toggleFavoriteId(starred, "does_not_exist", validIds)
        assertFalse(addedUnknown)
        assertEquals(setOf("drums"), ignored)

        var recents = emptyList<String>()
        listOf("coloring", "animals", "colors", "shapes", "xylophone", "peekaboo", "bubbles").forEach { id ->
            recents = recordRecentGameletId(recents, id, validIds)
        }
        assertEquals(MAX_RECENT_GAMELETS, recents.size)
        assertEquals(listOf("bubbles", "peekaboo", "xylophone", "shapes", "colors", "animals"), recents)

        // Re-opening an older recent moves it to front without duplicating
        recents = recordRecentGameletId(recents, "colors", validIds)
        assertEquals(listOf("colors", "bubbles", "peekaboo", "xylophone", "shapes", "animals"), recents)
    }

    @Test
    fun filterHubGamelets_preservesRecentOrderAndFiltersCategoriesAndFavorites() {
        assertEquals(27, filterHubGamelets(allGamelets, HubFilter.All, emptySet(), emptyList()).size)
        assertEquals(
            listOf("busyboard", "coloring"),
            filterHubGamelets(
                allGamelets = allGamelets,
                filter = HubFilter.Recent,
                favoriteIds = emptySet(),
                recentIds = listOf("busyboard", "unknown", "coloring"),
            ).map { it.id },
        )
        assertEquals(
            listOf("coloring", "feedfriend"),
            filterHubGamelets(
                allGamelets = allGamelets,
                filter = HubFilter.Favorites,
                favoriteIds = setOf("coloring", "feedfriend", "stale"),
                recentIds = emptyList(),
            ).map { it.id },
        )
        assertEquals(
            6,
            filterHubGamelets(
                allGamelets = allGamelets,
                filter = HubFilter.Category(GameletCategory.MUSIC_SENSORY),
                favoriteIds = emptySet(),
                recentIds = emptyList(),
            ).size,
        )
    }

    @Test
    fun resolveHubScrollIndex_includesHeaderAtIndexZeroAndUsesFlatAllList() {
        val noRecentIdx = com.example.ui.hub.resolveHubScrollIndex(
            gamelets = allGamelets,
            filter = HubFilter.All,
            favoriteIds = emptySet(),
            recentIds = emptyList(),
            anchorKey = "busyboard",
            fallbackIndex = 0,
        )
        val withRecentIdx = com.example.ui.hub.resolveHubScrollIndex(
            gamelets = allGamelets,
            filter = HubFilter.All,
            favoriteIds = emptySet(),
            recentIds = listOf("busyboard"),
            anchorKey = "busyboard",
            fallbackIndex = noRecentIdx,
        )
        // Header + filters occupy index 0; All is flat with no Recent strip shift
        assertEquals(allGamelets.indexOfFirst { it.id == "busyboard" } + 1, noRecentIdx)
        assertEquals(noRecentIdx, withRecentIdx)

        // Header anchor resolves cleanly to index 0
        assertEquals(
            0,
            com.example.ui.hub.resolveHubScrollIndex(
                gamelets = allGamelets,
                filter = HubFilter.All,
                favoriteIds = emptySet(),
                recentIds = emptyList(),
                anchorKey = com.example.ui.hub.HUB_HEADER_ITEM_KEY,
                fallbackIndex = 4,
            ),
        )

        // Empty filter still has header item at index 0
        assertEquals(
            0,
            com.example.ui.hub.resolveHubScrollIndex(
                gamelets = allGamelets,
                filter = HubFilter.Favorites,
                favoriteIds = emptySet(),
                recentIds = emptyList(),
                anchorKey = "missing",
                fallbackIndex = 5,
            ),
        )
        // Missing key falls back safely and clamps to valid bounds (header + 2 favorites -> last index 2)
        assertEquals(
            2,
            com.example.ui.hub.resolveHubScrollIndex(
                gamelets = allGamelets,
                filter = HubFilter.Favorites,
                favoriteIds = setOf("coloring", "drums"),
                recentIds = emptyList(),
                anchorKey = "missing",
                fallbackIndex = 99,
            ),
        )
    }
}
