package com.mohityadav.mohitmusic.core.util

import com.mohityadav.mohitmusic.core.model.AudioQuality
import com.mohityadav.mohitmusic.core.model.AudioStreamInfo
import kotlin.math.abs

object StreamQualitySelector {
    fun selectBestAudioStream(
        streams: List<AudioStreamInfo>,
        preferredQuality: AudioQuality
    ): AudioStreamInfo? {
        val playable = streams.filter { !it.isDrmProtected && it.url.isNotBlank() }
        if (playable.isEmpty()) return null

        return when (preferredQuality) {
            AudioQuality.HIGH -> playable.maxByOrNull { it.bitrateKbps }
            AudioQuality.LOW -> playable.minByOrNull { if (it.bitrateKbps <= 0) Int.MAX_VALUE else it.bitrateKbps }
            AudioQuality.MEDIUM, AudioQuality.AUTO -> {
                playable.minByOrNull { stream ->
                    val bitrate = if (stream.bitrateKbps <= 0) 128 else stream.bitrateKbps
                    abs(bitrate - preferredQuality.targetBitrateKbps)
                }
            }
        }
    }
}
