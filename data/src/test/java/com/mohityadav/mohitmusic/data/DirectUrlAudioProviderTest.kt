package com.mohityadav.mohitmusic.data

import com.mohityadav.mohitmusic.data.provider.DirectUrlAudioProvider
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DirectUrlAudioProviderTest {

    @Test
    fun supportsCommonDirectAudioFormats() {
        val provider = DirectUrlAudioProvider()
        assertTrue(provider.supportsUrl("https://cdn.example.com/song.mp3"))
        assertTrue(provider.supportsUrl("https://cdn.example.com/audio.flac?token=123"))
        assertTrue(provider.supportsUrl("https://cdn.example.com/track.opus"))
        assertFalse(provider.supportsUrl("https://www.youtube.com/watch?v=abc"))
    }
}
