package com.example.ui

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.example.audio.VoiceMode

/**
 * Offline persistence contract for parent-configurable studio preferences.
 * Backed by Android SharedPreferences with zero network or extra permissions.
 */
interface StudioPreferencesStore {
    fun loadSoundEffectsEnabled(defaultValue: Boolean = true): Boolean
    fun saveSoundEffectsEnabled(enabled: Boolean)
    fun loadVoiceMode(defaultValue: VoiceMode = VoiceMode.ON): VoiceMode
    fun saveVoiceMode(mode: VoiceMode)
    fun loadFavoriteGameletIds(): Set<String> = emptySet()
    fun saveFavoriteGameletIds(ids: Set<String>) = Unit
    fun loadRecentGameletIds(): List<String> = emptyList()
    fun saveRecentGameletIds(ids: List<String>) = Unit
}

internal fun parseStoredVoiceMode(
    stored: String?,
    defaultValue: VoiceMode = VoiceMode.ON,
): VoiceMode = when (stored) {
    VoiceMode.ON.name, "GENTLE", "NORMAL" -> VoiceMode.ON
    VoiceMode.OFF.name -> VoiceMode.OFF
    else -> defaultValue
}

class SharedPreferencesStudioStore(
    context: Context,
) : StudioPreferencesStore {

    private val prefs: SharedPreferences = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun loadSoundEffectsEnabled(defaultValue: Boolean): Boolean =
        prefs.getBoolean(KEY_SOUND_EFFECTS_ENABLED, defaultValue)

    override fun saveSoundEffectsEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_SOUND_EFFECTS_ENABLED, enabled) }
    }

    override fun loadVoiceMode(defaultValue: VoiceMode): VoiceMode {
        val stored = prefs.getString(KEY_VOICE_MODE, null)
        return parseStoredVoiceMode(stored, defaultValue)
    }

    override fun saveVoiceMode(mode: VoiceMode) {
        prefs.edit { putString(KEY_VOICE_MODE, mode.name) }
    }

    override fun loadFavoriteGameletIds(): Set<String> =
        prefs.getStringSet(KEY_FAVORITE_GAMELET_IDS, emptySet())?.toSet().orEmpty()

    override fun saveFavoriteGameletIds(ids: Set<String>) {
        prefs.edit { putStringSet(KEY_FAVORITE_GAMELET_IDS, ids.toSet()) }
    }

    override fun loadRecentGameletIds(): List<String> {
        val raw = prefs.getString(KEY_RECENT_GAMELET_IDS, null) ?: return emptyList()
        return raw.split(",").map { it.trim() }.filter { it.isNotBlank() }
    }

    override fun saveRecentGameletIds(ids: List<String>) {
        prefs.edit { putString(KEY_RECENT_GAMELET_IDS, ids.joinToString(",")) }
    }

    companion object {
        private const val PREFS_NAME = "ollies_studio_preferences"
        private const val KEY_SOUND_EFFECTS_ENABLED = "sound_effects_enabled"
        private const val KEY_VOICE_MODE = "voice_mode"
        private const val KEY_FAVORITE_GAMELET_IDS = "favorite_gamelet_ids"
        private const val KEY_RECENT_GAMELET_IDS = "recent_gamelet_ids"
    }
}
