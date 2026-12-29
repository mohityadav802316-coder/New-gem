package com.mohityadav.mohitmusic.youtube

object YouTubeUrlParser {
    private val supportedHosts = setOf(
        "youtube.com",
        "www.youtube.com",
        "m.youtube.com",
        "music.youtube.com",
        "youtu.be"
    )

    fun isYouTubeUrl(url: String): Boolean {
        val trimmed = url.trim().lowercase()
        if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) return false
        val withoutScheme = trimmed.substringAfter("://")
        val host = withoutScheme.substringBefore("/").substringBefore("?").substringBefore(":")
        return host in supportedHosts
    }

    fun isPlaylistUrl(url: String): Boolean {
        return isYouTubeUrl(url) && (url.contains("/playlist?") || url.contains("list=")) && !url.contains("watch?v=")
    }

    fun isChannelUrl(url: String): Boolean {
        return isYouTubeUrl(url) && (
            url.contains("/channel/") ||
                url.contains("/@") ||
                url.contains("/c/") ||
                url.contains("/user/")
            )
    }

    fun extractStableId(url: String): String {
        val vParam = Regex("[?&]v=([A-Za-z0-9_-]{6,})").find(url)?.groupValues?.getOrNull(1)
        if (!vParam.isNullOrBlank()) return "yt_$vParam"
        val shortMatch = Regex("youtu\.be/([A-Za-z0-9_-]{6,})").find(url)?.groupValues?.getOrNull(1)
        if (!shortMatch.isNullOrBlank()) return "yt_$shortMatch"
        return "yt_${url.hashCode()}"
    }
}
