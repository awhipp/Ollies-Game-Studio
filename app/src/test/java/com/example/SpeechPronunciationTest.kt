package com.example

import com.example.audio.SpeechPronunciation
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class SpeechPronunciationTest {

    @Test
    fun overridesDinoCaseInsensitivelyForEnglishLocales() {
        assertEquals("Dyno", SpeechPronunciation.resolve("Dino", Locale.US))
        assertEquals("Dyno", SpeechPronunciation.resolve("dino", Locale.US))
        assertEquals("Dyno", SpeechPronunciation.resolve(" DINO ", Locale.UK))
    }

    @Test
    fun skipsOverrideForNonEnglishLocales() {
        assertEquals("Dino", SpeechPronunciation.resolve("Dino", Locale.FRENCH))
        assertEquals("Dino", SpeechPronunciation.resolve("Dino", Locale.GERMAN))
    }

    @Test
    fun leavesUnrelatedAndCompoundStringsUntouched() {
        listOf("Dog", "Fire Truck", "11", "Dinosaurs", "Dino toy", "Voice On").forEach { word ->
            assertEquals(word, SpeechPronunciation.resolve(word, Locale.US))
        }
    }
}
