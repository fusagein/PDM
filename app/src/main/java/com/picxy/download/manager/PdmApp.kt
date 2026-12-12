package com.picxy.download.manager

import android.app.Application
import com.picxy.download.manager.browser.AdBlock
import com.picxy.download.manager.crash.CrashHandler
import com.picxy.download.manager.data.DownloadStore
import com.picxy.download.manager.data.SettingsStore
import com.picxy.download.manager.engine.DownloadEngine

class PdmApp : Application() {

    lateinit var store: DownloadStore
        private set

    lateinit var settings: SettingsStore
        private set

    lateinit var engine: DownloadEngine
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        CrashHandler.install(this)
        store = DownloadStore(this)
        settings = SettingsStore(this)
        engine = DownloadEngine(this, store, settings)

        // 87k ad domains are parsed once, off the main thread.
        Thread { AdBlock.load(applicationContext) }.start()
    }

    companion object {
        lateinit var instance: PdmApp
            private set
    }
}
