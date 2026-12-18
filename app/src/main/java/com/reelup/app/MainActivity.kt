package com.reelup.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowCompat
import com.reelup.app.ui.screens.ReelsScreen
import com.reelup.app.ui.screens.ReelVideoSource
import com.reelup.app.ui.theme.ReelUpTheme

@androidx.media3.common.util.UnstableApi
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }

        val videoSource = if (intent.getStringExtra(EXTRA_VIDEO_SOURCE) == "local") {
            ReelVideoSource.LOCAL
        } else {
            ReelVideoSource.REMOTE
        }

        setContent {
            ReelUpTheme(darkTheme = true, dynamicColor = false) {
                ReelsScreen(videoSource = videoSource)
            }
        }
    }

    private companion object {
        const val EXTRA_VIDEO_SOURCE = "reelup.performance.source"
    }
}
