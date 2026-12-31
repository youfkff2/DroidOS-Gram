package com.droidosgram.app

import android.app.Application
import com.droidosgram.app.core.TdEngine
import com.droidosgram.app.ui.theme.AppPrefs

class DroidOsGramApplication : Application() {
    lateinit var engine: TdEngine
        private set
    lateinit var prefs: AppPrefs
        private set

    override fun onCreate() {
        super.onCreate()
        prefs = AppPrefs(this)
        engine = TdEngine(this)
    }
}
