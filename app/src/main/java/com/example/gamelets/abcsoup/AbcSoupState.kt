package com.example.gamelets.abcsoup

import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

// Pot space: origin at the pot centre, one unit is the pot's half height.
const val SOUP_POT_HALF_WIDTH: Float = 1.8f
const val SOUP_POT_HALF_HEIGHT: Float = 1f
const val SOUP_TILE_RADIUS: Float = 0.17f
const val SOUP_SCOOP_SEC: Float = 0.7f

private const val STEP_SEC = 1f / 120f
private const val SWIRL_SPEED = 0.22f
private const val DRAG = 1.6f
private const val BOUNCE = 0.6f
private const val MAX_SPEED = 2.2f
private const val STIR_RADIUS = 0.55f
private const val STIR_GAIN = 5f
private const val RIPPLE_LIFE_SEC = 0.8f
private const val LADLE_LINGER_SEC = 0.5f

data class SoupTile(val letter: Char, val x: Float, val y: Float, val vx: Float = 0f, val vy: Float = 0f)

/** A letter in flight from the pot to its slot on the discovery strip. */
data class SoupScoop(val letter: Char, val fromX: Float, val fromY: Float, val progress: Float = 0f)

data class SoupRipple(val x: Float, val y: Float, val ageSec: Float = 0f) {
    val progress: Float get() = ageSec / RIPPLE_LIFE_SEC
}

data class AbcSoupState(
    val tiles: List<SoupTile>,
    val seed: Int,
    val discovered: Set<Char> = emptySet(),
    val scoops: List<SoupScoop> = emptyList(),
    val ripples: List<SoupRipple> = emptyList(),
    val elapsedSec: Float = 0f,
    val pendingSec: Float = 0f,
    val ladleX: Float = 0f,
    val ladleY: Float = 0f,
    val ladleSec: Float = 0f,
) {
    val complete: Boolean get() = discovered.size == 26
}

data class SoupScoopResult(val state: AbcSoupState, val scooped: Boolean)

/** Letters shuffled over a sunflower spiral, which starts them evenly spaced. */
fun createAbcSoupState(seed: Int = 1): AbcSoupState {
    val letters = ('A'..'Z').shuffled(Random(seed))
    return AbcSoupState(
        seed = seed,
        tiles = letters.mapIndexed { i, letter ->
            val r = sqrt((i + 0.5f) / letters.size)
            val angle = i * 2.39996f
            SoupTile(
                letter = letter,
                x = r * cos(angle) * (SOUP_POT_HALF_WIDTH - SOUP_TILE_RADIUS),
                y = r * sin(angle) * (SOUP_POT_HALF_HEIGHT - SOUP_TILE_RADIUS),
            )
        },
    )
}

fun resetAbcSoup(state: AbcSoupState): AbcSoupState = createAbcSoupState(state.seed + 1)

/** Advances in fixed 1/120s substeps, carrying the remainder to the next frame. */
fun stepAbcSoup(state: AbcSoupState, dtSec: Float): AbcSoupState {
    if (!dtSec.isFinite() || dtSec <= 0f) return state
    var pending = state.pendingSec + dtSec.coerceAtMost(0.05f)
    var tiles = state.tiles
    while (pending >= STEP_SEC) {
        tiles = substep(tiles)
        pending -= STEP_SEC
    }
    return state.copy(
        tiles = tiles,
        pendingSec = pending,
        elapsedSec = state.elapsedSec + dtSec,
        scoops = state.scoops.map { it.copy(progress = it.progress + dtSec / SOUP_SCOOP_SEC) }
            .filter { it.progress < 1f },
        ripples = state.ripples.map { it.copy(ageSec = it.ageSec + dtSec) }.filter { it.progress < 1f },
        ladleSec = (state.ladleSec - dtSec).coerceAtLeast(0f),
    )
}

private class Body(var x: Float, var y: Float, var vx: Float, var vy: Float)

private fun substep(tiles: List<SoupTile>): List<SoupTile> {
    val bodies = tiles.map { Body(it.x, it.y, it.vx, it.vy) }
    val aspect = SOUP_POT_HALF_WIDTH / SOUP_POT_HALF_HEIGHT

    bodies.forEach {
        // The broth turns as an ellipse matching the pot.
        it.vx += (-it.y * aspect * SWIRL_SPEED - it.vx) * DRAG * STEP_SEC
        it.vy += (it.x / aspect * SWIRL_SPEED - it.vy) * DRAG * STEP_SEC
        val speed = hypot(it.vx, it.vy)
        if (speed > MAX_SPEED) {
            it.vx *= MAX_SPEED / speed
            it.vy *= MAX_SPEED / speed
        }
        it.x += it.vx * STEP_SEC
        it.y += it.vy * STEP_SEC
    }

    val contact = SOUP_TILE_RADIUS * 2f
    for (i in bodies.indices) {
        for (j in i + 1 until bodies.size) {
            val one = bodies[i]
            val two = bodies[j]
            val dx = two.x - one.x
            val dy = two.y - one.y
            val distance = hypot(dx, dy)
            if (distance >= contact) continue
            val nx = if (distance > 0f) dx / distance else 1f
            val ny = if (distance > 0f) dy / distance else 0f
            val push = (contact - distance) / 2f
            one.x -= nx * push
            one.y -= ny * push
            two.x += nx * push
            two.y += ny * push
            val closing = (two.vx - one.vx) * nx + (two.vy - one.vy) * ny
            if (closing < 0f) {
                val impulse = -closing * (1f + BOUNCE) / 2f
                one.vx -= nx * impulse
                one.vy -= ny * impulse
                two.vx += nx * impulse
                two.vy += ny * impulse
            }
        }
    }

    val a = SOUP_POT_HALF_WIDTH - SOUP_TILE_RADIUS
    val b = SOUP_POT_HALF_HEIGHT - SOUP_TILE_RADIUS
    bodies.forEach {
        val q = (it.x / a) * (it.x / a) + (it.y / b) * (it.y / b)
        if (q <= 1f) return@forEach
        it.x /= sqrt(q)
        it.y /= sqrt(q)
        val gx = it.x / (a * a)
        val gy = it.y / (b * b)
        val length = hypot(gx, gy)
        val outward = (it.vx * gx + it.vy * gy) / length
        if (outward > 0f) {
            it.vx -= (1f + BOUNCE) * outward * gx / length
            it.vy -= (1f + BOUNCE) * outward * gy / length
        }
    }

    return tiles.mapIndexed { i, tile ->
        val body = bodies[i]
        tile.copy(x = body.x, y = body.y, vx = body.vx, vy = body.vy)
    }
}

/** A finger drag at (x, y) moving by (dx, dy) shoves nearby letters and leaves a ripple. */
fun stirAbcSoup(state: AbcSoupState, x: Float, y: Float, dx: Float, dy: Float): AbcSoupState =
    state.copy(
        tiles = state.tiles.map {
            val falloff = 1f - hypot(it.x - x, it.y - y) / STIR_RADIUS
            if (falloff <= 0f) it
            else it.copy(vx = it.vx + dx * falloff * STIR_GAIN, vy = it.vy + dy * falloff * STIR_GAIN)
        },
        // One ripple per stretch of stirring, not one per pointer event.
        ripples = if (state.ripples.lastOrNull()?.let { it.ageSec < 0.1f } == true) {
            state.ripples
        } else {
            state.ripples + SoupRipple(x, y)
        },
        ladleX = x,
        ladleY = y,
        ladleSec = LADLE_LINGER_SEC,
    )

fun scoopAbcSoup(state: AbcSoupState, letter: Char): SoupScoopResult {
    val tile = state.tiles.firstOrNull { it.letter == letter } ?: return SoupScoopResult(state, false)
    return SoupScoopResult(
        state.copy(
            tiles = state.tiles - tile,
            discovered = state.discovered + letter,
            scoops = state.scoops + SoupScoop(letter, tile.x, tile.y),
        ),
        scooped = true,
    )
}
