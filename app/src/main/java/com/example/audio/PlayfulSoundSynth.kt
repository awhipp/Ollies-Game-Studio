package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Collections
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

internal interface StaticTrackHandle {
    val state: Int
    val playState: Int
    fun write(samples: ShortArray, offset: Int, size: Int): Int
    fun reloadStaticData(): Int
    fun play()
    fun stop()
    fun release()
}

private class AndroidStaticTrackHandle(
    private val track: AudioTrack,
) : StaticTrackHandle {
    override val state: Int
        get() = track.state
    override val playState: Int
        get() = track.playState

    override fun write(samples: ShortArray, offset: Int, size: Int): Int =
        track.write(samples, offset, size)

    override fun reloadStaticData(): Int = track.reloadStaticData()

    override fun play() = track.play()

    override fun stop() = track.stop()

    override fun release() = track.release()
}

enum class SoundEffect {
    POP,
    SPARKLE,
    LOCK,
    UNLOCK,
    CLEAR_PAGE,
    UNDO,
    BLOCK_DROP,
    TOWER_CRASH,
    BOING,
    WATER_SPRINKLE,
    TRAIN_CHOO,
    BUS_HONK,
    FIRE_TRUCK_BELL,
    CROSSING_DING,
    CHOMP,
    SWITCH_CLICK,
    DOORBELL_CHIME,
    GEAR_CLICK,
    ZIPPER_ZIP,
    LATCH_SNAP,
}

enum class DrumInstrument(val id: String) {
    BOOM_DRUM("boom_drum"),
    SNARE("snare"),
    CYMBAL("cymbal"),
    WOODBLOCK("woodblock"),
    TAMBOURINE("tambourine"),
    TRIANGLE("triangle"),
}

/**
 * Generates warm, toddler-friendly marimba, percussion, and playful chime effects
 * in memory using PCM synthesis. Works 100% offline with zero external audio assets.
 *
 * Keeps worst-case live AudioTrack count <= 28 (10 pentatonic notes + 6 dedicated
 * drum voices + LRU-capped 8 cached SFX slots + up to 4 one-shot tracks) so rapid
 * multi-touch drumming and xylophone glissandos stay stutter-free without exhausting
 * AudioFlinger mixer slots.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PlayfulSoundSynth internal constructor(
    private val staticTrackFactory: (ShortArray) -> StaticTrackHandle?,
    noteDispatcher: CoroutineDispatcher,
    drumDispatcher: CoroutineDispatcher,
    effectDispatcher: CoroutineDispatcher,
) {
    constructor() : this(
        staticTrackFactory = { samples -> createAndroidStaticTrack(samples)?.let(::AndroidStaticTrackHandle) },
        noteDispatcher = Dispatchers.IO.limitedParallelism(2),
        drumDispatcher = Dispatchers.IO.limitedParallelism(MAX_CONCURRENT_DRUMS),
        effectDispatcher = Dispatchers.IO.limitedParallelism(MAX_CONCURRENT_EFFECTS),
    )

    private val noteScope = CoroutineScope(SupervisorJob() + noteDispatcher)
    private val drumScope = CoroutineScope(SupervisorJob() + drumDispatcher)
    private val effectScope = CoroutineScope(SupervisorJob() + effectDispatcher)

    // C-major pentatonic scale (C5, D5, E5, G5, A5, C6, D6, E6, G6, A6)
    private val pentatonicHz = doubleArrayOf(
        523.25,
        587.33,
        659.25,
        783.99,
        880.00,
        1046.50,
        1174.66,
        1318.51,
        1567.98,
        1760.00,
    )

    private val cachedEffects: Set<SoundEffect> = setOf(
        SoundEffect.POP,
        SoundEffect.BLOCK_DROP,
        SoundEffect.UNDO,
        SoundEffect.SPARKLE,
        SoundEffect.BOING,
        SoundEffect.WATER_SPRINKLE,
        SoundEffect.TRAIN_CHOO,
        SoundEffect.BUS_HONK,
        SoundEffect.FIRE_TRUCK_BELL,
        SoundEffect.CROSSING_DING,
        SoundEffect.CHOMP,
        SoundEffect.SWITCH_CLICK,
        SoundEffect.DOORBELL_CHIME,
        SoundEffect.GEAR_CLICK,
        SoundEffect.ZIPPER_ZIP,
        SoundEffect.LATCH_SNAP,
    )
    private val effectBuffers: Map<SoundEffect, ShortArray> = SoundEffect.entries.associateWith { effect ->
        synthesizeEffectPcm(effect)
    }
    // Single lock guards lookup, allocation-on-miss, play/reload, and LRU eviction so eviction is race-free and deadlock-free.
    private val cachedEffectCacheLock = Any()
    private val cachedEffectTracks: LinkedHashMap<SoundEffect, StaticTrackHandle> =
        LinkedHashMap(16, 0.75f, true)

    private val drumBuffers: Array<ShortArray> = Array(DrumInstrument.entries.size) { index ->
        synthesizeDrumPcm(DrumInstrument.entries[index], SAMPLE_RATE)
    }
    // Fixed-size array indexed by ordinal is safe under per-slot locks (unlike LinkedHashMap).
    private val drumTracks: Array<StaticTrackHandle?> = arrayOfNulls(DrumInstrument.entries.size)
    private val drumLocks: Array<Any> = Array(DrumInstrument.entries.size) { Any() }

    private val noteBuffers: Array<ShortArray> = Array(pentatonicHz.size) { index ->
        synthesizeMarimba(freq = pentatonicHz[index], durationMs = NOTE_DURATION_MS, volume = 0.44)
    }
    private val noteTracks: Array<StaticTrackHandle?> = arrayOfNulls(pentatonicHz.size)
    private val noteLocks: Array<Any> = Array(pentatonicHz.size) { Any() }
    private val activeEffectTracks: MutableSet<StaticTrackHandle> =
        Collections.synchronizedSet(mutableSetOf())

    @Volatile
    private var released = false

    fun playMarimbaNote(noteIndex: Int) {
        if (released) return
        val slot = Math.floorMod(noteIndex, pentatonicHz.size)
        noteScope.launch {
            playCachedNote(slot)
        }
    }

    fun playDrum(instrument: DrumInstrument) {
        if (released) return
        val slot = instrument.ordinal
        val pcm = drumBuffers[slot]
        drumScope.launch {
            playCachedDrum(slot, pcm)
        }
    }

    fun playEffect(effect: SoundEffect) {
        if (released) return
        val pcm = effectBuffers[effect] ?: return
        if (effect in cachedEffects) {
            effectScope.launch {
                playCachedEffect(effect, pcm)
            }
        } else {
            effectScope.launch {
                if (released) return@launch
                playOneShotPcm(pcm)
            }
        }
    }

    private fun synthesizeEffectPcm(effect: SoundEffect): ShortArray = when (effect) {
        SoundEffect.POP -> synthesizePitchGlide(
            startHz = 360.0,
            endHz = 690.0,
            durationMs = 85,
            volume = 0.36,
        )
        SoundEffect.SPARKLE -> synthesizeSequence(
            notes = listOf(783.99 to 70, 1046.50 to 95),
            volume = 0.35,
        )
        SoundEffect.LOCK -> synthesizeSequence(
            notes = listOf(523.25 to 70, 392.00 to 100),
            volume = 0.36,
        )
        SoundEffect.UNLOCK -> synthesizeSequence(
            notes = listOf(523.25 to 75, 659.25 to 75, 783.99 to 130),
            volume = 0.40,
        )
        SoundEffect.CLEAR_PAGE -> synthesizePitchGlide(
            startHz = 720.0,
            endHz = 320.0,
            durationMs = 160,
            volume = 0.34,
        )
        SoundEffect.UNDO -> synthesizePitchGlide(
            startHz = 540.0,
            endHz = 410.0,
            durationMs = 95,
            volume = 0.32,
        )
        SoundEffect.BLOCK_DROP -> synthesizePitchGlide(
            startHz = 220.0,
            endHz = 110.0,
            durationMs = 65,
            volume = 0.38,
        )
        SoundEffect.TOWER_CRASH -> synthesizeSequence(
            notes = listOf(
                523.25 to 55,
                392.00 to 55,
                329.63 to 60,
                261.63 to 70,
                196.00 to 95,
            ),
            volume = 0.38,
        )
        SoundEffect.BOING -> synthesizeBoing(
            durationMs = 320,
            volume = 0.36,
        )
        SoundEffect.WATER_SPRINKLE -> synthesizeWaterSprinkle(
            volume = 0.32,
        )
        SoundEffect.TRAIN_CHOO,
        SoundEffect.BUS_HONK,
        SoundEffect.FIRE_TRUCK_BELL,
        SoundEffect.CROSSING_DING -> synthesizeVehicleSfxPcm(effect, SAMPLE_RATE)
        SoundEffect.CHOMP -> synthesizeChompPcm(SAMPLE_RATE)
        SoundEffect.SWITCH_CLICK,
        SoundEffect.DOORBELL_CHIME,
        SoundEffect.GEAR_CLICK,
        SoundEffect.ZIPPER_ZIP,
        SoundEffect.LATCH_SNAP -> synthesizeBusyBoardSfxPcm(effect, SAMPLE_RATE)
    }

    fun release() {
        released = true
        noteScope.cancel()
        drumScope.cancel()
        effectScope.cancel()
        for (slot in noteTracks.indices) {
            synchronized(noteLocks[slot]) {
                val track = noteTracks[slot]
                noteTracks[slot] = null
                safeStopAndRelease(track)
            }
        }
        for (slot in drumTracks.indices) {
            synchronized(drumLocks[slot]) {
                val track = drumTracks[slot]
                drumTracks[slot] = null
                safeStopAndRelease(track)
            }
        }
        val evictedEffects = synchronized(cachedEffectCacheLock) {
            cachedEffectTracks.values.toList().also { cachedEffectTracks.clear() }
        }
        evictedEffects.forEach { safeStopAndRelease(it) }
        val toRelease = synchronized(activeEffectTracks) {
            activeEffectTracks.toList().also { activeEffectTracks.clear() }
        }
        toRelease.forEach { safeStopAndRelease(it) }
    }

    private fun createInitializedStaticTrack(samples: ShortArray): StaticTrackHandle? {
        val track = staticTrackFactory(samples) ?: return null
        return try {
            // Fresh MODE_STATIC tracks start in STATE_NO_STATIC_DATA until write() finishes.
            if (track.state == AudioTrack.STATE_UNINITIALIZED) {
                safeStopAndRelease(track)
                return null
            }
            val written = track.write(samples, 0, samples.size)
            if (written <= 0 || track.state != AudioTrack.STATE_INITIALIZED) {
                safeStopAndRelease(track)
                null
            } else {
                track
            }
        } catch (_: Throwable) {
            safeStopAndRelease(track)
            null
        }
    }

    private fun playCachedDrum(slot: Int, samples: ShortArray) {
        synchronized(drumLocks[slot]) {
            if (released) return
            try {
                val existing = drumTracks[slot]
                val track = if (existing != null && existing.state == AudioTrack.STATE_INITIALIZED) {
                    if (existing.playState == AudioTrack.PLAYSTATE_PLAYING) {
                        existing.stop()
                    }
                    if (existing.reloadStaticData() == AudioTrack.SUCCESS) {
                        existing
                    } else {
                        safeStopAndRelease(existing)
                        createInitializedStaticTrack(samples).also {
                            drumTracks[slot] = it
                        }
                    }
                } else {
                    safeStopAndRelease(existing)
                    createInitializedStaticTrack(samples).also {
                        drumTracks[slot] = it
                    }
                }
                if (!released) {
                    track?.play()
                }
            } catch (_: Throwable) {
                safeStopAndRelease(drumTracks[slot])
                drumTracks[slot] = null
            }
        }
    }

    private fun playCachedEffect(effect: SoundEffect, samples: ShortArray) {
        val toRelease = mutableListOf<StaticTrackHandle>()
        synchronized(cachedEffectCacheLock) {
            if (released) return
            try {
                val existing = cachedEffectTracks[effect]
                val reloaded = if (existing != null && existing.state == AudioTrack.STATE_INITIALIZED) {
                    if (existing.playState == AudioTrack.PLAYSTATE_PLAYING) {
                        existing.stop()
                    }
                    if (existing.reloadStaticData() == AudioTrack.SUCCESS) {
                        existing
                    } else {
                        cachedEffectTracks.remove(effect)
                        toRelease += existing
                        null
                    }
                } else {
                    if (existing != null) {
                        cachedEffectTracks.remove(effect)
                        toRelease += existing
                    }
                    null
                }
                val track = reloaded ?: run {
                    // Evict before allocating so live AudioTrack count stays strictly <= MAX_CACHED_EFFECT_TRACKS
                    val iterator = cachedEffectTracks.entries.iterator()
                    while (cachedEffectTracks.size >= MAX_CACHED_EFFECT_TRACKS && iterator.hasNext()) {
                        val eldest = iterator.next()
                        iterator.remove()
                        toRelease += eldest.value
                    }
                    createInitializedStaticTrack(samples)?.also { created ->
                        cachedEffectTracks[effect] = created
                    }
                }

                if (!released) {
                    track?.play()
                }
            } catch (_: Throwable) {
                cachedEffectTracks.remove(effect)?.let { toRelease += it }
            }
        }
        toRelease.forEach { safeStopAndRelease(it) }
    }

    private fun playCachedNote(slot: Int) {
        synchronized(noteLocks[slot]) {
            if (released) return
            val samples = noteBuffers[slot]
            try {
                val existing = noteTracks[slot]
                val track = if (existing != null && existing.state == AudioTrack.STATE_INITIALIZED) {
                    if (existing.playState == AudioTrack.PLAYSTATE_PLAYING) {
                        existing.stop()
                    }
                    if (existing.reloadStaticData() == AudioTrack.SUCCESS) {
                        existing
                    } else {
                        safeStopAndRelease(existing)
                        createInitializedStaticTrack(samples).also {
                            noteTracks[slot] = it
                        }
                    }
                } else {
                    safeStopAndRelease(existing)
                    createInitializedStaticTrack(samples).also {
                        noteTracks[slot] = it
                    }
                }
                if (!released) {
                    track?.play()
                }
            } catch (_: Throwable) {
                // Gracefully ignore if audio hardware is unavailable (e.g., unit tests/headless env)
                safeStopAndRelease(noteTracks[slot])
                noteTracks[slot] = null
            }
        }
    }

    private fun synthesizeMarimba(
        freq: Double,
        durationMs: Int,
        volume: Double,
    ): ShortArray {
        val sampleCount = (SAMPLE_RATE * durationMs) / 1000
        val samples = ShortArray(sampleCount)
        for (i in 0 until sampleCount) {
            val t = i.toDouble() / SAMPLE_RATE
            val attack = (i / (SAMPLE_RATE * 0.004)).coerceAtMost(1.0)
            val decay = exp(-t * 13.5)
            val fundamental = sin(2.0 * PI * freq * t)
            val overtone = 0.28 * sin(2.0 * PI * freq * 2.0 * t) * exp(-t * 28.0)
            val shimmer = 0.08 * sin(2.0 * PI * freq * 3.0 * t) * exp(-t * 42.0)
            val fadeOut = ((sampleCount - i) / (SAMPLE_RATE * 0.012)).coerceIn(0.0, 1.0)
            val value = (fundamental + overtone + shimmer) * attack * decay * fadeOut * volume
            samples[i] = (value * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return samples
    }

    private fun synthesizePitchGlide(
        startHz: Double,
        endHz: Double,
        durationMs: Int,
        volume: Double,
    ): ShortArray {
        val sampleCount = (SAMPLE_RATE * durationMs) / 1000
        val samples = ShortArray(sampleCount)
        var phase = 0.0
        for (i in 0 until sampleCount) {
            val progress = i.toDouble() / sampleCount.coerceAtLeast(1)
            val freq = startHz + (endHz - startHz) * progress
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val envelope = sin(PI * progress)
            val value = sin(phase) * envelope * volume
            samples[i] = (value * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return samples
    }

    private fun synthesizeSequence(
        notes: List<Pair<Double, Int>>,
        volume: Double,
    ): ShortArray {
        val parts = notes.map { (freq, dur) -> synthesizeMarimba(freq, dur, volume) }
        val total = parts.sumOf { it.size }
        val out = ShortArray(total)
        var offset = 0
        for (part in parts) {
            part.copyInto(out, offset)
            offset += part.size
        }
        return out
    }

    private fun synthesizeBoing(
        durationMs: Int,
        volume: Double,
    ): ShortArray {
        val sampleCount = (SAMPLE_RATE * durationMs) / 1000
        val samples = ShortArray(sampleCount)
        var phase = 0.0
        for (i in 0 until sampleCount) {
            val progress = i.toDouble() / sampleCount.coerceAtLeast(1)
            val t = i.toDouble() / SAMPLE_RATE
            val baseFreq = 190.0 + 330.0 * (1.0 - exp(-progress * 5.2))
            val wobble = 1.0 + 0.24 * sin(2.0 * PI * 15.5 * t) * exp(-progress * 2.8)
            val freq = (baseFreq * wobble).coerceAtLeast(110.0)
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val attack = (i / (SAMPLE_RATE * 0.008)).coerceAtMost(1.0)
            val release = ((sampleCount - i) / (SAMPLE_RATE * 0.045)).coerceIn(0.0, 1.0)
            val decay = exp(-progress * 2.0)
            val tone = sin(phase) + 0.20 * sin(phase * 2.0) * exp(-progress * 3.5)
            val value = tone * attack * release * decay * volume
            samples[i] = (value * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return samples
    }

    private fun synthesizeWaterSprinkle(
        volume: Double,
    ): ShortArray {
        val droplets = listOf(
            Triple(620.0, 920.0, 42),
            Triple(740.0, 1080.0, 42),
            Triple(680.0, 980.0, 42),
            Triple(820.0, 1220.0, 48),
        )
        val gapSamples = (SAMPLE_RATE * 22) / 1000
        val parts = droplets.map { (startHz, endHz, durMs) ->
            synthesizePitchGlide(startHz, endHz, durMs, volume)
        }
        val total = parts.sumOf { it.size } + gapSamples * (parts.size - 1)
        val out = ShortArray(total)
        var offset = 0
        parts.forEachIndexed { index, part ->
            part.copyInto(out, offset)
            offset += part.size
            if (index < parts.lastIndex) {
                offset += gapSamples
            }
        }
        return out
    }

    private suspend fun playOneShotPcm(samples: ShortArray) {
        if (samples.isEmpty() || released) return
        var track: StaticTrackHandle? = null
        try {
            track = createInitializedStaticTrack(samples) ?: return
            val registered = synchronized(activeEffectTracks) {
                if (released) {
                    false
                } else {
                    activeEffectTracks.add(track)
                    true
                }
            }
            if (!registered) {
                safeStopAndRelease(track)
                track = null
                return
            }
            track.play()
            val durationMs = (samples.size * 1000L) / SAMPLE_RATE
            delay(durationMs + 45L)
        } catch (_: Throwable) {
            // Gracefully ignore if audio hardware is unavailable or coroutine cancelled
        } finally {
            if (track != null) {
                activeEffectTracks.remove(track)
                safeStopAndRelease(track)
            }
        }
    }

    private fun safeStopAndRelease(track: StaticTrackHandle?) {
        if (track == null) return
        try {
            if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                track.stop()
            }
            track.release()
        } catch (_: Throwable) {
        }
    }

    companion object {
        internal const val SAMPLE_RATE = 22050
        private const val NOTE_DURATION_MS = 280
        private const val MAX_CONCURRENT_EFFECTS = 4
        private const val MAX_CONCURRENT_DRUMS = 6
        private const val MAX_CACHED_EFFECT_TRACKS = 8
    }
}

private fun createAndroidStaticTrack(samples: ShortArray): AudioTrack? {
    if (samples.isEmpty()) return null
    val sampleRate = PlayfulSoundSynth.SAMPLE_RATE
    val byteCount = samples.size * 2
    val minBuf = AudioTrack.getMinBufferSize(
        sampleRate,
        AudioFormat.CHANNEL_OUT_MONO,
        AudioFormat.ENCODING_PCM_16BIT,
    ).coerceAtLeast(byteCount)

    return AudioTrack.Builder()
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .setAudioFormat(
            AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(sampleRate)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build(),
        )
        .setBufferSizeInBytes(minBuf)
        .setTransferMode(AudioTrack.MODE_STATIC)
        .build()
}

/**
 * Generates warm, gentle, toddler-safe offline PCM waveforms for the Beep-Beep
 * Track / Mini Town vehicle and crossing sound effects. Exposed internally for
 * deterministic JVM waveform verification.
 */
internal fun synthesizeVehicleSfxPcm(
    effect: SoundEffect,
    sampleRate: Int = 22050,
): ShortArray = when (effect) {
    SoundEffect.TRAIN_CHOO -> synthTrainChoo(sampleRate)
    SoundEffect.BUS_HONK -> synthBusHonk(sampleRate)
    SoundEffect.FIRE_TRUCK_BELL -> synthFireTruckBell(sampleRate)
    SoundEffect.CROSSING_DING -> synthCrossingDing(sampleRate)
    else -> ShortArray(0)
}

private fun Double.toSafeShort(): Short =
    (this.coerceIn(-0.98, 0.98) * Short.MAX_VALUE).toInt().toShort()

private fun concatPcmWithGap(parts: List<ShortArray>, gapMs: Int, sampleRate: Int): ShortArray {
    val gapSamples = (sampleRate * gapMs) / 1000
    val total = parts.sumOf { it.size } + gapSamples * (parts.size - 1).coerceAtLeast(0)
    val out = ShortArray(total)
    var offset = 0
    parts.forEachIndexed { index, part ->
        part.copyInto(out, offset)
        offset += part.size
        if (index < parts.lastIndex) {
            offset += gapSamples
        }
    }
    return out
}

private fun synthTrainChoo(sampleRate: Int): ShortArray {
    // Warm wooden toy steam whistle chord (D5 + F#5 + A5) + soft breathy chugs
    val whistleSamples = (sampleRate * 290) / 1000
    val whistle = ShortArray(whistleSamples)
    val rng = Random(303)
    var lastNoise = 0.0
    for (i in 0 until whistleSamples) {
        val p = i.toDouble() / whistleSamples
        val t = i.toDouble() / sampleRate
        val attack = (p / 0.10).coerceIn(0.0, 1.0)
        val release = ((1.0 - p) / 0.25).coerceIn(0.0, 1.0)
        val env = attack * release
        val chord = (sin(2.0 * PI * 587.33 * t) +
            0.72 * sin(2.0 * PI * 739.99 * t) +
            0.52 * sin(2.0 * PI * 880.00 * t)) / 2.24
        lastNoise = lastNoise * 0.88 + rng.nextDouble(-1.0, 1.0) * 0.12
        whistle[i] = ((chord * 0.34 + lastNoise * 0.08) * env).toSafeShort()
    }

    fun chugPuff(durationMs: Int): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        var filtered = 0.0
        for (i in 0 until count) {
            val p = i.toDouble() / count
            val raw = rng.nextDouble(-1.0, 1.0)
            filtered = filtered * 0.78 + raw * 0.22
            val env = sin(PI * p)
            out[i] = (filtered * env * 0.36).toSafeShort()
        }
        return out
    }

    return concatPcmWithGap(
        parts = listOf(whistle, chugPuff(95), chugPuff(105)),
        gapMs = 55,
        sampleRate = sampleRate,
    )
}

private fun synthBusHonk(sampleRate: Int): ShortArray {
    // Friendly rounded double "beep-beep!" horn (F4 + A4 harmony)
    fun singleBeep(durationMs: Int, baseHz: Double): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        for (i in 0 until count) {
            val p = i.toDouble() / count
            val t = i.toDouble() / sampleRate
            val attack = (p / 0.10).coerceIn(0.0, 1.0)
            val release = ((1.0 - p) / 0.18).coerceIn(0.0, 1.0)
            val env = attack * release
            val fundamental = sin(2.0 * PI * baseHz * t) +
                0.48 * sin(2.0 * PI * (baseHz * 1.25) * t) +
                0.22 * sin(2.0 * PI * (baseHz * 2.0) * t)
            out[i] = (fundamental / 1.7 * env * 0.34).toSafeShort()
        }
        return out
    }

    return concatPcmWithGap(
        parts = listOf(singleBeep(115, 349.23), singleBeep(135, 349.23)),
        gapMs = 65,
        sampleRate = sampleRate,
    )
}

private fun synthFireTruckBell(sampleRate: Int): ShortArray {
    // Bright, gentle brass "ding-ding!" bell
    fun bellStrike(durationMs: Int, freq: Double): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val attack = (i / (sampleRate * 0.004)).coerceAtMost(1.0)
            val decay = exp(-t * 11.5)
            val fadeOut = ((count - i) / (sampleRate * 0.02)).coerceIn(0.0, 1.0)
            val tone = sin(2.0 * PI * freq * t) +
                0.42 * sin(2.0 * PI * freq * 2.0 * t) * exp(-t * 18.0) +
                0.24 * sin(2.0 * PI * freq * 3.01 * t) * exp(-t * 28.0)
            out[i] = (tone / 1.66 * attack * decay * fadeOut * 0.38).toSafeShort()
        }
        return out
    }

    return concatPcmWithGap(
        parts = listOf(bellStrike(160, 1318.51), bellStrike(210, 1318.51)),
        gapMs = 75,
        sampleRate = sampleRate,
    )
}

private fun synthCrossingDing(sampleRate: Int): ShortArray {
    // Crisp lower railroad crossing chime (B5 ding-ding)
    fun chime(durationMs: Int, freq: Double): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val attack = (i / (sampleRate * 0.004)).coerceAtMost(1.0)
            val decay = exp(-t * 9.5)
            val fadeOut = ((count - i) / (sampleRate * 0.025)).coerceIn(0.0, 1.0)
            val tone = sin(2.0 * PI * freq * t) +
                0.36 * sin(2.0 * PI * freq * 2.0 * t) * exp(-t * 16.0) +
                0.15 * sin(2.0 * PI * freq * 2.75 * t) * exp(-t * 26.0)
            out[i] = (tone / 1.51 * attack * decay * fadeOut * 0.36).toSafeShort()
        }
        return out
    }

    return concatPcmWithGap(
        parts = listOf(chime(140, 987.77), chime(185, 987.77)),
        gapMs = 95,
        sampleRate = sampleRate,
    )
}

/**
 * Generates a playful, toddler-friendly double "nom-chomp!" sound effect using
 * warm filtered noise crunches paired with a gentle resonant bite pop.
 */
internal fun synthesizeChompPcm(
    sampleRate: Int = 22050,
): ShortArray {
    val rng = Random(416)
    fun singleCrunch(durationMs: Int, startHz: Double, endHz: Double): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        var filtered = 0.0
        var phase = 0.0
        for (i in 0 until count) {
            val p = i.toDouble() / count.coerceAtLeast(1)
            val env = sin(PI * p) * exp(-p * 1.4)
            val freq = startHz + (endHz - startHz) * p
            phase += 2.0 * PI * freq / sampleRate
            val pop = sin(phase) * 0.42
            val rawNoise = rng.nextDouble(-1.0, 1.0)
            filtered = filtered * 0.65 + rawNoise * 0.35
            out[i] = ((pop + filtered * 0.56) * env * 0.78).toSafeShort()
        }
        return out
    }

    return concatPcmWithGap(
        parts = listOf(
            singleCrunch(durationMs = 82, startHz = 290.0, endHz = 135.0),
            singleCrunch(durationMs = 90, startHz = 330.0, endHz = 145.0),
        ),
        gapMs = 55,
        sampleRate = sampleRate,
    )
}

/**
 * Generates warm, toddler-safe offline PCM waveforms for all 6 Toybox Drum Band
 * percussion voices. Exposed internally for deterministic JVM verification.
 */
internal fun synthesizeDrumPcm(
    instrument: DrumInstrument,
    sampleRate: Int = 22050,
): ShortArray = when (instrument) {
    DrumInstrument.BOOM_DRUM -> synthBoomDrum(sampleRate)
    DrumInstrument.SNARE -> synthSnare(sampleRate)
    DrumInstrument.CYMBAL -> synthCymbal(sampleRate)
    DrumInstrument.WOODBLOCK -> synthWoodblock(sampleRate)
    DrumInstrument.TAMBOURINE -> synthTambourine(sampleRate)
    DrumInstrument.TRIANGLE -> synthTriangle(sampleRate)
}

private fun synthBoomDrum(sampleRate: Int): ShortArray {
    val count = (sampleRate * 220) / 1000
    val out = ShortArray(count)
    var phase = 0.0
    for (i in 0 until count) {
        val t = i.toDouble() / sampleRate
        val freq = 54.0 + 96.0 * exp(-t * 40.0)
        phase += 2.0 * PI * freq / sampleRate
        val attack = (i / (sampleRate * 0.004)).coerceAtMost(1.0)
        val decay = exp(-t * 11.5)
        val fadeOut = ((count - i) / (sampleRate * 0.02)).coerceIn(0.0, 1.0)
        val tone = sin(phase) + 0.25 * sin(phase * 2.0) * exp(-t * 18.0)
        out[i] = (tone * attack * decay * fadeOut * 0.62).toSafeShort()
    }
    return out
}

private fun synthSnare(sampleRate: Int): ShortArray {
    val count = (sampleRate * 160) / 1000
    val out = ShortArray(count)
    val rng = Random(519)
    var filtered = 0.0
    var phase = 0.0
    for (i in 0 until count) {
        val t = i.toDouble() / sampleRate
        val freq = 175.0 + 95.0 * exp(-t * 28.0)
        phase += 2.0 * PI * freq / sampleRate
        val attack = (i / (sampleRate * 0.003)).coerceAtMost(1.0)
        val body = sin(phase) * exp(-t * 18.0) * 0.48
        val raw = rng.nextDouble(-1.0, 1.0)
        filtered = filtered * 0.58 + raw * 0.42
        val wires = (raw - filtered * 0.45) * exp(-t * 21.0) * 0.46
        val fadeOut = ((count - i) / (sampleRate * 0.015)).coerceIn(0.0, 1.0)
        out[i] = ((body + wires) * attack * fadeOut * 0.72).toSafeShort()
    }
    return out
}

private fun synthCymbal(sampleRate: Int): ShortArray {
    val count = (sampleRate * 340) / 1000
    val out = ShortArray(count)
    val rng = Random(619)
    var lowpass = 0.0
    // Inharmonic bronze shimmer ratios without piercing Nyquist energy
    val partials = doubleArrayOf(823.0, 1179.0, 1697.0, 2341.0)
    for (i in 0 until count) {
        val t = i.toDouble() / sampleRate
        val attack = (i / (sampleRate * 0.006)).coerceAtMost(1.0)
        val decay = exp(-t * 6.8)
        val fadeOut = ((count - i) / (sampleRate * 0.045)).coerceIn(0.0, 1.0)
        var ring = 0.0
        partials.forEachIndexed { idx, hz ->
            ring += sin(2.0 * PI * hz * t) * (0.30 / (idx + 1))
        }
        val raw = rng.nextDouble(-1.0, 1.0)
        lowpass = lowpass * 0.62 + raw * 0.38
        out[i] = ((ring + lowpass * 0.16) * attack * decay * fadeOut * 0.56).toSafeShort()
    }
    return out
}

private fun synthWoodblock(sampleRate: Int): ShortArray {
    val count = (sampleRate * 95) / 1000
    val out = ShortArray(count)
    for (i in 0 until count) {
        val t = i.toDouble() / sampleRate
        val attack = (i / (sampleRate * 0.002)).coerceAtMost(1.0)
        val decay = exp(-t * 42.0)
        val fadeOut = ((count - i) / (sampleRate * 0.01)).coerceIn(0.0, 1.0)
        val knock = sin(2.0 * PI * 760.0 * t) + 0.45 * sin(2.0 * PI * 1165.0 * t) * exp(-t * 58.0)
        out[i] = (knock * attack * decay * fadeOut * 0.50).toSafeShort()
    }
    return out
}

private fun synthTambourine(sampleRate: Int): ShortArray {
    val count = (sampleRate * 240) / 1000
    val out = ShortArray(count)
    val rng = Random(719)
    val jingleHits = listOf(0.0, 0.055, 0.115)
    var smoothed = 0.0
    for (i in 0 until count) {
        val t = i.toDouble() / sampleRate
        val tapAttack = (i / (sampleRate * 0.004)).coerceAtMost(1.0)
        val tap = sin(2.0 * PI * 240.0 * t) * tapAttack * exp(-t * 32.0) * 0.36
        val raw = rng.nextDouble(-1.0, 1.0)
        // Gentle low-pass smoothing removes harsh Nyquist clicks
        smoothed = smoothed * 0.58 + raw * 0.42
        var jingleEnv = 0.0
        for (hitT in jingleHits) {
            val dt = t - hitT
            if (dt >= 0.0) {
                val attack = (dt / 0.008).coerceAtMost(1.0)
                jingleEnv += attack * exp(-dt * 28.0) * 0.42
            }
        }
        val jingleTone = (sin(2.0 * PI * 2640.0 * t) * 0.28 + sin(2.0 * PI * 3520.0 * t) * 0.18)
        val fadeOut = ((count - i) / (sampleRate * 0.03)).coerceIn(0.0, 1.0)
        out[i] = ((tap + (smoothed * 0.32 + jingleTone) * jingleEnv) * fadeOut * 0.72).toSafeShort()
    }
    return out
}

private fun synthTriangle(sampleRate: Int): ShortArray {
    val count = (sampleRate * 320) / 1000
    val out = ShortArray(count)
    for (i in 0 until count) {
        val t = i.toDouble() / sampleRate
        val attack = (i / (sampleRate * 0.002)).coerceAtMost(1.0)
        val decay = exp(-t * 7.2)
        val fadeOut = ((count - i) / (sampleRate * 0.035)).coerceIn(0.0, 1.0)
        val bell = sin(2.0 * PI * 1568.0 * t) +
            0.48 * sin(2.0 * PI * 2637.0 * t) * exp(-t * 9.5) +
            0.22 * sin(2.0 * PI * 3951.0 * t) * exp(-t * 14.0)
        out[i] = (bell / 1.7 * attack * decay * fadeOut * 0.46).toSafeShort()
    }
    return out
}

/**
 * Generates crisp, gentle, toddler-safe offline PCM waveforms for the Toddler Busy
 * Board tactile gadgets. Exposed internally for deterministic JVM verification.
 */
internal fun synthesizeBusyBoardSfxPcm(
    effect: SoundEffect,
    sampleRate: Int = 22050,
): ShortArray = when (effect) {
    SoundEffect.SWITCH_CLICK -> synthSwitchClick(sampleRate)
    SoundEffect.DOORBELL_CHIME -> synthDoorbellChime(sampleRate)
    SoundEffect.GEAR_CLICK -> synthGearClick(sampleRate)
    SoundEffect.ZIPPER_ZIP -> synthZipperZip(sampleRate)
    SoundEffect.LATCH_SNAP -> synthLatchSnap(sampleRate)
    else -> ShortArray(0)
}

private fun synthSwitchClick(sampleRate: Int): ShortArray {
    // Tactile double plastic rocker snap (tick-tock)
    fun clickPop(durMs: Int, startHz: Double, endHz: Double, gain: Double): ShortArray {
        val count = (sampleRate * durMs) / 1000
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val p = i.toDouble() / (count - 1).coerceAtLeast(1)
            val freq = startHz + (endHz - startHz) * p
            phase += 2.0 * PI * freq / sampleRate
            val env = sin(PI * p) * exp(-p * 2.4)
            out[i] = (sin(phase) * env * gain).toSafeShort()
        }
        return out
    }
    return concatPcmWithGap(
        parts = listOf(clickPop(24, 1450.0, 620.0, 0.86), clickPop(28, 920.0, 410.0, 0.74)),
        gapMs = 14,
        sampleRate = sampleRate,
    )
}

private fun synthDoorbellChime(sampleRate: Int): ShortArray {
    // Friendly classic two-tone "ding-dong" doorbell (E5 -> C5)
    fun chimeNote(durMs: Int, freq: Double): ShortArray {
        val count = (sampleRate * durMs) / 1000
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val attack = (i / (sampleRate * 0.005)).coerceAtMost(1.0)
            val decay = exp(-t * 6.5)
            val fadeOut = ((count - 1 - i) / (sampleRate * 0.035)).coerceIn(0.0, 1.0)
            val tone = sin(2.0 * PI * freq * t) + 0.30 * sin(2.0 * PI * freq * 2.0 * t) * exp(-t * 14.0)
            out[i] = (tone / 1.3 * attack * decay * fadeOut * 0.48).toSafeShort()
        }
        return out
    }
    return concatPcmWithGap(
        parts = listOf(chimeNote(190, 659.25), chimeNote(260, 523.25)),
        gapMs = 35,
        sampleRate = sampleRate,
    )
}

private fun synthGearClick(sampleRate: Int): ShortArray {
    // Crisp wooden ratchet tick matched to neighboring toybox SFX loudness
    val count = (sampleRate * 42) / 1000
    val out = ShortArray(count)
    for (i in 0 until count) {
        val p = i.toDouble() / (count - 1).coerceAtLeast(1)
        val t = i.toDouble() / sampleRate
        val env = sin(PI * p) * exp(-p * 2.4)
        val tone = sin(2.0 * PI * 680.0 * t) + 0.35 * sin(2.0 * PI * 1020.0 * t)
        out[i] = (tone / 1.35 * env * 0.88).toSafeShort()
    }
    return out
}

private fun synthZipperZip(sampleRate: Int): ShortArray {
    // Cheerful ascending mini zipper teeth flutter with exact zero endpoints
    val tooth = fun(baseHz: Double): ShortArray {
        val count = (sampleRate * 16) / 1000
        val out = ShortArray(count)
        for (i in 0 until count) {
            val p = i.toDouble() / (count - 1).coerceAtLeast(1)
            val t = i.toDouble() / sampleRate
            val env = sin(PI * p)
            out[i] = (sin(2.0 * PI * baseHz * t) * env * 0.27).toSafeShort()
        }
        return out
    }
    return concatPcmWithGap(
        parts = listOf(tooth(580.0), tooth(710.0), tooth(860.0), tooth(1020.0)),
        gapMs = 6,
        sampleRate = sampleRate,
    )
}

private fun synthLatchSnap(sampleRate: Int): ShortArray {
    // Chunky wooden bolt slide (DC-free windowed filtered noise) + thunk
    val slideCount = (sampleRate * 48) / 1000
    val rawSlide = DoubleArray(slideCount)
    val windows = DoubleArray(slideCount)
    val rng = Random(810)
    var smoothed = 0.0
    var weightedSum = 0.0
    var weightSum = 0.0
    for (i in 0 until slideCount) {
        val p = i.toDouble() / (slideCount - 1).coerceAtLeast(1)
        val w = sin(PI * p)
        smoothed = smoothed * 0.72 + rng.nextDouble(-1.0, 1.0) * 0.28
        rawSlide[i] = smoothed
        windows[i] = w
        weightedSum += smoothed * w
        weightSum += w
    }
    val offset = if (weightSum > 0.0) weightedSum / weightSum else 0.0
    val slide = ShortArray(slideCount)
    for (i in 0 until slideCount) {
        slide[i] = ((rawSlide[i] - offset) * windows[i] * 0.50).toSafeShort()
    }
    val thunkCount = (sampleRate * 42) / 1000
    val thunk = ShortArray(thunkCount)
    var phase = 0.0
    for (i in 0 until thunkCount) {
        val p = i.toDouble() / (thunkCount - 1).coerceAtLeast(1)
        phase += 2.0 * PI * (340.0 - 160.0 * p) / sampleRate
        thunk[i] = (sin(phase) * sin(PI * p) * exp(-p * 2.0) * 0.72).toSafeShort()
    }
    return concatPcmWithGap(parts = listOf(slide, thunk), gapMs = 8, sampleRate = sampleRate)
}
