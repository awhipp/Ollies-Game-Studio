package com.example.gamelets.lettertrace

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** A point on the square tracing canvas, both axes in [0,1]. */
data class TracePoint(val x: Float, val y: Float)

private fun p(x: Float, y: Float) = listOf(TracePoint(x, y))

private fun line(x1: Float, y1: Float, x2: Float, y2: Float) = p(x1, y1) + p(x2, y2)

/** Elliptical arc; degrees run clockwise on screen with 0 pointing right. */
private fun arc(cx: Float, cy: Float, rx: Float, ry: Float, start: Float, sweep: Float): List<TracePoint> {
    val steps = (kotlin.math.abs(sweep) / 12f).toInt().coerceAtLeast(2)
    return (0..steps).map {
        val rad = (start + sweep * it / steps) * PI.toFloat() / 180f
        TracePoint(cx + rx * cos(rad), cy + ry * sin(rad))
    }
}

private const val T = 0.12f
private const val M = 0.5f
private const val B = 0.88f

// Lowercase guide lines: ascender, x-height, baseline, descender.
private const val A = 0.12f
private const val X = 0.40f
private const val Y = 0.76f
private const val D = 0.92f

private fun bowl(cx: Float) = arc(cx, 0.58f, 0.2f, 0.18f, 0f, -360f)

private fun arch(left: Float, radius: Float) =
    arc(left + radius, 0.54f, radius, 0.14f, 180f, 180f) + p(left + radius * 2f, Y)

private fun hump() = arc(0.52f, 0.31f, 0.2f, 0.19f, -90f, 180f)

private fun pBowl() = p(0.3f, T) + arc(0.52f, 0.32f, 0.22f, 0.2f, -90f, 180f) + p(0.3f, 0.52f)

private fun oval() = arc(0.5f, M, 0.32f, 0.38f, -90f, -360f)

/** Pen strokes for A–Z and a–z. The bubble letter, checkpoints and start hint all come from these. */
val LetterGlyphs: Map<Char, List<List<TracePoint>>> = mapOf(
    'A' to listOf(p(0.2f, B) + p(0.5f, T) + p(0.8f, B), line(0.32f, 0.62f, 0.68f, 0.62f)),
    'B' to listOf(
        line(0.28f, T, 0.28f, B),
        p(0.28f, T) + hump() + p(0.28f, M),
        p(0.28f, M) + arc(0.54f, 0.69f, 0.2f, 0.19f, -90f, 180f) + p(0.28f, B),
    ),
    'C' to listOf(arc(0.54f, M, 0.32f, 0.38f, -45f, -270f)),
    'D' to listOf(
        line(0.28f, T, 0.28f, B),
        p(0.28f, T) + arc(0.42f, M, 0.34f, 0.38f, -90f, 180f) + p(0.28f, B),
    ),
    'E' to listOf(
        line(0.3f, T, 0.3f, B),
        line(0.3f, T, 0.74f, T),
        line(0.3f, M, 0.66f, M),
        line(0.3f, B, 0.74f, B),
    ),
    'F' to listOf(line(0.3f, T, 0.3f, B), line(0.3f, T, 0.74f, T), line(0.3f, M, 0.66f, M)),
    'G' to listOf(arc(0.52f, M, 0.32f, 0.38f, -45f, -315f) + p(0.56f, M)),
    'H' to listOf(line(0.26f, T, 0.26f, B), line(0.74f, T, 0.74f, B), line(0.26f, M, 0.74f, M)),
    'I' to listOf(line(0.5f, T, 0.5f, B), line(0.32f, T, 0.68f, T), line(0.32f, B, 0.68f, B)),
    'J' to listOf(p(0.66f, T) + arc(0.46f, 0.66f, 0.2f, 0.22f, 0f, 165f)),
    'K' to listOf(line(0.3f, T, 0.3f, B), line(0.74f, T, 0.3f, 0.56f), line(0.45f, 0.44f, 0.76f, B)),
    'L' to listOf(p(0.32f, T) + p(0.32f, B) + p(0.74f, B)),
    'M' to listOf(p(0.18f, B) + p(0.18f, T) + p(0.5f, 0.6f) + p(0.82f, T) + p(0.82f, B)),
    'N' to listOf(p(0.26f, B) + p(0.26f, T) + p(0.74f, B) + p(0.74f, T)),
    'O' to listOf(oval()),
    'P' to listOf(line(0.3f, T, 0.3f, B), pBowl()),
    'Q' to listOf(oval(), line(0.58f, 0.66f, 0.84f, 0.92f)),
    'R' to listOf(line(0.3f, T, 0.3f, B), pBowl(), line(0.46f, 0.52f, 0.76f, B)),
    'S' to listOf(
        arc(0.5f, 0.31f, 0.24f, 0.19f, -30f, -240f) + arc(0.5f, 0.69f, 0.24f, 0.19f, -90f, 240f),
    ),
    'T' to listOf(line(0.22f, T, 0.78f, T), line(0.5f, T, 0.5f, B)),
    'U' to listOf(p(0.26f, T) + arc(M, 0.62f, 0.24f, 0.26f, 180f, -180f) + p(0.74f, T)),
    'V' to listOf(p(0.2f, T) + p(0.5f, B) + p(0.8f, T)),
    'W' to listOf(p(0.12f, T) + p(0.3f, B) + p(0.5f, 0.36f) + p(0.7f, B) + p(0.88f, T)),
    'X' to listOf(line(0.24f, T, 0.76f, B), line(0.76f, T, 0.24f, B)),
    'Y' to listOf(p(0.22f, T) + p(0.5f, M) + p(0.78f, T), line(0.5f, M, 0.5f, B)),
    'Z' to listOf(p(0.24f, T) + p(0.76f, T) + p(0.24f, B) + p(0.76f, B)),
    'a' to listOf(bowl(0.46f), line(0.66f, X, 0.66f, Y)),
    'b' to listOf(line(0.32f, A, 0.32f, Y), arc(0.52f, 0.58f, 0.2f, 0.18f, 180f, 360f)),
    'c' to listOf(arc(0.53f, 0.58f, 0.22f, 0.18f, -45f, -270f)),
    'd' to listOf(bowl(0.46f), line(0.66f, A, 0.66f, Y)),
    'e' to listOf(p(0.3f, 0.58f) + arc(0.5f, 0.58f, 0.2f, 0.18f, 0f, -315f)),
    'f' to listOf(
        arc(0.62f, 0.26f, 0.14f, 0.14f, -30f, -150f) + p(0.48f, Y),
        line(0.34f, 0.44f, 0.66f, 0.44f),
    ),
    'g' to listOf(bowl(0.46f), p(0.66f, X) + arc(0.5f, 0.78f, 0.16f, 0.14f, 0f, 150f)),
    'h' to listOf(line(0.32f, A, 0.32f, Y), p(0.32f, 0.54f) + arch(0.32f, 0.18f)),
    'i' to listOf(line(0.5f, X, 0.5f, Y), line(0.5f, 0.23f, 0.5f, 0.24f)),
    'j' to listOf(
        p(0.58f, X) + arc(0.44f, 0.78f, 0.14f, 0.14f, 0f, 150f),
        line(0.58f, 0.23f, 0.58f, 0.24f),
    ),
    'k' to listOf(line(0.32f, A, 0.32f, Y), line(0.66f, X, 0.32f, 0.62f), line(0.44f, 0.55f, 0.68f, Y)),
    'l' to listOf(line(0.5f, A, 0.5f, Y)),
    'm' to listOf(
        line(0.2f, X, 0.2f, Y),
        p(0.2f, 0.54f) + arch(0.2f, 0.15f),
        p(0.5f, 0.54f) + arch(0.5f, 0.15f),
    ),
    'n' to listOf(line(0.32f, X, 0.32f, Y), p(0.32f, 0.54f) + arch(0.32f, 0.18f)),
    'o' to listOf(arc(0.5f, 0.58f, 0.21f, 0.18f, -90f, -360f)),
    'p' to listOf(line(0.32f, X, 0.32f, D), arc(0.52f, 0.58f, 0.2f, 0.18f, 180f, 360f)),
    'q' to listOf(bowl(0.46f), line(0.66f, X, 0.66f, D)),
    'r' to listOf(line(0.36f, X, 0.36f, Y), arc(0.54f, 0.56f, 0.18f, 0.16f, 180f, 135f)),
    's' to listOf(
        arc(0.5f, 0.49f, 0.17f, 0.09f, -30f, -240f) + arc(0.5f, 0.67f, 0.17f, 0.09f, -90f, 240f),
    ),
    't' to listOf(
        p(0.46f, 0.2f) + arc(0.58f, 0.66f, 0.12f, 0.1f, 180f, -150f),
        line(0.32f, 0.42f, 0.66f, 0.42f),
    ),
    'u' to listOf(
        p(0.32f, X) + arc(0.49f, 0.6f, 0.17f, 0.16f, 180f, -180f) + p(0.66f, X),
        line(0.66f, X, 0.66f, Y),
    ),
    'v' to listOf(p(0.3f, X) + p(0.5f, Y) + p(0.7f, X)),
    'w' to listOf(p(0.18f, X) + p(0.34f, Y) + p(0.5f, 0.48f) + p(0.66f, Y) + p(0.82f, X)),
    'x' to listOf(line(0.32f, X, 0.68f, Y), line(0.68f, X, 0.32f, Y)),
    'y' to listOf(line(0.3f, X, 0.5f, Y), line(0.7f, X, 0.4f, D)),
    'z' to listOf(p(0.32f, X) + p(0.68f, X) + p(0.32f, Y) + p(0.68f, Y)),
)
