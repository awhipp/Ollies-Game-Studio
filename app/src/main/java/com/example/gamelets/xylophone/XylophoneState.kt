package com.example.gamelets.xylophone

/**
 * Metadata describing one vertical bar of the C-major pentatonic xylophone.
 */
data class XylophoneBarSpec(
    val noteIndex: Int,
    val noteLabel: String,
    val heightFraction: Float,
)

/**
 * 8-note C-major pentatonic scale matching [com.example.audio.PlayfulSoundSynth]:
 * C5, D5, E5, G5, A5, C6, D6, E6. Bar heights taper smoothly left-to-right.
 */
val DefaultXylophoneBars: List<XylophoneBarSpec> = listOf(
    XylophoneBarSpec(noteIndex = 0, noteLabel = "C", heightFraction = 1.00f),
    XylophoneBarSpec(noteIndex = 1, noteLabel = "D", heightFraction = 0.94f),
    XylophoneBarSpec(noteIndex = 2, noteLabel = "E", heightFraction = 0.88f),
    XylophoneBarSpec(noteIndex = 3, noteLabel = "G", heightFraction = 0.82f),
    XylophoneBarSpec(noteIndex = 4, noteLabel = "A", heightFraction = 0.76f),
    XylophoneBarSpec(noteIndex = 5, noteLabel = "C", heightFraction = 0.70f),
    XylophoneBarSpec(noteIndex = 6, noteLabel = "D", heightFraction = 0.64f),
    XylophoneBarSpec(noteIndex = 7, noteLabel = "E", heightFraction = 0.58f),
)

/**
 * Maps a touch point inside the xylophone playfield to its bar index using
 * contiguous horizontal zones so glissando slides never skip between bars.
 * Returns null if the point is outside the playfield or dimensions are invalid.
 */
fun resolveXylophoneBarIndex(
    xPx: Float,
    yPx: Float,
    widthPx: Float,
    heightPx: Float,
    barCount: Int = DefaultXylophoneBars.size,
): Int? {
    if (widthPx <= 0f || heightPx <= 0f || barCount <= 0) return null
    if (xPx < 0f || xPx >= widthPx || yPx < 0f || yPx >= heightPx) return null
    return ((xPx / widthPx) * barCount).toInt().coerceIn(0, barCount - 1)
}

/**
 * Tracks active touch pointers independently for multi-touch taps and
 * glissando deduplication (each bar plays once on entry until left or lifted).
 */
class XylophoneTouchTracker {
    private val activeBarByPointer = mutableMapOf<Long, Int?>()

    /**
     * Records a pressed pointer position at [barIndex].
     * Returns the bar index to strike if this pointer just pressed or slid
     * onto a different bar; otherwise returns null.
     */
    fun onPointerMove(pointerId: Long, barIndex: Int?): Int? {
        val hadPointer = activeBarByPointer.containsKey(pointerId)
        val previousBar = activeBarByPointer[pointerId]
        activeBarByPointer[pointerId] = barIndex
        if (barIndex == null) return null
        return if (!hadPointer || previousBar != barIndex) barIndex else null
    }

    /**
     * Clears tracking when a pointer lifts or cancels so re-tapping the same
     * bar immediately plays again.
     */
    fun onPointerUp(pointerId: Long) {
        activeBarByPointer.remove(pointerId)
    }

    /**
     * Returns all bar indices currently held down by at least one pointer.
     */
    fun activeBarIndices(): Set<Int> =
        activeBarByPointer.values.filterNotNull().toSet()

    fun clear() {
        activeBarByPointer.clear()
    }
}
