package com.reelup.app.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

private val ExploreBlack = Color(0xFF08080B)
private val ExploreWhite = Color(0xFFF8F7FA)
private val ExploreMuted = Color(0xFFD0CDD5)
private val SearchFieldBackground = Color(0xFF201F26)

private data class ExploreVideo(
    val id: Int,
    val creator: String,
    val caption: String,
    val keywords: List<String>,
    val imageUrl: String,
    val emoji: String,
    val gradientColors: List<Color>
)

private val TrendingSearches = listOf(
    "#travel",
    "#streetfood",
    "#outdoors",
    "dance",
    "cinematic"
)

private val ExploreVideos = listOf(
    ExploreVideo(1, "maya.creates", "Golden hour on the coast", listOf("travel", "beach", "sunset"), "https://images.unsplash.com/photo-1507525428034-b723cf961d3e?auto=format&fit=crop&w=480&q=80", "🌊", listOf(Color(0xFF1D7F91), Color(0xFFFFA45B))),
    ExploreVideo(2, "leo.frames", "City lights after dark", listOf("city", "travel", "cinematic"), "https://images.unsplash.com/photo-1519501025264-65ba15a82390?auto=format&fit=crop&w=480&q=80", "🌆", listOf(Color(0xFF253B73), Color(0xFFE05C55))),
    ExploreVideo(3, "nina.outside", "A trail above the clouds", listOf("outdoors", "mountains", "travel"), "https://images.unsplash.com/photo-1464822759023-fed622ff2c3b?auto=format&fit=crop&w=480&q=80", "🏔️", listOf(Color(0xFF245D62), Color(0xFFB5C879))),
    ExploreVideo(4, "taste.with.ari", "The perfect noodle pull", listOf("streetfood", "food", "recipe"), "https://images.unsplash.com/photo-1569718212165-3a8278d5f624?auto=format&fit=crop&w=480&q=80", "🍜", listOf(Color(0xFF9F3D25), Color(0xFFF2A640))),
    ExploreVideo(5, "sunday.coffee", "Slow mornings, strong coffee", listOf("coffee", "morning", "lifestyle"), "https://images.unsplash.com/photo-1495474472287-4d71bcdd2085?auto=format&fit=crop&w=480&q=80", "☕", listOf(Color(0xFF5C382C), Color(0xFFCA9A65))),
    ExploreVideo(6, "move.with.jules", "Learning this dance in 10 minutes", listOf("dance", "music", "challenge"), "https://images.unsplash.com/photo-1508700115892-45ecd05ae2ad?auto=format&fit=crop&w=480&q=80", "🎧", listOf(Color(0xFF663B92), Color(0xFFEE6694))),
    ExploreVideo(7, "mila.moves", "Three looks for one weekend", listOf("style", "fashion", "outfit"), "https://images.unsplash.com/photo-1529139574466-a303027c1d8b?auto=format&fit=crop&w=480&q=80", "✨", listOf(Color(0xFF8B426B), Color(0xFFE79D83))),
    ExploreVideo(8, "framebyframe", "The bridge at blue hour", listOf("cinematic", "city", "photography"), "https://images.unsplash.com/photo-1492691527719-9d1e07e534b4?auto=format&fit=crop&w=480&q=80", "🌉", listOf(Color(0xFF304C70), Color(0xFF8EABC7))),
    ExploreVideo(9, "desert.days", "A quiet drive through the dunes", listOf("travel", "desert", "roadtrip"), "https://images.unsplash.com/photo-1509316785289-025f5b846b35?auto=format&fit=crop&w=480&q=80", "🌵", listOf(Color(0xFFB85E2E), Color(0xFFE6B66F))),
    ExploreVideo(10, "ollie.on.wheels", "First try, landed it", listOf("skate", "challenge", "outdoors"), "https://images.unsplash.com/photo-1520045892732-304bc3ac5d8e?auto=format&fit=crop&w=480&q=80", "🛹", listOf(Color(0xFF3E5867), Color(0xFFB8A66A))),
    ExploreVideo(11, "flora.notes", "Tiny things growing", listOf("nature", "garden", "outdoors"), "https://images.unsplash.com/photo-1497250681960-ef046c08a56e?auto=format&fit=crop&w=480&q=80", "🌿", listOf(Color(0xFF23583C), Color(0xFF90B85D))),
    ExploreVideo(12, "afterhours", "Neon reflections downtown", listOf("city", "night", "cinematic"), "https://images.unsplash.com/photo-1519608487953-e999c86e7455?auto=format&fit=crop&w=480&q=80", "🌃", listOf(Color(0xFF28265E), Color(0xFFE06C65)))
)

/** Search and Explore sample content. The search runs locally; no backend is used. */
@Composable
fun SearchScreen() {
    var searchQuery by remember { mutableStateOf("") }
    val loadedImages = remember { mutableStateMapOf<String, ImageBitmap>() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val normalizedQuery = searchQuery.trim().removePrefix("#")
    val visibleVideos = remember(normalizedQuery) {
        if (normalizedQuery.isBlank()) {
            ExploreVideos
        } else {
            ExploreVideos.filter { video ->
                video.creator.contains(normalizedQuery, ignoreCase = true) ||
                    video.caption.contains(normalizedQuery, ignoreCase = true) ||
                    video.keywords.any { it.contains(normalizedQuery, ignoreCase = true) }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ExploreBlack)
            .statusBarsPadding()
            .padding(top = 16.dp)
    ) {
        Text(
            text = "Search",
            modifier = Modifier.padding(horizontal = 18.dp),
            color = ExploreWhite,
            fontSize = 25.sp,
            fontWeight = FontWeight.Bold
        )

        TextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            placeholder = {
                Text("Search videos, creators...", color = ExploreMuted, fontSize = 14.sp)
            },
            leadingIcon = {
                Text("⌕", color = ExploreMuted, fontSize = 24.sp, lineHeight = 24.sp)
            },
            trailingIcon = if (searchQuery.isNotEmpty()) {
                {
                    Text(
                        text = "×",
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { searchQuery = "" }
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        color = ExploreMuted,
                        fontSize = 22.sp
                    )
                }
            } else {
                null
            },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { keyboardController?.hide() }),
            colors = TextFieldDefaults.colors(
                focusedTextColor = ExploreWhite,
                unfocusedTextColor = ExploreWhite,
                cursorColor = Color(0xFFFF477E),
                focusedContainerColor = SearchFieldBackground,
                unfocusedContainerColor = SearchFieldBackground,
                disabledContainerColor = SearchFieldBackground,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent
            )
        )

        Text(
            text = "Trending",
            modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 2.dp, bottom = 10.dp),
            color = ExploreWhite,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            items(TrendingSearches.size) { index ->
                val keyword = TrendingSearches[index]
                Text(
                    text = keyword,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(SearchFieldBackground)
                        .clickable { searchQuery = keyword }
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    color = ExploreMuted,
                    fontSize = 13.sp
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 18.dp, top = 20.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (normalizedQuery.isBlank()) "Explore" else "Search results",
                color = ExploreWhite,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold
            )
            if (normalizedQuery.isNotBlank()) {
                Text(
                    text = "${visibleVideos.size} videos",
                    modifier = Modifier.padding(start = 8.dp),
                    color = ExploreMuted,
                    fontSize = 12.sp
                )
            }
        }

        if (visibleVideos.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(bottom = 96.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No videos found. Try another search.",
                    color = ExploreMuted,
                    fontSize = 14.sp
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 104.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(visibleVideos, key = { it.id }) { video ->
                    ExploreThumbnail(
                        video = video,
                        bitmap = loadedImages[video.imageUrl],
                        onImageLoaded = { image -> loadedImages[video.imageUrl] = image }
                    )
                }
            }
        }
    }
}

@Composable
private fun ExploreThumbnail(
    video: ExploreVideo,
    bitmap: ImageBitmap?,
    onImageLoaded: (ImageBitmap) -> Unit
) {
    LaunchedEffect(video.imageUrl, bitmap) {
        if (bitmap == null) {
            val loadedBitmap = try {
                withContext(Dispatchers.IO) { loadThumbnail(video.imageUrl) }
            } catch (_: Exception) {
                null
            }
            if (loadedBitmap != null) onImageLoaded(loadedBitmap)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.72f)
            .clip(RoundedCornerShape(11.dp))
            .background(Brush.linearGradient(video.gradientColors))
    ) {
        if (bitmap == null) {
            Text(
                text = video.emoji,
                modifier = Modifier.align(Alignment.Center),
                fontSize = 32.sp
            )
        } else {
            Image(
                bitmap = bitmap,
                contentDescription = "Video thumbnail by ${video.creator}",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color(0xCC000000)),
                        startY = 120f
                    )
                )
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 8.dp, vertical = 9.dp)
        ) {
            Text(
                text = video.caption,
                color = ExploreWhite,
                fontSize = 10.sp,
                lineHeight = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = video.creator,
                color = Color(0xFFE4E1E8),
                fontSize = 9.sp,
                maxLines = 1
            )
        }
    }
}

/** Download one sample thumbnail using Android's built-in bitmap decoder. */
private fun loadThumbnail(imageUrl: String): ImageBitmap? {
    val connection = URL(imageUrl).openConnection() as HttpURLConnection
    connection.connectTimeout = 5_000
    connection.readTimeout = 5_000
    connection.doInput = true

    return try {
        connection.inputStream.use { inputStream ->
            BitmapFactory.decodeStream(inputStream)?.asImageBitmap()
        }
    } finally {
        connection.disconnect()
    }
}
