package com.mohityadav.mohitmusic.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mohityadav.mohitmusic.core.model.AppThemeMode
import com.mohityadav.mohitmusic.core.model.AudioQuality
import com.mohityadav.mohitmusic.core.model.AudioSourceType
import com.mohityadav.mohitmusic.core.model.ChannelSubscription
import com.mohityadav.mohitmusic.core.model.DownloadItem
import com.mohityadav.mohitmusic.core.model.DownloadStatus
import com.mohityadav.mohitmusic.core.model.Playlist
import com.mohityadav.mohitmusic.core.model.Track
import com.mohityadav.mohitmusic.core.model.UserSettings
import com.mohityadav.mohitmusic.core.util.TimeFormatter
import com.mohityadav.mohitmusic.ui.components.EmptyStateView
import com.mohityadav.mohitmusic.ui.components.TrackRowItem

@Composable
fun LibraryScreen(
    recentlyPlayed: List<Track>,
    favorites: List<Track>,
    savedTracks: List<Track>,
    localAudio: List<Track>,
    playlists: List<Playlist>,
    downloads: List<DownloadItem>,
    history: List<Track>,
    activeTrackId: String?,
    onScanLocalAudio: () -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onOpenPlaylist: (Long) -> Unit,
    onTrackClick: (Track) -> Unit,
    onPlayQueue: (List<Track>, Boolean) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onDownloadTrack: (Track) -> Unit,
    onPauseDownload: (String) -> Unit,
    onResumeDownload: (DownloadItem) -> Unit,
    onCancelDownload: (String) -> Unit,
    onDeleteDownload: (String) -> Unit,
    onRemoveHistoryTrack: (String) -> Unit,
    onClearHistory: () -> Unit
) {
    val tabs = listOf("Playlists", "Favorites", "Recent", "Local Audio", "Downloads", "History", "Saved")
    var selectedTab by remember { mutableIntStateOf(0) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = "Your Library",
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(tabs) { idx, label ->
                FilterChip(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    label = { Text(label) }
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 120.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    item {
                        Button(
                            onClick = { showCreatePlaylistDialog = true },
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("New Playlist")
                        }
                    }
                    if (playlists.isEmpty()) {
                        item { EmptyStateView("No playlists yet", "Create personal playlists to organize your favorite tracks.") }
                    } else {
                        items(playlists, key = { it.id }) { pl ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                                    .clickable { onOpenPlaylist(pl.id) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(pl.name, style = MaterialTheme.typography.titleMedium)
                                        if (pl.description.isNotBlank()) {
                                            Text(pl.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    Icon(Icons.Default.PlayArrow, contentDescription = "Open playlist")
                                }
                            }
                        }
                    }
                }
                1 -> {
                    if (favorites.isEmpty()) {
                        item { EmptyStateView("No favorites yet", "Tap the heart icon on any track to save it here.") }
                    } else {
                        item {
                            Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { onPlayQueue(favorites, false) }) { Text("Play All") }
                                OutlinedButton(onClick = { onPlayQueue(favorites, true) }) { Text("Shuffle") }
                            }
                        }
                        items(favorites, key = { it.id }) { track ->
                            TrackRowItem(
                                track = track,
                                isActive = track.id == activeTrackId,
                                onClick = { onTrackClick(track) },
                                onAddToPlaylist = { onAddToPlaylist(track) },
                                onToggleFavorite = { onToggleFavorite(track) },
                                onDownload = { onDownloadTrack(track) }
                            )
                        }
                    }
                }
                2 -> {
                    if (recentlyPlayed.isEmpty()) {
                        item { EmptyStateView("Nothing played yet", "Your recently played songs will appear here.") }
                    } else {
                        items(recentlyPlayed, key = { it.id }) { track ->
                            TrackRowItem(
                                track = track,
                                isActive = track.id == activeTrackId,
                                onClick = { onTrackClick(track) },
                                onAddToPlaylist = { onAddToPlaylist(track) },
                                onToggleFavorite = { onToggleFavorite(track) },
                                onDownload = { onDownloadTrack(track) }
                            )
                        }
                    }
                }
                3 -> {
                    item {
                        Button(
                            onClick = onScanLocalAudio,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Default.FolderOpen, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Scan Device Audio")
                        }
                    }
                    if (localAudio.isEmpty()) {
                        item { EmptyStateView("No local audio loaded", "Grant audio permission and tap Scan Device Audio to play MP3, M4A, FLAC, WAV, OGG, or Opus files.") }
                    } else {
                        items(localAudio, key = { it.id }) { track ->
                            TrackRowItem(
                                track = track,
                                isActive = track.id == activeTrackId,
                                onClick = { onTrackClick(track) },
                                onAddToPlaylist = { onAddToPlaylist(track) },
                                onToggleFavorite = { onToggleFavorite(track) }
                            )
                        }
                    }
                }
                4 -> {
                    if (downloads.isEmpty()) {
                        item { EmptyStateView("No downloads", "Download legally accessible tracks from any track menu.") }
                    } else {
                        items(downloads, key = { it.trackId }) { item ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(item.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${item.artist} • ${item.status.name}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    if (item.status == DownloadStatus.DOWNLOADING || item.status == DownloadStatus.PAUSED) {
                                        LinearProgressIndicator(
                                            progress = { item.progressFraction },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                    }
                                    val sizeLabel = if (item.totalBytes > 0L) {
                                        "${TimeFormatter.formatFileSize(item.bytesDownloaded)} / ${TimeFormatter.formatFileSize(item.totalBytes)}"
                                    } else {
                                        TimeFormatter.formatFileSize(item.bytesDownloaded)
                                    }
                                    Text("${item.fileName} ($sizeLabel)", style = MaterialTheme.typography.labelMedium)
                                    item.errorMessage?.let { err ->
                                        Text(err, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        when (item.status) {
                                            DownloadStatus.DOWNLOADING -> {
                                                IconButton(onClick = { onPauseDownload(item.trackId) }) {
                                                    Icon(Icons.Default.Pause, contentDescription = "Pause download")
                                                }
                                                IconButton(onClick = { onCancelDownload(item.trackId) }) {
                                                    Icon(Icons.Default.Cancel, contentDescription = "Cancel download")
                                                }
                                            }
                                            DownloadStatus.PAUSED, DownloadStatus.FAILED -> {
                                                IconButton(onClick = { onResumeDownload(item) }) {
                                                    Icon(Icons.Default.PlayArrow, contentDescription = "Resume download")
                                                }
                                                IconButton(onClick = { onDeleteDownload(item.trackId) }) {
                                                    Icon(Icons.Default.Delete, contentDescription = "Delete record")
                                                }
                                            }
                                            DownloadStatus.COMPLETED -> {
                                                if (!item.destinationUri.isNullOrBlank()) {
                                                    TextButton(onClick = {
                                                        onTrackClick(
                                                            Track(
                                                                id = item.trackId,
                                                                title = item.title,
                                                                artist = item.artist,
                                                                durationMs = 0L,
                                                                thumbnailUrl = item.thumbnailUrl,
                                                                sourceUrl = item.destinationUri!!,
                                                                streamUrl = item.destinationUri!!,
                                                                sourceType = AudioSourceType.LOCAL,
                                                                mimeType = item.mimeType
                                                            )
                                                        )
                                                    }) { Text("Play File") }
                                                }
                                                IconButton(onClick = { onDeleteDownload(item.trackId) }) {
                                                    Icon(Icons.Default.Delete, contentDescription = "Delete record")
                                                }
                                            }
                                            else -> {
                                                IconButton(onClick = { onDeleteDownload(item.trackId) }) {
                                                    Icon(Icons.Default.Delete, contentDescription = "Remove")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                5 -> {
                    if (history.isEmpty()) {
                        item { EmptyStateView("No playback history", "Played songs will be logged here when history saving is enabled.") }
                    } else {
                        item {
                            TextButton(
                                onClick = onClearHistory,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            ) { Text("Clear Playback History") }
                        }
                        itemsIndexed(history) { idx, track ->
                            TrackRowItem(
                                track = track,
                                isActive = track.id == activeTrackId,
                                onClick = { onTrackClick(track) },
                                onRemove = { onRemoveHistoryTrack(track.id) },
                                removeLabel = "Remove from History"
                            )
                        }
                    }
                }
                else -> {
                    if (savedTracks.isEmpty()) {
                        item { EmptyStateView("No saved tracks", "Tracks you play or favorite are stored in your local catalog.") }
                    } else {
                        items(savedTracks, key = { it.id }) { track ->
                            TrackRowItem(
                                track = track,
                                isActive = track.id == activeTrackId,
                                onClick = { onTrackClick(track) },
                                onAddToPlaylist = { onAddToPlaylist(track) },
                                onToggleFavorite = { onToggleFavorite(track) },
                                onDownload = { onDownloadTrack(track) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreatePlaylistDialog) {
        AlertDialog(
            onDismissRequest = { showCreatePlaylistDialog = false },
            title = { Text("Create Playlist") },
            text = {
                OutlinedTextField(
                    value = newPlaylistName,
                    onValueChange = { newPlaylistName = it },
                    label = { Text("Playlist name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newPlaylistName.isNotBlank()) {
                        onCreatePlaylist(newPlaylistName)
                        newPlaylistName = ""
                        showCreatePlaylistDialog = false
                    }
                }) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePlaylistDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun PlaylistDetailScreen(
    playlist: Playlist,
    tracks: List<Track>,
    isRemote: Boolean,
    onBack: () -> Unit,
    onRename: (String) -> Unit,
    onDelete: () -> Unit,
    onPlayAll: (Boolean) -> Unit,
    onTrackClick: (Track) -> Unit,
    onRemoveTrack: (String) -> Unit,
    onMoveTrack: (Int, Int) -> Unit
) {
    var showRenameDialog by remember { mutableStateOf(false) }
    var renameText by remember(playlist.name) { mutableStateOf(playlist.name) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(playlist.name, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    if (isRemote) "Remote Playlist • ${tracks.size} tracks" else "Personal Playlist • ${tracks.size} tracks",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (!isRemote) {
                IconButton(onClick = { showRenameDialog = true }) {
                    Icon(Icons.Default.Edit, contentDescription = "Rename playlist")
                }
                IconButton(onClick = {
                    onDelete()
                    onBack()
                }) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete playlist")
                }
            }
        }

        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(onClick = { onPlayAll(false) }, enabled = tracks.isNotEmpty()) {
                Icon(Icons.Default.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Play All")
            }
            OutlinedButton(onClick = { onPlayAll(true) }, enabled = tracks.isNotEmpty()) {
                Icon(Icons.Default.Shuffle, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Shuffle")
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 120.dp)
        ) {
            if (tracks.isEmpty()) {
                item { EmptyStateView("Playlist is empty", "Add tracks from Home or Search via the 3-dot menu.") }
            } else {
                itemsIndexed(tracks, key = { _, t -> t.id }) { index, track ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TrackRowItem(
                            track = track,
                            onClick = { onTrackClick(track) },
                            onRemove = if (!isRemote) { { onRemoveTrack(track.id) } } else null,
                            removeLabel = "Remove from Playlist",
                            modifier = Modifier.weight(1f)
                        )
                        if (!isRemote) {
                            IconButton(
                                onClick = { onMoveTrack(index, index - 1) },
                                enabled = index > 0
                            ) {
                                Icon(Icons.Default.ArrowUpward, contentDescription = "Move up")
                            }
                            IconButton(
                                onClick = { onMoveTrack(index, index + 1) },
                                enabled = index < tracks.lastIndex
                            ) {
                                Icon(Icons.Default.ArrowDownward, contentDescription = "Move down")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRenameDialog) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text("Rename Playlist") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (renameText.isNotBlank()) {
                        onRename(renameText)
                        showRenameDialog = false
                    }
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun SubscriptionsScreen(
    subscriptions: List<ChannelSubscription>,
    onAddChannelUrl: (String) -> Unit,
    onRefreshAll: () -> Unit,
    onToggleChannelNotifications: (String, Boolean) -> Unit,
    onRemoveChannel: (String) -> Unit,
    onOpenLatestTrackUrl: (String) -> Unit
) {
    var channelUrlInput by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Saved Channels", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Stored locally on device (no YouTube account login required)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onRefreshAll) {
                Icon(Icons.Default.Refresh, contentDescription = "Refresh channels")
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = channelUrlInput,
                onValueChange = { channelUrlInput = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Paste YouTube channel URL...") },
                singleLine = true
            )
            Spacer(modifier = Modifier.width(8.dp))
            Button(onClick = {
                if (channelUrlInput.isNotBlank()) {
                    onAddChannelUrl(channelUrlInput.trim())
                    channelUrlInput = ""
                }
            }) { Text("Save") }
        }

        Spacer(modifier = Modifier.height(8.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 120.dp)
        ) {
            if (subscriptions.isEmpty()) {
                item {
                    EmptyStateView(
                        title = "No saved channels",
                        subtitle = "Search for channels in Search or paste a channel URL above to track public uploads locally."
                    )
                }
            } else {
                items(subscriptions, key = { it.channelUrl }) { sub ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(sub.name, style = MaterialTheme.typography.titleMedium)
                                    sub.latestTrackTitle?.let { latest ->
                                        Text(
                                            "Latest: $latest",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Switch(
                                    checked = sub.notificationsEnabled,
                                    onCheckedChange = { onToggleChannelNotifications(sub.channelUrl, it) }
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                sub.latestTrackUrl?.let { url ->
                                    TextButton(onClick = { onOpenLatestTrackUrl(url) }) {
                                        Text("Play Latest")
                                    }
                                }
                                TextButton(onClick = { onRemoveChannel(sub.channelUrl) }) {
                                    Text("Remove")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    settings: UserSettings,
    appVersionName: String,
    onSetTheme: (AppThemeMode) -> Unit,
    onSetAudioQuality: (AudioQuality) -> Unit,
    onSetAutoplayNext: (Boolean) -> Unit,
    onSetRestorePlayback: (Boolean) -> Unit,
    onSetBackgroundPlayback: (Boolean) -> Unit,
    onSetNotifications: (Boolean) -> Unit,
    onSetSaveHistory: (Boolean) -> Unit,
    onPickDownloadFolder: () -> Unit,
    onClearCache: () -> Unit,
    onClearPlaybackHistory: () -> Unit,
    onClearSearchHistory: () -> Unit
) {
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showLicensesDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Text("Settings", style = MaterialTheme.typography.headlineSmall) }

        item {
            Text("Theme", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = settings.themeMode == mode,
                        onClick = { onSetTheme(mode) },
                        label = { Text(mode.label) }
                    )
                }
            }
        }

        item {
            Text("Preferred Audio Quality", style = MaterialTheme.typography.titleMedium)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AudioQuality.entries) { quality ->
                    FilterChip(
                        selected = settings.preferredAudioQuality == quality,
                        onClick = { onSetAudioQuality(quality) },
                        label = { Text(quality.label) }
                    )
                }
            }
        }

        item {
            SettingToggleRow("Autoplay Next Track", "Automatically advance queue when a track ends", settings.autoplayNext, onSetAutoplayNext)
            SettingToggleRow("Restore Playback State", "Remember queue context across sessions", settings.restorePlaybackOnStart, onSetRestorePlayback)
            SettingToggleRow("Background Playback", "Keep audio playing when minimized or screen is off", settings.backgroundPlaybackEnabled, onSetBackgroundPlayback)
            SettingToggleRow("Notifications", "Allow channel update and playback notifications", settings.notificationsEnabled, onSetNotifications)
            SettingToggleRow("Save Playback History", "Store played songs locally in History", settings.savePlaybackHistory, onSetSaveHistory)
        }

        item {
            Text("Storage & Data", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedButton(onClick = onPickDownloadFolder, modifier = Modifier.fillMaxWidth()) {
                Text(if (settings.downloadDirectoryUri != null) "Change Download Folder (SAF Active)" else "Choose Download Folder (Android SAF)")
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onClearCache, modifier = Modifier.weight(1f)) { Text("Clear Cache") }
                OutlinedButton(onClick = onClearPlaybackHistory, modifier = Modifier.weight(1f)) { Text("Clear History") }
            }
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedButton(onClick = onClearSearchHistory, modifier = Modifier.fillMaxWidth()) {
                Text("Clear Search History")
            }
        }

        item {
            Text("Legal & About", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { showPrivacyDialog = true }, modifier = Modifier.weight(1f)) { Text("Privacy Info") }
                OutlinedButton(onClick = { showLicensesDialog = true }, modifier = Modifier.weight(1f)) { Text("Open-Source Licenses") }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Mohit Music v$appVersionName", style = MaterialTheme.typography.titleMedium)
                    Text("Developer / Brand: Mohityadav", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "Application ID: com.mohityadav.mohitmusic • Licensed under GPL-3.0",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("Privacy Information") },
            text = {
                Text(
                    "Mohit Music stores your playlists, favorites, local channel subscriptions, and history strictly on your device using Room and DataStore. No personal analytics, telemetry, or account credentials are collected by Mohityadav. Network requests are made directly to public media endpoints when you search or stream."
                )
            },
            confirmButton = { TextButton(onClick = { showPrivacyDialog = false }) { Text("Close") } }
        )
    }

    if (showLicensesDialog) {
        AlertDialog(
            onDismissRequest = { showLicensesDialog = false },
            title = { Text("Open-Source Licenses") },
            text = {
                Text(
                    "• Mohit Music — GPL-3.0 (Mohityadav)
" +
                        "• NewPipe Extractor — GPL-3.0 (TeamNewPipe)
" +
                        "• AndroidX & Jetpack Compose — Apache 2.0
" +
                        "• AndroidX Media3 (ExoPlayer) — Apache 2.0
" +
                        "• Kotlin & Coroutines — Apache 2.0
" +
                        "• OkHttp — Apache 2.0
" +
                        "• Coil — Apache 2.0"
                )
            },
            confirmButton = { TextButton(onClick = { showLicensesDialog = false }) { Text("Close") } }
        )
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
