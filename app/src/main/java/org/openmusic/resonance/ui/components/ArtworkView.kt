package org.openmusic.resonance.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.openmusic.resonance.data.model.Track
import java.net.HttpURLConnection
import java.net.URL

private object RemoteArtworkCache {
    val cache = LruCache<String, Bitmap>(64)
}

@Composable
fun ArtworkView(
    track: Track?,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 12.dp
) {
    val shape = RoundedCornerShape(cornerRadius)
    val accent = Color(track?.accentHex ?: 0xFFE88D4F)

    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        accent.copy(alpha = 0.42f),
                        Color(0xFF1F1B17)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        when {
            track?.artworkResId != null -> {
                Image(
                    painter = painterResource(id = track.artworkResId),
                    contentDescription = "${track.title} artwork",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            !track?.artworkUri.isNullOrBlank() -> {
                val uriStr = track!!.artworkUri!!
                val context = LocalContext.current
                var bitmap by remember(uriStr) {
                    mutableStateOf(RemoteArtworkCache.cache.get(uriStr))
                }
                LaunchedEffect(uriStr) {
                    if (bitmap != null) return@LaunchedEffect
                    bitmap = withContext(Dispatchers.IO) {
                        runCatching {
                            if (uriStr.startsWith("http://") || uriStr.startsWith("https://")) {
                                val conn = (URL(uriStr).openConnection() as HttpURLConnection).apply {
                                    connectTimeout = 6000
                                    readTimeout = 6000
                                    setRequestProperty("User-Agent", "ResonanceOpenMusicPlayer/1.0")
                                }
                                try {
                                    conn.inputStream.use { BitmapFactory.decodeStream(it) }
                                } finally {
                                    conn.disconnect()
                                }
                            } else {
                                context.contentResolver.openInputStream(Uri.parse(uriStr))?.use { stream ->
                                    BitmapFactory.decodeStream(stream)
                                }
                            }
                        }.getOrNull()?.also { loaded ->
                            RemoteArtworkCache.cache.put(uriStr, loaded)
                        }
                    }
                }
                val loaded = bitmap
                if (loaded != null) {
                    Image(
                        bitmap = loaded.asImageBitmap(),
                        contentDescription = "${track.title} artwork",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    DefaultArtworkGlyph(accent)
                }
            }
            else -> DefaultArtworkGlyph(accent)
        }
    }
}

@Composable
private fun DefaultArtworkGlyph(accent: Color) {
    Icon(
        imageVector = Icons.Rounded.MusicNote,
        contentDescription = null,
        tint = accent.copy(alpha = 0.9f),
        modifier = Modifier.size(28.dp)
    )
}
