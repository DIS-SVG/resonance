package org.openmusic.resonance.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import org.openmusic.resonance.data.DiscoverSource
import org.openmusic.resonance.data.model.Track
import org.openmusic.resonance.ui.components.TrackRow

private val ALL_SUGGESTIONS = listOf("Trending", "Bollywood", "A.R. Rahman", "Tamil", "Lo-Fi", "Arijit Singh", "Jazz", "Electronic")
private val AUDIUS_GENRES = listOf("All", "Electronic", "Hip-Hop/Rap", "Pop", "Ambient", "Rock", "R&B/Soul", "Lo-Fi")
private val ARCHIVE_SUBJECTS = listOf("jazz", "classical", "ambient", "blues", "folk", "live concert", "synth")
private val RADIO_TAGS = listOf("Top", "Bollywood", "Pop", "Jazz", "Lo-Fi", "Rock", "Classical", "News")
private val JAMENDO_GENRES = listOf("Popular", "lofi", "ambient", "rock", "electronic", "jazz", "acoustic")
private val ITUNES_SUGGESTIONS = listOf("A.R. Rahman", "The Weeknd", "Daft Punk", "Taylor Swift", "Arijit Singh", "Coldplay")
private val SPOTIFY_CHIPS = listOf("Playlists")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DiscoverScreen(
    source: DiscoverSource,
    query: String,
    selectedGenre: String,
    results: List<Track>,
    isLoading: Boolean,
    errorMessage: String?,
    currentTrackId: String?,
    favoriteIds: Set<String>,
    onSourceChange: (DiscoverSource) -> Unit,
    onQueryChange: (String) -> Unit,
    onGenreSelect: (String) -> Unit,
    onSearchSubmit: () -> Unit,
    onRetry: () -> Unit,
    onPlayTrack: (List<Track>, Int) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    modifier: Modifier = Modifier
) {
    val chips = when (source) {
        DiscoverSource.ALL -> ALL_SUGGESTIONS
        DiscoverSource.AUDIUS -> AUDIUS_GENRES
        DiscoverSource.ARCHIVE -> ARCHIVE_SUBJECTS
        DiscoverSource.RADIO -> RADIO_TAGS
        DiscoverSource.JAMENDO -> JAMENDO_GENRES
        DiscoverSource.ITUNES -> ITUNES_SUGGESTIONS
        DiscoverSource.SPOTIFY -> SPOTIFY_CHIPS
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(top = 18.dp, bottom = 160.dp, start = 16.dp, end = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Discover",
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = source.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Source switcher
        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DiscoverSource.entries.forEach { s ->
                    FilterChip(
                        selected = source == s,
                        onClick = { onSourceChange(s) },
                        label = { Text(s.label) }
                    )
                }
            }
        }

        // Search box
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = {
                        Text(
                            when (source) {
                                DiscoverSource.ALL -> "Search any song, artist, or station…"
                                DiscoverSource.AUDIUS -> "Search free full-length songs…"
                                DiscoverSource.ARCHIVE -> "Search public-domain audio & live sets…"
                                DiscoverSource.RADIO -> "Search stations, genres, countries…"
                                DiscoverSource.JAMENDO -> "Search Creative Commons tracks…"
                                DiscoverSource.ITUNES -> "Search artists or songs (30s preview)…"
                                DiscoverSource.SPOTIFY -> "Configure Spotify Client ID in Settings…"
                            }
                        )
                    },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearchSubmit() }),
                    shape = RoundedCornerShape(0.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = onSearchSubmit,
                    shape = RoundedCornerShape(0.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 15.dp)
                ) {
                    Text("GO")
                }
            }
        }

        // Quick genre / suggestion chips
        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                chips.forEach { chip ->
                    FilterChip(
                        selected = selectedGenre == chip,
                        onClick = { onGenreSelect(chip) },
                        label = { Text(chip) }
                    )
                }
            }
        }

        // Honest open-catalog info note
        item {
            Surface(
                shape = RoundedCornerShape(0.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        Icons.Rounded.Public,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = when (source) {
                            DiscoverSource.ALL -> "Searches Audius (full free tracks), Archive.org, Live Radio, Jamendo (if key set), and iTunes (30s previews + legal handoff to Spotify / YouTube Music / JioSaavn)."
                            DiscoverSource.AUDIUS -> "Streams full-length songs freely from independent creators via Audius. No account needed."
                            DiscoverSource.ARCHIVE -> "Streams public-domain recordings & live concerts from Internet Archive (Archive.org)."
                            DiscoverSource.RADIO -> "Streams free live broadcasts worldwide via Radio Browser."
                            DiscoverSource.JAMENDO -> "Creative Commons full tracks via Jamendo. Paste your own free client_id in Settings."
                            DiscoverSource.ITUNES -> "Commercial songs play official 30-second previews — tap Open Full in Now Playing for Spotify, YouTube Music, JioSaavn, or Apple Music."
                            DiscoverSource.SPOTIFY -> "Connect your own Spotify Developer Client ID in Settings (OAuth 2.0 PKCE, zero embedded secrets)."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        when {
            isLoading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(28.dp))
                            Text(
                                "Loading ${source.label.lowercase()}…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            errorMessage != null -> {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                "Couldn't load online catalog",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                errorMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(onClick = onRetry, shape = RoundedCornerShape(12.dp)) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Retry")
                            }
                        }
                    }
                }
            }

            results.isEmpty() -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "No results found. Try a different search or genre.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            else -> {
                itemsIndexed(results, key = { _, t -> t.id }) { index, track ->
                    TrackRow(
                        track = track,
                        isActive = track.id == currentTrackId,
                        isFavorite = track.id in favoriteIds,
                        onClick = { onPlayTrack(results, index) },
                        onToggleFavorite = { onToggleFavorite(track.id) },
                        onAddToPlaylist = { onAddToPlaylist(track) }
                    )
                }
            }
        }
    }
}
