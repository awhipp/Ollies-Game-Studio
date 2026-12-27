package com.example

import com.example.audio.synthesizeAnimalPcm
import com.example.gamelets.learn.AllAnimalIds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AnimalSoundSynthTest {

    @Test
    fun allEightAnimals_synthesizeDistinctNonEmptyBoundedPcm() {
        val waveforms = AllAnimalIds.associateWith { synthesizeAnimalPcm(it) }
        assertEquals(8, waveforms.size)

        waveforms.forEach { (animalId, samples) ->
            assertTrue("Expected non-empty PCM for $animalId", samples.isNotEmpty())
            val peak = samples.maxOf { kotlin.math.abs(it.toInt()) }
            assertTrue("Expected audible peak for $animalId (got $peak)", peak > 1000)
            assertTrue("Expected no clipping for $animalId (got $peak)", peak <= Short.MAX_VALUE)
        }

        // Every animal sound should be uniquely synthesized
        val distinctContents = waveforms.values.map { it.toList() }.toSet()
        assertEquals(8, distinctContents.size)
    }

    @Test
    fun unknownAnimalId_returnsEmptyArraySafely() {
        assertEquals(0, synthesizeAnimalPcm("unicorn").size)
    }
}
