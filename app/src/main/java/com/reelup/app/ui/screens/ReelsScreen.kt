package com.reelup.app.ui.screens

import android.os.Build
import android.net.Uri
import android.os.SystemClock
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.C
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Format
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DecoderReuseEvaluation
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.exoplayer.source.LoadEventInfo
import androidx.media3.exoplayer.source.MediaLoadData
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.ui.compose.ContentFrame
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

private val ScreenBlack = Color(0xFF08080B)
private val SoftWhite = Color(0xFFF8F7FA)
private val MutedWhite = Color(0xFFD0CDD5)
private val AccentPink = Color(0xFFFF477E)
private const val PORTRAIT_SAMPLE_URL =
    "https://raw.githubusercontent.com/vibeappspro/dummy-data/main/videos/sample-video-portrait-480p.mp4"

private data class Reel(
    val id: String,
    val videoUrl: String,
    val creatorName: String,
    val caption: String,
    val audioTitle: String,
    val likeCount: Int,
    val commentCount: String
)

private val SampleReels = listOf(
    Reel(
        id = "maya-trail",
        videoUrl = PORTRAIT_SAMPLE_URL,
        creatorName = "maya.creates",
        caption = "Chasing the last light ✨ little moments, big feelings.",
        audioTitle = "Maya Chen · Original audio",
        likeCount = 1284,
        commentCount = "86"
    ),
    Reel(
        id = "leo-bridge",
        videoUrl = "https://raw.githubusercontent.com/kodewright/dummy-data/main/videos/sample-video-landscape-480p.mp4",
        creatorName = "leo.frames",
        caption = "A quiet evening above the city 🌉",
        audioTitle = "Leo Park · Golden hour",
        likeCount = 2451,
        commentCount = "142"
    ),
    Reel(
        id = "nina-flower",
        videoUrl = "https://interactive-examples.mdn.mozilla.net/media/cc0-videos/flower.mp4",
        creatorName = "nina.outside",
        caption = "A tiny reminder to stop and look around 🌼",
        audioTitle = "Nina · Sunday morning",
        likeCount = 903,
        commentCount = "37"
    )
)

enum class ReelVideoSource {
    REMOTE,
    LOCAL
}

private sealed interface LocalClipState {
    data object Loading : LocalClipState
    data class Ready(val uri: Uri) : LocalClipState
    data class Failed(val message: String) : LocalClipState
}

@UnstableApi
@Composable
fun ReelsScreen(videoSource: ReelVideoSource = ReelVideoSource.REMOTE) {
    var isMuted by remember { mutableStateOf(true) }
    var isPlaying by remember { mutableStateOf(false) }
    var isBuffering by remember { mutableStateOf(true) }
    var playbackError by remember { mutableStateOf<String?>(null) }
    val likedReelIds = remember { mutableStateMapOf<String, Boolean>() }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val pagerState = rememberPagerState(pageCount = { SampleReels.size })
    // Keep the active video bound to the page that has fully settled. Using
    // currentPage here can move ContentFrame's native video surface halfway
    // through a drag and interrupt the pager's snap gesture.
    val activePage by remember(pagerState) { derivedStateOf { pagerState.settledPage } }
    val activeReel = SampleReels[activePage.coerceIn(SampleReels.indices)]
    val isLiked = likedReelIds[activeReel.id] ?: false
    val likeCount = activeReel.likeCount + if (isLiked) 1 else 0
    var localRetryCount by remember(videoSource, activeReel.id) { mutableStateOf(0) }
    val localClipState by produceState<LocalClipState>(
        initialValue = LocalClipState.Loading,
        key1 = videoSource,
        key2 = activeReel.id,
        key3 = localRetryCount
    ) {
        if (videoSource == ReelVideoSource.LOCAL) {
            value = LocalClipState.Loading
            value = try {
                withContext(Dispatchers.IO) {
                    LocalClipState.Ready(
                        downloadTestClip(
                            context = context.applicationContext,
                            reelId = activeReel.id,
                            videoUrl = activeReel.videoUrl
                        )
                    )
                }
            } catch (error: Exception) {
                LocalClipState.Failed(error.localizedMessage ?: "Couldn't prepare the local test clip.")
            }
        }
    }
    val mediaUri = when (videoSource) {
        ReelVideoSource.REMOTE -> Uri.parse(activeReel.videoUrl)
        ReelVideoSource.LOCAL -> (localClipState as? LocalClipState.Ready)?.uri
    }

    // One remembered player serves the active page, so swiping doesn't create
    // several decoders or let an off-screen reel continue playing.
    val player = remember(context) {
        createReelPlayer(context.applicationContext)
    }

    LaunchedEffect(activeReel.id, mediaUri) {
        isBuffering = true
        isPlaying = false
        playbackError = null
        player.pause()

        if (mediaUri == null) {
            player.clearMediaItems()
        } else {
            player.setMediaItem(
                MediaItem.Builder()
                    .setMediaId(activeReel.id)
                    .setUri(mediaUri)
                    .build()
            )
            player.volume = if (isMuted) 0f else 1f
            player.prepare()
            if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                player.play()
            }
        }
    }

    DisposableEffect(player, lifecycleOwner) {
        var resumeAfterStop = true
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) playbackError = null
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
                if (playing) {
                    isBuffering = false
                    playbackError = null
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                isBuffering = false
                playbackError = error.localizedMessage ?: "This video couldn't be played."
            }
        }
        val analyticsListener = ReelPlaybackAnalyticsListener(
            sourceName = videoSource.name.lowercase(),
            playerCreatedAtMs = SystemClock.elapsedRealtime()
        )
        val lifecycleObserver = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> {
                    if (player.mediaItemCount > 0 && player.playbackState == Player.STATE_IDLE) {
                        player.prepare()
                    }
                    if (resumeAfterStop && player.mediaItemCount > 0) player.playWhenReady = true
                }

                Lifecycle.Event.ON_STOP -> {
                    resumeAfterStop = player.playWhenReady
                    player.pause()
                }

                else -> Unit
            }
        }

        player.addListener(listener)
        player.addAnalyticsListener(analyticsListener)
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            player.removeListener(listener)
            player.removeAnalyticsListener(analyticsListener)
            analyticsListener.logSummary()
            player.release()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBlack)
    ) {
        VerticalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            userScrollEnabled = true,
            key = { page -> SampleReels[page].id }
        ) { page ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ScreenBlack)
                    // Keep tap-to-toggle on the Compose page container. Putting
                    // clickable directly on ContentFrame's native video surface
                    // can compete with the pager's vertical drag handling.
                    .clickable {
                        if (player.playWhenReady) player.pause() else player.play()
                    }
            ) {
                if (page == activePage && mediaUri != null) {
                    ContentFrame(
                        player = player,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                        shutter = { Box(Modifier.fillMaxSize().background(ScreenBlack)) }
                    )
                }

                // Keep the existing gradient over whichever page is active.
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color(0x6607070A),
                                0.35f to Color.Transparent,
                                0.58f to Color.Transparent,
                                1f to Color(0xE607070A)
                            )
                        )
                )
            }
        }

        PlaybackFeedback(
            isPlaying = isPlaying,
            isBuffering = (isBuffering || (videoSource == ReelVideoSource.LOCAL && mediaUri == null)) &&
                localClipState !is LocalClipState.Failed,
            errorMessage = playbackError ?: (localClipState as? LocalClipState.Failed)?.message,
            onRetry = {
                playbackError = null
                isBuffering = true
                if (videoSource == ReelVideoSource.LOCAL && mediaUri == null) {
                    localRetryCount += 1
                } else {
                    player.prepare()
                    player.play()
                }
            },
            modifier = Modifier.align(Alignment.Center)
        )

        FeedHeader(modifier = Modifier.align(Alignment.TopCenter))

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 14.dp, bottom = 78.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            CreatorDetails(
                creatorName = activeReel.creatorName,
                caption = activeReel.caption,
                audioTitle = activeReel.audioTitle,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(12.dp))
            ActionPanel(
                likeCount = likeCount,
                isLiked = isLiked,
                commentCount = activeReel.commentCount,
                onLikeClick = { likedReelIds[activeReel.id] = !isLiked },
                isMuted = isMuted,
                onMuteClick = {
                    isMuted = !isMuted
                    player.volume = if (isMuted) 0f else 1f
                }
            )
        }

        BottomNavigationBar(modifier = Modifier.align(Alignment.BottomCenter))
    }
}

private fun createReelPlayer(context: android.content.Context): ExoPlayer {
    val renderersFactory = DefaultRenderersFactory(context)

    // This API 37 emulator's goldfish H.264 decoder fails on valid MP4 samples.
    // Prefer Android's software H.264 decoder in the emulator; use normal device
    // decoder selection everywhere else.
    if (Build.FINGERPRINT.contains("sdk_gphone")) {
        val defaultSelector = MediaCodecSelector.DEFAULT
        renderersFactory.setMediaCodecSelector(
            MediaCodecSelector { mimeType, requiresSecureDecoder, requiresTunnelingDecoder ->
                val decoders = defaultSelector.getDecoderInfos(
                    mimeType,
                    requiresSecureDecoder,
                    requiresTunnelingDecoder
                )
                if (mimeType == MimeTypes.VIDEO_H264) {
                    val softwareAvcDecoders = decoders.filter { it.name == "c2.android.avc.decoder" }
                    softwareAvcDecoders + decoders.filterNot { it in softwareAvcDecoders }
                } else {
                    decoders
                }
            }
        )
    }

    return ExoPlayer.Builder(context, renderersFactory).build().apply {
        repeatMode = Player.REPEAT_MODE_ONE
        volume = 0f
    }
}

private fun downloadTestClip(
    context: android.content.Context,
    reelId: String,
    videoUrl: String
): Uri {
    val targetFile = File(context.filesDir, "reelup-$reelId.mp4")
    if (targetFile.isFile && targetFile.length() > 0L) {
        Log.i(
            PERF_LOG_TAG,
            "local_file_ready reelId=$reelId cached=true bytes=${targetFile.length()}"
        )
        return Uri.fromFile(targetFile)
    }

    val temporaryFile = File(context.filesDir, "reelup-$reelId.mp4.part")
    val dataSource = DefaultHttpDataSource.Factory().createDataSource()
    val downloadStartedAtMs = SystemClock.elapsedRealtime()
    var bytesDownloaded = 0L
    Log.i(PERF_LOG_TAG, "local_copy_start reelId=$reelId uri=$videoUrl")

    try {
        dataSource.open(DataSpec(Uri.parse(videoUrl)))
        FileOutputStream(temporaryFile).use { output ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val bytesRead = dataSource.read(buffer, 0, buffer.size)
                if (bytesRead == C.RESULT_END_OF_INPUT) break
                output.write(buffer, 0, bytesRead)
                bytesDownloaded += bytesRead
            }
        }
        dataSource.close()
        check(temporaryFile.length() > 0L) { "The downloaded video file was empty." }
        if (targetFile.exists()) targetFile.delete()
        check(temporaryFile.renameTo(targetFile)) { "Couldn't save the local video file." }

        val downloadDurationMs = SystemClock.elapsedRealtime() - downloadStartedAtMs
        Log.i(
            PERF_LOG_TAG,
            "local_copy_complete reelId=$reelId durationMs=$downloadDurationMs bytes=$bytesDownloaded"
        )
        return Uri.fromFile(targetFile)
    } catch (error: Exception) {
        runCatching { dataSource.close() }
        temporaryFile.delete()
        Log.e(
            PERF_LOG_TAG,
            "local_copy_error reelId=$reelId message=${error.localizedMessage}",
            error
        )
        throw error
    }
}

private const val PERF_LOG_TAG = "ReelPerf"

@UnstableApi
private class ReelPlaybackAnalyticsListener(
    private val sourceName: String,
    private val playerCreatedAtMs: Long
) : AnalyticsListener {
    private var bufferingStartedAtMs: Long? = null
    private var totalBufferingMs = 0L
    private var bufferingEvents = 0
    private var firstFrameAtMs: Long? = null
    private var totalDroppedFrames = 0
    private var loadEvents = 0
    private var totalLoadedBytes = 0L
    private var totalLoadDurationMs = 0L
    private var playbackErrors = 0

    override fun onPlaybackStateChanged(
        eventTime: AnalyticsListener.EventTime,
        playbackState: Int
    ) {
        val now = SystemClock.elapsedRealtime()
        if (playbackState == Player.STATE_BUFFERING && bufferingStartedAtMs == null) {
            bufferingStartedAtMs = now
            bufferingEvents++
            Log.i(PERF_LOG_TAG, "source=$sourceName buffer_start elapsedMs=${now - playerCreatedAtMs}")
        } else if (playbackState != Player.STATE_BUFFERING) {
            bufferingStartedAtMs?.let { startedAt ->
                val durationMs = now - startedAt
                totalBufferingMs += durationMs
                bufferingStartedAtMs = null
                Log.i(PERF_LOG_TAG, "source=$sourceName buffer_end durationMs=$durationMs")
            }
        }
    }

    override fun onLoadStarted(
        eventTime: AnalyticsListener.EventTime,
        loadEventInfo: LoadEventInfo,
        mediaLoadData: MediaLoadData,
        retryCount: Int
    ) {
        Log.i(
            PERF_LOG_TAG,
            "source=$sourceName load_start retryCount=$retryCount uri=${loadEventInfo.uri} " +
                "dataType=${mediaLoadData.dataType}"
        )
    }

    override fun onLoadCompleted(
        eventTime: AnalyticsListener.EventTime,
        loadEventInfo: LoadEventInfo,
        mediaLoadData: MediaLoadData
    ) {
        loadEvents++
        totalLoadedBytes += loadEventInfo.bytesLoaded
        totalLoadDurationMs += loadEventInfo.loadDurationMs
        Log.i(
            PERF_LOG_TAG,
            "source=$sourceName load_complete durationMs=${loadEventInfo.loadDurationMs} " +
                "bytes=${loadEventInfo.bytesLoaded} uri=${loadEventInfo.uri}"
        )
    }

    override fun onLoadError(
        eventTime: AnalyticsListener.EventTime,
        loadEventInfo: LoadEventInfo,
        mediaLoadData: MediaLoadData,
        error: java.io.IOException,
        wasCanceled: Boolean
    ) {
        playbackErrors++
        Log.e(
            PERF_LOG_TAG,
            "source=$sourceName load_error canceled=$wasCanceled message=${error.localizedMessage}",
            error
        )
    }

    override fun onPlayerError(eventTime: AnalyticsListener.EventTime, error: PlaybackException) {
        playbackErrors++
        Log.e(
            PERF_LOG_TAG,
            "source=$sourceName playback_error code=${error.errorCodeName} " +
                "message=${error.localizedMessage}",
            error
        )
    }

    override fun onVideoInputFormatChanged(
        eventTime: AnalyticsListener.EventTime,
        videoFormat: Format,
        decoderReuseEvaluation: DecoderReuseEvaluation?
    ) {
        Log.i(
            PERF_LOG_TAG,
            "source=$sourceName video_format width=${videoFormat.width} height=${videoFormat.height} " +
                "fps=${videoFormat.frameRate} bitrate=${videoFormat.averageBitrate}"
        )
    }

    override fun onRenderedFirstFrame(
        eventTime: AnalyticsListener.EventTime,
        output: Any,
        renderTimeMs: Long
    ) {
        if (firstFrameAtMs == null) {
            firstFrameAtMs = SystemClock.elapsedRealtime()
            Log.i(
                PERF_LOG_TAG,
                "source=$sourceName first_frame_ms=${firstFrameAtMs!! - playerCreatedAtMs}"
            )
        }
    }

    override fun onDroppedVideoFrames(
        eventTime: AnalyticsListener.EventTime,
        droppedFrames: Int,
        elapsedMs: Long
    ) {
        totalDroppedFrames += droppedFrames
        Log.w(
            PERF_LOG_TAG,
            "source=$sourceName dropped_frames=$droppedFrames intervalMs=$elapsedMs total=$totalDroppedFrames"
        )
    }

    fun logSummary() {
        bufferingStartedAtMs?.let { totalBufferingMs += SystemClock.elapsedRealtime() - it }
        Log.i(
            PERF_LOG_TAG,
            "source=$sourceName summary firstFrameMs=${firstFrameAtMs?.minus(playerCreatedAtMs)} " +
                "bufferingEvents=$bufferingEvents totalBufferingMs=$totalBufferingMs " +
                "loadEvents=$loadEvents totalLoadedBytes=$totalLoadedBytes " +
                "totalLoadDurationMs=$totalLoadDurationMs droppedFrames=$totalDroppedFrames " +
                "errors=$playbackErrors"
        )
    }
}

@Composable
private fun PlaybackFeedback(
    isPlaying: Boolean,
    isBuffering: Boolean,
    errorMessage: String?,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    when {
        isBuffering -> CircularProgressIndicator(
            modifier = modifier.size(42.dp),
            color = SoftWhite,
            strokeWidth = 3.dp
        )

        errorMessage != null -> Column(
            modifier = modifier
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xCC15141A))
                .clickable(onClick = onRetry)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = "Video unavailable", color = SoftWhite, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Tap to try again",
                color = MutedWhite,
                fontSize = 12.sp
            )
        }

        !isPlaying -> Box(
            modifier = modifier
                .size(62.dp)
                .clip(CircleShape)
                .background(Color(0x55302B3C)),
            contentAlignment = Alignment.Center
        ) {
            Text(text = "▶", color = SoftWhite, fontSize = 25.sp)
        }
    }
}

@Composable
private fun FeedHeader(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "ReelUp",
            color = SoftWhite,
            fontSize = 23.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.7).sp
        )
        Spacer(modifier = Modifier.width(26.dp))
        Text(
            text = "Following",
            color = MutedWhite,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.width(18.dp))
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "For You",
                color = SoftWhite,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(5.dp))
            Box(
                modifier = Modifier
                    .width(24.dp)
                    .height(2.dp)
                    .clip(CircleShape)
                    .background(SoftWhite)
            )
        }
        Spacer(modifier = Modifier.weight(1f))
        Text(text = "⌕", color = SoftWhite, fontSize = 27.sp, lineHeight = 27.sp)
    }
}

@Composable
private fun CreatorDetails(
    creatorName: String,
    caption: String,
    audioTitle: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ProfilePlaceholder()
            Spacer(modifier = Modifier.width(9.dp))
            Text(
                text = creatorName,
                color = SoftWhite,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.width(9.dp))
            Text(
                text = "Follow",
                modifier = Modifier
                    .clip(RoundedCornerShape(7.dp))
                    .background(Color(0x24FFFFFF))
                    .clickable { }
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                color = SoftWhite,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = caption,
            color = SoftWhite,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(9.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = "♫", color = MutedWhite, fontSize = 14.sp)
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = audioTitle,
                color = MutedWhite,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ProfilePlaceholder() {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(listOf(Color(0xFFFFB07C), Color(0xFFD54672)))
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(text = "M", color = SoftWhite, fontWeight = FontWeight.Bold, fontSize = 15.sp)
    }
}

@Composable
private fun ActionPanel(
    likeCount: Int,
    isLiked: Boolean,
    commentCount: String,
    onLikeClick: () -> Unit,
    isMuted: Boolean,
    onMuteClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        ActionButton(
            symbol = if (isMuted) "◖×" else "◖))",
            label = if (isMuted) "Muted" else "Sound",
            tint = SoftWhite,
            onClick = onMuteClick
        )
        ActionButton(
            symbol = if (isLiked) "♥" else "♡",
            label = likeCount.toString(),
            tint = if (isLiked) AccentPink else SoftWhite,
            onClick = onLikeClick
        )
        ActionButton(symbol = "▢", label = commentCount, tint = SoftWhite, onClick = {})
        ActionButton(symbol = "↗", label = "Share", tint = SoftWhite, onClick = {})
    }
}

@Composable
private fun ActionButton(
    symbol: String,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 5.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = symbol, color = tint, fontSize = 29.sp, lineHeight = 31.sp)
        Spacer(modifier = Modifier.height(2.dp))
        Text(text = label, color = SoftWhite, fontSize = 10.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun BottomNavigationBar(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding(),
        color = ScreenBlack.copy(alpha = 0.96f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp)
                .padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomNavItem(symbol = "⌂", label = "Home", selected = true)
            BottomNavItem(symbol = "⌕", label = "Search")
            BottomNavItem(symbol = "+", label = "Create", isCreate = true)
            BottomNavItem(symbol = "♡", label = "Activity")
            BottomNavItem(symbol = "●", label = "Profile")
        }
    }
}

@Composable
private fun BottomNavItem(
    symbol: String,
    label: String,
    selected: Boolean = false,
    isCreate: Boolean = false
) {
    val itemColor = if (selected) SoftWhite else MutedWhite
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable { }
            .padding(horizontal = 11.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (isCreate) {
            Box(
                modifier = Modifier
                    .width(34.dp)
                    .height(25.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        Brush.horizontalGradient(listOf(Color(0xFF8F52FF), Color(0xFFFF477E)))
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(text = symbol, color = SoftWhite, fontSize = 23.sp, lineHeight = 23.sp)
            }
        } else {
            Text(text = symbol, color = itemColor, fontSize = 24.sp, lineHeight = 26.sp)
        }
        Text(
            text = label,
            color = itemColor,
            fontSize = 9.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF08080B)
@Composable
private fun ReelsScreenPreview() {
    MaterialTheme {
        ReelsScreen()
    }
}
