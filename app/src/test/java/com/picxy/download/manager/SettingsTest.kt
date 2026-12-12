package com.picxy.download.manager

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.picxy.download.manager.data.AppSettings
import com.picxy.download.manager.data.SettingsStore
import com.picxy.download.manager.engine.FileSaver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [33])
class SettingsTest {

    @Test
    fun settings_round_trip_through_json() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = SettingsStore(context)

        store.edit {
            it.copy(
                maxConcurrent = 5,
                connections = 16,
                wifiOnly = true,
                retries = 5,
                scheduleEnabled = true,
                startHour = 23,
                stopHour = 6,
                saveTree = "content://tree/primary%3ADownload",
                categorize = false
            )
        }

        val json = store.exportJson()
        store.reset()
        assertEquals(AppSettings(), store.value)

        assertTrue(store.import(json))
        assertEquals(5, store.value.maxConcurrent)
        assertEquals(16, store.value.connections)
        assertTrue(store.value.wifiOnly)
        assertTrue(store.value.scheduleEnabled)
        assertEquals(23, store.value.startHour)
        assertEquals("content://tree/primary%3ADownload", store.value.saveTree)
        assertEquals(false, store.value.categorize)
    }

    @Test
    fun cataloguing_picks_sensible_folders() {
        assertEquals("Video", FileSaver.categoryOf("video/mp4", "clip.mp4"))
        assertEquals("Music", FileSaver.categoryOf("audio/mpeg", "song.mp3"))
        assertEquals("Images", FileSaver.categoryOf("image/jpeg", "photo.jpg"))
        assertEquals("Archives", FileSaver.categoryOf("application/zip", "pack.zip"))
        assertEquals("Programs", FileSaver.categoryOf("application/vnd.android.package-archive", "app.apk"))
        assertEquals("Documents", FileSaver.categoryOf("application/pdf", "doc.pdf"))
        assertEquals("Other", FileSaver.categoryOf("application/octet-stream", "blob.bin"))
    }
}
