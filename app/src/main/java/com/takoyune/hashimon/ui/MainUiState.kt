package com.takoyune.hashimon.ui

import com.takoyune.hashimon.data.apk.ApkMetadata
import com.takoyune.hashimon.data.shizuku.ShizukuState

sealed interface InstallPhase {
    data object Idle : InstallPhase
    data object ValidatingApk : InstallPhase
    data class AwaitingUserConfirmation(val metadata: ApkMetadata) : InstallPhase
    data class Installing(
        val metadata: ApkMetadata,
        val progress: Float
    ) : InstallPhase
}

sealed interface UserFeedback {
    data class Success(val title: String, val message: String) : UserFeedback
    data class Error(
        val title: String,
        val message: String,
        val technicalDetail: String? = null
    ) : UserFeedback
}

data class MainUiState(
    val shizukuState: ShizukuState = ShizukuState.Checking,
    val installPhase: InstallPhase = InstallPhase.Idle,
    val feedback: UserFeedback? = null
) {
    val canPickApk: Boolean
        get() = shizukuState is ShizukuState.Ready && installPhase is InstallPhase.Idle
}
