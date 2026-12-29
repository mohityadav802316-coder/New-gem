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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mohityadav.mohitmusic.core.model.Playlist
import com.mohityadav.mohitmusic.core.model.SearchHistoryEntry
import com.mohityadav.mohitmusic.core.model.Track
import com.mohityadav.mohitmusic.ui.components.ErrorStateView
import com.mohityadav.mohitmusic.ui.components.LoadingStateView
import com.mohityadav.mohitmusic.ui.components.SectionHeader
import com.mohityadav.mohitmusic.ui.components.TrackCard
import com.mohityadav.mohitmusic.ui.components.TrackRowItem
import com.mohityadav.mohitmusic.viewmodel.HomeUiState

@Composable
fun HomeScreen(
    homeState: HomeUiState,
    recentlyPlayed: List<Track>,
    savedTracks: List<Track>,
    playlists: List<Playlist>,
    recentSearches: List<SearchHistoryEntry>,
    activeTrackId: String?,
    onOpenSearch: () -> Unit,
    onSearchHistoryClick: (String) -> Unit,
    onTrackClick: (Track) -> Unit,
    onPlayNext: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onDownload: (Track) -> Unit,
    onOpenPlaylist: (Long) -> Unit,
    onRetryTrending: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 120.dp)
    ) {
        item {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Mohit Music",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "by Mohityadav",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenSearch),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.padding(6.dp))
                        Text(
                            text = "Search songs, artists, playlists, or paste YouTube URL...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (recentlyPlayed.isNotEmpty()) {
            val continueTrack = recentlyPlayed.first()
            item {
                SectionHeader(title = "Continue Listening")
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clickable { onTrackClick(continueTrack) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = continueTrack.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = continueTrack.artist,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Resume",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(10.dp))
                SectionHeader(title = "Recently Played")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(recentlyPlayed.take(10), key = { it.id }) { track ->
                        TrackCard(track = track, onClick = { onTrackClick(track) })
                    }
                }
            }
        }

        if (playlists.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(10.dp))
                SectionHeader(title = "Quick Playlists")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(playlists, key = { it.id }) { playlist ->
                        AssistChip(
                            onClick = { onOpenPlaylist(playlist.id) },
                            label = { Text(playlist.name) }
                        )
                    }
                }
            }
        }

        if (recentSearches.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(8.dp))
                SectionHeader(title = "Recently Searched")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(recentSearches.take(8), key = { it.id }) { entry ->
                        AssistChip(
                            onClick = { onSearchHistoryClick(entry.query) },
                            label = { Text(entry.query) }
                        )
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(10.dp))
            SectionHeader(title = "Trending & Recommended")
        }

        when {
            homeState.isLoadingTrending -> {
                item { LoadingStateView("Loading trending tracks...") }
            }
            homeState.trendingError != null -> {
                item { ErrorStateView(homeState.trendingError, onRetry = onRetryTrending) }
            }
            else -> {
                items(homeState.trendingTracks, key = { it.id }) { track ->
                    TrackRowItem(
                        track = track,
                        isActive = track.id == activeTrackId,
                        onClick = { onTrackClick(track) },
                        onPlayNext = { onPlayNext(track) },
                        onAddToQueue = { onAddToQueue(track) },
                        onAddToPlaylist = { onAddToPlaylist(track) },
                        onToggleFavorite = { onToggleFavorite(track) },
                        onDownload = { onDownload(track) }
                    )
                }
            }
        }

        if (savedTracks.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(10.dp))
                SectionHeader(title = "Recently Added")
            }
            items(savedTracks.take(8), key = { "saved_${it.id}" }) { track ->
                TrackRowItem(
                    track = track,
                    isActive = track.id == activeTrackId,
                    onClick = { onTrackClick(track) },
                    onPlayNext = { onPlayNext(track) },
                    onAddToQueue = { onAddToQueue(track) },
                    onAddToPlaylist = { onAddToPlaylist(track) },
                    onToggleFavorite = { onToggleFavorite(track) },
                    onDownload = { onDownload(track) }
                )
            }
        }
    }
}
