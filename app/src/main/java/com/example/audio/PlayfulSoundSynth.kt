package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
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
}

/**
 * Generates warm, toddler-friendly marimba and playful chime effects in memory
 * using PCM synthesis. Works 100% offline with zero external audio assets.
 */
class PlayfulSoundSynth {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // C-major pentatonic scale (C5, D5, E5, G5, A5, C6, D6, E6)
    private val pentatonicHz = doubleArrayOf(
        523.25,
        587.33,
        659.25,
        783.99,
        880.00,
        1046.50,
        1174.66,
        1318.51,
    )

    fun playMarimbaNote(noteIndex: Int) {
        val freq = pentatonicHz[Math.floorMod(noteIndex, pentatonicHz.size)]
        scope.launch {
            playPcm(synthesizeMarimba(freq = freq, durationMs = 150, volume = 0.42))
        }
    }

    fun playEffect(effect: SoundEffect) {
        scope.launch {
            val pcm = when (effect) {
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
            }
            playPcm(pcm)
        }
    }

    fun release() {
        scope.cancel()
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
            val decay = exp(-t * 22.0)
            val fundamental = sin(2.0 * PI * freq * t)
            val overtone = 0.25 * sin(2.0 * PI * freq * 2.0 * t) * exp(-t * 38.0)
            val value = (fundamental + overtone) * attack * decay * volume
            samples[i] = (value * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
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
            samples[i] = (value * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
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

    private fun playPcm(samples: ShortArray) {
        if (samples.isEmpty()) return
        val byteCount = samples.size * 2
        val minBuf = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        ).coerceAtLeast(byteCount)

        var track: AudioTrack? = null
        try {
            track = AudioTrack.Builder()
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

            track.write(samples, 0, samples.size)
            track.play()
            val durationMs = (samples.size * 1000L) / SAMPLE_RATE
            Thread.sleep(durationMs + 45L)
        } catch (_: Throwable) {
            // Gracefully ignore if audio hardware is unavailable (e.g., unit tests/headless env)
        } finally {
            try {
                track?.stop()
                track?.release()
            } catch (_: Throwable) {
            }
        }
    }

    companion object {
        private const val SAMPLE_RATE = 22050
    }
}
