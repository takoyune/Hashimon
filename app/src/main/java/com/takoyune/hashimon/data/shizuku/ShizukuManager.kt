package com.takoyune.hashimon.data.shizuku

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import rikka.shizuku.Shizuku

/**
 * Manages Shizuku binder lifecycle listeners and exposes reactive [ShizukuState] updates.
 */
class ShizukuManager(private val context: Context) {

    private val _state = MutableStateFlow<ShizukuState>(ShizukuState.Checking)
    val state: StateFlow<ShizukuState> = _state.asStateFlow()

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        refreshState()
    }

    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        refreshState()
    }

    private val permissionResultListener =
        Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
            if (requestCode != SHIZUKU_PERMISSION_REQUEST_CODE) return@OnRequestPermissionResultListener
            if (grantResult == PackageManager.PERMISSION_GRANTED) {
                refreshState()
            } else {
                val permanentlyDenied = runCatching {
                    Shizuku.shouldShowRequestPermissionRationale()
                }.getOrDefault(false)
                _state.value = if (permanentlyDenied) {
                    ShizukuState.PermissionDeniedPermanently
                } else {
                    ShizukuState.PermissionRequired
                }
            }
        }

    init {
        Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
        Shizuku.addBinderDeadListener(binderDeadListener)
        Shizuku.addRequestPermissionResultListener(permissionResultListener)
        refreshState()
    }

    fun refreshState() {
        val binderAlive = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
        if (!binderAlive) {
            _state.value = if (isShizukuAppInstalled()) {
                ShizukuState.ServiceNotRunning
            } else {
                ShizukuState.NotInstalled
            }
            return
        }

        if (runCatching { Shizuku.isPreV11() }.getOrDefault(false)) {
            val version = runCatching { Shizuku.getVersion() }.getOrDefault(-1)
            _state.value = ShizukuState.UnsupportedVersion(version)
            return
        }

        val permissionState = runCatching { Shizuku.checkSelfPermission() }
            .getOrDefault(PackageManager.PERMISSION_DENIED)

        if (permissionState == PackageManager.PERMISSION_GRANTED) {
            val uid = runCatching { Shizuku.getUid() }.getOrDefault(-1)
            val version = runCatching { Shizuku.getVersion() }.getOrDefault(-1)
            _state.value = ShizukuState.Ready(shizukuUid = uid, shizukuVersion = version)
        } else {
            val permanentlyDenied = runCatching {
                Shizuku.shouldShowRequestPermissionRationale()
            }.getOrDefault(false)
            _state.value = if (permanentlyDenied) {
                ShizukuState.PermissionDeniedPermanently
            } else {
                ShizukuState.PermissionRequired
            }
        }
    }

    fun requestPermission() {
        val binderAlive = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
        if (!binderAlive || runCatching { Shizuku.isPreV11() }.getOrDefault(false)) {
            refreshState()
            return
        }
        if (runCatching { Shizuku.checkSelfPermission() }.getOrDefault(PackageManager.PERMISSION_DENIED) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            refreshState()
            return
        }
        if (runCatching { Shizuku.shouldShowRequestPermissionRationale() }.getOrDefault(false)) {
            _state.value = ShizukuState.PermissionDeniedPermanently
            return
        }
        runCatching { Shizuku.requestPermission(SHIZUKU_PERMISSION_REQUEST_CODE) }
            .onFailure { refreshState() }
    }

    fun isShizukuAppInstalled(): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    SHIZUKU_PACKAGE_NAME,
                    PackageManager.PackageInfoFlags.of(0L)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(SHIZUKU_PACKAGE_NAME, 0)
            }
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
    }

    fun dispose() {
        Shizuku.removeBinderReceivedListener(binderReceivedListener)
        Shizuku.removeBinderDeadListener(binderDeadListener)
        Shizuku.removeRequestPermissionResultListener(permissionResultListener)
    }

    companion object {
        const val SHIZUKU_PACKAGE_NAME = "moe.shizuku.privileged.api"
        private const val SHIZUKU_PERMISSION_REQUEST_CODE = 1001
    }
}
