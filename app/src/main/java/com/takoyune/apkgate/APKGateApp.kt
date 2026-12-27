package com.takoyune.apkgate

import android.app.Application
import com.takoyune.apkgate.data.apk.ApkValidator

class APKGateApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Clear any leftover staged APK files from a previous interrupted session.
        ApkValidator.cleanupStagedDirectory(this)
    }
}
