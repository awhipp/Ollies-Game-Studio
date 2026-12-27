package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.audio.StudioAudioEngine
import com.example.ui.OlliesStudioApp
import com.example.ui.SharedPreferencesStudioStore
import com.example.ui.StudioViewModel
import com.example.ui.theme.OlliesStudioTheme

class MainActivity : ComponentActivity() {

    private lateinit var audioEngine: StudioAudioEngine
    private lateinit var preferencesStore: SharedPreferencesStudioStore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
            ),
        )
        preferencesStore = SharedPreferencesStudioStore(applicationContext)
        audioEngine = StudioAudioEngine(applicationContext)

        setContent {
            OlliesStudioTheme {
                val studioViewModel: StudioViewModel = viewModel(
                    factory = StudioViewModel.factory(preferencesStore),
                )
                OlliesStudioApp(
                    audioEngine = audioEngine,
                    onLockedStateChanged = { isLocked ->
                        updateImmersiveMode(isLocked)
                    },
                    viewModel = studioViewModel,
                )
            }
        }
    }

    private fun updateImmersiveMode(immersive: Boolean) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (immersive) {
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    override fun onDestroy() {
        if (::audioEngine.isInitialized) {
            audioEngine.release()
        }
        super.onDestroy()
    }
}
