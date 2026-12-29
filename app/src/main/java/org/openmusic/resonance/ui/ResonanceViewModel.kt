package org.openmusic.resonance.ui

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.openmusic.resonance.data.AppPreferences
import org.openmusic.resonance.data.CompanionVideo
import org.openmusic.resonance.data.DemoTrackProvider
import org.openmusic.resonance.data.DiscoverSource
import org.openmusic.resonance.data.LibraryRepository
import org.openmusic.resonance.data.LibraryState
import org.openmusic.resonance.data.LocalMediaScanner
import org.openmusic.resonance.data.LyricsAndVideoClient
import org.openmusic.resonance.data.LyricsResult
import org.openmusic.resonance.data.OnlineCatalogClient
import org.openmusic.resonance.data.PreferencesStore
import org.openmusic.resonance.data.SpotifyPkceHelper
import org.openmusic.resonance.data.StreamingHandoff
import org.openmusic.resonance.data.model.EqualizerPreset
import org.openmusic.resonance.data.model.SortOrder
import org.openmusic.resonance.data.model.ThemeMode
import org.openmusic.resonance.data.model.Track
import org.openmusic.resonance.data.model.VisualizerStyle
import org.openmusic.resonance.playback.AudioSessionBridge
import org.openmusic.resonance.playback.EqualizerManager
import org.openmusic.resonance.playback.EqualizerUiState
import org.openmusic.resonance.playback.PlaybackController
import org.openmusic.resonance.playback.PlaybackState
import org.openmusic.resonance.playback.VisualizerEngine
import org.openmusic.resonance.playback.VisualizerFrame
import org.openmusic.resonance.util.FormatUtils
import java.io.File

class ResonanceViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val prefsStore = PreferencesStore(appContext)
    private val libraryRepo = LibraryRepository(File(appContext.filesDir, "resonance_library.json"))
    private val equalizerManager = EqualizerManager()
    private val visualizerEngine = VisualizerEngine(appContext)

    private val demoTracks: List<Track> = DemoTrackProvider.getDemoTracks(appContext)

    private val _preferences = MutableStateFlow(prefsStore.load())
    val preferences: StateFlow<AppPreferences> = _preferences.asStateFlow()

    private val _libraryState = MutableStateFlow(
        libraryRepo.seedDefaultsIfEmpty(libraryRepo.load(), demoTracks.map { it.id })
    )
    val libraryState: StateFlow<LibraryState> = _libraryState.asStateFlow()

    private val _localTracks = MutableStateFlow<List<Track>>(emptyList())
    val localTracks: StateFlow<List<Track>> = _localTracks.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _hasAudioPermission = MutableStateFlow(checkAudioPermission())
    val hasAudioPermission: StateFlow<Boolean> = _hasAudioPermission.asStateFlow()

    private val _hasLiveVizPermission = MutableStateFlow(visualizerEngine.hasAudioPermission())
    val hasLiveVizPermission: StateFlow<Boolean> = _hasLiveVizPermission.asStateFlow()

    private val playbackController = PlaybackController(appContext) { track ->
        _libraryState.value = libraryRepo.recordRecent(_libraryState.value, track.id)
    }

    val playbackState: StateFlow<PlaybackState> = playbackController.state
    val equalizerState: StateFlow<EqualizerUiState> = equalizerManager.state
    val visualizerFrame: StateFlow<VisualizerFrame> = visualizerEngine.frame

    init {
        val prefs = _preferences.value
        equalizerManager.restorePreferences(
            enabled = prefs.eqEnabled,
            presetId = prefs.eqPresetId,
            bandLevels = prefs.eqBandLevels,
            bassBoost = prefs.bassBoost,
            virtualizer = prefs.virtualizer
        )
        playbackController.connect(
            initialShuffle = prefs.shuffleEnabled,
            initialRepeat = prefs.repeatMode,
            initialSpeed = prefs.playbackSpeed
        )

        // Seed initial queue so MiniPlayer is immediately ready with playable tracks
        playbackController.loadQueueIfEmpty(allTracks())

        // Observe Media3 audio session changes to attach EQ + hardware FFT Visualizer
        viewModelScope.launch {
            AudioSessionBridge.sessionId.collectLatest { sessionId ->
                if (sessionId > 0) {
                    equalizerManager.attachToSession(sessionId)
                    visualizerEngine.attachToSession(sessionId)
                }
            }
        }

        // Smooth 30fps visualizer ticker (uses real FFT when granted & active)
        viewModelScope.launch(Dispatchers.Default) {
            while (isActive) {
                val ps = playbackState.value
                val eq = equalizerState.value
                visualizerEngine.tick(
                    isPlaying = ps.isPlaying,
                    positionMs = ps.positionMs,
                    bpm = ps.currentTrack?.bpm ?: 90,
                    eqBandLevels = eq.bands.map { it.level },
                    eqEnabled = eq.enabled,
                    bassBoost = eq.bassBoost
                )
                delay(if (ps.isPlaying) 33L else 120L)
            }
        }

        if (_hasAudioPermission.value) {
            rescanLocalAudio()
        }
    }

    fun requiredAudioPermission(): String =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

    fun checkAudioPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            appContext,
            requiredAudioPermission()
        ) == PackageManager.PERMISSION_GRANTED

    fun onAudioPermissionResult(granted: Boolean) {
        _hasAudioPermission.value = granted
        if (granted) {
            rescanLocalAudio()
        }
    }

    fun onLiveVizPermissionResult(granted: Boolean) {
        _hasLiveVizPermission.value = granted
        if (granted) {
            val sessionId = AudioSessionBridge.sessionId.value
            if (sessionId > 0) visualizerEngine.attachToSession(sessionId)
        }
    }

    fun rescanLocalAudio() {
        if (!checkAudioPermission()) {
            _hasAudioPermission.value = false
            return
        }
        _hasAudioPermission.value = true
        viewModelScope.launch {
            _isScanning.value = true
            val scanned = LocalMediaScanner.scanDeviceAudio(appContext)
            _localTracks.value = scanned
            _isScanning.value = false
        }
    }

    // Online catalog discovery state (All Sources, Audius, Archive.org, Radio Browser, Jamendo, iTunes, Spotify)
    private val _discoverSource = MutableStateFlow(DiscoverSource.ALL)
    val discoverSource: StateFlow<DiscoverSource> = _discoverSource.asStateFlow()

    private val _discoverQuery = MutableStateFlow("")
    val discoverQuery: StateFlow<String> = _discoverQuery.asStateFlow()

    private val _discoverGenre = MutableStateFlow("All")
    val discoverGenre: StateFlow<String> = _discoverGenre.asStateFlow()

    private val _discoverResults = MutableStateFlow<List<Track>>(emptyList())
    val discoverResults: StateFlow<List<Track>> = _discoverResults.asStateFlow()

    private val _isDiscoverLoading = MutableStateFlow(false)
    val isDiscoverLoading: StateFlow<Boolean> = _isDiscoverLoading.asStateFlow()

    private val _discoverError = MutableStateFlow<String?>(null)
    val discoverError: StateFlow<String?> = _discoverError.asStateFlow()

    private val _cachedOnlineTracks = MutableStateFlow<Map<String, Track>>(emptyMap())

    // Lyrics & Non-copyrighted companion video state (LRCLIB + Archive.org movies)
    private val _lyricsResult = MutableStateFlow<LyricsResult?>(null)
    val lyricsResult: StateFlow<LyricsResult?> = _lyricsResult.asStateFlow()

    private val _isLyricsLoading = MutableStateFlow(false)
    val isLyricsLoading: StateFlow<Boolean> = _isLyricsLoading.asStateFlow()

    private val _companionVideo = MutableStateFlow<CompanionVideo?>(null)
    val companionVideo: StateFlow<CompanionVideo?> = _companionVideo.asStateFlow()

    private val _isVideoLoading = MutableStateFlow(false)
    val isVideoLoading: StateFlow<Boolean> = _isVideoLoading.asStateFlow()

    private val _videoError = MutableStateFlow<String?>(null)
    val videoError: StateFlow<String?> = _videoError.asStateFlow()

    private var videoSkipCounter = 0
    private var lastLoadedLyricsTrackId: String? = null
    private var lastLoadedVideoTrackId: String? = null

    fun loadLyricsFor(track: Track, force: Boolean = false) {
        if (!force && lastLoadedLyricsTrackId == track.id && _lyricsResult.value != null) return
        lastLoadedLyricsTrackId = track.id
        viewModelScope.launch {
            _isLyricsLoading.value = true
            _lyricsResult.value = LyricsAndVideoClient.fetchLyrics(track)
            _isLyricsLoading.value = false
        }
    }

    fun loadCompanionVideoFor(track: Track, nextClip: Boolean = false) {
        if (!nextClip && lastLoadedVideoTrackId == track.id && _companionVideo.value != null) return
        if (nextClip) videoSkipCounter += 1 else videoSkipCounter = 0
        lastLoadedVideoTrackId = track.id
        viewModelScope.launch {
            _isVideoLoading.value = true
            _videoError.value = null
            val res = LyricsAndVideoClient.fetchCompanionVideo(track, skipCount = videoSkipCounter)
            res.onSuccess { video ->
                _companionVideo.value = video
            }.onFailure { err ->
                _companionVideo.value = null
                _videoError.value = err.message ?: "No public-domain video available."
            }
            _isVideoLoading.value = false
        }
    }

    fun buildSpotifyAuthUrl(clientId: String): String {
        val verifier = SpotifyPkceHelper.generateCodeVerifier()
        val challenge = SpotifyPkceHelper.codeChallengeS256(verifier)
        return SpotifyPkceHelper.buildAuthorizationUrl(clientId, challenge)
    }

    fun saveCatalogKeys(jamendoId: String, spotifyId: String) {
        updatePrefs { it.copy(jamendoClientId = jamendoId.trim(), spotifyClientId = spotifyId.trim()) }
    }

    fun allTracks(): List<Track> {
        val base = if (_preferences.value.showDemoTracks) demoTracks else emptyList()
        return base + _localTracks.value
    }

    fun allKnownTracks(): List<Track> {
        val localAndDemo = allTracks()
        val seen = localAndDemo.map { it.id }.toSet()
        val extras = _cachedOnlineTracks.value.values.filter { it.id !in seen }
        return localAndDemo + extras
    }

    fun setDiscoverSource(source: DiscoverSource) {
        if (_discoverSource.value == source) return
        _discoverSource.value = source
        _discoverQuery.value = ""
        _discoverGenre.value = when (source) {
            DiscoverSource.ALL -> "Trending"
            DiscoverSource.AUDIUS -> "All"
            DiscoverSource.ARCHIVE -> "jazz"
            DiscoverSource.RADIO -> "Top"
            DiscoverSource.JAMENDO -> "Popular"
            DiscoverSource.ITUNES -> "A.R. Rahman"
            DiscoverSource.SPOTIFY -> "Playlists"
        }
        loadDiscoverCatalog()
    }

    fun setDiscoverQuery(query: String) {
        _discoverQuery.value = query
    }

    fun setJamendoClientId(clientId: String) {
        updatePrefs { it.copy(jamendoClientId = clientId.trim()) }
    }

    fun setSpotifyClientId(clientId: String) {
        updatePrefs { it.copy(spotifyClientId = clientId.trim()) }
    }

    fun selectDiscoverGenre(genre: String) {
        _discoverGenre.value = genre
        _discoverQuery.value = when (_discoverSource.value) {
            DiscoverSource.ALL -> if (genre == "Trending") "" else genre
            DiscoverSource.AUDIUS -> ""
            DiscoverSource.ARCHIVE -> genre
            DiscoverSource.RADIO -> if (genre == "Top") "" else genre
            DiscoverSource.JAMENDO -> if (genre == "Popular") "" else genre
            DiscoverSource.ITUNES -> genre
            DiscoverSource.SPOTIFY -> ""
        }
        loadDiscoverCatalog()
    }

    fun loadDiscoverCatalog() {
        val source = _discoverSource.value
        val query = _discoverQuery.value.trim()
        val genre = _discoverGenre.value
        viewModelScope.launch {
            _isDiscoverLoading.value = true
            _discoverError.value = null
            val res = when (source) {
                DiscoverSource.ALL -> coroutineScope {
                    val effective = query.ifEmpty { if (genre == "Trending" || genre == "All") "" else genre }
                    val audiusDef = async {
                        if (effective.isNotEmpty()) OnlineCatalogClient.searchAudius(effective, 8)
                        else OnlineCatalogClient.fetchAudiusTrending(limit = 8)
                    }
                    val archiveDef = async {
                        OnlineCatalogClient.searchInternetArchive(effective.ifEmpty { "jazz" }, 6)
                    }
                    val radioDef = async {
                        OnlineCatalogClient.fetchRadioStations(effective, 6)
                    }
                    val itunesDef = async {
                        OnlineCatalogClient.searchItunesPreviews(effective.ifEmpty { "A.R. Rahman" }, 8)
                    }
                    val jamendoKey = _preferences.value.jamendoClientId
                    val jamendoDef = if (jamendoKey.isNotBlank()) {
                        async { OnlineCatalogClient.fetchJamendoTracks(jamendoKey, effective, 6) }
                    } else null

                    val lists = listOfNotNull(
                        audiusDef.await().getOrNull(),
                        itunesDef.await().getOrNull(),
                        radioDef.await().getOrNull(),
                        archiveDef.await().getOrNull(),
                        jamendoDef?.await()?.getOrNull()
                    )
                    val merged = StreamingHandoff.interleave(lists)
                    if (merged.isEmpty()) Result.failure(IllegalStateException("No results found across catalogs."))
                    else Result.success(merged)
                }
                DiscoverSource.AUDIUS -> if (query.isNotEmpty()) {
                    OnlineCatalogClient.searchAudius(query)
                } else {
                    OnlineCatalogClient.fetchAudiusTrending(genre)
                }
                DiscoverSource.ARCHIVE -> OnlineCatalogClient.searchInternetArchive(query.ifEmpty { genre })
                DiscoverSource.RADIO -> OnlineCatalogClient.fetchRadioStations(query)
                DiscoverSource.JAMENDO -> OnlineCatalogClient.fetchJamendoTracks(
                    clientId = _preferences.value.jamendoClientId,
                    query = query
                )
                DiscoverSource.ITUNES -> OnlineCatalogClient.searchItunesPreviews(
                    query.ifEmpty { genre }
                )
                DiscoverSource.SPOTIFY -> {
                    val cid = _preferences.value.spotifyClientId
                    if (cid.isBlank()) {
                        Result.failure(IllegalStateException("Add your Spotify Developer Client ID in Settings to connect via OAuth 2.0 PKCE."))
                    } else {
                        Result.success(emptyList())
                    }
                }
            }
            res.onSuccess { list ->
                _discoverResults.value = list
                if (list.isNotEmpty()) {
                    _cachedOnlineTracks.value = _cachedOnlineTracks.value + list.associateBy { it.id }
                }
            }.onFailure { err ->
                _discoverResults.value = emptyList()
                _discoverError.value = err.message ?: "Check your internet connection and try again."
            }
            _isDiscoverLoading.value = false
        }
    }

    fun ensureDiscoverLoaded() {
        if (_discoverResults.value.isEmpty() && !_isDiscoverLoading.value) {
            loadDiscoverCatalog()
        }
    }

    fun visibleTracks(): List<Track> =
        FormatUtils.filterAndSortTracks(
            tracks = allTracks(),
            query = _searchQuery.value,
            sortOrder = _preferences.value.sortOrder
        )

    fun recentTracks(): List<Track> {
        val map = allKnownTracks().associateBy { it.id }
        return _libraryState.value.recentIds.mapNotNull { map[it] }.take(8)
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSortOrder(order: SortOrder) {
        updatePrefs { it.copy(sortOrder = order) }
    }

    fun setThemeMode(mode: ThemeMode) {
        updatePrefs { it.copy(themeMode = mode) }
    }

    fun setVisualizerStyle(style: VisualizerStyle) {
        updatePrefs { it.copy(visualizerStyle = style) }
    }

    fun setShowDemoTracks(show: Boolean) {
        updatePrefs { it.copy(showDemoTracks = show) }
    }

    // Playback controls
    fun playQueue(tracks: List<Track>, startIndex: Int) {
        val target = tracks.getOrNull(startIndex)
        if (target != null && target.uri.startsWith("archive://")) {
            val identifier = target.uri.removePrefix("archive://")
            viewModelScope.launch {
                val resolved = OnlineCatalogClient.resolveArchiveMp3Url(identifier)
                resolved.onSuccess { mp3Url ->
                    val updated = target.copy(uri = mp3Url)
                    val newList = tracks.toMutableList().apply { set(startIndex, updated) }
                    _cachedOnlineTracks.value = _cachedOnlineTracks.value + (updated.id to updated)
                    playbackController.setQueueAndPlay(newList, startIndex, autoPlay = true)
                }.onFailure { err ->
                    _discoverError.value = err.message ?: "Could not load Archive.org MP3."
                }
            }
            return
        }
        playbackController.setQueueAndPlay(tracks, startIndex, autoPlay = true)
    }

    fun shuffleAndPlay(tracks: List<Track>) {
        if (tracks.isEmpty()) return
        val shuffled = tracks.shuffled()
        playbackController.setQueueAndPlay(shuffled, 0, autoPlay = true)
    }

    fun selectQueueIndex(index: Int) {
        val q = playbackState.value.queue
        if (index in q.indices) {
            playbackController.setQueueAndPlay(q, index, autoPlay = true)
        }
    }

    fun togglePlayPause() = playbackController.togglePlayPause()
    fun skipNext() = playbackController.skipNext()
    fun skipPrevious() = playbackController.skipPrevious()
    fun seekTo(positionMs: Long) = playbackController.seekTo(positionMs)

    fun toggleShuffle() {
        playbackController.toggleShuffle()
        updatePrefs { it.copy(shuffleEnabled = playbackController.state.value.shuffleEnabled) }
    }

    fun cycleRepeatMode() {
        val next = playbackController.cycleRepeatMode()
        updatePrefs { it.copy(repeatMode = next) }
    }

    fun setPlaybackSpeed(speed: Float) {
        playbackController.setPlaybackSpeed(speed)
        updatePrefs { it.copy(playbackSpeed = speed) }
    }

    fun setSleepTimerMinutes(minutes: Int) {
        playbackController.setSleepTimerMinutes(minutes)
    }

    // Equalizer controls
    fun setEqEnabled(enabled: Boolean) {
        equalizerManager.setEnabled(enabled)
        persistEqState()
    }

    fun applyEqPreset(preset: EqualizerPreset) {
        equalizerManager.applyPreset(preset)
        persistEqState()
    }

    fun setEqBandLevel(index: Int, level: Float) {
        equalizerManager.setBandLevel(index, level)
        persistEqState()
    }

    fun setBassBoost(amount: Float) {
        equalizerManager.setBassBoost(amount)
        persistEqState()
    }

    fun setVirtualizer(amount: Float) {
        equalizerManager.setVirtualizer(amount)
        persistEqState()
    }

    private fun persistEqState() {
        val eq = equalizerManager.state.value
        updatePrefs {
            it.copy(
                eqEnabled = eq.enabled,
                eqPresetId = eq.selectedPresetId,
                eqBandLevels = eq.bands.map { b -> b.level },
                bassBoost = eq.bassBoost,
                virtualizer = eq.virtualizer
            )
        }
    }

    // Library / Playlists
    fun toggleFavorite(trackId: String) {
        _libraryState.value = libraryRepo.toggleFavorite(_libraryState.value, trackId)
    }

    fun createPlaylist(name: String, initialTrackIds: List<String> = emptyList()) {
        _libraryState.value = libraryRepo.createPlaylist(_libraryState.value, name, initialTrackIds)
    }

    fun renamePlaylist(playlistId: String, newName: String) {
        _libraryState.value = libraryRepo.renamePlaylist(_libraryState.value, playlistId, newName)
    }

    fun deletePlaylist(playlistId: String) {
        _libraryState.value = libraryRepo.deletePlaylist(_libraryState.value, playlistId)
    }

    fun addTrackToPlaylist(playlistId: String, trackId: String) {
        _libraryState.value = libraryRepo.addTrackToPlaylist(_libraryState.value, playlistId, trackId)
    }

    fun removeTrackFromPlaylist(playlistId: String, trackId: String) {
        _libraryState.value = libraryRepo.removeTrackFromPlaylist(_libraryState.value, playlistId, trackId)
    }

    fun clearHistory() {
        val updated = _libraryState.value.copy(recentIds = emptyList())
        libraryRepo.save(updated)
        _libraryState.value = updated
    }

    private fun updatePrefs(transform: (AppPreferences) -> AppPreferences) {
        val next = transform(_preferences.value)
        _preferences.value = next
        prefsStore.save(next)
    }

    override fun onCleared() {
        visualizerEngine.release()
        equalizerManager.release()
        playbackController.release()
        super.onCleared()
    }
}
