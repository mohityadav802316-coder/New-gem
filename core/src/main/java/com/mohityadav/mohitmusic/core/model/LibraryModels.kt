package com.mohityadav.mohitmusic.core.model

data class Playlist(
    val id: Long = 0L,
    val name: String,
    val description: String = "",
    val isRemote: Boolean = false,
    val remoteUrl: String? = null,
    val thumbnailUrl: String? = null,
    val tracks: List<Track> = emptyList(),
    val createdAtEpochMs: Long = System.currentTimeMillis()
)

data class ChannelSubscription(
    val channelUrl: String,
    val name: String,
    val avatarUrl: String? = null,
    val subscriberCount: Long = -1L,
    val notificationsEnabled: Boolean = true,
    val latestTrackTitle: String? = null,
    val latestTrackUrl: String? = null,
    val lastCheckedEpochMs: Long = System.currentTimeMillis()
)

enum class SearchFilter(val label: String) {
    ALL("All"),
    VIDEOS("Videos"),
    CHANNELS("Channels"),
    PLAYLISTS("Playlists")
}

sealed class SearchResultItem {
    data class TrackResult(val track: Track) : SearchResultItem()
    data class ChannelResult(
        val name: String,
        val url: String,
        val avatarUrl: String?,
        val subscriberCount: Long
    ) : SearchResultItem()

    data class PlaylistResult(
        val name: String,
        val url: String,
        val uploaderName: String,
        val thumbnailUrl: String?,
        val streamCount: Long
    ) : SearchResultItem()
}

data class SearchHistoryEntry(
    val id: Long = 0L,
    val query: String,
    val timestampEpochMs: Long = System.currentTimeMillis()
)

enum class DownloadStatus {
    QUEUED,
    DOWNLOADING,
    PAUSED,
    COMPLETED,
    FAILED,
    CANCELED
}

data class DownloadItem(
    val trackId: String,
    val title: String,
    val artist: String,
    val sourceUrl: String,
    val streamUrl: String?,
    val thumbnailUrl: String?,
    val destinationUri: String?,
    val fileName: String,
    val mimeType: String,
    val bytesDownloaded: Long = 0L,
    val totalBytes: Long = -1L,
    val status: DownloadStatus = DownloadStatus.QUEUED,
    val errorMessage: String? = null,
    val updatedAtEpochMs: Long = System.currentTimeMillis()
) {
    val progressFraction: Float
        get() = if (totalBytes > 0L) {
            (bytesDownloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
}

enum class AppThemeMode(val label: String) {
    SYSTEM("System Default"),
    LIGHT("Light"),
    DARK("Dark")
}

data class UserSettings(
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val preferredAudioQuality: AudioQuality = AudioQuality.HIGH,
    val autoplayNext: Boolean = true,
    val restorePlaybackOnStart: Boolean = true,
    val backgroundPlaybackEnabled: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val savePlaybackHistory: Boolean = true,
    val downloadDirectoryUri: String? = null
)
