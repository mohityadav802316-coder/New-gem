package com.mohityadav.mohitmusic.data.provider

import android.content.ContentUris
import android.content.Context
import android.provider.MediaStore
import com.mohityadav.mohitmusic.core.model.AudioQuality
import com.mohityadav.mohitmusic.core.model.AudioSourceType
import com.mohityadav.mohitmusic.core.model.Track
import com.mohityadav.mohitmusic.core.provider.AudioProvider
import com.mohityadav.mohitmusic.core.result.AppResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Scans device local audio files (MP3, M4A, AAC, WAV, FLAC, OGG, Opus) via MediaStore.
 */
class LocalAudioScanner(private val context: Context) : AudioProvider {

    override val sourceType: AudioSourceType = AudioSourceType.LOCAL
    override val displayName: String = "Local Device Audio"

    override fun supportsUrl(url: String): Boolean {
        return url.startsWith("content://") || url.startsWith("file://")
    }

    suspend fun scanDeviceAudio(): List<Track> = withContext(Dispatchers.IO) {
        val tracks = mutableListOf<Track>()
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.ALBUM_ID
        )
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
        val sortOrder = "${MediaStore.Audio.Media.DATE_ADDED} DESC"

        runCatching {
            context.contentResolver.query(collection, projection, selection, null, sortOrder)?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
                val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val contentUri = ContentUris.withAppendedId(collection, id).toString()
                    val albumId = cursor.getLong(albumIdCol)
                    val albumArtUri = "content://media/external/audio/albumart/$albumId"
                    tracks.add(
                        Track(
                            id = "local_$id",
                            title = cursor.getString(titleCol).orEmpty().ifBlank { "Local Track" },
                            artist = cursor.getString(artistCol).orEmpty().ifBlank { "Unknown Artist" },
                            durationMs = cursor.getLong(durationCol).coerceAtLeast(0L),
                            thumbnailUrl = albumArtUri,
                            sourceUrl = contentUri,
                            streamUrl = contentUri,
                            sourceType = AudioSourceType.LOCAL,
                            mimeType = cursor.getString(mimeCol)
                        )
                    )
                }
            }
        }
        tracks
    }

    override suspend fun extractTrack(url: String, quality: AudioQuality): AppResult<Track> {
        return AppResult.Success(
            Track(
                id = "local_${url.hashCode()}",
                title = url.substringAfterLast('/').ifBlank { "Local Audio" },
                artist = "Device Storage",
                durationMs = 0L,
                sourceUrl = url,
                streamUrl = url,
                sourceType = AudioSourceType.LOCAL
            )
        )
    }

    override suspend fun resolvePlayableStreamUrl(
        track: Track,
        quality: AudioQuality,
        forceRefresh: Boolean
    ): AppResult<String> = AppResult.Success(track.sourceUrl)
}
