package com.mohityadav.mohitmusic.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        TrackEntity::class,
        PlaylistEntity::class,
        PlaylistTrackCrossRef::class,
        PlaybackHistoryEntity::class,
        SearchHistoryEntity::class,
        SubscriptionEntity::class,
        DownloadEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class MohitMusicDatabase : RoomDatabase() {
    abstract fun trackDao(): TrackDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun historyDao(): HistoryDao
    abstract fun subscriptionDao(): SubscriptionDao
    abstract fun downloadDao(): DownloadDao

    companion object {
        fun create(context: Context): MohitMusicDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                MohitMusicDatabase::class.java,
                "mohit_music.db"
            ).build()
        }
    }
}
