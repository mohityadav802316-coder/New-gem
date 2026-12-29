package com.mohityadav.mohitmusic.viewmodel

import android.app.Application
import android.app.NotificationManager
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mohityadav.mohitmusic.MohitMusicApp
import com.mohityadav.mohitmusic.core.model.AppThemeMode
import com.mohityadav.mohitmusic.core.model.AudioQuality
import com.mohityadav.mohitmusic.core.model.ChannelSubscription
import com.mohityadav.mohitmusic.core.model.DownloadItem
import com.mohityadav.mohitmusic.core.model.PlaybackState
import com.mohityadav.mohitmusic.core.model.Playlist
import com.mohityadav.mohitmusic.core.model.SearchFilter
import com.mohityadav.mohitmusic.core.model.SearchHistoryEntry
import com.mohityadav.mohitmusic.core.model.SearchResultItem
import com.mohityadav.mohitmusic.core.model.Track
import com.mohityadav.mohitmusic.core.model.UserSettings
import com.mohityadav.mohitmusic.core.result.AppResult
import com.mohityadav.mohitmusic.youtube.YouTubeUrlParser
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SearchUiState(
    val query: String = "",
    val filter: SearchFilter = SearchFilter.ALL,
    val suggestions: List<String> = emptyList(),
    val results: List<SearchResultItem> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

data class HomeUiState(
    val trendingTracks: List<Track> = emptyList(),
    val isLoadingTrending: Boolean = false,
    val trendingError: String? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as MohitMusicApp).container
    private val repository = container.repository
    private val youtube = container.youtubeExtractor
    val musicEngine = container.musicEngine

    val playbackState: StateFlow<PlaybackState> = musicEngine.playbackState
    val settings: StateFlow<UserSettings> = repository.userSettings
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserSettings())
    val recentlyPlayed: StateFlow<List<Track>> = repository.observeRecentlyPlayed()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val savedTracks: StateFlow<List<Track>> = repository.observeAllSavedTracks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val favorites: StateFlow<List<Track>> = repository.observeFavorites()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val playbackHistory: StateFlow<List<Track>> = repository.observePlaybackHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val searchHistory: StateFlow<List<SearchHistoryEntry>> = repository.observeSearchHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val playlists: StateFlow<List<Playlist>> = repository.observePlaylists()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val subscriptions: StateFlow<List<ChannelSubscription>> = repository.observeSubscriptions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val downloads: StateFlow<List<DownloadItem>> = repository.observeDownloads()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _homeState = MutableStateFlow(HomeUiState())
    val homeState: StateFlow<HomeUiState> = _homeState.asStateFlow()

    private val _searchState = MutableStateFlow(SearchUiState())
    val searchState: StateFlow<SearchUiState> = _searchState.asStateFlow()

    private val _localAudioTracks = MutableStateFlow<List<Track>>(emptyList())
    val localAudioTracks: StateFlow<List<Track>> = _localAudioTracks.asStateFlow()

    private val _remotePlaylist = MutableStateFlow<Playlist?>(null)
    val remotePlaylist: StateFlow<Playlist?> = _remotePlaylist.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private var suggestionJob: Job? = null

    init {
        viewModelScope.launch {
            settings.collect { pref ->
                musicEngine.updatePreferences(pref.preferredAudioQuality, pref.autoplayNext)
            }
        }
        loadTrending()
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun loadTrending() {
        viewModelScope.launch {
            _homeState.update { it.copy(isLoadingTrending = true, trendingError = null) }
            when (val res = youtube.getTrendingTracks()) {
                is AppResult.Success -> _homeState.update {
                    it.copy(trendingTracks = res.data.take(15), isLoadingTrending = false)
                }
                is AppResult.Error -> _homeState.update {
                    it.copy(isLoadingTrending = false, trendingError = res.message)
                }
            }
        }
    }

    fun updateSearchQuery(newQuery: String) {
        _searchState.update { it.copy(query = newQuery) }
        suggestionJob?.cancel()
        if (newQuery.isBlank() || newQuery.startsWith("http")) {
            _searchState.update { it.copy(suggestions = emptyList()) }
            return
        }
        suggestionJob = viewModelScope.launch {
            delay(280L)
            when (val res = youtube.getSearchSuggestions(newQuery)) {
                is AppResult.Success -> _searchState.update { it.copy(suggestions = res.data.take(8)) }
                is AppResult.Error -> Unit
            }
        }
    }

    fun updateSearchFilter(filter: SearchFilter) {
        _searchState.update { it.copy(filter = filter) }
        if (_searchState.value.query.isNotBlank()) {
            executeSearch(_searchState.value.query)
        }
    }

    fun executeSearch(queryOverride: String? = null) {
        val raw = (queryOverride ?: _searchState.value.query).trim()
        if (raw.isBlank()) return
        _searchState.update { it.copy(query = raw, suggestions = emptyList(), isLoading = true, errorMessage = null) }

        viewModelScope.launch {
            if (YouTubeUrlParser.isYouTubeUrl(raw) || container.directUrlProvider.supportsUrl(raw)) {
                openExternalUrl(raw)
                _searchState.update { it.copy(isLoading = false) }
                return@launch
            }
            repository.recordSearchQuery(raw)
            when (val res = youtube.search(raw, _searchState.value.filter)) {
                is AppResult.Success -> _searchState.update {
                    it.copy(results = res.data, isLoading = false, errorMessage = null)
                }
                is AppResult.Error -> _searchState.update {
                    it.copy(isLoading = false, errorMessage = res.message)
                }
            }
        }
    }

    fun openExternalUrl(url: String) {
        viewModelScope.launch {
            when {
                YouTubeUrlParser.isPlaylistUrl(url) -> {
                    when (val res = youtube.getRemotePlaylist(url)) {
                        is AppResult.Success -> {
                            _remotePlaylist.value = res.data
                            _statusBanner.value = "Loaded remote playlist: ${res.data.name}"
                        }
                        is AppResult.Error -> _statusBanner.value = res.message
                    }
                }
                YouTubeUrlParser.isChannelUrl(url) -> {
                    subscribeToChannel(url)
                }
                YouTubeUrlParser.isYouTubeUrl(url) -> {
                    when (val res = youtube.extractTrack(url, settings.value.preferredAudioQuality)) {
                        is AppResult.Success -> musicEngine.playTrack(res.data)
                        is AppResult.Error -> _statusBanner.value = res.message
                    }
                }
                container.directUrlProvider.supportsUrl(url) -> {
                    when (val res = container.directUrlProvider.extractTrack(url)) {
                        is AppResult.Success -> musicEngine.playTrack(res.data)
                        is AppResult.Error -> _statusBanner.value = res.message
                    }
                }
                else -> _statusBanner.value = "Unsupported URL format."
            }
        }
    }

    fun clearRemotePlaylist() {
        _remotePlaylist.value = null
    }

    fun loadRemotePlaylist(url: String) {
        viewModelScope.launch {
            when (val res = youtube.getRemotePlaylist(url)) {
                is AppResult.Success -> _remotePlaylist.value = res.data
                is AppResult.Error -> _statusBanner.value = res.message
            }
        }
    }

    fun playTrack(track: Track) {
        musicEngine.playTrack(track)
    }

    fun playQueue(tracks: List<Track>, startIndex: Int = 0, shuffle: Boolean = false) {
        if (tracks.isEmpty()) return
        val ordered = if (shuffle) tracks.shuffled() else tracks
        musicEngine.playQueue(ordered, startIndex.coerceIn(0, ordered.lastIndex))
    }

    fun toggleFavorite(track: Track) {
        viewModelScope.launch {
            val isFav = repository.toggleFavorite(track)
            _statusBanner.value = if (isFav) "Added to Favorites" else "Removed from Favorites"
        }
    }

    fun createPlaylist(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.createPlaylist(name)
            _statusBanner.value = "Playlist "$name" created"
        }
    }

    fun renamePlaylist(playlistId: Long, newName: String) {
        if (newName.isBlank()) return
        viewModelScope.launch {
            repository.renamePlaylist(playlistId, newName)
        }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch {
            repository.deletePlaylist(playlistId)
            _statusBanner.value = "Playlist deleted"
        }
    }

    fun observePlaylistTracks(playlistId: Long): Flow<List<Track>> = repository.observePlaylistTracks(playlistId)

    fun addTrackToPlaylist(playlistId: Long, track: Track) {
        viewModelScope.launch {
            repository.addTrackToPlaylist(playlistId, track)
            _statusBanner.value = "Added "${track.title}" to playlist"
        }
    }

    fun removeTrackFromPlaylist(playlistId: Long, trackId: String) {
        viewModelScope.launch {
            repository.removeTrackFromPlaylist(playlistId, trackId)
        }
    }

    fun movePlaylistTrack(playlistId: Long, tracks: List<Track>, fromIndex: Int, toIndex: Int) {
        if (fromIndex !in tracks.indices || toIndex !in tracks.indices) return
        val mutable = tracks.toMutableList()
        val moved = mutable.removeAt(fromIndex)
        mutable.add(toIndex, moved)
        viewModelScope.launch {
            repository.reorderPlaylistTrack(playlistId, mutable.map { it.id })
        }
    }

    fun removeSearchHistoryItem(id: Long) {
        viewModelScope.launch { repository.removeSearchHistoryItem(id) }
    }

    fun clearSearchHistory() {
        viewModelScope.launch {
            repository.clearSearchHistory()
            _statusBanner.value = "Search history cleared"
        }
    }

    fun removePlaybackHistoryTrack(trackId: String) {
        viewModelScope.launch { repository.removeTrackFromPlaybackHistory(trackId) }
    }

    fun clearPlaybackHistory() {
        viewModelScope.launch {
            repository.clearPlaybackHistory()
            _statusBanner.value = "Playback history cleared"
        }
    }

    fun scanLocalAudio() {
        viewModelScope.launch {
            val found = repository.scanLocalAudio()
            _localAudioTracks.value = found
            _statusBanner.value = "Found ${found.size} local audio file(s)"
        }
    }

    fun startDownload(track: Track) {
        viewModelScope.launch {
            val resolved = container.streamResolver.resolve(track, settings.value.preferredAudioQuality, false)
            when (resolved) {
                is AppResult.Success -> {
                    repository.startDownload(track, resolved.data)
                    _statusBanner.value = "Download started: ${track.title}"
                }
                is AppResult.Error -> _statusBanner.value = "Cannot download: ${resolved.message}"
            }
        }
    }

    fun pauseDownload(trackId: String) = repository.pauseDownload(trackId)

    fun resumeDownload(item: DownloadItem) {
        viewModelScope.launch { repository.resumeDownload(item) }
    }

    fun cancelDownload(trackId: String) = repository.cancelDownload(trackId)

    fun deleteDownloadRecord(trackId: String) = repository.deleteDownloadRecord(trackId)

    fun subscribeToChannel(channelUrl: String) {
        viewModelScope.launch {
            when (val res = youtube.getChannelInfo(channelUrl)) {
                is AppResult.Success -> {
                    repository.saveSubscription(res.data.first)
                    _statusBanner.value = "Saved channel locally: ${res.data.first.name}"
                }
                is AppResult.Error -> _statusBanner.value = res.message
            }
        }
    }

    fun refreshSubscriptions() {
        viewModelScope.launch {
            val current = subscriptions.value
            if (current.isEmpty()) {
                _statusBanner.value = "No saved channels to refresh."
                return@launch
            }
            var updatesCount = 0
            current.forEach { sub ->
                when (val res = youtube.getChannelInfo(sub.channelUrl)) {
                    is AppResult.Success -> {
                        val updated = res.data.first.copy(notificationsEnabled = sub.notificationsEnabled)
                        val hasNewTrack = updated.latestTrackUrl != null && updated.latestTrackUrl != sub.latestTrackUrl
                        repository.saveSubscription(updated)
                        if (hasNewTrack) {
                            updatesCount++
                            if (settings.value.notificationsEnabled && updated.notificationsEnabled) {
                                postChannelUpdateNotification(updated)
                            }
                        }
                    }
                    is AppResult.Error -> Unit
                }
            }
            _statusBanner.value = if (updatesCount > 0) {
                "Refreshed channels: $updatesCount new upload(s) found"
            } else {
                "All saved channels are up to date"
            }
        }
    }

    fun toggleChannelNotifications(channelUrl: String, enabled: Boolean) {
        viewModelScope.launch { repository.setSubscriptionNotifications(channelUrl, enabled) }
    }

    fun removeSubscription(channelUrl: String) {
        viewModelScope.launch {
            repository.removeSubscription(channelUrl)
            _statusBanner.value = "Removed channel subscription"
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch { repository.settings.setThemeMode(mode) }
    }

    fun setAudioQuality(quality: AudioQuality) {
        viewModelScope.launch { repository.settings.setAudioQuality(quality) }
    }

    fun setAutoplayNext(enabled: Boolean) {
        viewModelScope.launch { repository.settings.setAutoplayNext(enabled) }
    }

    fun setRestorePlaybackOnStart(enabled: Boolean) {
        viewModelScope.launch { repository.settings.setRestorePlaybackOnStart(enabled) }
    }

    fun setBackgroundPlaybackEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.settings.setBackgroundPlaybackEnabled(enabled) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.settings.setNotificationsEnabled(enabled) }
    }

    fun setSavePlaybackHistory(enabled: Boolean) {
        viewModelScope.launch { repository.settings.setSavePlaybackHistory(enabled) }
    }

    fun setDownloadDirectoryUri(uri: String?) {
        viewModelScope.launch {
            repository.settings.setDownloadDirectoryUri(uri)
            _statusBanner.value = if (uri != null) "Download folder updated" else "Reset to default app music folder"
        }
    }

    fun clearAppCache() {
        viewModelScope.launch {
            val cacheDir = getApplication<Application>().cacheDir
            cacheDir.listFiles()?.forEach { it.deleteRecursively() }
            _statusBanner.value = "App cache cleared"
        }
    }

    private fun postChannelUpdateNotification(subscription: ChannelSubscription) {
        val ctx = getApplication<Application>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val manager = ctx.getSystemService(NotificationManager::class.java) ?: return
        val notification = NotificationCompat.Builder(ctx, MohitMusicApp.CHANNEL_UPDATES)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle("New from ${subscription.name}")
            .setContentText(subscription.latestTrackTitle ?: "New public track available")
            .setAutoCancel(true)
            .build()
        manager.notify(subscription.channelUrl.hashCode(), notification)
    }

    override fun onCleared() {
        musicEngine.release()
        super.onCleared()
    }
}
