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
    fun loadVoiceMode(defaultValue: VoiceMode = VoiceMode.GENTLE): VoiceMode
    fun saveVoiceMode(mode: VoiceMode)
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
        val stored = prefs.getString(KEY_VOICE_MODE, null) ?: return defaultValue
        return VoiceMode.entries.firstOrNull { it.name == stored } ?: defaultValue
    }

    override fun saveVoiceMode(mode: VoiceMode) {
        prefs.edit { putString(KEY_VOICE_MODE, mode.name) }
    }

    companion object {
        private const val PREFS_NAME = "ollies_studio_preferences"
        private const val KEY_SOUND_EFFECTS_ENABLED = "sound_effects_enabled"
        private const val KEY_VOICE_MODE = "voice_mode"
    }
}
