package com.example

import com.example.audio.TTS_FEATURE_NOT_INSTALLED
import com.example.audio.TtsVoiceCandidate
import com.example.audio.selectBestOfflineVoice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Locale

class TtsVoiceSelectorTest {

    private fun voice(
        name: String,
        locale: Locale,
        quality: Int = 300,
        latency: Int = 300,
        network: Boolean = false,
        features: Set<String> = emptySet(),
    ) = TtsVoiceCandidate(
        name = name,
        locale = locale,
        quality = quality,
        latency = latency,
        isNetworkConnectionRequired = network,
        features = features,
    )

    @Test
    fun excludesNetworkAndNotInstalledVoices() {
        val candidates = listOf(
            voice("us-network", Locale.US, quality = 500, latency = 100, network = true),
            voice(
                "us-missing",
                Locale.US,
                quality = 500,
                latency = 100,
                features = setOf(TTS_FEATURE_NOT_INSTALLED),
            ),
            voice("us-offline", Locale.US, quality = 300, latency = 300),
        )

        val selected = selectBestOfflineVoice(candidates, preferredLocale = Locale.US, fallbackLocale = Locale.US)
        assertEquals("us-offline", selected?.name)
    }

    @Test
    fun prefersUsEnglishOverHigherQualityOtherEnglish() {
        val candidates = listOf(
            voice("gb-very-high", Locale.UK, quality = 500, latency = 100),
            voice("us-normal", Locale.US, quality = 300, latency = 400),
        )

        val selected = selectBestOfflineVoice(candidates, preferredLocale = Locale.US, fallbackLocale = Locale.UK)
        assertEquals("us-normal", selected?.name)
    }

    @Test
    fun prefersOtherEnglishOverFallbackLocale() {
        val candidates = listOf(
            voice("fr-very-high", Locale.FRANCE, quality = 500, latency = 100),
            voice("en-au-normal", Locale.forLanguageTag("en-AU"), quality = 300, latency = 400),
        )

        val selected = selectBestOfflineVoice(candidates, preferredLocale = Locale.US, fallbackLocale = Locale.FRANCE)
        assertEquals("en-au-normal", selected?.name)
    }

    @Test
    fun fallsBackToFallbackLocaleWhenNoEnglishOfflineVoiceExists() {
        val candidates = listOf(
            voice("en-us-network", Locale.US, quality = 500, network = true),
            voice("fr-ca-high", Locale.CANADA_FRENCH, quality = 500, latency = 100),
            voice("fr-fr-normal", Locale.FRANCE, quality = 300, latency = 300),
        )

        val selected = selectBestOfflineVoice(candidates, preferredLocale = Locale.US, fallbackLocale = Locale.FRANCE)
        assertEquals("fr-fr-normal", selected?.name)
    }

    @Test
    fun fallsBackToFallbackLanguageOnlyWhenCountryVoiceUnavailable() {
        val candidates = listOf(
            voice("fr-ca-low", Locale.CANADA_FRENCH, quality = 200, latency = 300),
            voice("fr-be-high", Locale.forLanguageTag("fr-BE"), quality = 400, latency = 250),
            voice("de-de-very-high", Locale.GERMANY, quality = 500, latency = 100),
        )

        val selected = selectBestOfflineVoice(candidates, preferredLocale = Locale.US, fallbackLocale = Locale.FRANCE)
        assertEquals("fr-be-high", selected?.name)
    }

    @Test
    fun ranksTiedLocaleTierByQualityThenLatencyThenName() {
        val candidates = listOf(
            voice("us-normal", Locale.US, quality = 300, latency = 100),
            voice("us-high-slow", Locale.US, quality = 400, latency = 350),
            voice("us-high-fast-b", Locale.US, quality = 400, latency = 200),
            voice("us-high-fast-a", Locale.US, quality = 400, latency = 200),
        )

        val selected = selectBestOfflineVoice(candidates, preferredLocale = Locale.US, fallbackLocale = Locale.US)
        assertEquals("us-high-fast-a", selected?.name)
    }

    @Test
    fun returnsNullWhenEmptyOrNoMatchingLocale() {
        assertNull(selectBestOfflineVoice(emptyList(), preferredLocale = Locale.US, fallbackLocale = Locale.FRANCE))

        val onlyGerman = listOf(voice("de-offline", Locale.GERMANY, quality = 500, latency = 100))
        assertNull(selectBestOfflineVoice(onlyGerman, preferredLocale = Locale.US, fallbackLocale = Locale.FRANCE))
    }
}
