package com.example

import com.example.audio.DrumInstrument
import com.example.audio.SoundEffect
import com.example.audio.synthesizeBusyBoardSfxPcm
import com.example.audio.synthesizeChompPcm
import com.example.audio.synthesizeDrumPcm
import com.example.audio.synthesizeVehicleSfxPcm
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class PlayfulSoundSynthTest {

    @Test
    fun vehicleAndCrossingSfx_synthesizeDistinctAudibleBoundedPcm() {
        val effects = listOf(
            SoundEffect.TRAIN_CHOO,
            SoundEffect.BUS_HONK,
            SoundEffect.FIRE_TRUCK_BELL,
            SoundEffect.CROSSING_DING,
        )
        val waveforms = effects.associateWith { synthesizeVehicleSfxPcm(it) }

        waveforms.forEach { (effect, samples) ->
            assertTrue("Expected non-empty PCM for $effect", samples.isNotEmpty())
            val peak = samples.maxOf { abs(it.toInt()) }
            assertTrue("Expected audible peak for $effect (got $peak)", peak > 1000)
            assertTrue("Expected no clipping for $effect (got $peak)", peak <= Short.MAX_VALUE)
        }

        val distinct = waveforms.values.map { it.toList() }.toSet()
        assertEquals(effects.size, distinct.size)
    }

    @Test
    fun chompSfx_synthesizesAudibleBoundedDoubleCrunch() {
        val sampleRate = 22050
        val samples = synthesizeChompPcm(sampleRate)
        val firstLen = (82 * sampleRate) / 1000
        val gapLen = (55 * sampleRate) / 1000
        val secondLen = (90 * sampleRate) / 1000
        val expectedSamples = firstLen + gapLen + secondLen
        assertEquals(expectedSamples, samples.size)
        val peak = samples.maxOf { abs(it.toInt()) }
        assertTrue("Expected audible peak for CHOMP (got $peak)", peak > 5000)
        assertTrue("Expected no clipping for CHOMP (got $peak)", peak <= Short.MAX_VALUE)

        // Verify distinct silence gap between the two crunch bursts
        val gapStart = firstLen
        val gapEnd = firstLen + gapLen
        assertTrue(samples.slice(gapStart until gapEnd).all { it.toInt() == 0 })
        assertTrue(samples.take(gapStart).maxOf { abs(it.toInt()) } > 5000)
        assertTrue(samples.drop(gapEnd).maxOf { abs(it.toInt()) } > 5000)
    }

    @Test
    fun drumInstruments_synthesizeDistinctAudibleSmoothBoundedPcm() {
        val waveforms = DrumInstrument.entries.associateWith { synthesizeDrumPcm(it) }
        waveforms.forEach { (instrument, samples) ->
            assertTrue("Expected non-empty PCM for $instrument", samples.isNotEmpty())
            val peak = samples.maxOf { abs(it.toInt()) }
            assertTrue("Expected audible peak for $instrument (got $peak)", peak > 2500)
            assertTrue("Expected no clipping for $instrument (got $peak)", peak <= Short.MAX_VALUE)
            // Verify smooth start and tail (zero harsh sample-0 click)
            assertTrue("Expected smooth start for $instrument (got ${samples.first()})", abs(samples.first().toInt()) < 500)
            assertTrue("Expected smooth end for $instrument (got ${samples.last()})", abs(samples.last().toInt()) < 500)
        }
        // Verify tambourine has zero giant click jumps between adjacent samples
        val tamb = waveforms.getValue(DrumInstrument.TAMBOURINE)
        val maxJump = (1 until tamb.size).maxOf { i -> abs(tamb[i].toInt() - tamb[i - 1].toInt()) }
        assertTrue("Expected smooth tambourine waveform without click jump (maxJump=$maxJump)", maxJump < 12000)

        val distinct = waveforms.values.map { it.toList() }.toSet()
        assertEquals(DrumInstrument.entries.size, distinct.size)
    }

    @Test
    fun busyBoardSfx_synthesizeDistinctAudibleSmoothBoundedPcm() {
        val sampleRate = 22050
        val effects = listOf(
            SoundEffect.SWITCH_CLICK,
            SoundEffect.DOORBELL_CHIME,
            SoundEffect.GEAR_CLICK,
            SoundEffect.ZIPPER_ZIP,
            SoundEffect.LATCH_SNAP,
        )
        val waveforms = effects.associateWith { synthesizeBusyBoardSfxPcm(it, sampleRate) }
        val rmsByEffect = mutableMapOf<SoundEffect, Double>()
        waveforms.forEach { (effect, samples) ->
            assertTrue("Expected non-empty PCM for $effect", samples.isNotEmpty())
            val peak = samples.maxOf { abs(it.toInt()) }
            assertTrue("Expected audible peak for $effect (got $peak)", peak > 3500)
            assertTrue("Expected no clipping for $effect (got $peak)", peak <= Short.MAX_VALUE)
            assertEquals("Expected zero start sample for $effect", 0, samples.first().toInt())
            assertEquals("Expected zero end sample for $effect", 0, samples.last().toInt())
            val maxJump = (1 until samples.size).maxOf { i -> abs(samples[i].toInt() - samples[i - 1].toInt()) }
            assertTrue("Expected smooth waveform without click jump for $effect (maxJump=$maxJump)", maxJump < 10000)
            val meanSq = samples.sumOf { it.toDouble() * it.toDouble() } / samples.size
            rmsByEffect[effect] = kotlin.math.sqrt(meanSq)
        }

        // Verify silence gaps between multi-part Busy Board effects
        val swFirst = (24 * sampleRate) / 1000
        val swGap = (14 * sampleRate) / 1000
        assertTrue(waveforms.getValue(SoundEffect.SWITCH_CLICK).slice(swFirst until swFirst + swGap).all { it.toInt() == 0 })

        val dbFirst = (190 * sampleRate) / 1000
        val dbGap = (35 * sampleRate) / 1000
        assertTrue(waveforms.getValue(SoundEffect.DOORBELL_CHIME).slice(dbFirst until dbFirst + dbGap).all { it.toInt() == 0 })

        val zipTooth = (16 * sampleRate) / 1000
        val zipGap = (6 * sampleRate) / 1000
        val zipSamples = waveforms.getValue(SoundEffect.ZIPPER_ZIP)
        for (idx in 0 until 3) {
            val gStart = (idx + 1) * zipTooth + idx * zipGap
            assertTrue(zipSamples.slice(gStart until gStart + zipGap).all { it.toInt() == 0 })
        }

        val latchSlide = (48 * sampleRate) / 1000
        val latchGap = (8 * sampleRate) / 1000
        val latchSamples = waveforms.getValue(SoundEffect.LATCH_SNAP)
        assertTrue(latchSamples.slice(latchSlide until latchSlide + latchGap).all { it.toInt() == 0 })
        val slideMean = latchSamples.take(latchSlide).average()
        assertTrue("Expected near-zero DC offset on latch slide (mean=$slideMean)", abs(slideMean) < 25.0)

        // Verify balanced RMS loudness across all 5 effects (within ~6 dB / 2.2x ratio)
        val minRms = rmsByEffect.values.min()
        val maxRms = rmsByEffect.values.max()
        assertTrue("Expected balanced Busy Board SFX RMS (min=$minRms, max=$maxRms)", maxRms / minRms < 2.2)

        val distinct = waveforms.values.map { it.toList() }.toSet()
        assertEquals(effects.size, distinct.size)
        assertEquals(0, synthesizeBusyBoardSfxPcm(SoundEffect.POP).size)
    }

    @Test
    fun nonVehicleEffect_returnsEmptyFromVehicleHelper() {
        assertEquals(0, synthesizeVehicleSfxPcm(SoundEffect.POP).size)
    }

    @Test
    fun staticTrackLifecycle_acceptsNoStaticDataBeforeWrite_andRecoversOnFailures() =
        kotlinx.coroutines.test.runTest {
            val dispatcher = kotlinx.coroutines.test.StandardTestDispatcher(testScheduler)

            class FakeStaticTrack(
                override var state: Int = android.media.AudioTrack.STATE_NO_STATIC_DATA,
                var writeResult: Int? = null,
                var stayNoStaticDataAfterWrite: Boolean = false,
                var reloadResult: Int = android.media.AudioTrack.SUCCESS,
            ) : com.example.audio.StaticTrackHandle {
                override var playState: Int = android.media.AudioTrack.PLAYSTATE_STOPPED
                var writeCalls = 0
                var reloadCalls = 0
                var playCalls = 0
                var stopCalls = 0
                var releaseCalls = 0

                override fun write(samples: ShortArray, offset: Int, size: Int): Int {
                    writeCalls++
                    val result = writeResult ?: size
                    if (result > 0 && !stayNoStaticDataAfterWrite) {
                        state = android.media.AudioTrack.STATE_INITIALIZED
                    }
                    return result
                }

                override fun reloadStaticData(): Int {
                    reloadCalls++
                    return reloadResult
                }

                override fun play() {
                    check(state == android.media.AudioTrack.STATE_INITIALIZED) {
                        "play() called before track initialized (state=$state)"
                    }
                    playCalls++
                    playState = android.media.AudioTrack.PLAYSTATE_PLAYING
                }

                override fun stop() {
                    stopCalls++
                    playState = android.media.AudioTrack.PLAYSTATE_STOPPED
                }

                override fun release() {
                    releaseCalls++
                    state = android.media.AudioTrack.STATE_UNINITIALIZED
                }
            }

            // 1. Drums & cached effects starting in STATE_NO_STATIC_DATA initialize via write() and play
            val createdTracks = mutableListOf<FakeStaticTrack>()
            val synth = com.example.audio.PlayfulSoundSynth(
                staticTrackFactory = { FakeStaticTrack().also { createdTracks += it } },
                noteDispatcher = dispatcher,
                drumDispatcher = dispatcher,
                effectDispatcher = dispatcher,
            )

            synth.playDrum(DrumInstrument.BOOM_DRUM)
            synth.playEffect(SoundEffect.BUS_HONK)
            synth.playMarimbaNote(0)
            testScheduler.runCurrent()

            assertEquals(3, createdTracks.size)
            assertTrue(createdTracks.all { it.writeCalls == 1 && it.playCalls == 1 && it.releaseCalls == 0 })

            // 2. Reload failure stops, releases stale track, and recreates cleanly before playing
            val drumTrack = createdTracks[0]
            drumTrack.reloadResult = android.media.AudioTrack.ERROR_DEAD_OBJECT
            synth.playDrum(DrumInstrument.BOOM_DRUM)
            testScheduler.runCurrent()

            assertEquals(1, drumTrack.reloadCalls)
            assertEquals(1, drumTrack.releaseCalls)
            assertEquals(4, createdTracks.size)
            assertEquals(1, createdTracks[3].playCalls)
            synth.release()

            // 3. Truly uninitialized track releases immediately without write() or play()
            val badTracks = mutableListOf<FakeStaticTrack>()
            val badSynth = com.example.audio.PlayfulSoundSynth(
                staticTrackFactory = {
                    FakeStaticTrack(state = android.media.AudioTrack.STATE_UNINITIALIZED)
                        .also { badTracks += it }
                },
                noteDispatcher = dispatcher,
                drumDispatcher = dispatcher,
                effectDispatcher = dispatcher,
            )
            badSynth.playDrum(DrumInstrument.SNARE)
            testScheduler.runCurrent()
            assertEquals(1, badTracks.size)
            assertEquals(0, badTracks[0].writeCalls)
            assertEquals(0, badTracks[0].playCalls)
            assertEquals(1, badTracks[0].releaseCalls)
            badSynth.release()

            // 4. Negative write or stuck STATE_NO_STATIC_DATA releases without play()
            val writeFailTracks = mutableListOf<FakeStaticTrack>()
            val writeFailSynth = com.example.audio.PlayfulSoundSynth(
                staticTrackFactory = {
                    FakeStaticTrack(writeResult = android.media.AudioTrack.ERROR_BAD_VALUE)
                        .also { writeFailTracks += it }
                },
                noteDispatcher = dispatcher,
                drumDispatcher = dispatcher,
                effectDispatcher = dispatcher,
            )
            writeFailSynth.playEffect(SoundEffect.TRAIN_CHOO)
            testScheduler.runCurrent()
            assertEquals(1, writeFailTracks.size)
            assertEquals(1, writeFailTracks[0].writeCalls)
            assertEquals(0, writeFailTracks[0].playCalls)
            assertEquals(1, writeFailTracks[0].releaseCalls)
            writeFailSynth.release()

            // 5. Positive write count that leaves track stuck in STATE_NO_STATIC_DATA releases without play()
            val stuckTracks = mutableListOf<FakeStaticTrack>()
            val stuckSynth = com.example.audio.PlayfulSoundSynth(
                staticTrackFactory = {
                    FakeStaticTrack(stayNoStaticDataAfterWrite = true)
                        .also { stuckTracks += it }
                },
                noteDispatcher = dispatcher,
                drumDispatcher = dispatcher,
                effectDispatcher = dispatcher,
            )
            stuckSynth.playEffect(SoundEffect.FIRE_TRUCK_BELL)
            testScheduler.runCurrent()
            assertEquals(1, stuckTracks.size)
            assertEquals(1, stuckTracks[0].writeCalls)
            assertEquals(0, stuckTracks[0].playCalls)
            assertEquals(1, stuckTracks[0].releaseCalls)
            stuckSynth.release()
        }
}
