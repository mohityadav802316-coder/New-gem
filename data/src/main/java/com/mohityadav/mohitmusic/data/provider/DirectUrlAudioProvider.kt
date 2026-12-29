package com.mohityadav.mohitmusic.data.provider

import com.mohityadav.mohitmusic.core.model.AudioQuality
import com.mohityadav.mohitmusic.core.model.AudioSourceType
import com.mohityadav.mohitmusic.core.model.Track
import com.mohityadav.mohitmusic.core.provider.AudioProvider
import com.mohityadav.mohitmusic.core.result.AppResult

/**
 * Supports legally accessible direct audio URLs (MP3, M4A, AAC, WAV, FLAC, OGG, Opus).
 */
class DirectUrlAudioProvider : AudioProvider {

    override val sourceType: AudioSourceType = AudioSourceType.DIRECT_URL
    override val displayName: String = "Direct Audio URL"

    private val supportedExtensions = listOf(".mp3", ".m4a", ".aac", ".wav", ".flac", ".ogg", ".opus")

    override fun supportsUrl(url: String): Boolean {
        val lower = url.trim().lowercase().substringBefore("?")
        return (lower.startsWith("http://") || lower.startsWith("https://")) &&
            supportedExtensions.any { lower.endsWith(it) }
    }

    override suspend fun extractTrack(url: String, quality: AudioQuality): AppResult<Track> {
        if (!supportsUrl(url)) {
            return AppResult.Error("Unsupported direct audio URL format.")
        }
        val cleanName = url.substringAfterLast('/').substringBefore('?').ifBlank { "Direct Audio Stream" }
        return AppResult.Success(
            Track(
                id = "direct_${url.hashCode()}",
                title = cleanName,
                artist = "Direct Audio Source",
                durationMs = 0L,
                sourceUrl = url,
                streamUrl = url,
                sourceType = AudioSourceType.DIRECT_URL
            )
        )
    }

    override suspend fun resolvePlayableStreamUrl(
        track: Track,
        quality: AudioQuality,
        forceRefresh: Boolean
    ): AppResult<String> = AppResult.Success(track.streamUrl ?: track.sourceUrl)
}
