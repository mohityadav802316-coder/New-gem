package com.mohityadav.mohitmusic.data.repository

import com.mohityadav.mohitmusic.core.model.ChannelSubscription
import com.mohityadav.mohitmusic.core.model.DownloadItem
import com.mohityadav.mohitmusic.core.model.Playlist
import com.mohityadav.mohitmusic.core.model.SearchHistoryEntry
import com.mohityadav.mohitmusic.core.model.Track
import com.mohityadav.mohitmusic.core.model.UserSettings
import com.mohityadav.mohitmusic.data.db.MohitMusicDatabase
import com.mohityadav.mohitmusic.data.db.PlaybackHistoryEntity
import com.mohityadav.mohitmusic.data.db.PlaylistEntity
import com.mohityadav.mohitmusic.data.db.PlaylistTrackCrossRef
import com.mohityadav.mohitmusic.data.db.SearchHistoryEntity
import com.mohityadav.mohitmusic.data.db.toDomain
import com.mohityadav.mohitmusic.data.db.toEntity
import com.mohityadav.mohitmusic.data.download.DownloadManagerEngine
import com.mohityadav.mohitmusic.data.preferences.SettingsDataStore
import com.mohityadav.mohitmusic.data.provider.LocalAudioScanner
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class MusicRepository(
    private val database: MohitMusicDatabase,
    val settings: SettingsDataStore,
    private val localAudioScanner: LocalAudioScanner,
    private val downloadEngine: DownloadManagerEngine
) {
    private val trackDao = database.trackDao()
    private val playlistDao = database.playlistDao()
    private val historyDao = database.historyDao()
    private val subscriptionDao = database.subscriptionDao()
    private val downloadDao = database.downloadDao()

    val userSettings: Flow<UserSettings> = settings.settingsFlow

    fun observeAllSavedTracks(): Flow<List<Track>> =
        trackDao.observeAllTracks().map { list -> list.map { it.toDomain() } }

    fun observeFavorites(): Flow<List<Track>> =
        trackDao.observeFavorites().map { list -> list.map { it.toDomain() } }

    fun observeRecentlyPlayed(limit: Int = 25): Flow<List<Track>> =
        trackDao.observeRecentlyPlayed(limit).map { list -> list.map { it.toDomain() } }

    fun observePlaybackHistory(): Flow<List<Track>> =
        historyDao.observePlaybackHistoryTracks().map { list -> list.map { it.toDomain() } }

    fun observeSearchHistory(): Flow<List<SearchHistoryEntry>> =
        historyDao.observeSearchHistory().map { list ->
            list.map { SearchHistoryEntry(it.id, it.query, it.timestampEpochMs) }
        }

    fun observePlaylists(): Flow<List<Playlist>> =
        playlistDao.observePlaylists().map { list ->
            list.map { entity ->
                Playlist(
                    id = entity.id,
                    name = entity.name,
                    description = entity.description,
                    createdAtEpochMs = entity.createdAtEpochMs
                )
            }
        }

    fun observePlaylistTracks(playlistId: Long): Flow<List<Track>> =
        playlistDao.observeTracksForPlaylist(playlistId).map { list -> list.map { it.toDomain() } }

    fun observeSubscriptions(): Flow<List<ChannelSubscription>> =
        subscriptionDao.observeAll().map { list -> list.map { it.toDomain() } }

    fun observeDownloads(): Flow<List<DownloadItem>> =
        downloadDao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun saveTrack(track: Track) {
        val existing = trackDao.getById(track.id)
        val merged = track.copy(
            isFavorite = existing?.isFavorite ?: track.isFavorite,
            addedAtEpochMs = existing?.addedAtEpochMs ?: track.addedAtEpochMs,
            lastPlayedAtEpochMs = existing?.lastPlayedAtEpochMs ?: track.lastPlayedAtEpochMs
        )
        trackDao.upsert(merged.toEntity())
    }

    suspend fun recordPlayback(track: Track) {
        val now = System.currentTimeMillis()
        saveTrack(track)
        trackDao.updateLastPlayed(track.id, now)
        if (settings.settingsFlow.first().savePlaybackHistory) {
            historyDao.insertPlaybackHistory(PlaybackHistoryEntity(trackId = track.id, playedAtEpochMs = now))
        }
    }

    suspend fun toggleFavorite(track: Track): Boolean {
        val existing = trackDao.getById(track.id)
        val nextFavorite = !(existing?.isFavorite ?: track.isFavorite)
        saveTrack(track.copy(isFavorite = nextFavorite))
        trackDao.setFavorite(track.id, nextFavorite)
        return nextFavorite
    }

    suspend fun createPlaylist(name: String, description: String = ""): Long {
        return playlistDao.insertPlaylist(PlaylistEntity(name = name.trim(), description = description.trim()))
    }

    suspend fun renamePlaylist(playlistId: Long, newName: String) {
        playlistDao.renamePlaylist(playlistId, newName.trim())
    }

    suspend fun deletePlaylist(playlistId: Long) {
        playlistDao.clearPlaylistTracks(playlistId)
        playlistDao.deletePlaylist(playlistId)
    }

    suspend fun addTrackToPlaylist(playlistId: Long, track: Track) {
        saveTrack(track)
        val nextPos = playlistDao.nextPosition(playlistId)
        playlistDao.insertCrossRef(PlaylistTrackCrossRef(playlistId, track.id, nextPos))
    }

    suspend fun removeTrackFromPlaylist(playlistId: Long, trackId: String) {
        playlistDao.removeTrackFromPlaylist(playlistId, trackId)
    }

    suspend fun reorderPlaylistTrack(playlistId: Long, orderedTrackIds: List<String>) {
        orderedTrackIds.forEachIndexed { index, trackId ->
            playlistDao.updateTrackPosition(playlistId, trackId, index)
        }
    }

    suspend fun recordSearchQuery(query: String) {
        val clean = query.trim()
        if (clean.isBlank()) return
        historyDao.deleteSearchQueryByText(clean)
        historyDao.insertSearchHistory(SearchHistoryEntity(query = clean))
    }

    suspend fun removeSearchHistoryItem(id: Long) {
        historyDao.deleteSearchHistoryItem(id)
    }

    suspend fun clearSearchHistory() {
        historyDao.clearSearchHistory()
    }

    suspend fun removeTrackFromPlaybackHistory(trackId: String) {
        historyDao.removeTrackFromPlaybackHistory(trackId)
    }

    suspend fun clearPlaybackHistory() {
        historyDao.clearPlaybackHistory()
    }

    suspend fun saveSubscription(subscription: ChannelSubscription) {
        subscriptionDao.upsert(subscription.toEntity())
    }

    suspend fun removeSubscription(channelUrl: String) {
        subscriptionDao.delete(channelUrl)
    }

    suspend fun setSubscriptionNotifications(channelUrl: String, enabled: Boolean) {
        subscriptionDao.setNotificationsEnabled(channelUrl, enabled)
    }

    suspend fun scanLocalAudio(): List<Track> = localAudioScanner.scanDeviceAudio()

    suspend fun startDownload(track: Track, streamUrl: String) {
        val treeUri = settings.settingsFlow.first().downloadDirectoryUri
        downloadEngine.enqueueDownload(track, streamUrl, treeUri)
    }

    fun pauseDownload(trackId: String) = downloadEngine.pauseDownload(trackId)

    suspend fun resumeDownload(item: DownloadItem) {
        val treeUri = settings.settingsFlow.first().downloadDirectoryUri
        downloadEngine.resumeDownload(item, treeUri)
    }

    fun cancelDownload(trackId: String) = downloadEngine.cancelDownload(trackId)

    fun deleteDownloadRecord(trackId: String) = downloadEngine.removeDownloadRecord(trackId)
}
