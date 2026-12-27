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
