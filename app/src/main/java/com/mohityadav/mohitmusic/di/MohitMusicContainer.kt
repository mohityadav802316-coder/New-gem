package com.mohityadav.mohitmusic.di

import android.content.Context
import com.mohityadav.mohitmusic.core.model.AudioSourceType
import com.mohityadav.mohitmusic.core.provider.AudioProvider
import com.mohityadav.mohitmusic.core.result.AppResult
import com.mohityadav.mohitmusic.data.db.MohitMusicDatabase
import com.mohityadav.mohitmusic.data.download.DownloadManagerEngine
import com.mohityadav.mohitmusic.data.preferences.SettingsDataStore
import com.mohityadav.mohitmusic.data.provider.DirectUrlAudioProvider
import com.mohityadav.mohitmusic.data.provider.LocalAudioScanner
import com.mohityadav.mohitmusic.data.repository.MusicRepository
import com.mohityadav.mohitmusic.engine.MusicEngineController
import com.mohityadav.mohitmusic.engine.TrackStreamResolver
import com.mohityadav.mohitmusic.youtube.YouTubeConnectorInitializer
import com.mohityadav.mohitmusic.youtube.YouTubeStreamExtractor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Clean dependency container connecting independent modules without tight coupling.
 * New audio providers can be added to [audioProviders] without modifying the Music Engine.
 */
class MohitMusicContainer(context: Context) {
    private val appContext = context.applicationContext
    private val containerScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: MohitMusicDatabase = MohitMusicDatabase.create(appContext)
    val settingsDataStore: SettingsDataStore = SettingsDataStore(appContext)
    val localAudioScanner: LocalAudioScanner = LocalAudioScanner(appContext)
    val directUrlProvider: DirectUrlAudioProvider = DirectUrlAudioProvider()
    val youtubeExtractor: YouTubeStreamExtractor = YouTubeStreamExtractor()
    val downloadEngine: DownloadManagerEngine = DownloadManagerEngine(appContext, database.downloadDao())

    val audioProviders: List<AudioProvider> = listOf(
        youtubeExtractor,
        localAudioScanner,
        directUrlProvider
    )

    val repository: MusicRepository = MusicRepository(
        database = database,
        settings = settingsDataStore,
        localAudioScanner = localAudioScanner,
        downloadEngine = downloadEngine
    )

    val streamResolver: TrackStreamResolver = TrackStreamResolver { track, preferredQuality, forceRefresh ->
        val provider = audioProviders.firstOrNull { it.sourceType == track.sourceType }
            ?: audioProviders.firstOrNull { it.supportsUrl(track.sourceUrl) }
        if (provider == null) {
            if (!track.streamUrl.isNullOrBlank()) AppResult.Success(track.streamUrl!!)
            else AppResult.Error("No audio provider available for ${track.sourceType.name}.")
        } else {
            provider.resolvePlayableStreamUrl(track, preferredQuality, forceRefresh)
        }
    }

    val musicEngine: MusicEngineController = MusicEngineController(
        context = appContext,
        streamResolver = streamResolver,
        onTrackStarted = { track ->
            containerScope.launch {
                repository.recordPlayback(track)
            }
        }
    )

    init {
        YouTubeConnectorInitializer.ensureInitialized()
    }
}
