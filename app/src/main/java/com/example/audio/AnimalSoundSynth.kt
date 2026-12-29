package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Abstraction for offline animal sound playback so [StudioAudioEngine] stays
 * decoupled from Android audio APIs and can swap seamlessly to a SoundPool
 * implementation backed by CC0 raw clips in the future.
 */
internal interface AnimalSoundBackend {
    fun play(animalId: String)
    fun stop()
    fun release()
}

/**
 * Generates recognizable, toddler-friendly (gentle, never harsh) offline PCM
 * waveforms for all 8 Animal Friends. Zero external audio assets required.
 */
internal fun synthesizeAnimalPcm(
    animalId: String,
    sampleRate: Int = ANIMAL_SAMPLE_RATE,
): ShortArray = when (animalId) {
    "dog" -> synthDogBark(sampleRate)
    "cat" -> synthCatMeow(sampleRate)
    "cow" -> synthCowMoo(sampleRate)
    "duck" -> synthDuckQuack(sampleRate)
    "lion" -> synthLionRoar(sampleRate)
    "elephant" -> synthElephantTrumpet(sampleRate)
    "frog" -> synthFrogRibbit(sampleRate)
    "monkey" -> synthMonkeyChatter(sampleRate)
    else -> synthesizeObjectPcm(animalId, sampleRate)
}

private const val ANIMAL_SAMPLE_RATE = 22050

private fun Double.toPcmShort(): Short =
    (this.coerceIn(-0.98, 0.98) * Short.MAX_VALUE).toInt().toShort()

private fun concatWithGap(parts: List<ShortArray>, gapMs: Int, sampleRate: Int): ShortArray {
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

private fun smoothEnvelope(progress: Double, attackFrac: Double = 0.08, releaseFrac: Double = 0.22): Double {
    val attack = if (attackFrac > 0.0) (progress / attackFrac).coerceIn(0.0, 1.0) else 1.0
    val release = if (releaseFrac > 0.0) ((1.0 - progress) / releaseFrac).coerceIn(0.0, 1.0) else 1.0
    return attack * release
}

private fun synthDogBark(sampleRate: Int): ShortArray {
    val rng = Random(101)
    fun singleBark(durationMs: Int, peakHz: Double): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        var phase = 0.0
        var lastNoise = 0.0
        for (i in 0 until count) {
            val p = i.toDouble() / count
            val freq = when {
                p < 0.28 -> 260.0 + (peakHz - 260.0) * (p / 0.28)
                else -> peakHz - (peakHz - 185.0) * ((p - 0.28) / 0.72)
            }
            phase += 2.0 * PI * freq / sampleRate
            val tone = sin(phase) + 0.45 * sin(phase * 2.0) + 0.22 * sin(phase * 3.0)
            // Soft low-passed noise puff for breathy bark texture
            val rawNoise = rng.nextDouble(-1.0, 1.0)
            lastNoise = lastNoise * 0.72 + rawNoise * 0.28
            val env = smoothEnvelope(p, attackFrac = 0.08, releaseFrac = 0.35) * exp(-p * 2.2)
            out[i] = ((tone * 0.50 + lastNoise * 0.30) * env * 0.62).toPcmShort()
        }
        return out
    }
    return concatWithGap(
        parts = listOf(singleBark(130, 440.0), singleBark(150, 410.0)),
        gapMs = 80,
        sampleRate = sampleRate,
    )
}

private fun synthCatMeow(sampleRate: Int): ShortArray {
    val count = (sampleRate * 540) / 1000
    val out = ShortArray(count)
    var phase = 0.0
    for (i in 0 until count) {
        val p = i.toDouble() / count
        val t = i.toDouble() / sampleRate
        val baseFreq = when {
            p < 0.30 -> 510.0 + 440.0 * sin((p / 0.30) * PI * 0.5)
            p < 0.72 -> 950.0 - 150.0 * ((p - 0.30) / 0.42)
            else -> 800.0 - 240.0 * ((p - 0.72) / 0.28)
        }
        val vibrato = 1.0 + 0.022 * sin(2.0 * PI * 5.8 * t)
        phase += 2.0 * PI * (baseFreq * vibrato) / sampleRate
        val tone = sin(phase) + 0.38 * sin(phase * 2.0) + 0.16 * sin(phase * 3.0)
        val env = smoothEnvelope(p, attackFrac = 0.12, releaseFrac = 0.28)
        out[i] = (tone * env * 0.34).toPcmShort()
    }
    return out
}

private fun synthCowMoo(sampleRate: Int): ShortArray {
    val count = (sampleRate * 660) / 1000
    val out = ShortArray(count)
    var phase = 0.0
    for (i in 0 until count) {
        val p = i.toDouble() / count
        val t = i.toDouble() / sampleRate
        val baseFreq = 138.0 + 30.0 * sin(PI * p) + 3.0 * sin(2.0 * PI * 4.5 * t)
        phase += 2.0 * PI * baseFreq / sampleRate
        // Warm formant-weighted harmonics for a gentle low moo
        val tone = sin(phase) +
            0.55 * sin(phase * 2.0) +
            0.35 * sin(phase * 3.0) +
            0.18 * sin(phase * 4.0)
        val env = smoothEnvelope(p, attackFrac = 0.16, releaseFrac = 0.26)
        out[i] = (tone * env * 0.28).toPcmShort()
    }
    return out
}

private fun synthDuckQuack(sampleRate: Int): ShortArray {
    fun singleQuack(durationMs: Int, startHz: Double, endHz: Double): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val p = i.toDouble() / count
            val freq = startHz + (endHz - startHz) * p
            phase += 2.0 * PI * freq / sampleRate
            // Nasal odd harmonics for recognizable playful duck quack
            val tone = sin(phase) +
                0.70 * sin(phase * 2.0) +
                0.55 * sin(phase * 3.0) +
                0.35 * sin(phase * 5.0)
            val env = smoothEnvelope(p, attackFrac = 0.06, releaseFrac = 0.30)
            out[i] = (tone * env * 0.24).toPcmShort()
        }
        return out
    }
    return concatWithGap(
        parts = listOf(singleQuack(145, 410.0, 265.0), singleQuack(165, 385.0, 245.0)),
        gapMs = 75,
        sampleRate = sampleRate,
    )
}

private fun synthLionRoar(sampleRate: Int): ShortArray {
    val rng = Random(202)
    val count = (sampleRate * 620) / 1000
    val out = ShortArray(count)
    var phase = 0.0
    var lastNoise = 0.0
    for (i in 0 until count) {
        val p = i.toDouble() / count
        val t = i.toDouble() / sampleRate
        val freq = 136.0 - 44.0 * p
        phase += 2.0 * PI * freq / sampleRate
        // Friendly, soft rumble with gentle AM flutter (not startling for toddlers)
        val growlAm = 0.72 + 0.28 * sin(2.0 * PI * 22.0 * t)
        val tone = sin(phase) + 0.45 * sin(phase * 2.0) + 0.20 * sin(phase * 3.0)
        val rawNoise = rng.nextDouble(-1.0, 1.0)
        lastNoise = lastNoise * 0.85 + rawNoise * 0.15
        val env = smoothEnvelope(p, attackFrac = 0.14, releaseFrac = 0.30)
        out[i] = ((tone * 0.42 + lastNoise * 0.22) * growlAm * env * 0.50).toPcmShort()
    }
    return out
}

private fun synthElephantTrumpet(sampleRate: Int): ShortArray {
    val count = (sampleRate * 660) / 1000
    val out = ShortArray(count)
    var phase = 0.0
    for (i in 0 until count) {
        val p = i.toDouble() / count
        val t = i.toDouble() / sampleRate
        val baseFreq = when {
            p < 0.35 -> 300.0 + 490.0 * (p / 0.35)
            else -> 790.0 - 170.0 * ((p - 0.35) / 0.65)
        }
        val vibrato = 1.0 + 0.035 * sin(2.0 * PI * 11.5 * t)
        phase += 2.0 * PI * (baseFreq * vibrato) / sampleRate
        // Brassy harmonic series for upbeat toy trumpet
        val tone = sin(phase) +
            0.55 * sin(phase * 2.0) +
            0.40 * sin(phase * 3.0) +
            0.22 * sin(phase * 4.0)
        val env = smoothEnvelope(p, attackFrac = 0.09, releaseFrac = 0.26)
        out[i] = (tone * env * 0.25).toPcmShort()
    }
    return out
}

private fun synthFrogRibbit(sampleRate: Int): ShortArray {
    fun singleChirp(durationMs: Int, startHz: Double, endHz: Double): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val p = i.toDouble() / count
            val t = i.toDouble() / sampleRate
            val freq = startHz + (endHz - startHz) * p
            phase += 2.0 * PI * freq / sampleRate
            val pulse = 0.50 + 0.50 * sin(2.0 * PI * 32.0 * t)
            val tone = sin(phase) + 0.35 * sin(phase * 2.0)
            val env = smoothEnvelope(p, attackFrac = 0.10, releaseFrac = 0.25)
            out[i] = (tone * pulse * env * 0.45).toPcmShort()
        }
        return out
    }
    return concatWithGap(
        parts = listOf(singleChirp(155, 220.0, 560.0), singleChirp(175, 240.0, 620.0)),
        gapMs = 85,
        sampleRate = sampleRate,
    )
}

private fun synthMonkeyChatter(sampleRate: Int): ShortArray {
    fun chirp(durationMs: Int, startHz: Double, endHz: Double): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val p = i.toDouble() / count
            val freq = startHz + (endHz - startHz) * sin(PI * p * 0.65)
            phase += 2.0 * PI * freq / sampleRate
            val tone = sin(phase) + 0.25 * sin(phase * 2.0)
            val env = sin(PI * p)
            out[i] = (tone * env * 0.42).toPcmShort()
        }
        return out
    }
    return concatWithGap(
        parts = listOf(
            chirp(95, 430.0, 540.0),
            chirp(95, 480.0, 600.0),
            chirp(100, 650.0, 860.0),
            chirp(115, 720.0, 940.0),
        ),
        gapMs = 45,
        sampleRate = sampleRate,
    )
}

/** A sine (plus one harmonic) gliding between two pitches under a smooth attack and release. */
private fun tone(
    sampleRate: Int,
    durationMs: Int,
    startHz: Double,
    endHz: Double = startHz,
    gain: Double = 0.4,
    harmonic: Double = 0.2,
    decay: Double = 0.0,
    vibratoHz: Double = 0.0,
    vibratoDepth: Double = 0.0,
    attackFrac: Double = 0.06,
    releaseFrac: Double = 0.25,
): ShortArray {
    val count = (sampleRate * durationMs) / 1000
    val out = ShortArray(count)
    var phase = 0.0
    for (i in 0 until count) {
        val p = i.toDouble() / count
        val t = i.toDouble() / sampleRate
        val vibrato = 1.0 + vibratoDepth * sin(2.0 * PI * vibratoHz * t)
        phase += 2.0 * PI * (startHz + (endHz - startHz) * p) * vibrato / sampleRate
        val wave = (sin(phase) + harmonic * sin(phase * 2.0)) / (1.0 + harmonic)
        out[i] = (wave * smoothEnvelope(p, attackFrac, releaseFrac) * exp(-p * decay) * gain).toPcmShort()
    }
    return out
}

/** Soft low-passed noise swell for breezes, whooshes and splashes. */
private fun noise(sampleRate: Int, durationMs: Int, smoothing: Double, gain: Double, seed: Int): ShortArray {
    val rng = Random(seed)
    val count = (sampleRate * durationMs) / 1000
    var last = 0.0
    return ShortArray(count) { i ->
        last = last * smoothing + rng.nextDouble(-1.0, 1.0) * (1.0 - smoothing)
        (last * sin(PI * i / count) * gain).toPcmShort()
    }
}

private fun mix(a: ShortArray, b: ShortArray): ShortArray = ShortArray(maxOf(a.size, b.size)) { i ->
    ((a.getOrElse(i) { 0 } + b.getOrElse(i) { 0 }).toDouble() / Short.MAX_VALUE).toPcmShort()
}

/** Object sounds for the alphabet soundboard; they share the single animal track slot. */
private fun synthesizeObjectPcm(id: String, rate: Int): ShortArray = when (id) {
    "heartbeat" -> concatWithGap(
        listOf(
            tone(rate, 130, 110.0, 70.0, gain = 0.8, decay = 2.0),
            tone(rate, 170, 95.0, 60.0, gain = 0.65, decay = 2.5),
        ),
        gapMs = 90,
        sampleRate = rate,
    )
    "igloo" -> mix(
        noise(rate, 700, smoothing = 0.92, gain = 0.9, seed = 301),
        concatWithGap(
            listOf(2093.0, 2637.0, 3136.0).map { tone(rate, 190, it, gain = 0.14, decay = 3.0) },
            gapMs = 40,
            sampleRate = rate,
        ),
    )
    "jar" -> concatWithGap(
        listOf(
            tone(rate, 190, 1760.0, gain = 0.4, harmonic = 0.5, decay = 4.0),
            tone(rate, 80, 420.0, 880.0, gain = 0.45),
        ),
        gapMs = 60,
        sampleRate = rate,
    )
    "keys" -> concatWithGap(
        listOf(2637.0, 3520.0, 2960.0, 3951.0, 3136.0).map {
            tone(rate, 75, it, gain = 0.3, harmonic = 0.6, decay = 4.0)
        },
        gapMs = 28,
        sampleRate = rate,
    )
    "nest" -> concatWithGap(
        listOf(
            tone(rate, 90, 2400.0, 3300.0, gain = 0.32),
            tone(rate, 90, 2500.0, 3400.0, gain = 0.32),
            tone(rate, 120, 3200.0, 2600.0, gain = 0.32),
        ),
        gapMs = 70,
        sampleRate = rate,
    )
    "owl" -> concatWithGap(
        listOf(
            tone(rate, 260, 392.0, 370.0, gain = 0.45, attackFrac = 0.25, releaseFrac = 0.4),
            tone(rate, 420, 370.0, 330.0, gain = 0.45, attackFrac = 0.2, releaseFrac = 0.4),
        ),
        gapMs = 130,
        sampleRate = rate,
    )
    "pig" -> concatWithGap(
        listOf(170.0, 190.0).map {
            tone(rate, 170, it, it * 0.7, gain = 0.5, harmonic = 0.9, vibratoHz = 34.0, vibratoDepth = 0.18)
        },
        gapMs = 90,
        sampleRate = rate,
    )
    "queen" -> concatWithGap(
        listOf(
            tone(rate, 140, 523.25, gain = 0.4, harmonic = 0.6),
            tone(rate, 140, 659.25, gain = 0.4, harmonic = 0.6),
            tone(rate, 340, 783.99, gain = 0.4, harmonic = 0.6),
        ),
        gapMs = 40,
        sampleRate = rate,
    )
    "rocket" -> mix(
        noise(rate, 850, smoothing = 0.82, gain = 0.8, seed = 302),
        tone(rate, 850, 180.0, 900.0, gain = 0.2, attackFrac = 0.3),
    )
    "violin" -> tone(
        rate, 800, 440.0, 587.33,
        gain = 0.34, harmonic = 0.7, vibratoHz = 5.5, vibratoDepth = 0.012,
        attackFrac = 0.25, releaseFrac = 0.3,
    )
    "whale" -> concatWithGap(
        listOf(
            tone(rate, 620, 240.0, 520.0, gain = 0.36, vibratoHz = 4.0, vibratoDepth = 0.03, attackFrac = 0.2),
            noise(rate, 220, smoothing = 0.7, gain = 0.5, seed = 303),
        ),
        gapMs = 60,
        sampleRate = rate,
    )
    else -> ShortArray(0)
}

/**
 * Offline synthesized animal sound player implementing [AnimalSoundBackend].
 * Uses a single active AudioTrack slot so rapid tapping or muting immediately
 * stops the previous animal sound without leaking tracks.
 */
class AnimalSoundSynth : AnimalSoundBackend {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val pcmCache = ConcurrentHashMap<String, ShortArray>()
    private val trackLock = Any()

    private var activeTrack: AudioTrack? = null

    @Volatile
    private var released = false

    override fun play(animalId: String) {
        if (released) return
        val samples = pcmCache.getOrPut(animalId) { synthesizeAnimalPcm(animalId) }
        if (samples.isEmpty()) return

        stop()
        scope.launch {
            if (released) return@launch
            var track: AudioTrack? = null
            try {
                val byteCount = samples.size * 2
                val minBuf = AudioTrack.getMinBufferSize(
                    ANIMAL_SAMPLE_RATE,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                ).coerceAtLeast(byteCount)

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
                            .setSampleRate(ANIMAL_SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build(),
                    )
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                synchronized(trackLock) {
                    if (released) {
                        safeStopAndRelease(track)
                        return@launch
                    }
                    safeStopAndRelease(activeTrack)
                    activeTrack = track
                }

                track.write(samples, 0, samples.size)
                track.play()
                val durationMs = (samples.size * 1000L) / ANIMAL_SAMPLE_RATE
                Thread.sleep(durationMs + 50L)
            } catch (_: Throwable) {
                // Gracefully no-op if audio hardware is unavailable (unit tests / headless env)
            } finally {
                synchronized(trackLock) {
                    if (activeTrack === track) {
                        activeTrack = null
                    }
                }
                safeStopAndRelease(track)
            }
        }
    }

    override fun stop() {
        val toStop = synchronized(trackLock) {
            activeTrack.also { activeTrack = null }
        }
        safeStopAndRelease(toStop)
    }

    override fun release() {
        released = true
        scope.cancel()
        stop()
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
}
