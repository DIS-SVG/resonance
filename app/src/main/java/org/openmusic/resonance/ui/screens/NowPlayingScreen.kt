package org.openmusic.resonance.ui.screens

import android.net.Uri
import android.widget.VideoView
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import org.openmusic.resonance.data.CompanionVideo
import org.openmusic.resonance.data.LyricsAndVideoClient
import org.openmusic.resonance.data.LyricsResult
import org.openmusic.resonance.data.model.RepeatMode
import org.openmusic.resonance.data.model.Track
import org.openmusic.resonance.data.model.VisualizerStyle
import org.openmusic.resonance.playback.PlaybackState
import org.openmusic.resonance.playback.VisualizerFrame
import org.openmusic.resonance.ui.components.ArtworkView
import org.openmusic.resonance.ui.components.AudioVisualizer
import org.openmusic.resonance.ui.components.SleepTimerDialog
import org.openmusic.resonance.ui.theme.DeskCharcoal
import org.openmusic.resonance.ui.theme.DeskTealDeep
import org.openmusic.resonance.ui.theme.InkDark
import org.openmusic.resonance.ui.theme.InkMuted
import org.openmusic.resonance.ui.theme.PaperBase
import org.openmusic.resonance.ui.theme.StampGreen
import org.openmusic.resonance.ui.theme.StampOrange
import org.openmusic.resonance.util.FormatUtils

private val SPEED_OPTIONS = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)

private enum class HeroMode(val label: String) {
    COVER("COVER"),
    LYRICS("LYRICS"),
    VIDEO("VIDEO"),
    VIZ("VIZ")
}

@Composable
fun NowPlayingScreen(
    playbackState: PlaybackState,
    visualizerFrame: VisualizerFrame,
    visualizerStyle: VisualizerStyle,
    isFavorite: Boolean,
    lyricsResult: LyricsResult?,
    isLyricsLoading: Boolean,
    companionVideo: CompanionVideo?,
    isVideoLoading: Boolean,
    videoError: String?,
    onRequestLyrics: (Track) -> Unit,
    onRequestVideo: (Track, Boolean) -> Unit,
    onDismiss: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onSetSpeed: (Float) -> Unit,
    onSetSleepTimer: (Int) -> Unit,
    onVisualizerStyleChange: (VisualizerStyle) -> Unit,
    onOpenEqualizer: () -> Unit,
    onSelectQueueTrack: (Int) -> Unit
) {
    val track = playbackState.currentTrack ?: return
    val accent = StampOrange

    var heroMode by remember { mutableStateOf(HeroMode.COVER) }
    var showQueue by remember { mutableStateOf(false) }
    var showSleepDialog by remember { mutableStateOf(false) }
    var isDraggingSlider by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }

    val duration = playbackState.durationMs.coerceAtLeast(1L)
    val currentFraction = if (isDraggingSlider) {
        dragFraction
    } else {
        (playbackState.positionMs.toFloat() / duration).coerceIn(0f, 1f)
    }

    LaunchedEffect(track.id, heroMode) {
        if (heroMode == HeroMode.LYRICS) onRequestLyrics(track)
        if (heroMode == HeroMode.VIDEO) onRequestVideo(track, false)
    }

    if (showSleepDialog) {
        SleepTimerDialog(
            remainingSec = playbackState.sleepTimerRemainingSec,
            onDismiss = { showSleepDialog = false },
            onSelectMinutes = onSetSleepTimer
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(DeskTealDeep, DeskCharcoal, DeskCharcoal)
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(
                        Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Minimize",
                        modifier = Modifier.size(30.dp),
                        tint = Color(0xFFF4F3EF)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = when {
                            track.isDemo -> "BUNDLED DEMO · 44.1 KHZ"
                            track.sourceLabel.isNotBlank() -> "${track.sourceLabel} STREAM"
                            else -> "NOW PLAYING"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = accent
                    )
                    Text(
                        text = track.album,
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFFF4F3EF),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = { showQueue = !showQueue }) {
                    Icon(
                        Icons.Rounded.QueueMusic,
                        contentDescription = "Toggle queue",
                        tint = if (showQueue) accent else Color(0xFFF4F3EF)
                    )
                }
            }

            // Mode switcher strip: COVER / LYRICS / VIDEO / VIZ
            if (!showQueue) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                ) {
                    HeroMode.entries.forEach { mode ->
                        FilterChip(
                            selected = heroMode == mode,
                            onClick = { heroMode = mode },
                            label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }

            // Center stage
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                if (showQueue) {
                    Surface(
                        shape = RoundedCornerShape(0.dp),
                        color = PaperBase,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "UP NEXT · ${playbackState.queue.size} TRACKS",
                                style = MaterialTheme.typography.labelLarge,
                                color = InkDark,
                                modifier = Modifier.padding(bottom = 10.dp)
                            )
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                itemsIndexed(playbackState.queue) { index, qTrack ->
                                    val isCurrent = qTrack.id == track.id
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(if (isCurrent) accent.copy(alpha = 0.22f) else Color.Transparent)
                                            .clickable { onSelectQueueTrack(index) }
                                            .padding(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        ArtworkView(track = qTrack, cornerRadius = 0.dp, modifier = Modifier.size(40.dp))
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                qTrack.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = if (isCurrent) accent else InkDark,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                qTrack.artist,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = InkMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Text(
                                            if (qTrack.isLiveStream) "LIVE" else FormatUtils.formatDuration(qTrack.durationMs),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = InkMuted
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    when (heroMode) {
                        HeroMode.COVER -> {
                            ArtworkView(
                                track = track,
                                cornerRadius = 0.dp,
                                modifier = Modifier
                                    .fillMaxWidth(0.86f)
                                    .aspectRatio(1f)
                                    .clickable { heroMode = HeroMode.LYRICS }
                            )
                        }

                        HeroMode.LYRICS -> {
                            Surface(
                                shape = RoundedCornerShape(0.dp),
                                color = PaperBase,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(16.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = lyricsResult?.sourceBadge ?: "LYRICS",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = StampGreen
                                        )
                                        Text(
                                            text = track.title.uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = InkMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    if (isLyricsLoading) {
                                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                            CircularProgressIndicator(color = accent)
                                        }
                                    } else {
                                        val lines = lyricsResult?.lines.orEmpty()
                                        val activeIdx = remember(lines, playbackState.positionMs) {
                                            LyricsAndVideoClient.activeLineIndex(lines, playbackState.positionMs)
                                        }
                                        val listState = rememberLazyListState()
                                        LaunchedEffect(activeIdx) {
                                            if (activeIdx >= 0 && activeIdx < lines.size) {
                                                listState.animateScrollToItem((activeIdx - 1).coerceAtLeast(0))
                                            }
                                        }
                                        LazyColumn(
                                            state = listState,
                                            contentPadding = PaddingValues(vertical = 12.dp),
                                            verticalArrangement = Arrangement.spacedBy(12.dp),
                                            modifier = Modifier.fillMaxSize()
                                        ) {
                                            itemsIndexed(lines) { idx, line ->
                                                val isActive = idx == activeIdx
                                                Text(
                                                    text = line.text,
                                                    style = MaterialTheme.typography.titleLarge.copy(
                                                        fontWeight = if (isActive) FontWeight.Black else FontWeight.Medium
                                                    ),
                                                    color = if (isActive) InkDark else InkMuted.copy(alpha = 0.65f),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable(enabled = line.timestampMs >= 0L) {
                                                            onSeekTo(line.timestampMs)
                                                        }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        HeroMode.VIDEO -> {
                            Surface(
                                shape = RoundedCornerShape(0.dp),
                                color = Color(0xFF0E1112),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "PUBLIC DOMAIN · ARCHIVE.ORG",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = accent
                                        )
                                        TextButton(onClick = { onRequestVideo(track, true) }) {
                                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color(0xFFF4F3EF))
                                            Spacer(Modifier.width(4.dp))
                                            Text("NEXT CLIP", style = MaterialTheme.typography.labelSmall, color = Color(0xFFF4F3EF))
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        when {
                                            isVideoLoading -> CircularProgressIndicator(color = accent)
                                            videoError != null -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text(videoError, style = MaterialTheme.typography.bodyMedium, color = Color(0xFFB5BDB4))
                                                Spacer(Modifier.height(8.dp))
                                                Button(onClick = { onRequestVideo(track, true) }, shape = RoundedCornerShape(0.dp)) {
                                                    Text("TRY ANOTHER")
                                                }
                                            }
                                            companionVideo != null -> {
                                                val url = companionVideo.streamUrl
                                                AndroidView(
                                                    factory = { ctx ->
                                                        VideoView(ctx).apply {
                                                            setOnPreparedListener { mp ->
                                                                mp.setVolume(0f, 0f)
                                                                mp.isLooping = true
                                                                start()
                                                            }
                                                            setVideoURI(Uri.parse(url))
                                                        }
                                                    },
                                                    update = { view ->
                                                        if (view.tag != url) {
                                                            view.tag = url
                                                            view.setVideoURI(Uri.parse(url))
                                                        }
                                                    },
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .aspectRatio(16f / 9f)
                                                )
                                            }
                                        }
                                    }
                                    companionVideo?.let {
                                        Text(
                                            text = it.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Color(0xFFB5BDB4),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(top = 6.dp)
                                        )
                                    }
                                }
                            }
                        }

                        HeroMode.VIZ -> {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(0.dp),
                                    color = Color(0xFF0E1314),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1.1f)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        AudioVisualizer(
                                            frame = visualizerFrame,
                                            style = visualizerStyle,
                                            accentColor = accent,
                                            secondaryColor = Color(0xFFA4C29F),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .weight(1f)
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = if (visualizerFrame.isLiveHardware) "LIVE FFT" else "AUDIO-REACTIVE SPECTRUM",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFFB5BDB4)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    VisualizerStyle.entries.forEach { style ->
                                        FilterChip(
                                            selected = visualizerStyle == style,
                                            onClick = { onVisualizerStyleChange(style) },
                                            label = { Text(style.label) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Track info + Favorite
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title.uppercase(),
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color(0xFFF4F3EF),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${track.artist} · ${track.genre}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color(0xFFB5BDB4),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (isFavorite) accent else Color(0xFFB5BDB4)
                    )
                }
                IconButton(onClick = { onAddToPlaylist(track) }) {
                    Icon(
                        imageVector = Icons.Rounded.PlaylistAdd,
                        contentDescription = "Add to playlist",
                        tint = Color(0xFFB5BDB4)
                    )
                }
            }

            // Seek bar
            Slider(
                value = if (track.isLiveStream) 1f else currentFraction,
                onValueChange = {
                    if (!track.isLiveStream) {
                        isDraggingSlider = true
                        dragFraction = it
                    }
                },
                onValueChangeFinished = {
                    if (!track.isLiveStream) {
                        isDraggingSlider = false
                        onSeekTo((dragFraction * duration).toLong())
                    }
                },
                enabled = !track.isLiveStream,
                colors = SliderDefaults.colors(
                    thumbColor = accent,
                    activeTrackColor = accent,
                    inactiveTrackColor = Color(0xFF4A5052)
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (track.isLiveStream) "LIVE STREAM" else FormatUtils.formatDuration((currentFraction * duration).toLong()),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (track.isLiveStream) accent else Color(0xFFB5BDB4)
                )
                Text(
                    text = if (track.isLiveStream) "RADIO" else FormatUtils.formatDuration(duration),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFB5BDB4)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Primary transport controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                IconButton(onClick = onToggleShuffle) {
                    Icon(
                        Icons.Rounded.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (playbackState.shuffleEnabled) accent else Color(0xFFB5BDB4)
                    )
                }
                IconButton(onClick = onSkipPrevious, modifier = Modifier.size(50.dp)) {
                    Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", modifier = Modifier.size(32.dp), tint = Color(0xFFF4F3EF))
                }
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .background(accent)
                        .clickable(onClick = onTogglePlayPause),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                        tint = InkDark,
                        modifier = Modifier.size(36.dp)
                    )
                }
                IconButton(onClick = onSkipNext, modifier = Modifier.size(50.dp)) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = "Next", modifier = Modifier.size(32.dp), tint = Color(0xFFF4F3EF))
                }
                IconButton(onClick = onCycleRepeat) {
                    Icon(
                        imageVector = if (playbackState.repeatMode == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        contentDescription = "Repeat mode",
                        tint = if (playbackState.repeatMode != RepeatMode.OFF) accent else Color(0xFFB5BDB4)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val context = androidx.compose.ui.platform.LocalContext.current
                var showHandoff by remember { mutableStateOf(false) }

                if (showHandoff) {
                    androidx.compose.material3.AlertDialog(
                        onDismissRequest = { showHandoff = false },
                        title = { Text("OPEN FULL SONG") },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    "Full copyrighted commercial songs open legally in your preferred app:",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                org.openmusic.resonance.data.StreamingHandoff.linksFor(track.title, track.artist).forEach { link ->
                                    androidx.compose.material3.OutlinedButton(
                                        onClick = {
                                            showHandoff = false
                                            runCatching {
                                                context.startActivity(
                                                    android.content.Intent(android.content.Intent.ACTION_VIEW, Uri.parse(link.url))
                                                )
                                            }
                                        },
                                        shape = RoundedCornerShape(0.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(link.label)
                                    }
                                }
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = { showHandoff = false }) { Text("CLOSE") }
                        }
                    )
                }

                TextButton(onClick = {
                    val idx = SPEED_OPTIONS.indexOfFirst { kotlin.math.abs(it - playbackState.playbackSpeed) < 0.05f }
                    onSetSpeed(SPEED_OPTIONS[(idx + 1) % SPEED_OPTIONS.size])
                }) {
                    Text("${playbackState.playbackSpeed}x", color = if (playbackState.playbackSpeed != 1.0f) accent else Color(0xFFB5BDB4))
                }
                TextButton(onClick = { showHandoff = true }) {
                    Text("FULL ↗", color = accent)
                }
                TextButton(onClick = { showSleepDialog = true }) {
                    Icon(
                        Icons.Rounded.Bedtime,
                        contentDescription = null,
                        tint = if (playbackState.sleepTimerRemainingSec > 0) accent else Color(0xFFB5BDB4),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        if (playbackState.sleepTimerRemainingSec > 0) FormatUtils.formatDuration(playbackState.sleepTimerRemainingSec * 1000L) else "TIMER",
                        color = if (playbackState.sleepTimerRemainingSec > 0) accent else Color(0xFFB5BDB4)
                    )
                }
                TextButton(onClick = {
                    onDismiss()
                    onOpenEqualizer()
                }) {
                    Icon(Icons.Rounded.Equalizer, contentDescription = null, tint = Color(0xFFB5BDB4), modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("EQ", color = Color(0xFFB5BDB4))
                }
            }
        }
    }
}
