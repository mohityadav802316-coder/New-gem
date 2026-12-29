package com.mohityadav.mohitmusic.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.mohityadav.mohitmusic.core.model.AppThemeMode
import com.mohityadav.mohitmusic.core.model.AudioQuality
import com.mohityadav.mohitmusic.core.model.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.mohitSettingsDataStore by preferencesDataStore(name = "mohit_music_settings")

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val AUDIO_QUALITY = stringPreferencesKey("audio_quality")
        val AUTOPLAY_NEXT = booleanPreferencesKey("autoplay_next")
        val RESTORE_PLAYBACK = booleanPreferencesKey("restore_playback")
        val BACKGROUND_PLAYBACK = booleanPreferencesKey("background_playback")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val SAVE_PLAYBACK_HISTORY = booleanPreferencesKey("save_playback_history")
        val DOWNLOAD_DIRECTORY_URI = stringPreferencesKey("download_directory_uri")
    }

    val settingsFlow: Flow<UserSettings> = context.mohitSettingsDataStore.data.map { prefs ->
        UserSettings(
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { AppThemeMode.valueOf(it) }.getOrNull() }
                ?: AppThemeMode.DARK,
            preferredAudioQuality = prefs[Keys.AUDIO_QUALITY]?.let { runCatching { AudioQuality.valueOf(it) }.getOrNull() }
                ?: AudioQuality.HIGH,
            autoplayNext = prefs[Keys.AUTOPLAY_NEXT] ?: true,
            restorePlaybackOnStart = prefs[Keys.RESTORE_PLAYBACK] ?: true,
            backgroundPlaybackEnabled = prefs[Keys.BACKGROUND_PLAYBACK] ?: true,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            savePlaybackHistory = prefs[Keys.SAVE_PLAYBACK_HISTORY] ?: true,
            downloadDirectoryUri = prefs[Keys.DOWNLOAD_DIRECTORY_URI]
        )
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.mohitSettingsDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAudioQuality(quality: AudioQuality) {
        context.mohitSettingsDataStore.edit { it[Keys.AUDIO_QUALITY] = quality.name }
    }

    suspend fun setAutoplayNext(enabled: Boolean) {
        context.mohitSettingsDataStore.edit { it[Keys.AUTOPLAY_NEXT] = enabled }
    }

    suspend fun setRestorePlaybackOnStart(enabled: Boolean) {
        context.mohitSettingsDataStore.edit { it[Keys.RESTORE_PLAYBACK] = enabled }
    }

    suspend fun setBackgroundPlaybackEnabled(enabled: Boolean) {
        context.mohitSettingsDataStore.edit { it[Keys.BACKGROUND_PLAYBACK] = enabled }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.mohitSettingsDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setSavePlaybackHistory(enabled: Boolean) {
        context.mohitSettingsDataStore.edit { it[Keys.SAVE_PLAYBACK_HISTORY] = enabled }
    }

    suspend fun setDownloadDirectoryUri(uri: String?) {
        context.mohitSettingsDataStore.edit {
            if (uri.isNullOrBlank()) it.remove(Keys.DOWNLOAD_DIRECTORY_URI)
            else it[Keys.DOWNLOAD_DIRECTORY_URI] = uri
        }
    }
}
