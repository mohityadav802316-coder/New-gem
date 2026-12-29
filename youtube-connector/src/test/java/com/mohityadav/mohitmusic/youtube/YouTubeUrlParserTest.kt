package com.mohityadav.mohitmusic.youtube

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class YouTubeUrlParserTest {

    @Test
    fun recognizesSupportedYouTubeUrls() {
        assertTrue(YouTubeUrlParser.isYouTubeUrl("https://www.youtube.com/watch?v=dQw4w9WgXcQ"))
        assertTrue(YouTubeUrlParser.isYouTubeUrl("https://youtu.be/dQw4w9WgXcQ"))
        assertTrue(YouTubeUrlParser.isYouTubeUrl("https://music.youtube.com/watch?v=abc12345"))
        assertFalse(YouTubeUrlParser.isYouTubeUrl("https://example.com/audio.mp3"))
    }

    @Test
    fun extractsStableVideoIds() {
        assertEquals("yt_dQw4w9WgXcQ", YouTubeUrlParser.extractStableId("https://www.youtube.com/watch?v=dQw4w9WgXcQ&t=12"))
        assertEquals("yt_dQw4w9WgXcQ", YouTubeUrlParser.extractStableId("https://youtu.be/dQw4w9WgXcQ"))
    }
}
