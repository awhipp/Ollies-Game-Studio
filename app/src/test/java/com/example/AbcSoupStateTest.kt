package com.example

import com.example.gamelets.abcsoup.AbcSoupState
import com.example.gamelets.abcsoup.SOUP_POT_HALF_HEIGHT
import com.example.gamelets.abcsoup.SOUP_POT_HALF_WIDTH
import com.example.gamelets.abcsoup.SOUP_TILE_RADIUS
import com.example.gamelets.abcsoup.createAbcSoupState
import com.example.gamelets.abcsoup.resetAbcSoup
import com.example.gamelets.abcsoup.scoopAbcSoup
import com.example.gamelets.abcsoup.stepAbcSoup
import com.example.gamelets.abcsoup.stirAbcSoup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot

class AbcSoupStateTest {

    private fun run(state: AbcSoupState, frames: Int): AbcSoupState {
        var next = state
        repeat(frames) {
            if (it % 40 == 0) next = stirAbcSoup(next, 0.6f, 0.2f, 0.4f, -0.3f)
            next = stepAbcSoup(next, 1f / 60f)
        }
        return next
    }

    @Test
    fun longStirredSimulation_isDeterministicBoundedAndUncrowded() {
        val end = run(createAbcSoupState(), 1200)
        assertEquals(end, run(createAbcSoupState(), 1200))
        assertEquals(('A'..'Z').toList(), end.tiles.map { it.letter }.sorted())
        val a = SOUP_POT_HALF_WIDTH - SOUP_TILE_RADIUS
        val b = SOUP_POT_HALF_HEIGHT - SOUP_TILE_RADIUS
        end.tiles.forEach {
            val q = (it.x / a) * (it.x / a) + (it.y / b) * (it.y / b)
            assertTrue("${it.letter} escaped or NaN ($q)", q <= 1.001f)
        }
        end.tiles.forEachIndexed { i, one ->
            end.tiles.drop(i + 1).forEach { two ->
                assertTrue(hypot(one.x - two.x, one.y - two.y) > SOUP_TILE_RADIUS * 1.5f)
            }
        }
    }

    @Test
    fun stirring_movesTiles() {
        val calm = stepAbcSoup(createAbcSoupState(), 0.05f)
        val tile = calm.tiles.first()
        val stirred = stirAbcSoup(calm, tile.x, tile.y, 0.3f, 0f)
        assertNotEquals(tile.vx, stirred.tiles.first().vx)
    }

    @Test
    fun scoopingEveryLetter_completesAndResetRefillsThePot() {
        var state = createAbcSoupState()
        val first = scoopAbcSoup(state, 'M')
        assertTrue(first.scooped)
        assertFalse(scoopAbcSoup(first.state, 'M').scooped)
        ('A'..'Z').forEach { state = scoopAbcSoup(state, it).state }
        assertTrue(state.complete)
        assertTrue(state.tiles.isEmpty())
        assertTrue(run(state, 120).scoops.isEmpty())
        val fresh = resetAbcSoup(state)
        assertEquals(26, fresh.tiles.size)
        assertTrue(fresh.discovered.isEmpty())
    }
}
