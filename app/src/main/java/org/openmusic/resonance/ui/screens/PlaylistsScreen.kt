package org.openmusic.resonance.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import org.openmusic.resonance.data.model.Playlist
import org.openmusic.resonance.data.model.Track
import org.openmusic.resonance.ui.components.ArtworkView
import org.openmusic.resonance.ui.components.CreateOrRenamePlaylistDialog
import org.openmusic.resonance.ui.components.TrackRow
import org.openmusic.resonance.util.FormatUtils

private const val FAVORITES_PLAYLIST_ID = "__favorites__"

@Composable
fun PlaylistsScreen(
    allTracks: List<Track>,
    playlists: List<Playlist>,
    favoriteIds: Set<String>,
    currentTrackId: String?,
    onCreatePlaylist: (String) -> Unit,
    onRenamePlaylist: (String, String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onRemoveTrackFromPlaylist: (String, String) -> Unit,
    onPlayQueue: (List<Track>, Int) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedPlaylistId by remember { mutableStateOf<String?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var renamingPlaylist by remember { mutableStateOf<Playlist?>(null) }

    val trackById = remember(allTracks) { allTracks.associateBy { it.id } }
    val favoriteTracks = remember(allTracks, favoriteIds) {
        allTracks.filter { it.id in favoriteIds }
    }

    if (showCreateDialog) {
        CreateOrRenamePlaylistDialog(
            title = "New playlist",
            confirmLabel = "Create",
            onDismiss = { showCreateDialog = false },
            onConfirm = { name ->
                onCreatePlaylist(name)
                showCreateDialog = false
            }
        )
    }

    renamingPlaylist?.let { target ->
        CreateOrRenamePlaylistDialog(
            title = "Rename playlist",
            initialName = target.name,
            confirmLabel = "Save",
            onDismiss = { renamingPlaylist = null },
            onConfirm = { name ->
                onRenamePlaylist(target.id, name)
                renamingPlaylist = null
            }
        )
    }

    val activeId = selectedPlaylistId
    if (activeId != null) {
        val isFavorites = activeId == FAVORITES_PLAYLIST_ID
        val customPlaylist = playlists.firstOrNull { it.id == activeId }
        val title = if (isFavorites) "Favorites" else customPlaylist?.name ?: "Playlist"
        val itemsList = if (isFavorites) {
            favoriteTracks
        } else {
            customPlaylist?.trackIds?.mapNotNull { trackById[it] }.orEmpty()
        }

        Column(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { selectedPlaylistId = null }) {
                    Icon(Icons.Rounded.ChevronLeft, contentDescription = "Back")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = FormatUtils.formatTrackCount(itemsList.size),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (!isFavorites && customPlaylist != null) {
                    IconButton(onClick = { renamingPlaylist = customPlaylist }) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Rename playlist")
                    }
                    IconButton(onClick = {
                        onDeletePlaylist(customPlaylist.id)
                        selectedPlaylistId = null
                    }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete playlist")
                    }
                }
            }

            if (itemsList.isNotEmpty()) {
                Button(
                    onClick = { onPlayQueue(itemsList, 0) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Play playlist")
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 160.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (itemsList.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No tracks here yet. Use the menu on any song to add it.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    itemsIndexed(itemsList, key = { _, t -> "${activeId}_${t.id}" }) { index, track ->
                        TrackRow(
                            track = track,
                            isActive = track.id == currentTrackId,
                            isFavorite = track.id in favoriteIds,
                            onClick = { onPlayQueue(itemsList, index) },
                            onToggleFavorite = { onToggleFavorite(track.id) },
                            onAddToPlaylist = { onAddToPlaylist(track) },
                            onRemoveFromPlaylist = if (!isFavorites && customPlaylist != null) {
                                { onRemoveTrackFromPlaylist(customPlaylist.id, track.id) }
                            } else null
                        )
                    }
                }
            }
        }
        return
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LazyColumn(
            contentPadding = PaddingValues(top = 18.dp, bottom = 160.dp, start = 16.dp, end = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Playlists",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Organize your listening offline",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { selectedPlaylistId = FAVORITES_PLAYLIST_ID }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Favorite,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Favorites", style = MaterialTheme.typography.titleLarge)
                            Text(
                                FormatUtils.formatTrackCount(favoriteTracks.size),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { if (favoriteTracks.isNotEmpty()) onPlayQueue(favoriteTracks, 0) },
                            enabled = favoriteTracks.isNotEmpty()
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Play favorites")
                        }
                    }
                }
            }

            items(playlists, key = { it.id }) { playlist ->
                val pTracks = playlist.trackIds.mapNotNull { trackById[it] }
                val coverTrack = pTracks.firstOrNull()
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { selectedPlaylistId = playlist.id }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (coverTrack != null) {
                            ArtworkView(
                                track = coverTrack,
                                cornerRadius = 14.dp,
                                modifier = Modifier.size(58.dp)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(58.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.QueueMusic,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(playlist.name, style = MaterialTheme.typography.titleLarge)
                            Text(
                                FormatUtils.formatTrackCount(pTracks.size),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { if (pTracks.isNotEmpty()) onPlayQueue(pTracks, 0) },
                            enabled = pTracks.isNotEmpty()
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Play ${playlist.name}")
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showCreateDialog = true },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 104.dp)
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Create playlist")
        }
    }
}
