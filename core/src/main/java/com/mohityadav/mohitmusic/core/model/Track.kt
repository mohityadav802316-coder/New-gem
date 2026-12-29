package com.mohityadav.mohitmusic.core.model

enum class AudioSourceType {
    YOUTUBE,
    LOCAL,
    DIRECT_URL,
    CUSTOM
}

enum class AudioQuality(val label: String, val targetBitrateKbps: Int) {
    AUTO("Auto", 160),
    LOW("Low (64 kbps)", 64),
    MEDIUM("Medium (128 kbps)", 128),
    HIGH("High (256+ kbps)", 256)
}

data class AudioStreamInfo(
    val url: String,
    val bitrateKbps: Int,
    val mimeType: String,
    val formatName: String,
    val isDrmProtected: Boolean = false
)

data class VideoStreamInfo(
    val url: String,
    val resolution: String,
    val mimeType: String,
    val fps: Int = 30
)

data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val durationMs: Long,
    val thumbnailUrl: String? = null,
    val sourceUrl: String,
    val streamUrl: String? = null,
    val sourceType: AudioSourceType = AudioSourceType.YOUTUBE,
    val channelUrl: String? = null,
    val mimeType: String? = null,
    val isFavorite: Boolean = false,
    val addedAtEpochMs: Long = System.currentTimeMillis(),
    val lastPlayedAtEpochMs: Long? = null,
    val availableAudioStreams: List<AudioStreamInfo> = emptyList(),
    val availableVideoStreams: List<VideoStreamInfo> = emptyList()
)
