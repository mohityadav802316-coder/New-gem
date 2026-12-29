package com.mohityadav.mohitmusic

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.mohityadav.mohitmusic.di.MohitMusicContainer

class MohitMusicApp : Application() {

    lateinit var container: MohitMusicContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = MohitMusicContainer(this)
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java) ?: return
            val updatesChannel = NotificationChannel(
                CHANNEL_UPDATES,
                "Channel & Library Updates",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Local notifications when saved channels publish new public tracks."
            }
            manager.createNotificationChannel(updatesChannel)
        }
    }

    companion object {
        const val CHANNEL_UPDATES = "mohit_music_channel_updates"
    }
}
