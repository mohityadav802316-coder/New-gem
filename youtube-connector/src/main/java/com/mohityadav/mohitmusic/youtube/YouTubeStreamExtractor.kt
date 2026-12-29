package com.mohityadav.mohitmusic.youtube

import com.mohityadav.mohitmusic.core.model.AudioQuality
import com.mohityadav.mohitmusic.core.model.AudioSourceType
import com.mohityadav.mohitmusic.core.model.AudioStreamInfo
import com.mohityadav.mohitmusic.core.model.ChannelSubscription
import com.mohityadav.mohitmusic.core.model.Playlist
import com.mohityadav.mohitmusic.core.model.SearchFilter
import com.mohityadav.mohitmusic.core.model.SearchResultItem
import com.mohityadav.mohitmusic.core.model.Track
import com.mohityadav.mohitmusic.core.model.VideoStreamInfo
import com.mohityadav.mohitmusic.core.provider.AudioProvider
import com.mohityadav.mohitmusic.core.result.AppResult
import com.mohityadav.mohitmusic.core.util.StreamQualitySelector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.channel.ChannelInfo
import org.schabi.newpipe.extractor.channel.ChannelInfoItem
import org.schabi.newpipe.extractor.channel.tabs.ChannelTabInfo
import org.schabi.newpipe.extractor.exceptions.AgeRestrictedContentException
import org.schabi.newpipe.extractor.exceptions.ContentNotAvailableException
import org.schabi.newpipe.extractor.exceptions.PaidContentException
import org.schabi.newpipe.extractor.exceptions.PrivateContentException
import org.schabi.newpipe.extractor.kiosk.KioskInfo
import org.schabi.newpipe.extractor.playlist.PlaylistInfo
import org.schabi.newpipe.extractor.playlist.PlaylistInfoItem
import org.schabi.newpipe.extractor.search.SearchInfo
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import java.util.concurrent.ConcurrentHashMap

/**
 * Independent YouTube connector built on NewPipe Extractor.
 * Respects DRM, private, age-restricted, and paid content boundaries without bypassing access controls.
 */
class YouTubeStreamExtractor : AudioProvider {

    override val sourceType: AudioSourceType = AudioSourceType.YOUTUBE
    override val displayName: String = "YouTube (Public Metadata)"

    private val streamCache = ConcurrentHashMap<String, CachedStream>()

    private data class CachedStream(
        val url: String,
        val extractedAtMs: Long
    )

    override fun supportsUrl(url: String): Boolean = YouTubeUrlParser.isYouTubeUrl(url)

    suspend fun search(
        query: String,
        filter: SearchFilter = SearchFilter.ALL
    ): AppResult<List<SearchResultItem>> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext AppResult.Success(emptyList())
        YouTubeConnectorInitializer.ensureInitialized()
        try {
            val service = ServiceList.YouTube
            val contentFilters = when (filter) {
                SearchFilter.ALL -> emptyList()
                SearchFilter.VIDEOS -> listOf("videos")
                SearchFilter.CHANNELS -> listOf("channels")
                SearchFilter.PLAYLISTS -> listOf("playlists")
            }
            val queryHandler = service.searchQHFactory.fromQuery(query.trim(), contentFilters, "")
            val searchInfo = SearchInfo.getInfo(service, queryHandler)
            val items = searchInfo.relatedItems.mapNotNull { item ->
                when (item) {
                    is StreamInfoItem -> SearchResultItem.TrackResult(item.toTrack())
                    is ChannelInfoItem -> SearchResultItem.ChannelResult(
                        name = item.name.orEmpty(),
                        url = item.url.orEmpty(),
                        avatarUrl = item.thumbnails.lastOrNull()?.url,
                        subscriberCount = item.subscriberCount
                    )
                    is PlaylistInfoItem -> SearchResultItem.PlaylistResult(
                        name = item.name.orEmpty(),
                        url = item.url.orEmpty(),
                        uploaderName = item.uploaderName.orEmpty(),
                        thumbnailUrl = item.thumbnails.lastOrNull()?.url,
                        streamCount = item.streamCount
                    )
                    else -> null
                }
            }
            AppResult.Success(items)
        } catch (t: Throwable) {
            AppResult.Error(mapExtractionError(t), t)
        }
    }

    suspend fun getSearchSuggestions(query: String): AppResult<List<String>> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext AppResult.Success(emptyList())
        YouTubeConnectorInitializer.ensureInitialized()
        try {
            val suggestions = ServiceList.YouTube.suggestionExtractor.suggestionList(query.trim())
            AppResult.Success(suggestions)
        } catch (t: Throwable) {
            AppResult.Error("Suggestions unavailable: ${t.message ?: "network error"}", t)
        }
    }

    suspend fun getTrendingTracks(): AppResult<List<Track>> = withContext(Dispatchers.IO) {
        YouTubeConnectorInitializer.ensureInitialized()
        try {
            val service = ServiceList.YouTube
            val defaultKiosk = service.kioskList.defaultKioskExtractor
            val kioskInfo = KioskInfo.getInfo(service, defaultKiosk.url)
            val tracks = kioskInfo.relatedItems
                .filterIsInstance<StreamInfoItem>()
                .map { it.toTrack() }
            AppResult.Success(tracks)
        } catch (t: Throwable) {
            AppResult.Error("Could not load trending tracks: ${t.message ?: "unavailable"}", t)
        }
    }

    override suspend fun extractTrack(url: String, quality: AudioQuality): AppResult<Track> =
        withContext(Dispatchers.IO) {
            YouTubeConnectorInitializer.ensureInitialized()
            try {
                val info = StreamInfo.getInfo(ServiceList.YouTube, url)
                val audioStreams = info.audioStreams
                    .mapNotNull { stream ->
                        val streamUrl = stream.content?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                        AudioStreamInfo(
                            url = streamUrl,
                            bitrateKbps = stream.averageBitrate.takeIf { it > 0 } ?: 128,
                            mimeType = stream.format?.mimeType ?: "audio/mp4",
                            formatName = stream.format?.name ?: "AUDIO",
                            isDrmProtected = false
                        )
                    }
                val videoStreams = info.videoStreams
                    .mapNotNull { stream ->
                        val streamUrl = stream.content?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                        VideoStreamInfo(
                            url = streamUrl,
                            resolution = stream.resolution.orEmpty(),
                            mimeType = stream.format?.mimeType ?: "video/mp4",
                            fps = stream.fps
                        )
                    }

                val selectedAudio = StreamQualitySelector.selectBestAudioStream(audioStreams, quality)
                if (selectedAudio == null) {
                    return@withContext AppResult.Error(
                        "No publicly playable audio stream is available for this item.",
                        isRecoverable = false
                    )
                }

                val track = Track(
                    id = YouTubeUrlParser.extractStableId(info.url ?: url),
                    title = info.name.orEmpty().ifBlank { "Untitled Track" },
                    artist = info.uploaderName.orEmpty().ifBlank { "Unknown Channel" },
                    durationMs = (info.duration.coerceAtLeast(0L)) * 1000L,
                    thumbnailUrl = info.thumbnails.lastOrNull()?.url,
                    sourceUrl = info.url ?: url,
                    streamUrl = selectedAudio.url,
                    sourceType = AudioSourceType.YOUTUBE,
                    channelUrl = info.uploaderUrl,
                    mimeType = selectedAudio.mimeType,
                    availableAudioStreams = audioStreams,
                    availableVideoStreams = videoStreams
                )
                streamCache[cacheKey(track.sourceUrl, quality)] = CachedStream(
                    url = selectedAudio.url,
                    extractedAtMs = System.currentTimeMillis()
                )
                AppResult.Success(track)
            } catch (t: Throwable) {
                AppResult.Error(mapExtractionError(t), t)
            }
        }

    override suspend fun resolvePlayableStreamUrl(
        track: Track,
        quality: AudioQuality,
        forceRefresh: Boolean
    ): AppResult<String> {
        val key = cacheKey(track.sourceUrl, quality)
        val cached = streamCache[key]
        val now = System.currentTimeMillis()
        if (!forceRefresh && cached != null && (now - cached.extractedAtMs) < STREAM_CACHE_TTL_MS) {
            return AppResult.Success(cached.url)
        }

        // Retry once on transient network/extraction failures
        var lastError: AppResult.Error? = null
        repeat(2) {
            when (val extracted = extractTrack(track.sourceUrl, quality)) {
                is AppResult.Success -> {
                    val freshUrl = extracted.data.streamUrl
                    if (!freshUrl.isNullOrBlank()) {
                        return AppResult.Success(freshUrl)
                    }
                }
                is AppResult.Error -> {
                    lastError = extracted
                    if (!extracted.isRecoverable) return extracted
                }
            }
        }
        return lastError ?: AppResult.Error("Unable to resolve playable audio stream.")
    }

    suspend fun getRemotePlaylist(url: String): AppResult<Playlist> = withContext(Dispatchers.IO) {
        YouTubeConnectorInitializer.ensureInitialized()
        try {
            val info = PlaylistInfo.getInfo(ServiceList.YouTube, url)
            val tracks = info.relatedItems.filterIsInstance<StreamInfoItem>().map { it.toTrack() }
            AppResult.Success(
                Playlist(
                    name = info.name.orEmpty().ifBlank { "YouTube Playlist" },
                    description = info.uploaderName.orEmpty(),
                    isRemote = true,
                    remoteUrl = info.url ?: url,
                    thumbnailUrl = info.thumbnails.lastOrNull()?.url,
                    tracks = tracks
                )
            )
        } catch (t: Throwable) {
            AppResult.Error(mapExtractionError(t), t)
        }
    }

    suspend fun getChannelInfo(channelUrl: String): AppResult<Pair<ChannelSubscription, List<Track>>> =
        withContext(Dispatchers.IO) {
            YouTubeConnectorInitializer.ensureInitialized()
            try {
                val service = ServiceList.YouTube
                val info = ChannelInfo.getInfo(service, channelUrl)
                val firstTab = info.tabs.firstOrNull()
                val tracks = if (firstTab != null) {
                    val tabInfo = ChannelTabInfo.getInfo(service, firstTab)
                    tabInfo.relatedItems.filterIsInstance<StreamInfoItem>().map { it.toTrack() }
                } else {
                    emptyList()
                }
                val latest = tracks.firstOrNull()
                val subscription = ChannelSubscription(
                    channelUrl = info.url ?: channelUrl,
                    name = info.name.orEmpty().ifBlank { "Channel" },
                    avatarUrl = info.avatars.lastOrNull()?.url,
                    subscriberCount = info.subscriberCount,
                    latestTrackTitle = latest?.title,
                    latestTrackUrl = latest?.sourceUrl,
                    lastCheckedEpochMs = System.currentTimeMillis()
                )
                AppResult.Success(subscription to tracks)
            } catch (t: Throwable) {
                AppResult.Error(mapExtractionError(t), t)
            }
        }

    private fun StreamInfoItem.toTrack(): Track {
        val itemUrl = url.orEmpty()
        return Track(
            id = YouTubeUrlParser.extractStableId(itemUrl),
            title = name.orEmpty().ifBlank { "Untitled Track" },
            artist = uploaderName.orEmpty().ifBlank { "Unknown Channel" },
            durationMs = duration.coerceAtLeast(0L) * 1000L,
            thumbnailUrl = thumbnails.lastOrNull()?.url,
            sourceUrl = itemUrl,
            streamUrl = null,
            sourceType = AudioSourceType.YOUTUBE,
            channelUrl = uploaderUrl
        )
    }

    private fun mapExtractionError(throwable: Throwable): String {
        return when (throwable) {
            is PaidContentException -> "This content requires paid access and cannot be played."
            is PrivateContentException -> "This content is private and unavailable."
            is AgeRestrictedContentException -> "This content is age-restricted and cannot be accessed without authentication."
            is ContentNotAvailableException -> "This content is unavailable in your region or has been removed."
            else -> throwable.message ?: "Failed to extract public YouTube information."
        }
    }

    private fun cacheKey(url: String, quality: AudioQuality): String = "$url|${quality.name}"

    companion object {
        // Refresh stream URLs proactively before typical upstream expiration windows
        private const val STREAM_CACHE_TTL_MS = 90L * 60L * 1000L
    }
}
