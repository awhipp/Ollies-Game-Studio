package com.example.audio

import java.util.Locale

internal const val TTS_FEATURE_NOT_INSTALLED = "notInstalled"

internal data class TtsVoiceCandidate(
    val name: String,
    val locale: Locale,
    val quality: Int,
    val latency: Int,
    val isNetworkConnectionRequired: Boolean,
    val features: Set<String>,
)

/**
 * Selects the best installed offline TTS voice from [candidates].
 *
 * Excludes network-only and not-installed voices, prefers [preferredLocale]
 * (language + country), then other voices sharing [preferredLocale]'s language,
 * then [fallbackLocale] (language + country, then language-only). Tied locale
 * tiers are ranked by highest quality, lowest latency, and deterministic name order.
 */
internal fun selectBestOfflineVoice(
    candidates: List<TtsVoiceCandidate>,
    preferredLocale: Locale = Locale.US,
    fallbackLocale: Locale = Locale.getDefault(),
    notInstalledFeatureKey: String = TTS_FEATURE_NOT_INSTALLED,
): TtsVoiceCandidate? {
    val comparator = compareByDescending<Pair<Int, TtsVoiceCandidate>> { it.first }
        .thenByDescending { it.second.quality }
        .thenBy { it.second.latency }
        .thenBy { it.second.name }

    return candidates
        .asSequence()
        .filter { !it.isNetworkConnectionRequired && notInstalledFeatureKey !in it.features }
        .mapNotNull { candidate ->
            val tier = offlineVoiceLocaleTier(
                candidateLocale = candidate.locale,
                preferredLocale = preferredLocale,
                fallbackLocale = fallbackLocale,
            ) ?: return@mapNotNull null
            tier to candidate
        }
        .minWithOrNull(comparator)
        ?.second
}

private fun offlineVoiceLocaleTier(
    candidateLocale: Locale,
    preferredLocale: Locale,
    fallbackLocale: Locale,
): Int? {
    if (candidateLocale.language.equals(preferredLocale.language, ignoreCase = true)) {
        return if (
            preferredLocale.country.isNotBlank() &&
            candidateLocale.country.equals(preferredLocale.country, ignoreCase = true)
        ) {
            3
        } else {
            2
        }
    }
    if (candidateLocale.language.equals(fallbackLocale.language, ignoreCase = true)) {
        return if (
            fallbackLocale.country.isNotBlank() &&
            candidateLocale.country.equals(fallbackLocale.country, ignoreCase = true)
        ) {
            1
        } else {
            0
        }
    }
    return null
}
