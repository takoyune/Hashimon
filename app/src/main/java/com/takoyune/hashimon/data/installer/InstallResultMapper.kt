package com.takoyune.hashimon.data.installer

import com.takoyune.hashimon.data.apk.ApkMetadata

/**
 * Maps raw `pm install-*` output strings into structured, user-friendly [InstallResult] values.
 * Kept pure so it can be unit-tested on the JVM without an Android device.
 */
object InstallResultMapper {

    fun map(rawOutput: String, metadata: ApkMetadata): InstallResult {
        val normalized = rawOutput.trim()
        return when {
            normalized == InstallerService.RESULT_OK -> InstallResult.Success(
                packageName = metadata.packageName,
                appLabel = metadata.appLabel
            )

            "INSUFFICIENT_STORAGE" in normalized -> InstallResult.Failure(
                reason = FailureReason.INSUFFICIENT_STORAGE,
                userMessage = "Installation failed because device storage is full. Free up some space and try again.",
                technicalDetail = normalized
            )

            "UPDATE_INCOMPATIBLE" in normalized || "INSTALL_FAILED_UPDATE_INCOMPATIBLE" in normalized ->
                InstallResult.Failure(
                    reason = FailureReason.PACKAGE_CONFLICT,
                    userMessage = "The APK signature does not match the version already installed on this device.",
                    technicalDetail = normalized
                )

            "VERSION_DOWNGRADE" in normalized -> InstallResult.Failure(
                reason = FailureReason.VERSION_DOWNGRADE,
                userMessage = "This APK is older than the version currently installed on your device.",
                technicalDetail = normalized
            )

            "MISSING_SPLIT" in normalized -> InstallResult.Failure(
                reason = FailureReason.MISSING_SPLIT,
                userMessage = "This file is part of a split APK bundle (.apks/.xapk), which is not supported yet.",
                technicalDetail = normalized
            )

            "NO_MATCHING_ABIS" in normalized || "OLDER_SDK" in normalized || "NEWER_SDK" in normalized ->
                InstallResult.Failure(
                    reason = FailureReason.INCOMPATIBLE_DEVICE,
                    userMessage = "This APK is not compatible with your device's processor or Android version.",
                    technicalDetail = normalized
                )

            "INVALID_APK" in normalized || "INVALID_URI" in normalized || "PARSE_FAILED" in normalized ->
                InstallResult.Failure(
                    reason = FailureReason.INVALID_APK,
                    userMessage = "The APK file is invalid, corrupted, or not properly signed.",
                    technicalDetail = normalized
                )

            "USER_RESTRICTED" in normalized || "BLOCKED" in normalized || "VERIFICATION_FAILURE" in normalized ->
                InstallResult.Failure(
                    reason = FailureReason.BLOCKED_BY_POLICY,
                    userMessage = "Installation was blocked by device policy, Play Protect, or verification settings.",
                    technicalDetail = normalized
                )

            "ABORTED" in normalized -> InstallResult.Failure(
                reason = FailureReason.USER_ABORTED,
                userMessage = "The installation was aborted.",
                technicalDetail = normalized
            )

            else -> InstallResult.Failure(
                reason = FailureReason.UNKNOWN,
                userMessage = "Installation failed. Open technical details for the exact package manager error.",
                technicalDetail = normalized.ifBlank { "Empty response from InstallerService." }.take(400)
            )
        }
    }
}
