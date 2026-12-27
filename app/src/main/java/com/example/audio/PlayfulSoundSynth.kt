package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.Collections
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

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
}

/**
 * Generates warm, toddler-friendly marimba and playful chime effects in memory
 * using PCM synthesis. Works 100% offline with zero external audio assets.
 *
 * Uses a 10-slot reusable MODE_STATIC AudioTrack cache for pentatonic notes so
 * rapid xylophone glissandos, 1–10 counting chimes, and multi-touch never leak
 * or exhaust mixer slots.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PlayfulSoundSynth {

    private val noteScope = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(2))
    private val effectScope = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(MAX_CONCURRENT_EFFECTS))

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
    )
    private val effectBuffers: Map<SoundEffect, ShortArray> = SoundEffect.entries.associateWith { effect ->
        synthesizeEffectPcm(effect)
    }
    private val cachedEffectTracks: MutableMap<SoundEffect, AudioTrack?> = mutableMapOf()
    private val cachedEffectLocks: Map<SoundEffect, Any> = cachedEffects.associateWith { Any() }

    private val noteBuffers: Array<ShortArray> = Array(pentatonicHz.size) { index ->
        synthesizeMarimba(freq = pentatonicHz[index], durationMs = NOTE_DURATION_MS, volume = 0.44)
    }
    private val noteTracks: Array<AudioTrack?> = arrayOfNulls(pentatonicHz.size)
    private val noteLocks: Array<Any> = Array(pentatonicHz.size) { Any() }
    private val activeEffectTracks: MutableSet<AudioTrack> =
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
    }

    fun release() {
        released = true
        noteScope.cancel()
        effectScope.cancel()
        for (slot in noteTracks.indices) {
            synchronized(noteLocks[slot]) {
                val track = noteTracks[slot]
                noteTracks[slot] = null
                safeStopAndRelease(track)
            }
        }
        for ((effect, lock) in cachedEffectLocks) {
            synchronized(lock) {
                val track = cachedEffectTracks.remove(effect)
                safeStopAndRelease(track)
            }
        }
        val toRelease = synchronized(activeEffectTracks) {
            activeEffectTracks.toList().also { activeEffectTracks.clear() }
        }
        toRelease.forEach { safeStopAndRelease(it) }
    }

    private fun playCachedEffect(effect: SoundEffect, samples: ShortArray) {
        val lock = cachedEffectLocks[effect] ?: return
        synchronized(lock) {
            if (released) return
            try {
                val existing = cachedEffectTracks[effect]
                val track = if (existing != null && existing.state == AudioTrack.STATE_INITIALIZED) {
                    if (existing.playState == AudioTrack.PLAYSTATE_PLAYING) {
                        existing.stop()
                    }
                    existing.reloadStaticData()
                    existing
                } else {
                    safeStopAndRelease(existing)
                    createStaticTrack(samples)?.also {
                        it.write(samples, 0, samples.size)
                        cachedEffectTracks[effect] = it
                    }
                }
                if (!released) {
                    track?.play()
                }
            } catch (_: Throwable) {
                safeStopAndRelease(cachedEffectTracks.remove(effect))
            }
        }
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
                    existing.reloadStaticData()
                    existing
                } else {
                    safeStopAndRelease(existing)
                    createStaticTrack(samples)?.also {
                        it.write(samples, 0, samples.size)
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

    private fun createStaticTrack(samples: ShortArray): AudioTrack? {
        if (samples.isEmpty()) return null
        val byteCount = samples.size * 2
        val minBuf = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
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
                    .setSampleRate(SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
            )
            .setBufferSizeInBytes(minBuf)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
    }

    private fun playOneShotPcm(samples: ShortArray) {
        if (samples.isEmpty() || released) return
        var track: AudioTrack? = null
        try {
            track = createStaticTrack(samples) ?: return
            if (released) {
                safeStopAndRelease(track)
                return
            }
            activeEffectTracks.add(track)
            track.write(samples, 0, samples.size)
            track.play()
            val durationMs = (samples.size * 1000L) / SAMPLE_RATE
            Thread.sleep(durationMs + 45L)
        } catch (_: Throwable) {
            // Gracefully ignore if audio hardware is unavailable (e.g., unit tests/headless env)
        } finally {
            if (track != null) {
                activeEffectTracks.remove(track)
                safeStopAndRelease(track)
            }
        }
    }

    private fun safeStopAndRelease(track: AudioTrack?) {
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
        private const val SAMPLE_RATE = 22050
        private const val NOTE_DURATION_MS = 280
        private const val MAX_CONCURRENT_EFFECTS = 4
    }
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
