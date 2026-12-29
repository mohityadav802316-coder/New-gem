package com.mohityadav.mohitmusic.data.download

import android.content.Context
import android.net.Uri
import android.os.Environment
import androidx.documentfile.provider.DocumentFile
import com.mohityadav.mohitmusic.core.model.DownloadItem
import com.mohityadav.mohitmusic.core.model.DownloadStatus
import com.mohityadav.mohitmusic.core.model.Track
import com.mohityadav.mohitmusic.data.db.DownloadDao
import com.mohityadav.mohitmusic.data.db.toEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Manages resumable downloads for legally accessible, non-DRM audio streams
 * using Android SAF (DocumentFile) or app-scoped external Music storage.
 */
class DownloadManagerEngine(
    private val context: Context,
    private val downloadDao: DownloadDao
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<String, Job>()
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    fun enqueueDownload(
        track: Track,
        streamUrl: String,
        storageTreeUri: String?
    ) {
        if (activeJobs[track.id]?.isActive == true) return
        val safeName = sanitizeFileName("${track.title} - ${track.artist}") + extensionFromMime(track.mimeType)
        val mime = track.mimeType ?: "audio/mp4"

        val initialItem = DownloadItem(
            trackId = track.id,
            title = track.title,
            artist = track.artist,
            sourceUrl = track.sourceUrl,
            streamUrl = streamUrl,
            thumbnailUrl = track.thumbnailUrl,
            destinationUri = null,
            fileName = safeName,
            mimeType = mime,
            bytesDownloaded = 0L,
            totalBytes = -1L,
            status = DownloadStatus.QUEUED
        )

        startDownloadJob(initialItem, storageTreeUri, resumeOffset = 0L)
    }

    fun pauseDownload(trackId: String) {
        activeJobs.remove(trackId)?.cancel()
        scope.launch {
            val existing = downloadDao.getById(trackId) ?: return@launch
            downloadDao.upsert(
                existing.copy(
                    status = DownloadStatus.PAUSED.name,
                    updatedAtEpochMs = System.currentTimeMillis()
                )
            )
        }
    }

    fun resumeDownload(item: DownloadItem, storageTreeUri: String?) {
        val url = item.streamUrl
        if (url.isNullOrBlank()) return
        startDownloadJob(item, storageTreeUri, resumeOffset = item.bytesDownloaded)
    }

    fun cancelDownload(trackId: String) {
        activeJobs.remove(trackId)?.cancel()
        scope.launch {
            val existing = downloadDao.getById(trackId)
            if (existing != null) {
                downloadDao.upsert(
                    existing.copy(
                        status = DownloadStatus.CANCELED.name,
                        updatedAtEpochMs = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    fun removeDownloadRecord(trackId: String) {
        activeJobs.remove(trackId)?.cancel()
        scope.launch {
            downloadDao.delete(trackId)
        }
    }

    private fun startDownloadJob(
        item: DownloadItem,
        storageTreeUri: String?,
        resumeOffset: Long
    ) {
        val job = scope.launch {
            downloadDao.upsert(item.copy(status = DownloadStatus.DOWNLOADING, errorMessage = null).toEntity())
            try {
                val streamUrl = item.streamUrl
                    ?: throw IllegalStateException("No accessible stream URL available for download.")

                val requestBuilder = Request.Builder()
                    .url(streamUrl)
                    .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64)")
                if (resumeOffset > 0L) {
                    requestBuilder.header("Range", "bytes=$resumeOffset-")
                }

                client.newCall(requestBuilder.build()).execute().use { response ->
                    if (!response.isSuccessful && response.code != 206) {
                        throw IllegalStateException("Server returned HTTP ${response.code}")
                    }
                    val body = response.body ?: throw IllegalStateException("Empty download body")
                    val supportsResume = response.code == 206 && resumeOffset > 0L
                    val effectiveOffset = if (supportsResume) resumeOffset else 0L
                    val contentLength = body.contentLength()
                    val totalBytes = if (contentLength > 0L) effectiveOffset + contentLength else -1L

                    val (outputStream, destinationUri) = openDestinationStream(
                        fileName = item.fileName,
                        mimeType = item.mimeType,
                        storageTreeUri = storageTreeUri,
                        append = supportsResume
                    )

                    outputStream.use { out ->
                        val buffer = ByteArray(16 * 1024)
                        var downloaded = effectiveOffset
                        var lastPublish = 0L
                        body.byteStream().use { input ->
                            while (true) {
                                val read = input.read(buffer)
                                if (read == -1) break
                                out.write(buffer, 0, read)
                                downloaded += read
                                val now = System.currentTimeMillis()
                                if (now - lastPublish > 300L) {
                                    lastPublish = now
                                    downloadDao.upsert(
                                        item.copy(
                                            destinationUri = destinationUri,
                                            bytesDownloaded = downloaded,
                                            totalBytes = totalBytes,
                                            status = DownloadStatus.DOWNLOADING,
                                            updatedAtEpochMs = now
                                        ).toEntity()
                                    )
                                }
                            }
                        }
                        out.flush()
                        downloadDao.upsert(
                            item.copy(
                                destinationUri = destinationUri,
                                bytesDownloaded = downloaded,
                                totalBytes = if (totalBytes > 0L) totalBytes else downloaded,
                                status = DownloadStatus.COMPLETED,
                                errorMessage = null,
                                updatedAtEpochMs = System.currentTimeMillis()
                            ).toEntity()
                        )
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                downloadDao.upsert(
                    item.copy(
                        status = DownloadStatus.FAILED,
                        errorMessage = t.message ?: "Download failed",
                        updatedAtEpochMs = System.currentTimeMillis()
                    ).toEntity()
                )
            } finally {
                activeJobs.remove(item.trackId)
            }
        }
        activeJobs[item.trackId] = job
    }

    private fun openDestinationStream(
        fileName: String,
        mimeType: String,
        storageTreeUri: String?,
        append: Boolean
    ): Pair<OutputStream, String> {
        if (!storageTreeUri.isNullOrBlank()) {
            val treeDoc = DocumentFile.fromTreeUri(context, Uri.parse(storageTreeUri))
            if (treeDoc != null && treeDoc.canWrite()) {
                val existing = treeDoc.findFile(fileName)
                val target = existing ?: treeDoc.createFile(mimeType, fileName)
                if (target != null) {
                    val mode = if (append) "wa" else "w"
                    val os = context.contentResolver.openOutputStream(target.uri, mode)
                    if (os != null) return os to target.uri.toString()
                }
            }
        }

        val musicDir = context.getExternalFilesDir(Environment.DIRECTORY_MUSIC)
            ?: File(context.filesDir, "downloads")
        if (!musicDir.exists()) musicDir.mkdirs()
        val targetFile = File(musicDir, fileName)
        return FileOutputStream(targetFile, append) to Uri.fromFile(targetFile).toString()
    }

    private fun sanitizeFileName(raw: String): String {
        return raw.replace(Regex("[^a-zA-Z0-9._\- ]"), "_").take(80).trim().ifBlank { "mohit_track" }
    }

    private fun extensionFromMime(mimeType: String?): String = when {
        mimeType == null -> ".m4a"
        mimeType.contains("mpeg") -> ".mp3"
        mimeType.contains("webm") || mimeType.contains("opus") -> ".opus"
        mimeType.contains("ogg") -> ".ogg"
        mimeType.contains("flac") -> ".flac"
        mimeType.contains("wav") -> ".wav"
        else -> ".m4a"
    }
}
