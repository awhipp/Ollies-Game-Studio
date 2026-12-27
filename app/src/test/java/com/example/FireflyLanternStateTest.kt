package com.example

import com.example.gamelets.fireflies.FIREFLY_SPAWN_INTERVAL_SEC
import com.example.gamelets.fireflies.MAX_FREE_FIREFLIES
import com.example.gamelets.fireflies.MAX_LANTERN_GLOW_DOTS
import com.example.gamelets.fireflies.MeadowSceneryId
import com.example.gamelets.fireflies.createInitialFireflyState
import com.example.gamelets.fireflies.tapFireflyAt
import com.example.gamelets.fireflies.tapLantern
import com.example.gamelets.fireflies.tapMeadowScenery
import com.example.gamelets.fireflies.tickFireflyState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class FireflyLanternStateTest {

    @Test
    fun initialState_seedsVisibleWellSpacedFireflies() {
        val state = createInitialFireflyState(Random(42))
        assertEquals(7, state.fireflies.size)
        assertEquals(0, state.caughtCount)
        assertTrue(state.fireflies.all { it.displayX() in 0.08f..0.74f })
        assertTrue(state.fireflies.all { it.displayY() in 0.18f..0.78f })
    }

    @Test
    fun tapFirefly_countsEndlesslyPastTenAndReleasesFromLantern() {
        var state = createInitialFireflyState(Random(7))
        repeat(15) { i ->
            if (state.fireflies.isEmpty()) {
                repeat(40) { state = tickFireflyState(state, 0.05f, Random(i)) }
            }
            val target = state.fireflies.first()
            val res = tapFireflyAt(
                state = state,
                xPx = target.centerXPx(1000f),
                yPx = target.centerYPx(600f),
                widthPx = 1000f,
                heightPx = 600f,
            )
            assertTrue(res.hit)
            assertEquals(i + 1, res.spokenCount)
            state = res.nextState
            repeat(20) { state = tickFireflyState(state, 0.05f, Random(100 + i)) }
        }
        assertEquals(15, state.caughtCount)
        assertTrue(state.lanternDots.size <= MAX_LANTERN_GLOW_DOTS)
        assertTrue(state.fireflies.size <= MAX_FREE_FIREFLIES)

        val release = tapLantern(state, Random(99))
        assertTrue(release.releasedCount > 0)
        assertEquals(15, release.nextState.caughtCount)
        assertTrue(release.nextState.lanternDots.isEmpty())
        assertTrue(release.nextState.releaseSwirls.isNotEmpty())
    }

    @Test
    fun missTapAndSceneryTaps_behaveSafely() {
        val state = createInitialFireflyState(Random(1))
        val miss = tapFireflyAt(state, xPx = 999f, yPx = 10f, widthPx = 1000f, heightPx = 600f)
        assertFalse(miss.hit)
        assertEquals(0, miss.nextState.caughtCount)

        val afterScenery = tapMeadowScenery(state, MeadowSceneryId.OWL)
        assertEquals(1, afterScenery.sceneryBounceCount(MeadowSceneryId.OWL))
        assertEquals(0, afterScenery.sceneryBounceCount(MeadowSceneryId.MOON))
    }

    @Test
    fun tick_respawnsUpToMaxCap() {
        var state = createInitialFireflyState(Random(11)).copy(fireflies = emptyList())
        repeat(400) {
            state = tickFireflyState(state, FIREFLY_SPAWN_INTERVAL_SEC.coerceAtMost(0.05f), Random(it))
        }
        assertEquals(MAX_FREE_FIREFLIES, state.fireflies.size)
    }
}
