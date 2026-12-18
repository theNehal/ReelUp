package com.reelup.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.compose.ContentFrame

private val CreateBlack = Color(0xFF08080B)
private val CreateWhite = Color(0xFFF8F7FA)
private val CreateMuted = Color(0xFFD0CDD5)
private val CreateField = Color(0xFF201F26)
private val CreatePink = Color(0xFFFF477E)

private val SuggestedHashtags = listOf("#travel", "#dayinmylife", "#reelup", "#behindthescenes")

/** Lets a user choose a video and prepare a local Reel draft. */
@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun CreateScreen() {
    var selectedVideoUri by remember { mutableStateOf<Uri?>(null) }
    var caption by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var isPlaying by remember { mutableStateOf(false) }
    var isBuffering by remember { mutableStateOf(false) }
    var playbackError by remember { mutableStateOf<String?>(null) }
    var postMessage by remember { mutableStateOf<String?>(null) }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val player = remember(context) {
        ExoPlayer.Builder(context.applicationContext).build()
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            selectedVideoUri = uri
            postMessage = null
        }
    }

    LaunchedEffect(selectedVideoUri) {
        player.pause()
        player.clearMediaItems()
        isPlaying = false
        playbackError = null

        selectedVideoUri?.let { uri ->
            isBuffering = true
            player.setMediaItem(MediaItem.fromUri(uri))
            player.prepare()
            player.play()
        }
    }

    DisposableEffect(player, lifecycleOwner) {
        var resumeAfterStop = false
        val playerListener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
                if (playing) playbackError = null
            }

            override fun onPlayerError(error: PlaybackException) {
                isBuffering = false
                isPlaying = false
                playbackError = error.localizedMessage ?: "This video couldn't be previewed."
            }
        }
        val lifecycleObserver = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> {
                    if (resumeAfterStop && player.mediaItemCount > 0) player.play()
                }

                Lifecycle.Event.ON_STOP -> {
                    resumeAfterStop = player.playWhenReady
                    player.pause()
                }

                else -> Unit
            }
        }

        player.addListener(playerListener)
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            player.removeListener(playerListener)
            player.release()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CreateBlack)
            .verticalScroll(rememberScrollState())
            .padding(start = 18.dp, top = 18.dp, end = 18.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Create Reel",
            color = CreateWhite,
            fontSize = 25.sp,
            fontWeight = FontWeight.Bold
        )

        if (selectedVideoUri == null) {
            VideoSelectionArea(onClick = { videoPicker.launch("video/*") })
        } else {
            VideoPreview(
                player = player,
                isPlaying = isPlaying,
                isBuffering = isBuffering,
                errorMessage = playbackError,
                onClick = {
                    if (player.playWhenReady) player.pause() else player.play()
                },
                onChooseAnother = { videoPicker.launch("video/*") }
            )
        }

        OutlinedTextField(
            value = caption,
            onValueChange = {
                caption = it
                postMessage = null
            },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Write a caption...", color = CreateMuted) },
            minLines = 3,
            maxLines = 5,
            shape = RoundedCornerShape(16.dp),
            colors = createFieldColors()
        )

        OutlinedTextField(
            value = location,
            onValueChange = { location = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Add a location", color = CreateMuted) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            colors = createFieldColors()
        )

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Suggestions",
                color = CreateWhite,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SuggestedHashtags.forEach { hashtag ->
                    Text(
                        text = hashtag,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(CreateField)
                            .clickable {
                                caption = addHashtag(caption, hashtag)
                                postMessage = null
                            }
                            .padding(horizontal = 13.dp, vertical = 9.dp),
                        color = Color(0xFFFF91B1),
                        fontSize = 13.sp
                    )
                }
            }
        }

        Button(
            onClick = { postMessage = "Your Reel draft is ready. Posting will be available soon." },
            enabled = selectedVideoUri != null,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = CreatePink,
                contentColor = CreateWhite,
                disabledContainerColor = Color(0xFF3A343A),
                disabledContentColor = Color(0xFF908991)
            )
        ) {
            Text(text = "Post", fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }

        postMessage?.let { message ->
            Text(text = message, color = CreateMuted, fontSize = 13.sp)
        }
    }
}

@Composable
private fun VideoSelectionArea(onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(290.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF25212D), Color(0xFF17161C), Color(0xFF30202B))
                )
            )
            .clickable(onClick = onClick)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(76.dp)
                .clip(CircleShape)
                .background(Color(0x26FF477E)),
            contentAlignment = Alignment.Center
        ) {
            Text(text = "▶", color = CreatePink, fontSize = 34.sp)
        }
        Text(
            text = "Select video from gallery",
            modifier = Modifier.padding(top = 18.dp),
            color = CreateWhite,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = "Choose a clip to start your Reel",
            modifier = Modifier.padding(top = 7.dp),
            color = CreateMuted,
            fontSize = 13.sp
        )
    }
}

@Composable
private fun VideoPreview(
    player: ExoPlayer,
    isPlaying: Boolean,
    isBuffering: Boolean,
    errorMessage: String?,
    onClick: () -> Unit,
    onChooseAnother: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(330.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xFF17161C))
    ) {
        ContentFrame(
            player = player,
            modifier = Modifier
                .fillMaxSize()
                .clickable(onClick = onClick),
            contentScale = ContentScale.Crop
        )

        if (isBuffering) {
            CircularProgressIndicator(
                modifier = Modifier.align(Alignment.Center),
                color = CreateWhite
            )
        }

        errorMessage?.let { message ->
            Text(
                text = message,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color(0xCC15141A))
                    .padding(12.dp),
                color = CreateWhite,
                fontSize = 13.sp
            )
        }

        if (!isPlaying && !isBuffering && errorMessage == null) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(Color(0x88404048))
                    .clickable(onClick = onClick),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "▶", color = CreateWhite, fontSize = 24.sp)
            }
        }

        Text(
            text = "Change video",
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(12.dp)
                .clip(RoundedCornerShape(50))
                .background(Color(0xAA15141A))
                .clickable(onClick = onChooseAnother)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            color = CreateWhite,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun createFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = CreateWhite,
    unfocusedTextColor = CreateWhite,
    cursorColor = CreatePink,
    focusedContainerColor = CreateField,
    unfocusedContainerColor = CreateField,
    focusedBorderColor = CreatePink,
    unfocusedBorderColor = Color(0xFF393640),
    focusedPlaceholderColor = CreateMuted,
    unfocusedPlaceholderColor = CreateMuted
)

private fun addHashtag(caption: String, hashtag: String): String {
    if (caption.contains(hashtag, ignoreCase = true)) return caption
    return if (caption.isBlank()) hashtag else "${caption.trimEnd()} $hashtag"
}
