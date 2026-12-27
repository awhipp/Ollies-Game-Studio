package com.example.gamelets.fireflies

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

const val MAX_FREE_FIREFLIES: Int = 10
const val MAX_LANTERN_GLOW_DOTS: Int = 14
const val FIREFLY_SPAWN_INTERVAL_SEC: Float = 0.85f
const val FIREFLY_HIT_RADIUS_MULTIPLIER: Float = 1.45f
const val LANTERN_TARGET_X_NORM: Float = 0.87f
const val LANTERN_TARGET_Y_NORM: Float = 0.50f

enum class FireflyPalette {
    AMBER,
    AQUA,
    CORAL,
    LIME,
}

enum class MeadowSceneryId(val id: String) {
    MOON("moon"),
    OWL("owl"),
    REEDS("reeds"),
}

data class FireflyEntity(
    val id: Long,
    val baseX: Float,
    val baseY: Float,
    val radiusFrac: Float,
    val driftSpeedX: Float,
    val driftSpeedY: Float,
    val swayAmp: Float,
    val swayFreqRad: Float,
    val swayPhase: Float,
    val palette: FireflyPalette,
    val ageSec: Float = 0f,
    val glowPhase: Float = 0f,
) {
    fun displayX(): Float =
        (baseX + sin(ageSec * swayFreqRad + swayPhase) * swayAmp)
            .coerceIn(0.08f, 0.74f)

    fun displayY(): Float =
        (baseY + cos(ageSec * swayFreqRad * 0.7f + swayPhase) * swayAmp * 0.6f)
            .coerceIn(0.18f, 0.78f)

    fun centerXPx(widthPx: Float): Float = displayX() * widthPx
    fun centerYPx(heightPx: Float): Float = displayY() * heightPx
    fun radiusPx(widthPx: Float, heightPx: Float): Float =
        radiusFrac * min(widthPx, heightPx)
}

data class CaughtFireflyFlight(
    val id: Long,
    val startXNorm: Float,
    val startYNorm: Float,
    val progress: Float,
    val palette: FireflyPalette,
) {
    fun currentXNorm(): Float {
        val eased = 1f - (1f - progress) * (1f - progress)
        return startXNorm + (LANTERN_TARGET_X_NORM - startXNorm) * eased
    }

    fun currentYNorm(): Float {
        val eased = 1f - (1f - progress) * (1f - progress)
        val arcLift = sin(progress * PI.toFloat()) * 0.11f
        return (startYNorm + (LANTERN_TARGET_Y_NORM - startYNorm) * eased) - arcLift
    }
}

data class ReleaseSwirlParticle(
    val id: Long,
    val startXNorm: Float,
    val startYNorm: Float,
    val targetXNorm: Float,
    val targetYNorm: Float,
    val swirlSign: Float,
    val progress: Float,
    val palette: FireflyPalette,
) {
    fun currentXNorm(): Float {
        val t = progress.coerceIn(0f, 1f)
        val eased = 1f - (1f - t) * (1f - t)
        val swirl = sin(t * PI.toFloat() * 2f) * 0.045f * swirlSign * (1f - t)
        return (startXNorm + (targetXNorm - startXNorm) * eased + swirl).coerceIn(0.05f, 0.95f)
    }

    fun currentYNorm(): Float {
        val t = progress.coerceIn(0f, 1f)
        val eased = 1f - (1f - t) * (1f - t)
        val arc = sin(t * PI.toFloat()) * 0.12f
        return (startYNorm + (targetYNorm - startYNorm) * eased - arc).coerceIn(0.08f, 0.90f)
    }
}

data class FireflyLanternState(
    val fireflies: List<FireflyEntity> = emptyList(),
    val flyingToLantern: List<CaughtFireflyFlight> = emptyList(),
    val releaseSwirls: List<ReleaseSwirlParticle> = emptyList(),
    val lanternDots: List<FireflyPalette> = emptyList(),
    val caughtCount: Int = 0,
    val lanternBounceTrigger: Int = 0,
    val sceneryBounces: Map<MeadowSceneryId, Int> = emptyMap(),
    val nextId: Long = 1L,
    val spawnAccumSec: Float = 0f,
    val elapsedSec: Float = 0f,
) {
    fun sceneryBounceCount(id: MeadowSceneryId): Int = sceneryBounces[id] ?: 0
}

data class FireflyTapResult(
    val nextState: FireflyLanternState,
    val hit: Boolean,
    val hitXPx: Float = 0f,
    val hitYPx: Float = 0f,
    val hitPalette: FireflyPalette? = null,
    val spokenCount: Int? = null,
    val noteIndex: Int = 0,
)

data class LanternReleaseResult(
    val nextState: FireflyLanternState,
    val releasedCount: Int,
)

/**
 * Creates a calm twilight opening scene with 7 slow-drifting glowing fireflies
 * evenly spread across the meadow clear of the right-side glass lantern.
 */
fun createInitialFireflyState(
    random: Random = Random.Default,
): FireflyLanternState {
    val startPositions = listOf(
        0.16f to 0.34f,
        0.31f to 0.56f,
        0.44f to 0.27f,
        0.55f to 0.62f,
        0.66f to 0.37f,
        0.25f to 0.72f,
        0.48f to 0.45f,
    )
    var nextId = 1L
    val palettes = FireflyPalette.entries
    val initial = startPositions.mapIndexed { idx, (x, y) ->
        spawnFirefly(
            id = nextId++,
            x = x,
            y = y,
            palette = palettes[idx % palettes.size],
            random = random,
        )
    }
    return FireflyLanternState(
        fireflies = initial,
        nextId = nextId,
    )
}

private fun spawnFirefly(
    id: Long,
    x: Float,
    y: Float,
    palette: FireflyPalette,
    random: Random,
): FireflyEntity = FireflyEntity(
    id = id,
    baseX = x.coerceIn(0.10f, 0.72f),
    baseY = y.coerceIn(0.20f, 0.76f),
    radiusFrac = 0.068f + random.nextFloat() * 0.016f,
    driftSpeedX = (random.nextFloat() - 0.5f) * 0.042f,
    driftSpeedY = (random.nextFloat() - 0.5f) * 0.032f,
    swayAmp = 0.025f + random.nextFloat() * 0.022f,
    swayFreqRad = 0.85f + random.nextFloat() * 0.55f,
    swayPhase = random.nextFloat() * (2f * PI.toFloat()),
    palette = palette,
    glowPhase = random.nextFloat() * (2f * PI.toFloat()),
)

fun tickFireflyState(
    state: FireflyLanternState,
    dtSec: Float,
    random: Random = Random.Default,
): FireflyLanternState {
    val safeDt = dtSec.coerceIn(0f, 0.05f)
    if (safeDt <= 0f) return state

    val nextFireflies = state.fireflies.map { f ->
        var bx = f.baseX + f.driftSpeedX * safeDt
        var by = f.baseY + f.driftSpeedY * safeDt
        var vx = f.driftSpeedX
        var vy = f.driftSpeedY
        if (bx < 0.10f) {
            bx = 0.10f
            vx = kotlin.math.abs(vx)
        } else if (bx > 0.72f) {
            bx = 0.72f
            vx = -kotlin.math.abs(vx)
        }
        if (by < 0.20f) {
            by = 0.20f
            vy = kotlin.math.abs(vy)
        } else if (by > 0.76f) {
            by = 0.76f
            vy = -kotlin.math.abs(vy)
        }
        f.copy(
            baseX = bx,
            baseY = by,
            driftSpeedX = vx,
            driftSpeedY = vy,
            ageSec = f.ageSec + safeDt,
        )
    }

    val arriving = mutableListOf<FireflyPalette>()
    val remainingFlights = mutableListOf<CaughtFireflyFlight>()
    for (flight in state.flyingToLantern) {
        val nextProgress = flight.progress + safeDt * 1.9f
        if (nextProgress >= 1f) {
            arriving += flight.palette
        } else {
            remainingFlights += flight.copy(progress = nextProgress)
        }
    }

    val nextSwirls = state.releaseSwirls.mapNotNull { swirl ->
        val nextProgress = swirl.progress + safeDt * 0.95f
        if (nextProgress >= 1f) null else swirl.copy(progress = nextProgress)
    }

    var nextLanternDots = state.lanternDots
    var bounceTrigger = state.lanternBounceTrigger
    if (arriving.isNotEmpty()) {
        nextLanternDots = (nextLanternDots + arriving).takeLast(MAX_LANTERN_GLOW_DOTS)
        bounceTrigger += 1
    }

    var spawnAccum = state.spawnAccumSec + safeDt
    var nextId = state.nextId
    val spawned = mutableListOf<FireflyEntity>()
    val currentCount = nextFireflies.size
    if (currentCount < MAX_FREE_FIREFLIES && spawnAccum >= FIREFLY_SPAWN_INTERVAL_SEC) {
        spawnAccum -= FIREFLY_SPAWN_INTERVAL_SEC
        val palettes = FireflyPalette.entries
        val palette = palettes[random.nextInt(palettes.size)]
        spawned += spawnFirefly(
            id = nextId++,
            x = 0.12f + random.nextFloat() * 0.58f,
            y = 0.22f + random.nextFloat() * 0.52f,
            palette = palette,
            random = random,
        )
    }

    return state.copy(
        fireflies = nextFireflies + spawned,
        flyingToLantern = remainingFlights,
        releaseSwirls = nextSwirls,
        lanternDots = nextLanternDots,
        lanternBounceTrigger = bounceTrigger,
        nextId = nextId,
        spawnAccumSec = spawnAccum.coerceAtMost(FIREFLY_SPAWN_INTERVAL_SEC),
        elapsedSec = state.elapsedSec + safeDt,
    )
}

fun tapFireflyAt(
    state: FireflyLanternState,
    xPx: Float,
    yPx: Float,
    widthPx: Float,
    heightPx: Float,
): FireflyTapResult {
    if (widthPx <= 0f || heightPx <= 0f) {
        return FireflyTapResult(nextState = state, hit = false)
    }
    var bestIndex = -1
    var bestDist = Float.MAX_VALUE
    state.fireflies.forEachIndexed { idx, f ->
        val fx = f.centerXPx(widthPx)
        val fy = f.centerYPx(heightPx)
        val hitRadius = f.radiusPx(widthPx, heightPx) * FIREFLY_HIT_RADIUS_MULTIPLIER
        val dist = hypot(xPx - fx, yPx - fy)
        if (dist <= hitRadius && dist < bestDist) {
            bestDist = dist
            bestIndex = idx
        }
    }
    if (bestIndex < 0) {
        return FireflyTapResult(nextState = state, hit = false)
    }

    val caught = state.fireflies[bestIndex]
    val nextCount = state.caughtCount + 1
    val remaining = state.fireflies.toMutableList().apply { removeAt(bestIndex) }
    val flight = CaughtFireflyFlight(
        id = state.nextId,
        startXNorm = caught.displayX(),
        startYNorm = caught.displayY(),
        progress = 0f,
        palette = caught.palette,
    )
    return FireflyTapResult(
        nextState = state.copy(
            fireflies = remaining,
            flyingToLantern = state.flyingToLantern + flight,
            caughtCount = nextCount,
            nextId = state.nextId + 1L,
        ),
        hit = true,
        hitXPx = caught.centerXPx(widthPx),
        hitYPx = caught.centerYPx(heightPx),
        hitPalette = caught.palette,
        spokenCount = nextCount,
        noteIndex = (nextCount - 1) % 10,
    )
}

/**
 * Gently releases all glowing dots from the lantern back out across the meadow
 * in slow swirling ribbons while keeping the endless [caughtCount] intact.
 */
fun tapLantern(
    state: FireflyLanternState,
    random: Random = Random.Default,
): LanternReleaseResult {
    val palettesToRelease = state.lanternDots.ifEmpty {
        return LanternReleaseResult(
            nextState = state.copy(lanternBounceTrigger = state.lanternBounceTrigger + 1),
            releasedCount = 0,
        )
    }
    var nextId = state.nextId
    val swirls = palettesToRelease.mapIndexed { idx, palette ->
        ReleaseSwirlParticle(
            id = nextId++,
            startXNorm = LANTERN_TARGET_X_NORM,
            startYNorm = LANTERN_TARGET_Y_NORM,
            targetXNorm = 0.14f + random.nextFloat() * 0.56f,
            targetYNorm = 0.22f + random.nextFloat() * 0.50f,
            swirlSign = if (idx % 2 == 0) 1f else -1f,
            progress = 0f,
            palette = palette,
        )
    }
    val room = (MAX_FREE_FIREFLIES - state.fireflies.size).coerceAtLeast(0)
    val revived = swirls.take(room).map { swirl ->
        spawnFirefly(
            id = nextId++,
            x = swirl.targetXNorm,
            y = swirl.targetYNorm,
            palette = swirl.palette,
            random = random,
        )
    }
    return LanternReleaseResult(
        nextState = state.copy(
            fireflies = state.fireflies + revived,
            releaseSwirls = state.releaseSwirls + swirls,
            lanternDots = emptyList(),
            lanternBounceTrigger = state.lanternBounceTrigger + 1,
            nextId = nextId,
        ),
        releasedCount = palettesToRelease.size,
    )
}

fun tapMeadowScenery(
    state: FireflyLanternState,
    sceneryId: MeadowSceneryId,
): FireflyLanternState {
    val nextCount = state.sceneryBounceCount(sceneryId) + 1
    return state.copy(
        sceneryBounces = state.sceneryBounces + (sceneryId to nextCount),
    )
}
