package com.mohityadav.mohitmusic.engine

import com.mohityadav.mohitmusic.core.model.AudioQuality
import com.mohityadav.mohitmusic.core.model.Track
import com.mohityadav.mohitmusic.core.result.AppResult

/**
 * Decouples the Music Engine from any specific audio provider (YouTube, local files, direct URLs).
 */
fun interface TrackStreamResolver {
    suspend fun resolve(
        track: Track,
        preferredQuality: AudioQuality,
        forceRefresh: Boolean
    ): AppResult<String>
}
