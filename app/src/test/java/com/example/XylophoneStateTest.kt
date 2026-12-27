package com.example

import com.example.gamelets.xylophone.DefaultXylophoneBars
import com.example.gamelets.xylophone.XylophoneTouchTracker
import com.example.gamelets.xylophone.resolveXylophoneBarIndex
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class XylophoneStateTest {

    @Test
    fun resolveXylophoneBarIndex_mapsMidpointsAndRejectsOutOfBounds() {
        val width = 800f
        val height = 400f
        assertEquals(8, DefaultXylophoneBars.size)

        for (i in 0 until 8) {
            val midX = i * 100f + 50f
            assertEquals(i, resolveXylophoneBarIndex(midX, 200f, width, height))
        }

        assertEquals(0, resolveXylophoneBarIndex(0f, 0f, width, height))
        assertEquals(7, resolveXylophoneBarIndex(799.9f, 399.9f, width, height))

        assertNull(resolveXylophoneBarIndex(-1f, 200f, width, height))
        assertNull(resolveXylophoneBarIndex(800f, 200f, width, height))
        assertNull(resolveXylophoneBarIndex(100f, -0.5f, width, height))
        assertNull(resolveXylophoneBarIndex(100f, 400f, width, height))
        assertNull(resolveXylophoneBarIndex(100f, 200f, 0f, height))
        assertNull(resolveXylophoneBarIndex(100f, 200f, width, 0f))
    }

    @Test
    fun touchTracker_deduplicatesGlissando_replaysOnLift_andSupportsMultiTouch() {
        val tracker = XylophoneTouchTracker()
        val struck = mutableListOf<Int>()

        // Press bar 0 and wobble inside it -> strike once
        tracker.onPointerMove(1L, 0)?.let { struck += it }
        tracker.onPointerMove(1L, 0)?.let { struck += it }
        assertEquals(listOf(0), struck)

        // Slide smoothly across 0..7 -> each bar plays once upon entry
        for (bar in 1..7) {
            tracker.onPointerMove(1L, bar)?.let { struck += it }
            tracker.onPointerMove(1L, bar)?.let { struck += it }
        }
        assertEquals((0..7).toList(), struck)
        assertEquals(setOf(7), tracker.activeBarIndices())

        // Leave bounds and re-enter bar 7 -> plays again
        assertNull(tracker.onPointerMove(1L, null))
        assertEquals(emptySet<Int>(), tracker.activeBarIndices())
        assertEquals(7, tracker.onPointerMove(1L, 7))

        // Lift finger and re-tap bar 7 -> plays again
        tracker.onPointerUp(1L)
        assertEquals(7, tracker.onPointerMove(1L, 7))

        // Simultaneous second finger triggers bar 2 independently
        assertEquals(2, tracker.onPointerMove(2L, 2))
        assertEquals(setOf(7, 2), tracker.activeBarIndices())
        assertNull(tracker.onPointerMove(1L, 7))
        tracker.onPointerUp(2L)
        assertEquals(setOf(7), tracker.activeBarIndices())

        tracker.clear()
        assertEquals(emptySet<Int>(), tracker.activeBarIndices())
    }
}
