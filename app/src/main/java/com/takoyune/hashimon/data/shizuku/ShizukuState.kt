package com.takoyune.hashimon.data.shizuku

sealed interface ShizukuState {
    data object Checking : ShizukuState

    /** Shizuku Manager (moe.shizuku.privileged.api) is not installed. */
    data object NotInstalled : ShizukuState

    /** Shizuku Manager is installed, but its Wireless Debugging / ADB binder service is not running. */
    data object ServiceNotRunning : ShizukuState

    /** Shizuku version is too old (< v11) to support the modern permission API. */
    data class UnsupportedVersion(val version: Int) : ShizukuState

    /** Service is running, but Hashimon has not yet been granted Shizuku permission. */
    data object PermissionRequired : ShizukuState

    /** Permission was denied permanently; the user must re-enable it in Shizuku Manager. */
    data object PermissionDeniedPermanently : ShizukuState

    /** Shizuku is running and authorized for APK installation sessions. */
    data class Ready(
        val shizukuUid: Int,
        val shizukuVersion: Int
    ) : ShizukuState {
        val modeLabel: String
            get() = when (shizukuUid) {
                0 -> "Root (UID 0)"
                2000 -> "Wireless ADB / Shell (UID 2000)"
                else -> "UID $shizukuUid"
            }
    }
}
