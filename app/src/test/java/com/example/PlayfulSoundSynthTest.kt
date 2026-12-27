package com.example

import com.example.audio.DrumInstrument
import com.example.audio.SoundEffect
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
    fun nonVehicleEffect_returnsEmptyFromVehicleHelper() {
        assertEquals(0, synthesizeVehicleSfxPcm(SoundEffect.POP).size)
    }
}
