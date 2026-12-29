package com.mohityadav.mohitmusic.core.provider

import com.mohityadav.mohitmusic.core.model.AudioQuality
import com.mohityadav.mohitmusic.core.model.AudioSourceType
import com.mohityadav.mohitmusic.core.model.Track
import com.mohityadav.mohitmusic.core.result.AppResult

/**
 * Provider abstraction allowing Mohit Music to support YouTube, local files,
 * direct HTTP audio URLs, and future streaming providers without modifying the Music Engine.
 */
interface AudioProvider {
    val sourceType: AudioSourceType
    val displayName: String

    fun supportsUrl(url: String): Boolean

    suspend fun extractTrack(url: String, quality: AudioQuality = AudioQuality.HIGH): AppResult<Track>

    suspend fun resolvePlayableStreamUrl(
        track: Track,
        quality: AudioQuality = AudioQuality.HIGH,
        forceRefresh: Boolean = false
    ): AppResult<String>
}
