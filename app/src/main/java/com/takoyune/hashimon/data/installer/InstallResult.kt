package com.takoyune.hashimon.data.installer

sealed interface InstallResult {
    data class Success(
        val packageName: String,
        val appLabel: String
    ) : InstallResult

    data class Failure(
        val reason: FailureReason,
        val userMessage: String,
        val technicalDetail: String
    ) : InstallResult
}

enum class FailureReason {
    SHIZUKU_UNAVAILABLE,
    PERMISSION_DENIED,
    FILE_INTEGRITY_ERROR,
    INSUFFICIENT_STORAGE,
    PACKAGE_CONFLICT,
    VERSION_DOWNGRADE,
    MISSING_SPLIT,
    INCOMPATIBLE_DEVICE,
    INVALID_APK,
    BLOCKED_BY_POLICY,
    USER_ABORTED,
    TIMEOUT,
    UNKNOWN
}
