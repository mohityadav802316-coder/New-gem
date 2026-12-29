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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mohityadav.mohitmusic.core.model.SearchFilter
import com.mohityadav.mohitmusic.core.model.SearchHistoryEntry
import com.mohityadav.mohitmusic.core.model.SearchResultItem
import com.mohityadav.mohitmusic.core.model.Track
import com.mohityadav.mohitmusic.ui.components.EmptyStateView
import com.mohityadav.mohitmusic.ui.components.ErrorStateView
import com.mohityadav.mohitmusic.ui.components.LoadingStateView
import com.mohityadav.mohitmusic.ui.components.TrackRowItem
import com.mohityadav.mohitmusic.viewmodel.SearchUiState

@Composable
fun SearchScreen(
    state: SearchUiState,
    searchHistory: List<SearchHistoryEntry>,
    activeTrackId: String?,
    onQueryChange: (String) -> Unit,
    onSearchSubmit: (String?) -> Unit,
    onFilterChange: (SearchFilter) -> Unit,
    onRemoveHistoryItem: (Long) -> Unit,
    onClearAllHistory: () -> Unit,
    onTrackClick: (Track) -> Unit,
    onPlayNext: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onDownload: (Track) -> Unit,
    onSubscribeChannel: (String) -> Unit,
    onOpenRemotePlaylist: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = state.query,
            onValueChange = onQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            placeholder = { Text("Search music, videos, channels, or paste URL") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (state.query.isNotBlank()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Default.Close, contentDescription = "Clear query")
                    }
                }
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSearchSubmit(null) })
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(SearchFilter.entries) { filter ->
                FilterChip(
                    selected = state.filter == filter,
                    onClick = { onFilterChange(filter) },
                    label = { Text(filter.label) }
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 120.dp)
        ) {
            if (state.suggestions.isNotEmpty()) {
                items(state.suggestions) { suggestion ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSearchSubmit(suggestion) }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(text = suggestion, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }

            when {
                state.isLoading -> {
                    item { LoadingStateView("Searching...") }
                }
                state.errorMessage != null -> {
                    item { ErrorStateView(state.errorMessage, onRetry = { onSearchSubmit(null) }) }
                }
                state.results.isNotEmpty() -> {
                    items(state.results) { item ->
                        when (item) {
                            is SearchResultItem.TrackResult -> {
                                TrackRowItem(
                                    track = item.track,
                                    isActive = item.track.id == activeTrackId,
                                    onClick = { onTrackClick(item.track) },
                                    onPlayNext = { onPlayNext(item.track) },
                                    onAddToQueue = { onAddToQueue(item.track) },
                                    onAddToPlaylist = { onAddToPlaylist(item.track) },
                                    onToggleFavorite = { onToggleFavorite(item.track) },
                                    onDownload = { onDownload(item.track) }
                                )
                            }
                            is SearchResultItem.ChannelResult -> {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Subscriptions, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("Channel", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Button(onClick = { onSubscribeChannel(item.url) }) {
                                        Text("Save")
                                    }
                                }
                            }
                            is SearchResultItem.PlaylistResult -> {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenRemotePlaylist(item.url) }
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.PlaylistPlay, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${item.uploaderName} • ${item.streamCount} tracks", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
                searchHistory.isNotEmpty() -> {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Recent Searches", style = MaterialTheme.typography.titleMedium)
                            TextButton(onClick = onClearAllHistory) {
                                Text("Clear All")
                            }
                        }
                    }
                    items(searchHistory, key = { it.id }) { entry ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSearchSubmit(entry.query) }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.History, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(entry.query, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                            IconButton(onClick = { onRemoveHistoryItem(entry.id) }) {
                                Icon(Icons.Default.Close, contentDescription = "Remove search entry")
                            }
                        }
                    }
                }
                else -> {
                    item {
                        EmptyStateView(
                            title = "Search Mohit Music",
                            subtitle = "Search YouTube songs, channels, playlists, or paste any YouTube or direct audio URL."
                        )
                    }
                }
            }
        }
    }
}
