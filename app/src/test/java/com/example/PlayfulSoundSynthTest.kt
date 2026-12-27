package com.example

import com.example.audio.SoundEffect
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
    fun nonVehicleEffect_returnsEmptyFromVehicleHelper() {
        assertEquals(0, synthesizeVehicleSfxPcm(SoundEffect.POP).size)
    }
}
