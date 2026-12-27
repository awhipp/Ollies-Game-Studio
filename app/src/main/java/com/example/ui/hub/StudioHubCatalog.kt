package com.example.ui.hub

import com.example.gamelets.GameletCategory
import com.example.gamelets.GameletDefinition

const val MAX_RECENT_GAMELETS: Int = 6

sealed interface HubFilter {
    data object All : HubFilter
    data object Favorites : HubFilter
    data object Recent : HubFilter
    data class Category(val category: GameletCategory) : HubFilter
}

data class GameletSection(
    val category: GameletCategory,
    val gamelets: List<GameletDefinition>,
)

/**
 * Drops unknown or blank favorite IDs so renamed/removed gamelets never linger.
 */
fun sanitizeFavoriteIds(
    rawIds: Set<String>,
    validIds: Set<String>,
): Set<String> = rawIds.filterTo(linkedSetOf()) { it in validIds }

/**
 * Filters unknown/blank IDs, deduplicates while keeping newest-first order, and
 * caps the list at [maxCount].
 */
fun sanitizeRecentIds(
    rawIds: List<String>,
    validIds: Set<String>,
    maxCount: Int = MAX_RECENT_GAMELETS,
): List<String> {
    if (maxCount <= 0) return emptyList()
    val result = mutableListOf<String>()
    val seen = mutableSetOf<String>()
    for (id in rawIds) {
        if (id in validIds && seen.add(id)) {
            result.add(id)
            if (result.size >= maxCount) break
        }
    }
    return result
}

/**
 * Toggles [gameletId] in [current] (ignoring unknown IDs) and returns the updated
 * set along with whether the gamelet is now favorited.
 */
fun toggleFavoriteId(
    current: Set<String>,
    gameletId: String,
    validIds: Set<String>,
): Pair<Set<String>, Boolean> {
    val clean = sanitizeFavoriteIds(current, validIds)
    if (gameletId !in validIds) return clean to false
    return if (gameletId in clean) {
        (clean - gameletId) to false
    } else {
        (clean + gameletId) to true
    }
}

/**
 * Inserts [openedId] at the front (newest-first), deduplicates, ignores unknown IDs,
 * and caps the resulting list at [maxCount].
 */
fun recordRecentGameletId(
    current: List<String>,
    openedId: String,
    validIds: Set<String>,
    maxCount: Int = MAX_RECENT_GAMELETS,
): List<String> {
    if (openedId !in validIds) return sanitizeRecentIds(current, validIds, maxCount)
    return sanitizeRecentIds(listOf(openedId) + current, validIds, maxCount)
}

/**
 * Resolves newest-first [GameletDefinition] instances from [recentIds], ignoring unknown IDs.
 */
fun resolveRecentGamelets(
    allGamelets: List<GameletDefinition>,
    recentIds: List<String>,
): List<GameletDefinition> {
    val byId = allGamelets.associateBy { it.id }
    val seen = mutableSetOf<String>()
    return recentIds.mapNotNull { id ->
        if (seen.add(id)) byId[id] else null
    }
}

/**
 * Applies the active [HubFilter]. [HubFilter.Recent] preserves newest-first [recentIds] order.
 */
fun filterHubGamelets(
    allGamelets: List<GameletDefinition>,
    filter: HubFilter,
    favoriteIds: Set<String>,
    recentIds: List<String>,
): List<GameletDefinition> = when (filter) {
    HubFilter.All -> allGamelets
    HubFilter.Favorites -> allGamelets.filter { it.id in favoriteIds }
    HubFilter.Recent -> resolveRecentGamelets(allGamelets, recentIds)
    is HubFilter.Category -> allGamelets.filter { it.category == filter.category }
}

/**
 * Groups [gamelets] into ordered [GameletCategory] sections, omitting empty groups.
 */
fun groupGameletsByCategory(
    gamelets: List<GameletDefinition>,
): List<GameletSection> = GameletCategory.entries.mapNotNull { category ->
    val matching = gamelets.filter { it.category == category }
    if (matching.isEmpty()) null else GameletSection(category = category, gamelets = matching)
}

/**
 * Resolves a saved scroll anchor key (or fallback item index) against the
 * current ordered item keys for [filter], safely handling insertions such as
 * the Recently Played strip appearing on first gamelet launch.
 */
fun resolveHubScrollIndex(
    gamelets: List<GameletDefinition>,
    filter: HubFilter,
    favoriteIds: Set<String>,
    recentIds: List<String>,
    anchorKey: String?,
    fallbackIndex: Int,
): Int {
    val keys = when (filter) {
        HubFilter.All -> buildList {
            if (resolveRecentGamelets(gamelets, recentIds).isNotEmpty()) {
                add("hub_recent_strip_section")
            }
            groupGameletsByCategory(gamelets).forEach { section ->
                add("section_${section.category.id}")
                section.gamelets.forEach { add(it.id) }
            }
        }
        HubFilter.Favorites -> filterHubGamelets(gamelets, filter, favoriteIds, recentIds).map { it.id }
        HubFilter.Recent -> filterHubGamelets(gamelets, filter, favoriteIds, recentIds).map { it.id }
        is HubFilter.Category -> filterHubGamelets(gamelets, filter, favoriteIds, recentIds).map { it.id }
    }
    if (keys.isEmpty()) return 0
    if (anchorKey != null) {
        val matched = keys.indexOf(anchorKey)
        if (matched >= 0) return matched
    }
    return fallbackIndex.coerceIn(0, keys.lastIndex)
}
