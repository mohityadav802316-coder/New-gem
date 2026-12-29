package com.mohityadav.mohitmusic

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mohityadav.mohitmusic.core.model.Track
import com.mohityadav.mohitmusic.ui.components.AddToPlaylistDialog
import com.mohityadav.mohitmusic.ui.components.FullScreenPlayerOverlay
import com.mohityadav.mohitmusic.ui.components.MiniPlayerBar
import com.mohityadav.mohitmusic.ui.screens.HomeScreen
import com.mohityadav.mohitmusic.ui.screens.LibraryScreen
import com.mohityadav.mohitmusic.ui.screens.PlaylistDetailScreen
import com.mohityadav.mohitmusic.ui.screens.SearchScreen
import com.mohityadav.mohitmusic.ui.screens.SettingsScreen
import com.mohityadav.mohitmusic.ui.screens.SubscriptionsScreen
import com.mohityadav.mohitmusic.ui.theme.MohitMusicTheme
import com.mohityadav.mohitmusic.viewmodel.MainViewModel

private data class NavTab(val label: String, val icon: ImageVector)

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingIntent(intent)

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            MohitMusicTheme(themeMode = settings.themeMode) {
                MohitMusicRoot(
                    viewModel = viewModel,
                    onPersistTreeUri = { uri ->
                        runCatching {
                            contentResolver.takePersistableUriPermission(
                                uri,
                                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                            )
                        }
                        viewModel.setDownloadDirectoryUri(uri.toString())
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_VIEW) {
            val dataUri = intent.data?.toString()
            if (!dataUri.isNullOrBlank()) {
                viewModel.openExternalUrl(dataUri)
            }
        }
    }
}

@Composable
private fun MohitMusicRoot(
    viewModel: MainViewModel,
    onPersistTreeUri: (Uri) -> Unit
) {
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val homeState by viewModel.homeState.collectAsStateWithLifecycle()
    val searchState by viewModel.searchState.collectAsStateWithLifecycle()
    val recentlyPlayed by viewModel.recentlyPlayed.collectAsStateWithLifecycle()
    val savedTracks by viewModel.savedTracks.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val localAudio by viewModel.localAudioTracks.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val subscriptions by viewModel.subscriptions.collectAsStateWithLifecycle()
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val playbackHistory by viewModel.playbackHistory.collectAsStateWithLifecycle()
    val searchHistory by viewModel.searchHistory.collectAsStateWithLifecycle()
    val remotePlaylist by viewModel.remotePlaylist.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }
    var isFullPlayerVisible by remember { mutableStateOf(false) }
    var selectedPlaylistId by remember { mutableStateOf<Long?>(null) }
    var pendingPlaylistTrack by remember { mutableStateOf<Track?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) onPersistTreeUri(uri)
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) viewModel.scanLocalAudio()
    }

    LaunchedEffect(statusBanner) {
        statusBanner?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearBanner()
        }
    }

    val navTabs = listOf(
        NavTab("Home", Icons.Default.Home),
        NavTab("Search", Icons.Default.Search),
        NavTab("Library", Icons.Default.LibraryMusic),
        NavTab("Channels", Icons.Default.Subscriptions),
        NavTab("Settings", Icons.Default.Settings)
    )

    val currentFavoriteIds = remember(favorites) { favorites.map { it.id }.toSet() }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                Column {
                    if (playbackState.currentTrack != null && !isFullPlayerVisible) {
                        MiniPlayerBar(
                            playbackState = playbackState,
                            onExpand = { isFullPlayerVisible = true },
                            onTogglePlayPause = { viewModel.musicEngine.togglePlayPause() },
                            onNext = { viewModel.musicEngine.next() }
                        )
                    }
                    NavigationBar {
                        navTabs.forEachIndexed { idx, tab ->
                            NavigationBarItem(
                                selected = selectedTab == idx && selectedPlaylistId == null && remotePlaylist == null,
                                onClick = {
                                    selectedPlaylistId = null
                                    viewModel.clearRemotePlaylist()
                                    selectedTab = idx
                                },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                val activeRemote = remotePlaylist
                val activeLocalPlaylist = selectedPlaylistId?.let { id -> playlists.firstOrNull { it.id == id } }

                when {
                    activeRemote != null -> {
                        PlaylistDetailScreen(
                            playlist = activeRemote,
                            tracks = activeRemote.tracks,
                            isRemote = true,
                            onBack = { viewModel.clearRemotePlaylist() },
                            onRename = {},
                            onDelete = {},
                            onPlayAll = { shuffle -> viewModel.playQueue(activeRemote.tracks, 0, shuffle) },
                            onTrackClick = { viewModel.playTrack(it) },
                            onRemoveTrack = {},
                            onMoveTrack = { _, _ -> }
                        )
                    }
                    activeLocalPlaylist != null -> {
                        val plTracks by viewModel.observePlaylistTracks(activeLocalPlaylist.id)
                            .collectAsStateWithLifecycle(initialValue = emptyList())
                        PlaylistDetailScreen(
                            playlist = activeLocalPlaylist,
                            tracks = plTracks,
                            isRemote = false,
                            onBack = { selectedPlaylistId = null },
                            onRename = { viewModel.renamePlaylist(activeLocalPlaylist.id, it) },
                            onDelete = { viewModel.deletePlaylist(activeLocalPlaylist.id) },
                            onPlayAll = { shuffle -> viewModel.playQueue(plTracks, 0, shuffle) },
                            onTrackClick = { viewModel.playTrack(it) },
                            onRemoveTrack = { viewModel.removeTrackFromPlaylist(activeLocalPlaylist.id, it) },
                            onMoveTrack = { from, to -> viewModel.movePlaylistTrack(activeLocalPlaylist.id, plTracks, from, to) }
                        )
                    }
                    selectedTab == 0 -> {
                        HomeScreen(
                            homeState = homeState,
                            recentlyPlayed = recentlyPlayed,
                            savedTracks = savedTracks,
                            playlists = playlists,
                            recentSearches = searchHistory,
                            activeTrackId = playbackState.currentTrack?.id,
                            onOpenSearch = { selectedTab = 1 },
                            onSearchHistoryClick = { query ->
                                selectedTab = 1
                                viewModel.executeSearch(query)
                            },
                            onTrackClick = { viewModel.playTrack(it) },
                            onPlayNext = { viewModel.musicEngine.playNextInQueue(it) },
                            onAddToQueue = { viewModel.musicEngine.addToQueue(it) },
                            onAddToPlaylist = { pendingPlaylistTrack = it },
                            onToggleFavorite = { viewModel.toggleFavorite(it) },
                            onDownload = { viewModel.startDownload(it) },
                            onOpenPlaylist = { selectedPlaylistId = it },
                            onRetryTrending = { viewModel.loadTrending() }
                        )
                    }
                    selectedTab == 1 -> {
                        SearchScreen(
                            state = searchState,
                            searchHistory = searchHistory,
                            activeTrackId = playbackState.currentTrack?.id,
                            onQueryChange = { viewModel.updateSearchQuery(it) },
                            onSearchSubmit = { viewModel.executeSearch(it) },
                            onFilterChange = { viewModel.updateSearchFilter(it) },
                            onRemoveHistoryItem = { viewModel.removeSearchHistoryItem(it) },
                            onClearAllHistory = { viewModel.clearSearchHistory() },
                            onTrackClick = { viewModel.playTrack(it) },
                            onPlayNext = { viewModel.musicEngine.playNextInQueue(it) },
                            onAddToQueue = { viewModel.musicEngine.addToQueue(it) },
                            onAddToPlaylist = { pendingPlaylistTrack = it },
                            onToggleFavorite = { viewModel.toggleFavorite(it) },
                            onDownload = { viewModel.startDownload(it) },
                            onSubscribeChannel = { viewModel.subscribeToChannel(it) },
                            onOpenRemotePlaylist = { viewModel.loadRemotePlaylist(it) }
                        )
                    }
                    selectedTab == 2 -> {
                        LibraryScreen(
                            recentlyPlayed = recentlyPlayed,
                            favorites = favorites,
                            savedTracks = savedTracks,
                            localAudio = localAudio,
                            playlists = playlists,
                            downloads = downloads,
                            history = playbackHistory,
                            activeTrackId = playbackState.currentTrack?.id,
                            onScanLocalAudio = {
                                val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    Manifest.permission.READ_MEDIA_AUDIO
                                } else {
                                    Manifest.permission.READ_EXTERNAL_STORAGE
                                }
                                audioPermissionLauncher.launch(permission)
                            },
                            onCreatePlaylist = { viewModel.createPlaylist(it) },
                            onOpenPlaylist = { selectedPlaylistId = it },
                            onTrackClick = { viewModel.playTrack(it) },
                            onPlayQueue = { list, shuffle -> viewModel.playQueue(list, 0, shuffle) },
                            onAddToPlaylist = { pendingPlaylistTrack = it },
                            onToggleFavorite = { viewModel.toggleFavorite(it) },
                            onDownloadTrack = { viewModel.startDownload(it) },
                            onPauseDownload = { viewModel.pauseDownload(it) },
                            onResumeDownload = { viewModel.resumeDownload(it) },
                            onCancelDownload = { viewModel.cancelDownload(it) },
                            onDeleteDownload = { viewModel.deleteDownloadRecord(it) },
                            onRemoveHistoryTrack = { viewModel.removePlaybackHistoryTrack(it) },
                            onClearHistory = { viewModel.clearPlaybackHistory() }
                        )
                    }
                    selectedTab == 3 -> {
                        SubscriptionsScreen(
                            subscriptions = subscriptions,
                            onAddChannelUrl = { viewModel.subscribeToChannel(it) },
                            onRefreshAll = { viewModel.refreshSubscriptions() },
                            onToggleChannelNotifications = { url, enabled -> viewModel.toggleChannelNotifications(url, enabled) },
                            onRemoveChannel = { viewModel.removeSubscription(it) },
                            onOpenLatestTrackUrl = { viewModel.openExternalUrl(it) }
                        )
                    }
                    else -> {
                        SettingsScreen(
                            settings = settings,
                            appVersionName = BuildConfig.VERSION_NAME,
                            onSetTheme = { viewModel.setThemeMode(it) },
                            onSetAudioQuality = { viewModel.setAudioQuality(it) },
                            onSetAutoplayNext = { viewModel.setAutoplayNext(it) },
                            onSetRestorePlayback = { viewModel.setRestorePlaybackOnStart(it) },
                            onSetBackgroundPlayback = { viewModel.setBackgroundPlaybackEnabled(it) },
                            onSetNotifications = { viewModel.setNotificationsEnabled(it) },
                            onSetSaveHistory = { viewModel.setSavePlaybackHistory(it) },
                            onPickDownloadFolder = { folderPickerLauncher.launch(null) },
                            onClearCache = { viewModel.clearAppCache() },
                            onClearPlaybackHistory = { viewModel.clearPlaybackHistory() },
                            onClearSearchHistory = { viewModel.clearSearchHistory() }
                        )
                    }
                }
            }
        }

        if (isFullPlayerVisible && playbackState.currentTrack != null) {
            val activeTrack = playbackState.currentTrack!!
            FullScreenPlayerOverlay(
                playbackState = playbackState,
                isFavorite = activeTrack.id in currentFavoriteIds,
                onCollapse = { isFullPlayerVisible = false },
                onTogglePlayPause = { viewModel.musicEngine.togglePlayPause() },
                onNext = { viewModel.musicEngine.next() },
                onPrevious = { viewModel.musicEngine.previous() },
                onSeekTo = { viewModel.musicEngine.seekTo(it) },
                onSeekBackward = { viewModel.musicEngine.seekBackward() },
                onSeekForward = { viewModel.musicEngine.seekForward() },
                onToggleShuffle = { viewModel.musicEngine.toggleShuffle() },
                onCycleRepeat = { viewModel.musicEngine.cycleRepeatMode() },
                onToggleFavorite = { viewModel.toggleFavorite(activeTrack) },
                onSelectQueueIndex = { viewModel.musicEngine.playAtIndex(it) },
                onRemoveQueueIndex = { viewModel.musicEngine.removeFromQueue(it) }
            )
        }

        pendingPlaylistTrack?.let { track ->
            AddToPlaylistDialog(
                playlists = playlists,
                onSelectPlaylist = { playlistId -> viewModel.addTrackToPlaylist(playlistId, track) },
                onDismiss = { pendingPlaylistTrack = null }
            )
        }
    }
}
