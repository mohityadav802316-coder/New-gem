package com.mohityadav.mohitmusic.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.mohityadav.mohitmusic.core.model.AudioSourceType
import com.mohityadav.mohitmusic.core.model.ChannelSubscription
import com.mohityadav.mohitmusic.core.model.DownloadItem
import com.mohityadav.mohitmusic.core.model.DownloadStatus
import com.mohityadav.mohitmusic.core.model.Track

@Entity(tableName = "tracks")
data class TrackEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artist: String,
    val durationMs: Long,
    val thumbnailUrl: String?,
    val sourceUrl: String,
    val streamUrl: String?,
    val sourceType: String,
    val channelUrl: String?,
    val mimeType: String?,
    val isFavorite: Boolean,
    val addedAtEpochMs: Long,
    val lastPlayedAtEpochMs: Long?
)

fun TrackEntity.toDomain(): Track = Track(
    id = id,
    title = title,
    artist = artist,
    durationMs = durationMs,
    thumbnailUrl = thumbnailUrl,
    sourceUrl = sourceUrl,
    streamUrl = streamUrl,
    sourceType = runCatching { AudioSourceType.valueOf(sourceType) }.getOrDefault(AudioSourceType.YOUTUBE),
    channelUrl = channelUrl,
    mimeType = mimeType,
    isFavorite = isFavorite,
    addedAtEpochMs = addedAtEpochMs,
    lastPlayedAtEpochMs = lastPlayedAtEpochMs
)

fun Track.toEntity(): TrackEntity = TrackEntity(
    id = id,
    title = title,
    artist = artist,
    durationMs = durationMs,
    thumbnailUrl = thumbnailUrl,
    sourceUrl = sourceUrl,
    streamUrl = streamUrl,
    sourceType = sourceType.name,
    channelUrl = channelUrl,
    mimeType = mimeType,
    isFavorite = isFavorite,
    addedAtEpochMs = addedAtEpochMs,
    lastPlayedAtEpochMs = lastPlayedAtEpochMs
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val description: String = "",
    val createdAtEpochMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "playlist_tracks",
    primaryKeys = ["playlistId", "trackId"]
)
data class PlaylistTrackCrossRef(
    val playlistId: Long,
    val trackId: String,
    val position: Int
)

@Entity(tableName = "playback_history")
data class PlaybackHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val trackId: String,
    val playedAtEpochMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "search_history")
data class SearchHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val query: String,
    val timestampEpochMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "subscriptions")
data class SubscriptionEntity(
    @PrimaryKey val channelUrl: String,
    val name: String,
    val avatarUrl: String?,
    val subscriberCount: Long,
    val notificationsEnabled: Boolean,
    val latestTrackTitle: String?,
    val latestTrackUrl: String?,
    val lastCheckedEpochMs: Long
)

fun SubscriptionEntity.toDomain(): ChannelSubscription = ChannelSubscription(
    channelUrl = channelUrl,
    name = name,
    avatarUrl = avatarUrl,
    subscriberCount = subscriberCount,
    notificationsEnabled = notificationsEnabled,
    latestTrackTitle = latestTrackTitle,
    latestTrackUrl = latestTrackUrl,
    lastCheckedEpochMs = lastCheckedEpochMs
)

fun ChannelSubscription.toEntity(): SubscriptionEntity = SubscriptionEntity(
    channelUrl = channelUrl,
    name = name,
    avatarUrl = avatarUrl,
    subscriberCount = subscriberCount,
    notificationsEnabled = notificationsEnabled,
    latestTrackTitle = latestTrackTitle,
    latestTrackUrl = latestTrackUrl,
    lastCheckedEpochMs = lastCheckedEpochMs
)

@Entity(tableName = "downloads")
data class DownloadEntity(
    @PrimaryKey val trackId: String,
    val title: String,
    val artist: String,
    val sourceUrl: String,
    val streamUrl: String?,
    val thumbnailUrl: String?,
    val destinationUri: String?,
    val fileName: String,
    val mimeType: String,
    val bytesDownloaded: Long,
    val totalBytes: Long,
    val status: String,
    val errorMessage: String?,
    val updatedAtEpochMs: Long
)

fun DownloadEntity.toDomain(): DownloadItem = DownloadItem(
    trackId = trackId,
    title = title,
    artist = artist,
    sourceUrl = sourceUrl,
    streamUrl = streamUrl,
    thumbnailUrl = thumbnailUrl,
    destinationUri = destinationUri,
    fileName = fileName,
    mimeType = mimeType,
    bytesDownloaded = bytesDownloaded,
    totalBytes = totalBytes,
    status = runCatching { DownloadStatus.valueOf(status) }.getOrDefault(DownloadStatus.FAILED),
    errorMessage = errorMessage,
    updatedAtEpochMs = updatedAtEpochMs
)

fun DownloadItem.toEntity(): DownloadEntity = DownloadEntity(
    trackId = trackId,
    title = title,
    artist = artist,
    sourceUrl = sourceUrl,
    streamUrl = streamUrl,
    thumbnailUrl = thumbnailUrl,
    destinationUri = destinationUri,
    fileName = fileName,
    mimeType = mimeType,
    bytesDownloaded = bytesDownloaded,
    totalBytes = totalBytes,
    status = status.name,
    errorMessage = errorMessage,
    updatedAtEpochMs = updatedAtEpochMs
)
