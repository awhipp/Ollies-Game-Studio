package com.example

import com.example.audio.DrumInstrument
import com.example.gamelets.drums.DefaultDrumPads
import com.example.gamelets.drums.DrumTouchTracker
import com.example.gamelets.drums.resolveDrumPadIndex
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DrumBandStateTest {

    @Test
    fun resolveDrumPadIndex_mapsContiguous3x2GridAndRejectsInvalidInputs() {
        assertEquals(6, DefaultDrumPads.size)
        assertEquals(DrumInstrument.entries.toSet(), DefaultDrumPads.map { it.instrument }.toSet())

        // Invalid dimensions, non-finite values, or out-of-bounds return null
        assertNull(resolveDrumPadIndex(10f, 10f, 0f, 200f))
        assertNull(resolveDrumPadIndex(10f, 10f, 300f, 0f))
        assertNull(resolveDrumPadIndex(10f, 10f, 300f, 200f, cols = 0, rows = 2))
        assertNull(resolveDrumPadIndex(10f, 10f, 300f, 200f, cols = 3, rows = -1))
        assertNull(resolveDrumPadIndex(Float.NaN, 10f, 300f, 200f))
        assertNull(resolveDrumPadIndex(10f, Float.NaN, 300f, 200f))
        assertNull(resolveDrumPadIndex(Float.POSITIVE_INFINITY, 10f, 300f, 200f))
        assertNull(resolveDrumPadIndex(10f, 10f, Float.NaN, 200f))
        assertNull(resolveDrumPadIndex(-1f, 10f, 300f, 200f))
        assertNull(resolveDrumPadIndex(300f, 10f, 300f, 200f))
        assertNull(resolveDrumPadIndex(10f, -1f, 300f, 200f))
        assertNull(resolveDrumPadIndex(10f, 200f, 300f, 200f))

        // Top row (0, 1, 2)
        assertEquals(0, resolveDrumPadIndex(1f, 1f, 300f, 200f))
        assertEquals(1, resolveDrumPadIndex(150f, 50f, 300f, 200f))
        assertEquals(2, resolveDrumPadIndex(299f, 99f, 300f, 200f))
        // Bottom row (3, 4, 5)
        assertEquals(3, resolveDrumPadIndex(0f, 100f, 300f, 200f))
        assertEquals(4, resolveDrumPadIndex(150f, 150f, 300f, 200f))
        assertEquals(5, resolveDrumPadIndex(299f, 199f, 300f, 200f))
    }

    @Test
    fun drumTouchTracker_supportsMultiTouchSimultaneousHitsSamePadAndSlideDeduplication() {
        val tracker = DrumTouchTracker()

        // Two simultaneous fingers hit distinct pads
        assertEquals(0, tracker.onPointerMove(1L, 0))
        assertEquals(4, tracker.onPointerMove(2L, 4))
        assertEquals(setOf(0, 4), tracker.activePadIndices())

        // Second finger hitting same pad 4 still strikes it and keeps it pressed when one lifts
        assertEquals(4, tracker.onPointerMove(3L, 4))
        tracker.onPointerUp(2L)
        assertEquals(setOf(0, 4), tracker.activePadIndices())

        // Holding finger 1 on pad 0 does not re-trigger
        assertNull(tracker.onPointerMove(1L, 0))

        // Unknown pointerUp is safely ignored
        tracker.onPointerUp(999L)
        assertEquals(setOf(0, 4), tracker.activePadIndices())

        // Sliding finger 1 onto pad 1 strikes once
        assertEquals(1, tracker.onPointerMove(1L, 1))
        assertEquals(setOf(1, 4), tracker.activePadIndices())

        // Lifting finger 1 allows re-striking pad 1 immediately
        tracker.onPointerUp(1L)
        assertEquals(setOf(4), tracker.activePadIndices())
        assertEquals(1, tracker.onPointerMove(1L, 1))

        // Moving outside playfield clears held pad and allows re-entry
        assertNull(tracker.onPointerMove(3L, null))
        assertEquals(setOf(1), tracker.activePadIndices())
        assertEquals(4, tracker.onPointerMove(3L, 4))

        tracker.clear()
        assertEquals(emptySet<Int>(), tracker.activePadIndices())
    }
}
