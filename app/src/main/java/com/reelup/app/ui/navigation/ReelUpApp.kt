package com.reelup.app.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.media3.common.util.UnstableApi
import com.reelup.app.ui.components.ReelUpBottomBar
import com.reelup.app.ui.screens.ReelVideoSource
import com.reelup.app.ui.screens.CreateScreen
import com.reelup.app.ui.screens.ReelsScreen
import com.reelup.app.ui.screens.SearchScreen

private val AppBlack = Color(0xFF08080B)
private val AppWhite = Color(0xFFF8F7FA)

/** App-level screen selection and shared navigation bar. */
@UnstableApi
@Composable
fun ReelUpApp(videoSource: ReelVideoSource = ReelVideoSource.REMOTE) {
    var selectedDestination by remember { mutableStateOf(AppDestination.HOME) }

    Box(modifier = Modifier.fillMaxSize().background(AppBlack)) {
        when (selectedDestination) {
            AppDestination.HOME -> ReelsScreen(videoSource = videoSource)
            AppDestination.SEARCH -> SearchScreen()
            AppDestination.CREATE -> CreateScreen()
            else -> DestinationPlaceholder(destination = selectedDestination)
        }

        ReelUpBottomBar(
            selectedDestination = selectedDestination,
            onDestinationSelected = { selectedDestination = it },
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun DestinationPlaceholder(destination: AppDestination) {
    Box(
        modifier = Modifier.fillMaxSize().background(AppBlack),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "${destination.label} is coming soon.",
            color = AppWhite,
            fontSize = 18.sp,
            fontWeight = FontWeight.Medium
        )
    }
}
