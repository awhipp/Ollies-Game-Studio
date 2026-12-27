package com.example.audio

import java.util.Locale

/**
 * Maps bare English display labels to speech-only phonetic respellings so
 * visible UI labels and TalkBack contentDescriptions stay unchanged in strings.xml.
 *
 * Overrides are guarded to English locales so future translations are never
 * altered by English phonetic hints.
 */
internal object SpeechPronunciation {
    private val ENGLISH_OVERRIDES: Map<String, String> = mapOf(
        "dino" to "Dyno",
    )

    fun resolve(text: String, locale: Locale = Locale.US): String {
        if (!locale.language.equals("en", ignoreCase = true)) {
            return text
        }
        val key = text.trim().lowercase(Locale.ROOT)
        return ENGLISH_OVERRIDES[key] ?: text
    }
}
