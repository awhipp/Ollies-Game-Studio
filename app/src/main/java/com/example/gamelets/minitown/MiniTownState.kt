package com.example.gamelets.minitown

import com.example.audio.SoundEffect
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

const val TRACK_LUT_SAMPLES: Int = 128
const val MAX_PUFFS: Int = 18
private const val BOOST_DECAY_PER_SEC: Float = 0.22f
private const val PUFF_SPAWN_INTERVAL_SEC: Float = 0.16f

enum class VehicleType(
    val id: String,
    val cruiseSpeed: Float,
    val boostImpulse: Float,
    val soundEffect: SoundEffect,
) {
    TRAIN(
        id = "train",
        cruiseSpeed = 0.085f,
        boostImpulse = 0.24f,
        soundEffect = SoundEffect.TRAIN_CHOO,
    ),
    BUS(
        id = "bus",
        cruiseSpeed = 0.095f,
        boostImpulse = 0.26f,
        soundEffect = SoundEffect.BUS_HONK,
    ),
    FIRE_TRUCK(
        id = "fire_truck",
        cruiseSpeed = 0.11f,
        boostImpulse = 0.30f,
        soundEffect = SoundEffect.FIRE_TRUCK_BELL,
    ),
}

enum class SceneryId(
    val id: String,
    val xNorm: Float,
    val yNorm: Float,
) {
    CLOUD("cloud", xNorm = 0.13f, yNorm = 0.15f),
    TREE("tree", xNorm = 0.88f, yNorm = 0.16f),
    BARN_COW("barn_cow", xNorm = 0.32f, yNorm = 0.48f),
    POND_DUCK("pond_duck", xNorm = 0.50f, yNorm = 0.64f),
    CROSSING_GATE("crossing_gate", xNorm = 0.69f, yNorm = 0.48f),
}

data class TrackPose(
    val xNorm: Float,
    val yNorm: Float,
    val tangentAngleRad: Float,
    val facingLeft: Boolean,
)

data class PuffParticle(
    val id: Long,
    val xNorm: Float,
    val yNorm: Float,
    val vx: Float,
    val vy: Float,
    val ageSec: Float,
    val maxAgeSec: Float,
    val isSparkle: Boolean,
)

data class MiniTownState(
    val selectedVehicle: VehicleType = VehicleType.TRAIN,
    val trackProgress: Float = 0.25f,
    val boostVelocity: Float = 0f,
    val isAutoCruising: Boolean = false,
    val crossingGateDown: Boolean = false,
    val vehicleBounceTrigger: Int = 0,
    val sceneryBounces: Map<SceneryId, Int> = emptyMap(),
    val puffs: List<PuffParticle> = emptyList(),
    val nextPuffId: Long = 1L,
    val elapsedSec: Float = 0f,
    val wheelPhaseRad: Float = 0f,
    val puffSpawnCooldownSec: Float = 0f,
    val sirenBurstSec: Float = 0f,
) {
    val currentSpeed: Float
        get() = (if (isAutoCruising) selectedVehicle.cruiseSpeed else 0f) + boostVelocity

    val isMoving: Boolean
        get() = currentSpeed > 0.005f

    val isSirenActive: Boolean
        get() = selectedVehicle == VehicleType.FIRE_TRUCK && (isMoving || sirenBurstSec > 0f)

    fun bounceCount(sceneryId: SceneryId): Int = sceneryBounces[sceneryId] ?: 0
}

private data class TrackSample(
    val arcFrac: Float,
    val xNorm: Float,
    val yNorm: Float,
)

private fun rawLoopPoint(theta: Float): Pair<Float, Float> {
    val cx = 0.50f
    val cy = 0.56f
    val rx = 0.39f
    val ry = 0.32f
    val wave = 1f + 0.04f * sin(2f * theta)
    val x = cx + rx * wave * cos(theta)
    val y = cy + ry * wave * sin(theta)
    return x to y
}

private val TrackLut: List<TrackSample> = run {
    val rawPoints = ArrayList<Pair<Float, Float>>(TRACK_LUT_SAMPLES + 1)
    for (i in 0..TRACK_LUT_SAMPLES) {
        val theta = (2.0 * PI * i / TRACK_LUT_SAMPLES).toFloat()
        rawPoints += rawLoopPoint(theta)
    }
    val cumulative = FloatArray(TRACK_LUT_SAMPLES + 1)
    for (i in 1..TRACK_LUT_SAMPLES) {
        val prev = rawPoints[i - 1]
        val curr = rawPoints[i]
        cumulative[i] = cumulative[i - 1] + hypot(curr.first - prev.first, curr.second - prev.second)
    }
    val totalLength = cumulative.last().coerceAtLeast(1e-4f)
    rawPoints.mapIndexed { idx, pt ->
        TrackSample(
            arcFrac = cumulative[idx] / totalLength,
            xNorm = pt.first,
            yNorm = pt.second,
        )
    }
}

/**
 * Returns evenly spaced points tracing the closed loop for Canvas rendering.
 */
fun buildTrackPolyline(sampleCount: Int = TRACK_LUT_SAMPLES): List<Pair<Float, Float>> =
    (0 until sampleCount).map { idx ->
        val pose = sampleTrackPose(idx.toFloat() / sampleCount.toFloat())
        pose.xNorm to pose.yNorm
    }

/**
 * Wraps any progress value (positive or negative) smoothly into `[0f, 1f)`.
 */
fun normalizeProgress(progress: Float): Float {
    val mod = progress % 1f
    return if (mod < 0f) mod + 1f else mod
}

/**
 * Samples the closed wooden-track loop at constant visual speed using the
 * precomputed arc-length lookup table.
 */
fun sampleTrackPose(progress: Float): TrackPose {
    val u = normalizeProgress(progress)
    val pos = interpolateLut(u)
    val ahead = interpolateLut(normalizeProgress(u + 0.008f))
    val dx = ahead.first - pos.first
    val dy = ahead.second - pos.second
    val angle = atan2(dy, dx)
    return TrackPose(
        xNorm = pos.first,
        yNorm = pos.second,
        tangentAngleRad = angle,
        facingLeft = dx < -0.0005f,
    )
}

private fun interpolateLut(arcFrac: Float): Pair<Float, Float> {
    var i = 0
    while (i < TrackLut.lastIndex - 1 && TrackLut[i + 1].arcFrac < arcFrac) {
        i++
    }
    val a = TrackLut[i]
    val b = TrackLut[i + 1]
    val span = (b.arcFrac - a.arcFrac).coerceAtLeast(1e-5f)
    val t = ((arcFrac - a.arcFrac) / span).coerceIn(0f, 1f)
    return Pair(
        a.xNorm + (b.xNorm - a.xNorm) * t,
        a.yNorm + (b.yNorm - a.yNorm) * t,
    )
}

fun createInitialMiniTownState(): MiniTownState = MiniTownState()

fun selectVehicle(
    state: MiniTownState,
    vehicle: VehicleType,
): MiniTownState = state.copy(
    selectedVehicle = vehicle,
    vehicleBounceTrigger = state.vehicleBounceTrigger + 1,
    sirenBurstSec = if (vehicle == VehicleType.FIRE_TRUCK) 1.0f else 0f,
)

fun triggerGo(state: MiniTownState): MiniTownState {
    val pose = sampleTrackPose(state.trackProgress)
    return state.copy(
        boostVelocity = (state.boostVelocity + state.selectedVehicle.boostImpulse)
            .coerceAtMost(state.selectedVehicle.boostImpulse * 1.45f),
        vehicleBounceTrigger = state.vehicleBounceTrigger + 1,
        sirenBurstSec = if (state.selectedVehicle == VehicleType.FIRE_TRUCK) 1.5f else state.sirenBurstSec,
    ).emitPuffs(pose, count = 3)
}

fun triggerHonk(state: MiniTownState): MiniTownState {
    val pose = sampleTrackPose(state.trackProgress)
    return state.copy(
        vehicleBounceTrigger = state.vehicleBounceTrigger + 1,
        sirenBurstSec = if (state.selectedVehicle == VehicleType.FIRE_TRUCK) 1.5f else state.sirenBurstSec,
    ).emitPuffs(pose, count = 4, forceSparkle = state.selectedVehicle != VehicleType.TRAIN)
}

fun toggleAutoCruise(state: MiniTownState): MiniTownState =
    state.copy(isAutoCruising = !state.isAutoCruising)

/**
 * Triggers a town landmark surprise. Tapping [SceneryId.CROSSING_GATE] toggles
 * the striped gate arm down/up; all landmarks bump their own bounce counter.
 */
fun tapScenery(
    state: MiniTownState,
    sceneryId: SceneryId,
): Pair<MiniTownState, Boolean> {
    val nextGate = if (sceneryId == SceneryId.CROSSING_GATE) {
        !state.crossingGateDown
    } else {
        state.crossingGateDown
    }
    val nextBounces = state.sceneryBounces + (sceneryId to (state.bounceCount(sceneryId) + 1))
    return state.copy(
        crossingGateDown = nextGate,
        sceneryBounces = nextBounces,
    ) to nextGate
}

/**
 * Advances vehicle travel, velocity decay, wheel phase, siren glow, and smoke
 * / sparkle puff particles using clamped frame delta time.
 */
fun advanceMiniTown(
    state: MiniTownState,
    dtSec: Float,
): MiniTownState {
    if (dtSec <= 0f) return state
    val speed = state.currentSpeed
    val nextProgress = normalizeProgress(state.trackProgress + speed * dtSec)
    val nextBoost = (state.boostVelocity - BOOST_DECAY_PER_SEC * dtSec).coerceAtLeast(0f)
    val nextElapsed = state.elapsedSec + dtSec
    val nextWheelPhase = state.wheelPhaseRad + speed * dtSec * 38f
    val nextSirenBurst = (state.sirenBurstSec - dtSec).coerceAtLeast(0f)

    val updatedPuffs = state.puffs.mapNotNull { puff ->
        val nextAge = puff.ageSec + dtSec
        if (nextAge >= puff.maxAgeSec) {
            null
        } else {
            puff.copy(
                xNorm = puff.xNorm + puff.vx * dtSec,
                yNorm = puff.yNorm + puff.vy * dtSec,
                ageSec = nextAge,
            )
        }
    }

    var nextState = state.copy(
        trackProgress = nextProgress,
        boostVelocity = nextBoost,
        elapsedSec = nextElapsed,
        wheelPhaseRad = nextWheelPhase,
        sirenBurstSec = nextSirenBurst,
        puffs = updatedPuffs,
        puffSpawnCooldownSec = (state.puffSpawnCooldownSec - dtSec).coerceAtLeast(0f),
    )

    if (nextState.isMoving && nextState.puffSpawnCooldownSec <= 0f) {
        val pose = sampleTrackPose(nextProgress)
        nextState = nextState
            .emitPuffs(pose, count = 1)
            .copy(puffSpawnCooldownSec = PUFF_SPAWN_INTERVAL_SEC)
    }

    return nextState
}

private fun MiniTownState.emitPuffs(
    pose: TrackPose,
    count: Int,
    forceSparkle: Boolean = false,
): MiniTownState {
    var nextId = nextPuffId
    val newList = ArrayList<PuffParticle>(puffs.size + count)
    newList.addAll(puffs)
    val isSparkleDefault = forceSparkle || selectedVehicle != VehicleType.TRAIN
    for (i in 0 until count) {
        val spreadX = ((nextId % 5) - 2) * 0.008f
        val trailingX = if (pose.facingLeft) 0.028f else -0.028f
        newList += PuffParticle(
            id = nextId,
            xNorm = pose.xNorm + trailingX + spreadX,
            yNorm = pose.yNorm - 0.042f - (i * 0.008f),
            vx = trailingX * 0.65f + spreadX * 1.4f,
            vy = -0.048f - (nextId % 3) * 0.012f,
            ageSec = 0f,
            maxAgeSec = if (isSparkleDefault) 0.72f else 0.92f,
            isSparkle = isSparkleDefault,
        )
        nextId++
    }
    val trimmed = if (newList.size > MAX_PUFFS) {
        newList.subList(newList.size - MAX_PUFFS, newList.size)
    } else {
        newList
    }
    return copy(puffs = trimmed, nextPuffId = nextId)
}
