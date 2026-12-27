package com.takoyune.hashimon.data.apk

/**
 * Validated APK metadata displayed in the explicit user confirmation dialog
 * before any installation session is started.
 */
data class ApkMetadata(
    val displayName: String,
    val appLabel: String,
    val packageName: String,
    val versionName: String,
    val versionCode: Long,
    val minSdk: Int?,
    val targetSdk: Int?,
    val fileSizeBytes: Long,
    val sha256Hex: String,
    val requestedPermissions: List<String>,
    val stagedFilePath: String
)
