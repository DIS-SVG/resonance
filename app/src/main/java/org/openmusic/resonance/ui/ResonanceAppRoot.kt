package org.openmusic.resonance.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import org.openmusic.resonance.data.model.Track
import org.openmusic.resonance.ui.components.AddToPlaylistDialog
import org.openmusic.resonance.ui.components.MiniPlayer
import org.openmusic.resonance.ui.screens.DiscoverScreen
import org.openmusic.resonance.ui.screens.EqualizerScreen
import org.openmusic.resonance.ui.screens.LibraryScreen
import org.openmusic.resonance.ui.screens.NowPlayingScreen
import org.openmusic.resonance.ui.screens.PlaylistsScreen
import org.openmusic.resonance.ui.screens.SettingsScreen
import org.openmusic.resonance.ui.theme.ResonanceTheme
import org.openmusic.resonance.util.FormatUtils

private enum class AppTab(val label: String, val icon: ImageVector) {
    LIBRARY("Library", Icons.Rounded.LibraryMusic),
    DISCOVER("Discover", Icons.Rounded.Explore),
    PLAYLISTS("Playlists", Icons.Rounded.QueueMusic),
    EQUALIZER("EQ", Icons.Rounded.Equalizer),
    SETTINGS("Settings", Icons.Rounded.Settings)
}

@Composable
fun ResonanceAppRoot(vm: ResonanceViewModel = viewModel()) {
    val prefs by vm.preferences.collectAsState()
    val libState by vm.libraryState.collectAsState()
    val playbackState by vm.playbackState.collectAsState()
    val eqState by vm.equalizerState.collectAsState()
    val vizFrame by vm.visualizerFrame.collectAsState()
    val localTracks by vm.localTracks.collectAsState()
    val searchQuery by vm.searchQuery.collectAsState()
    val hasAudioPermission by vm.hasAudioPermission.collectAsState()
    val hasLiveVizPermission by vm.hasLiveVizPermission.collectAsState()
    val isScanning by vm.isScanning.collectAsState()
    val discoverSource by vm.discoverSource.collectAsState()
    val discoverQuery by vm.discoverQuery.collectAsState()
    val discoverGenre by vm.discoverGenre.collectAsState()
    val discoverResults by vm.discoverResults.collectAsState()
    val isDiscoverLoading by vm.isDiscoverLoading.collectAsState()
    val discoverError by vm.discoverError.collectAsState()
    val lyricsResult by vm.lyricsResult.collectAsState()
    val isLyricsLoading by vm.isLyricsLoading.collectAsState()
    val companionVideo by vm.companionVideo.collectAsState()
    val isVideoLoading by vm.isVideoLoading.collectAsState()
    val videoError by vm.videoError.collectAsState()
    val context = androidx.compose.ui.platform.LocalContext.current

    var currentTab by remember { mutableStateOf(AppTab.LIBRARY) }
    var showNowPlaying by remember { mutableStateOf(false) }
    var playlistTargetTrack by remember { mutableStateOf<Track?>(null) }

    val audioPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted -> vm.onAudioPermissionResult(granted) }

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted -> vm.onLiveVizPermissionResult(granted) }

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* Optional notification controls permission */ }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val accentColor = Color(playbackState.currentTrack?.accentHex ?: 0xFFE88D4F)
    val allTracks = remember(prefs.showDemoTracks, localTracks) { vm.allTracks() }
    val allKnownTracks = remember(prefs.showDemoTracks, localTracks, discoverResults) { vm.allKnownTracks() }
    val visibleTracks = remember(allTracks, searchQuery, prefs.sortOrder) {
        FormatUtils.filterAndSortTracks(allTracks, searchQuery, prefs.sortOrder)
    }
    val recentTracks = remember(allKnownTracks, libState.recentIds) {
        val map = allKnownTracks.associateBy { it.id }
        libState.recentIds.mapNotNull { map[it] }.take(8)
    }

    ResonanceTheme(
        themeMode = prefs.themeMode,
        accentColor = accentColor
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        when (currentTab) {
                            AppTab.LIBRARY -> LibraryScreen(
                                tracks = visibleTracks,
                                recentTracks = recentTracks,
                                currentTrackId = playbackState.currentTrack?.id,
                                favoriteIds = libState.favoriteIds,
                                searchQuery = searchQuery,
                                sortOrder = prefs.sortOrder,
                                hasAudioPermission = hasAudioPermission,
                                isScanning = isScanning,
                                onSearchChange = vm::setSearchQuery,
                                onSortChange = vm::setSortOrder,
                                onRequestPermission = {
                                    audioPermLauncher.launch(vm.requiredAudioPermission())
                                },
                                onPlayTrack = vm::playQueue,
                                onShufflePlay = vm::shuffleAndPlay,
                                onToggleFavorite = vm::toggleFavorite,
                                onAddToPlaylist = { playlistTargetTrack = it }
                            )

                            AppTab.DISCOVER -> {
                                LaunchedEffect(Unit) { vm.ensureDiscoverLoaded() }
                                DiscoverScreen(
                                    source = discoverSource,
                                    query = discoverQuery,
                                    selectedGenre = discoverGenre,
                                    results = discoverResults,
                                    isLoading = isDiscoverLoading,
                                    errorMessage = discoverError,
                                    currentTrackId = playbackState.currentTrack?.id,
                                    favoriteIds = libState.favoriteIds,
                                    onSourceChange = vm::setDiscoverSource,
                                    onQueryChange = vm::setDiscoverQuery,
                                    onGenreSelect = vm::selectDiscoverGenre,
                                    onSearchSubmit = vm::loadDiscoverCatalog,
                                    onRetry = vm::loadDiscoverCatalog,
                                    onPlayTrack = vm::playQueue,
                                    onToggleFavorite = vm::toggleFavorite,
                                    onAddToPlaylist = { playlistTargetTrack = it }
                                )
                            }

                            AppTab.PLAYLISTS -> PlaylistsScreen(
                                allTracks = allKnownTracks,
                                playlists = libState.playlists,
                                favoriteIds = libState.favoriteIds,
                                currentTrackId = playbackState.currentTrack?.id,
                                onCreatePlaylist = { name -> vm.createPlaylist(name) },
                                onRenamePlaylist = vm::renamePlaylist,
                                onDeletePlaylist = vm::deletePlaylist,
                                onRemoveTrackFromPlaylist = vm::removeTrackFromPlaylist,
                                onPlayQueue = vm::playQueue,
                                onToggleFavorite = vm::toggleFavorite,
                                onAddToPlaylist = { playlistTargetTrack = it }
                            )

                            AppTab.EQUALIZER -> EqualizerScreen(
                                eqState = eqState,
                                visualizerFrame = vizFrame,
                                visualizerStyle = prefs.visualizerStyle,
                                playbackSpeed = prefs.playbackSpeed,
                                accentColor = accentColor,
                                hasLiveVizPermission = hasLiveVizPermission,
                                onRequestMicForVisualizer = {
                                    micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                },
                                onToggleEnabled = vm::setEqEnabled,
                                onSelectPreset = vm::applyEqPreset,
                                onBandLevelChange = vm::setEqBandLevel,
                                onBassBoostChange = vm::setBassBoost,
                                onVirtualizerChange = vm::setVirtualizer,
                                onVisualizerStyleChange = vm::setVisualizerStyle,
                                onPlaybackSpeedChange = vm::setPlaybackSpeed
                            )

                            AppTab.SETTINGS -> SettingsScreen(
                                themeMode = prefs.themeMode,
                                visualizerStyle = prefs.visualizerStyle,
                                showDemoTracks = prefs.showDemoTracks,
                                localTrackCount = localTracks.size,
                                jamendoClientId = prefs.jamendoClientId,
                                spotifyClientId = prefs.spotifyClientId,
                                onThemeModeChange = vm::setThemeMode,
                                onVisualizerStyleChange = vm::setVisualizerStyle,
                                onToggleDemoTracks = vm::setShowDemoTracks,
                                onSaveCatalogKeys = vm::saveCatalogKeys,
                                onConnectSpotify = { clientId ->
                                    val url = vm.buildSpotifyAuthUrl(clientId)
                                    val intent = android.content.Intent(
                                        android.content.Intent.ACTION_VIEW,
                                        android.net.Uri.parse(url)
                                    )
                                    runCatching { context.startActivity(intent) }
                                },
                                onRescanLibrary = {
                                    if (hasAudioPermission) vm.rescanLocalAudio()
                                    else audioPermLauncher.launch(vm.requiredAudioPermission())
                                },
                                onClearHistory = vm::clearHistory
                            )
                        }

                        // Floating MiniPlayer docked above bottom nav bar
                        playbackState.currentTrack?.let { current ->
                            val progress = if (playbackState.durationMs > 0L) {
                                (playbackState.positionMs.toFloat() / playbackState.durationMs).coerceIn(0f, 1f)
                            } else 0f
                            MiniPlayer(
                                track = current,
                                isPlaying = playbackState.isPlaying,
                                isFavorite = current.id in libState.favoriteIds,
                                progressFraction = progress,
                                onOpenNowPlaying = { showNowPlaying = true },
                                onToggleFavorite = { vm.toggleFavorite(current.id) },
                                onTogglePlayPause = vm::togglePlayPause,
                                onSkipNext = vm::skipNext,
                                modifier = Modifier.align(Alignment.BottomCenter)
                            )
                        }
                    }

                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ) {
                        AppTab.entries.forEach { tab ->
                            NavigationBarItem(
                                selected = currentTab == tab,
                                onClick = { currentTab = tab },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }

                // Full-screen Now Playing overlay
                AnimatedVisibility(
                    visible = showNowPlaying && playbackState.currentTrack != null,
                    enter = slideInVertically(initialOffsetY = { it }),
                    exit = slideOutVertically(targetOffsetY = { it })
                ) {
                    val active = playbackState.currentTrack
                    if (active != null) {
                        NowPlayingScreen(
                            playbackState = playbackState,
                            visualizerFrame = vizFrame,
                            visualizerStyle = prefs.visualizerStyle,
                            isFavorite = active.id in libState.favoriteIds,
                            lyricsResult = lyricsResult,
                            isLyricsLoading = isLyricsLoading,
                            companionVideo = companionVideo,
                            isVideoLoading = isVideoLoading,
                            videoError = videoError,
                            onRequestLyrics = { t -> vm.loadLyricsFor(t) },
                            onRequestVideo = { t, next -> vm.loadCompanionVideoFor(t, next) },
                            onDismiss = { showNowPlaying = false },
                            onTogglePlayPause = vm::togglePlayPause,
                            onSkipNext = vm::skipNext,
                            onSkipPrevious = vm::skipPrevious,
                            onSeekTo = vm::seekTo,
                            onToggleShuffle = vm::toggleShuffle,
                            onCycleRepeat = vm::cycleRepeatMode,
                            onToggleFavorite = { vm.toggleFavorite(active.id) },
                            onAddToPlaylist = { playlistTargetTrack = it },
                            onSetSpeed = vm::setPlaybackSpeed,
                            onSetSleepTimer = vm::setSleepTimerMinutes,
                            onVisualizerStyleChange = vm::setVisualizerStyle,
                            onOpenEqualizer = { currentTab = AppTab.EQUALIZER },
                            onSelectQueueTrack = vm::selectQueueIndex
                        )
                    }
                }

                playlistTargetTrack?.let { target ->
                    AddToPlaylistDialog(
                        track = target,
                        playlists = libState.playlists,
                        onDismiss = { playlistTargetTrack = null },
                        onSelectPlaylist = { playlist ->
                            vm.addTrackToPlaylist(playlist.id, target.id)
                        },
                        onCreateNew = { name ->
                            vm.createPlaylist(name, listOf(target.id))
                        }
                    )
                }
            }
        }
    }
}
