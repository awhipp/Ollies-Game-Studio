package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.audio.VoiceMode
import com.example.ui.SharedPreferencesStudioStore
import com.example.ui.parseStoredVoiceMode
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class StudioPreferencesTest {

    @Test
    fun parseStoredVoiceMode_migratesLegacyValuesAndHandlesFallbacks() {
        assertEquals(VoiceMode.ON, parseStoredVoiceMode("ON"))
        assertEquals(VoiceMode.ON, parseStoredVoiceMode("GENTLE"))
        assertEquals(VoiceMode.ON, parseStoredVoiceMode("NORMAL"))
        assertEquals(VoiceMode.OFF, parseStoredVoiceMode("OFF"))
        assertEquals(VoiceMode.ON, parseStoredVoiceMode(null, defaultValue = VoiceMode.ON))
        assertEquals(VoiceMode.OFF, parseStoredVoiceMode(null, defaultValue = VoiceMode.OFF))
        assertEquals(VoiceMode.ON, parseStoredVoiceMode("UNKNOWN_LEGACY", defaultValue = VoiceMode.ON))
        assertEquals(VoiceMode.OFF, parseStoredVoiceMode("UNKNOWN_LEGACY", defaultValue = VoiceMode.OFF))
    }

    @Test
    fun sharedPreferencesStore_migratesLegacyVoiceModesAndRoundTripsOnOff() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("ollies_studio_preferences", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        val store = SharedPreferencesStudioStore(context)

        // Default when missing
        assertEquals(VoiceMode.ON, store.loadVoiceMode())

        // Legacy GENTLE and NORMAL migrate to ON
        prefs.edit().putString("voice_mode", "GENTLE").commit()
        assertEquals(VoiceMode.ON, store.loadVoiceMode())

        prefs.edit().putString("voice_mode", "NORMAL").commit()
        assertEquals(VoiceMode.ON, store.loadVoiceMode())

        // OFF stays OFF
        prefs.edit().putString("voice_mode", "OFF").commit()
        assertEquals(VoiceMode.OFF, store.loadVoiceMode())

        // Round-trip saves
        store.saveVoiceMode(VoiceMode.ON)
        assertEquals(VoiceMode.ON, store.loadVoiceMode())
        store.saveVoiceMode(VoiceMode.OFF)
        assertEquals(VoiceMode.OFF, store.loadVoiceMode())
    }
}
