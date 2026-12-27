package com.example.gamelets

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos

const val MAX_FRAME_DT_SEC: Float = 0.05f

/**
 * Shared Compose frame-loop helper for animated/physics gamelets so every
 * simulation uses the same clamped delta-time contract.
 */
@Composable
fun LaunchFrameTicker(
    onTick: (dtSec: Float) -> Unit,
) {
    val currentOnTick by rememberUpdatedState(onTick)
    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            val nowNanos = withFrameNanos { it }
            if (lastNanos != 0L) {
                val dtSec = ((nowNanos - lastNanos) / 1_000_000_000f)
                    .coerceIn(0f, MAX_FRAME_DT_SEC)
                if (dtSec > 0f) {
                    currentOnTick(dtSec)
                }
            }
            lastNanos = nowNanos
        }
    }
}
