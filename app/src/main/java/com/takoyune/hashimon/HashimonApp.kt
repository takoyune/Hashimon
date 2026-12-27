package com.takoyune.hashimon

import android.app.Application
import com.takoyune.hashimon.data.apk.ApkValidator

class HashimonApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Clear any leftover staged APK files from a previous interrupted session.
        ApkValidator.cleanupStagedDirectory(this)
    }
}
