package com.example

import com.example.audio.ItemSound
import com.example.audio.synthesizeAnimalPcm
import com.example.gamelets.abcsoundboard.AbcCatalog
import com.example.gamelets.abcsoundboard.AbcRows
import com.example.gamelets.abcsoundboard.AbcSoundboardState
import com.example.gamelets.abcsoundboard.tapAbcLetter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AbcSoundboardStateTest {

    @Test
    fun catalog_isAlphabeticalInThreeRows_withTwentySixUniqueSounds() {
        assertEquals(('A'..'Z').toList(), AbcCatalog.map { it.letter })
        assertEquals(listOf(9, 9, 8), AbcRows.map { it.size })
        assertEquals(26, AbcCatalog.map { it.sound }.toSet().size)
        AbcCatalog.mapNotNull { it.sound as? ItemSound.Animal }.forEach {
            assertTrue("No PCM for ${it.id}", synthesizeAnimalPcm(it.id).isNotEmpty())
        }
    }

    @Test
    fun tap_selectsLetterAndRetriggersBounceOnRepeat() {
        val first = tapAbcLetter(AbcSoundboardState(), 'E')
        val again = tapAbcLetter(first, 'E')
        assertEquals('E', again.selected)
        assertEquals(2, again.tapCount)
    }
}
