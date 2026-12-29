package com.mohityadav.mohitmusic.engine

import com.mohityadav.mohitmusic.core.model.RepeatMode
import com.mohityadav.mohitmusic.core.model.Track

/**
 * Pure, testable playback queue manager supporting shuffle, repeat modes, and reordering.
 */
class QueueManager {
    private val items = mutableListOf<Track>()
    var currentIndex: Int = -1
        private set

    var repeatMode: RepeatMode = RepeatMode.OFF
    var shuffleEnabled: Boolean = false

    fun getQueue(): List<Track> = items.toList()

    fun currentTrack(): Track? = items.getOrNull(currentIndex)

    fun setQueue(tracks: List<Track>, startIndex: Int = 0) {
        items.clear()
        items.addAll(tracks)
        currentIndex = if (tracks.isEmpty()) -1 else startIndex.coerceIn(0, tracks.lastIndex)
    }

    fun addToQueue(track: Track) {
        items.add(track)
        if (currentIndex == -1) currentIndex = 0
    }

    fun playNext(track: Track) {
        if (items.isEmpty()) {
            items.add(track)
            currentIndex = 0
        } else {
            val insertIndex = (currentIndex + 1).coerceAtMost(items.size)
            items.add(insertIndex, track)
        }
    }

    fun removeAt(index: Int): Boolean {
        if (index !in items.indices) return false
        items.removeAt(index)
        when {
            items.isEmpty() -> currentIndex = -1
            index < currentIndex -> currentIndex -= 1
            index == currentIndex -> currentIndex = currentIndex.coerceAtMost(items.lastIndex)
        }
        return true
    }

    fun moveItem(fromIndex: Int, toIndex: Int): Boolean {
        if (fromIndex !in items.indices || toIndex !in items.indices || fromIndex == toIndex) return false
        val item = items.removeAt(fromIndex)
        items.add(toIndex, item)
        currentIndex = when {
            currentIndex == fromIndex -> toIndex
            fromIndex < currentIndex && toIndex >= currentIndex -> currentIndex - 1
            fromIndex > currentIndex && toIndex <= currentIndex -> currentIndex + 1
            else -> currentIndex
        }
        return true
    }

    fun clear() {
        items.clear()
        currentIndex = -1
    }

    fun selectIndex(index: Int): Track? {
        if (index !in items.indices) return null
        currentIndex = index
        return items[index]
    }

    fun nextIndex(): Int? {
        if (items.isEmpty()) return null
        if (repeatMode == RepeatMode.ONE && currentIndex in items.indices) return currentIndex
        if (shuffleEnabled && items.size > 1) {
            val candidates = items.indices.filter { it != currentIndex }
            return candidates.random()
        }
        val next = currentIndex + 1
        return when {
            next in items.indices -> next
            repeatMode == RepeatMode.ALL -> 0
            else -> null
        }
    }

    fun previousIndex(): Int? {
        if (items.isEmpty()) return null
        if (repeatMode == RepeatMode.ONE && currentIndex in items.indices) return currentIndex
        val prev = currentIndex - 1
        return when {
            prev in items.indices -> prev
            repeatMode == RepeatMode.ALL -> items.lastIndex
            else -> 0
        }
    }
}
