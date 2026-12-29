package com.mohityadav.mohitmusic.core

import com.mohityadav.mohitmusic.core.model.AudioQuality
import com.mohityadav.mohitmusic.core.model.AudioStreamInfo
import com.mohityadav.mohitmusic.core.util.StreamQualitySelector
import com.mohityadav.mohitmusic.core.util.TimeFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TimeFormatterTest {

    @Test
    fun formatDuration_handlesMinutesAndHours() {
        assertEquals("0:00", TimeFormatter.formatDuration(0L))
        assertEquals("3:05", TimeFormatter.formatDuration(185_000L))
        assertEquals("1:02:09", TimeFormatter.formatDuration(3_729_000L))
    }

    @Test
    fun selectBestAudioStream_skipsDrmAndMatchesQuality() {
        val streams = listOf(
            AudioStreamInfo("https://a/64", 64, "audio/mp4", "M4A"),
            AudioStreamInfo("https://a/128", 128, "audio/webm", "OPUS"),
            AudioStreamInfo("https://a/256", 256, "audio/mp4", "M4A"),
            AudioStreamInfo("https://a/drm", 320, "audio/mp4", "M4A", isDrmProtected = true)
        )
        assertEquals("https://a/256", StreamQualitySelector.selectBestAudioStream(streams, AudioQuality.HIGH)?.url)
        assertEquals("https://a/64", StreamQualitySelector.selectBestAudioStream(streams, AudioQuality.LOW)?.url)
        assertEquals("https://a/128", StreamQualitySelector.selectBestAudioStream(streams, AudioQuality.MEDIUM)?.url)
        assertNull(StreamQualitySelector.selectBestAudioStream(listOf(streams.last()), AudioQuality.HIGH))
    }
}
