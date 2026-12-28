package com.example.gamelets.lettertrace

import kotlin.math.ceil
import kotlin.math.hypot

/** Share of checkpoints that completes a letter; each pen stroke also needs half of its own. */
const val TRACE_COMPLETION_THRESHOLD: Float = 0.8f
private const val STROKE_MIN_COVERAGE = 0.5f
private const val CHECKPOINT_SPACING = 0.045f
private const val CHECKPOINT_RADIUS = 0.07f

enum class TraceColor(val id: String) {
    RAINBOW("rainbow"),
    RED("red"),
    ORANGE("orange"),
    YELLOW("yellow"),
    GREEN("green"),
    BLUE("blue"),
    PURPLE("purple"),
    PINK("pink"),
}

data class TraceStroke(val points: List<TracePoint>, val color: TraceColor)

data class LetterTraceState(
    val letter: Char = 'A',
    val lowercase: Boolean = false,
    val color: TraceColor = TraceColor.RAINBOW,
    val strokes: List<TraceStroke> = emptyList(),
    val celebrated: Boolean = false,
) {
    val glyph: Char get() = if (lowercase) letter.lowercaseChar() else letter
}

data class TraceResult(val state: LetterTraceState, val justCompleted: Boolean)

/** Evenly spaced points along one pen stroke, endpoints included. */
private fun checkpoints(path: List<TracePoint>): List<TracePoint> =
    listOf(path.first()) + path.zipWithNext().flatMap { (a, b) ->
        val steps = ceil(hypot(b.x - a.x, b.y - a.y) / CHECKPOINT_SPACING).toInt().coerceAtLeast(1)
        (1..steps).map { TracePoint(a.x + (b.x - a.x) * it / steps, a.y + (b.y - a.y) * it / steps) }
    }

private fun distanceToSegment(p: TracePoint, a: TracePoint, b: TracePoint): Float {
    val dx = b.x - a.x
    val dy = b.y - a.y
    val lengthSq = dx * dx + dy * dy
    val t = if (lengthSq == 0f) 0f else (((p.x - a.x) * dx + (p.y - a.y) * dy) / lengthSq).coerceIn(0f, 1f)
    return hypot(p.x - a.x - dx * t, p.y - a.y - dy * t)
}

private fun isCovered(point: TracePoint, strokes: List<TraceStroke>): Boolean =
    strokes.any { stroke ->
        val pts = stroke.points
        if (pts.size == 1) {
            distanceToSegment(point, pts[0], pts[0]) <= CHECKPOINT_RADIUS
        } else {
            (1 until pts.size).any { distanceToSegment(point, pts[it - 1], pts[it]) <= CHECKPOINT_RADIUS }
        }
    }

/** Covered fraction of each pen stroke of [glyph]. */
fun strokeCoverage(glyph: Char, strokes: List<TraceStroke>): List<Float> =
    LetterGlyphs.getValue(glyph).map { path ->
        val points = checkpoints(path)
        points.count { isCovered(it, strokes) }.toFloat() / points.size
    }

private fun isComplete(glyph: Char, strokes: List<TraceStroke>): Boolean {
    var covered = 0
    var total = 0
    LetterGlyphs.getValue(glyph).forEach { path ->
        val points = checkpoints(path)
        val hits = points.count { isCovered(it, strokes) }
        if (hits < points.size * STROKE_MIN_COVERAGE) return false
        covered += hits
        total += points.size
    }
    return covered >= total * TRACE_COMPLETION_THRESHOLD
}

/** Commits a finished finger stroke. Completion is reported once until the letter is reset. */
fun addTraceStroke(state: LetterTraceState, stroke: TraceStroke): TraceResult {
    if (stroke.points.isEmpty()) return TraceResult(state, false)
    val strokes = state.strokes + stroke
    val completed = !state.celebrated && isComplete(state.glyph, strokes)
    return TraceResult(state.copy(strokes = strokes, celebrated = state.celebrated || completed), completed)
}

fun undoTrace(state: LetterTraceState): LetterTraceState =
    state.copy(strokes = state.strokes.dropLast(1))

fun clearTrace(state: LetterTraceState): LetterTraceState =
    state.copy(strokes = emptyList(), celebrated = false)

fun selectTraceLetter(state: LetterTraceState, letter: Char): LetterTraceState =
    clearTrace(state.copy(letter = letter.uppercaseChar()))

fun stepTraceLetter(state: LetterTraceState, delta: Int): LetterTraceState =
    selectTraceLetter(state, 'A' + Math.floorMod(state.letter - 'A' + delta, 26))

fun toggleTraceCase(state: LetterTraceState): LetterTraceState =
    clearTrace(state.copy(lowercase = !state.lowercase))
