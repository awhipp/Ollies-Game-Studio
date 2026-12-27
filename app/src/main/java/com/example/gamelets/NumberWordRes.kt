package com.example.gamelets

import android.content.res.Resources
import androidx.annotation.StringRes
import com.example.R

/**
 * Shared spoken word resources for numbers 1..10, reused by Bubble Pop and
 * Counting Jar so spoken counting stays consistent across the studio.
 * Returns null outside 1..10 so callers never silently say "One" for 11+.
 */
@StringRes
fun numberWordResIdOrNull(number: Int): Int? = when (number) {
    1 -> R.string.number_1
    2 -> R.string.number_2
    3 -> R.string.number_3
    4 -> R.string.number_4
    5 -> R.string.number_5
    6 -> R.string.number_6
    7 -> R.string.number_7
    8 -> R.string.number_8
    9 -> R.string.number_9
    10 -> R.string.number_10
    else -> null
}

/**
 * Formats any positive count for TTS speech: uses curated number word resources
 * for 1..10 and falls back to the decimal string ("11", "42", ...) for endless
 * counting beyond 10.
 */
fun formatCountForSpeech(resources: Resources, count: Int): String =
    numberWordResIdOrNull(count)?.let(resources::getString) ?: count.toString()
