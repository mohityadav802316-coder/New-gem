package com.mohityadav.mohitmusic.youtube

import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.localization.ContentCountry
import org.schabi.newpipe.extractor.localization.Localization
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

object YouTubeConnectorInitializer {
    private val initialized = AtomicBoolean(false)

    fun ensureInitialized(downloader: OkHttpNewPipeDownloader = OkHttpNewPipeDownloader()) {
        if (initialized.compareAndSet(false, true)) {
            val locale = Locale.getDefault()
            val localization = Localization(locale.language.ifBlank { "en" }, locale.country.ifBlank { "US" })
            val country = ContentCountry(locale.country.ifBlank { "IN" })
            NewPipe.init(downloader, localization, country)
        }
    }
}
