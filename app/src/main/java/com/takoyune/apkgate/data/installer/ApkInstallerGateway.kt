package com.takoyune.apkgate.data.installer

import com.takoyune.apkgate.data.apk.ApkMetadata

/**
 * Abstraction for installing a validated, staged APK after explicit user confirmation.
 */
interface ApkInstallerGateway {
    suspend fun installApk(
        metadata: ApkMetadata,
        onProgress: (Float) -> Unit
    ): InstallResult
}
