package com.mohityadav.mohitmusic.engine

import com.mohityadav.mohitmusic.core.model.RepeatMode
import com.mohityadav.mohitmusic.core.model.Track
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QueueManagerTest {

    private fun sampleTrack(idx: Int) = Track(
        id = "t_$idx",
        title = "Track $idx",
        artist = "Artist $idx",
        durationMs = 180_000L,
        sourceUrl = "https://example.com/$idx"
    )

    @Test
    fun queueNavigationRespectsRepeatModes() {
        val qm = QueueManager()
        qm.setQueue(listOf(sampleTrack(1), sampleTrack(2)), 0)
        assertEquals(1, qm.nextIndex())
        qm.selectIndex(1)
        assertNull(qm.nextIndex())

        qm.repeatMode = RepeatMode.ALL
        assertEquals(0, qm.nextIndex())

        qm.repeatMode = RepeatMode.ONE
        assertEquals(1, qm.nextIndex())
    }

    @Test
    fun moveItemTracksCurrentIndexProperly() {
        val qm = QueueManager()
        qm.setQueue(listOf(sampleTrack(1), sampleTrack(2), sampleTrack(3)), 0)
        qm.moveItem(0, 2)
        assertEquals(2, qm.currentIndex)
        assertEquals("t_1", qm.currentTrack()?.id)
    }
}
