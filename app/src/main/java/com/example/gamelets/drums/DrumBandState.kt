package com.example.gamelets.drums

import com.example.audio.DrumInstrument

/**
 * Metadata for one oversized drum/percussion pad in the 3x2 landscape drum kit.
 */
data class DrumPadSpec(
    val index: Int,
    val instrument: DrumInstrument,
    val row: Int,
    val col: Int,
)

const val DRUM_GRID_COLS: Int = 3
const val DRUM_GRID_ROWS: Int = 2

val DefaultDrumPads: List<DrumPadSpec> = listOf(
    DrumPadSpec(index = 0, instrument = DrumInstrument.CYMBAL, row = 0, col = 0),
    DrumPadSpec(index = 1, instrument = DrumInstrument.TRIANGLE, row = 0, col = 1),
    DrumPadSpec(index = 2, instrument = DrumInstrument.TAMBOURINE, row = 0, col = 2),
    DrumPadSpec(index = 3, instrument = DrumInstrument.SNARE, row = 1, col = 0),
    DrumPadSpec(index = 4, instrument = DrumInstrument.BOOM_DRUM, row = 1, col = 1),
    DrumPadSpec(index = 5, instrument = DrumInstrument.WOODBLOCK, row = 1, col = 2),
)

/**
 * Maps a touch point inside the drum playfield to its contiguous 3x2 pad index
 * so toddler palms and multi-finger rolls never miss between pads.
 */
fun resolveDrumPadIndex(
    xPx: Float,
    yPx: Float,
    widthPx: Float,
    heightPx: Float,
    cols: Int = DRUM_GRID_COLS,
    rows: Int = DRUM_GRID_ROWS,
): Int? {
    if (!xPx.isFinite() || !yPx.isFinite() || !widthPx.isFinite() || !heightPx.isFinite()) return null
    if (widthPx <= 0f || heightPx <= 0f || cols <= 0 || rows <= 0) return null
    if (xPx < 0f || xPx >= widthPx || yPx < 0f || yPx >= heightPx) return null
    val col = ((xPx / widthPx) * cols).toInt().coerceIn(0, cols - 1)
    val row = ((yPx / heightPx) * rows).toInt().coerceIn(0, rows - 1)
    return row * cols + col
}

/**
 * Tracks active touch pointers independently for simultaneous multi-touch drumming
 * and slide-across drum rolls without re-triggering the same held pad.
 */
class DrumTouchTracker {
    private val activePadByPointer = mutableMapOf<Long, Int?>()

    fun onPointerMove(pointerId: Long, padIndex: Int?): Int? {
        val hadPointer = activePadByPointer.containsKey(pointerId)
        val previousPad = activePadByPointer[pointerId]
        activePadByPointer[pointerId] = padIndex
        if (padIndex == null) return null
        return if (!hadPointer || previousPad != padIndex) padIndex else null
    }

    fun onPointerUp(pointerId: Long) {
        activePadByPointer.remove(pointerId)
    }

    fun activePadIndices(): Set<Int> =
        activePadByPointer.values.filterNotNull().toSet()

    fun clear() {
        activePadByPointer.clear()
    }
}
