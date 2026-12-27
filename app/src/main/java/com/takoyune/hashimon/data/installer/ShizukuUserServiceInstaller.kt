package com.takoyune.hashimon.data.installer

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Environment
import android.os.IBinder
import android.os.ParcelFileDescriptor
import com.takoyune.hashimon.data.apk.ApkMetadata
import com.takoyune.hashimon.data.apk.ApkValidator
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import rikka.shizuku.Shizuku
import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest

/**
 * Installs a staged, user-confirmed APK by binding [InstallerService] through Shizuku's
 * UserService IPC channel and passing a read-only [ParcelFileDescriptor].
 *
 * Advantages over reflective IPackageInstaller wrapping:
 * - Requires zero hidden-API bypasses or reflection.
 * - Immune to internal `PackageInstaller` constructor signature changes across Android versions.
 * - Never passes file paths or command strings across the privileged IPC boundary.
 * - Re-verifies SHA-256 right before install (anti-TOCTOU) and always cleans up staged files.
 */
class ShizukuUserServiceInstaller(
    private val context: Context,
    private val apkValidator: ApkValidator
) : ApkInstallerGateway {

    private val userServiceArgs = Shizuku.UserServiceArgs(
        ComponentName(context.packageName, InstallerService::class.java.name)
    )
        .daemon(false)
        .processNameSuffix("installer")
        .tag("hashimon_installer")
        .version(SERVICE_VERSION)

    override suspend fun installApk(
        metadata: ApkMetadata,
        onProgress: (Float) -> Unit
    ): InstallResult = withContext(Dispatchers.IO) {
        val stagedFile = File(metadata.stagedFilePath)
        var boundConnection: ServiceConnection? = null

        try {
            // 1. Re-verify Shizuku state and permission right before touching the binder.
            if (!runCatching { Shizuku.pingBinder() }.getOrDefault(false)) {
                return@withContext InstallResult.Failure(
                    reason = FailureReason.SHIZUKU_UNAVAILABLE,
                    userMessage = "Shizuku service is not running. Open Shizuku and start it via Wireless Debugging.",
                    technicalDetail = "Shizuku.pingBinder() returned false"
                )
            }

            if (runCatching { Shizuku.checkSelfPermission() }.getOrDefault(PackageManager.PERMISSION_DENIED) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                return@withContext InstallResult.Failure(
                    reason = FailureReason.PERMISSION_DENIED,
                    userMessage = "Hashimon does not have Shizuku permission yet.",
                    technicalDetail = "Shizuku.checkSelfPermission() != PERMISSION_GRANTED"
                )
            }

            // 2. Verify staged file containment and SHA-256 integrity (anti-TOCTOU).
            val stagingDir = ApkValidator.getStagingDir(context)
            if (!stagedFile.exists() || !ApkValidator.isInsideDirectory(stagedFile, stagingDir)) {
                return@withContext InstallResult.Failure(
                    reason = FailureReason.FILE_INTEGRITY_ERROR,
                    userMessage = "The staged APK file could not be found. Please select the APK again.",
                    technicalDetail = "Staged APK missing or outside staging directory"
                )
            }

            onProgress(0.15f)
            val currentHash = computeSha256(stagedFile)
            if (!currentHash.equals(metadata.sha256Hex, ignoreCase = true)) {
                return@withContext InstallResult.Failure(
                    reason = FailureReason.FILE_INTEGRITY_ERROR,
                    userMessage = "The APK file changed after confirmation. Installation was aborted for safety.",
                    technicalDetail = "SHA-256 mismatch before install commit"
                )
            }

            // 3. Check available space on /data partition.
            val availableDataBytes = ApkValidator.getAvailableBytes(Environment.getDataDirectory())
            val requiredBytes = (metadata.fileSizeBytes * 1.5).toLong()
            if (availableDataBytes < requiredBytes) {
                return@withContext InstallResult.Failure(
                    reason = FailureReason.INSUFFICIENT_STORAGE,
                    userMessage = "Device storage is too full to install this app. Free up space and try again.",
                    technicalDetail = "Data partition available=$availableDataBytes < required=$requiredBytes"
                )
            }

            onProgress(0.35f)

            // 4. Bind the privileged Shizuku UserService.
            val binderDeferred = CompletableDeferred<IBinder>()
            val connection = object : ServiceConnection {
                override fun onServiceConnected(name: ComponentName, service: IBinder) {
                    binderDeferred.complete(service)
                }

                override fun onServiceDisconnected(name: ComponentName) {
                    binderDeferred.completeExceptionally(
                        IllegalStateException("Shizuku installer service disconnected unexpectedly.")
                    )
                }
            }
            boundConnection = connection
            Shizuku.bindUserService(userServiceArgs, connection)

            val binder = withTimeout(BIND_TIMEOUT_MS) { binderDeferred.await() }
            val service = IInstallerService.Stub.asInterface(binder)
                ?: throw IllegalStateException("Failed to obtain IInstallerService interface.")

            onProgress(0.6f)

            // 5. Stream APK via read-only ParcelFileDescriptor into the package manager session.
            val rawResult = withTimeout(INSTALL_TIMEOUT_MS) {
                ParcelFileDescriptor.open(stagedFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    service.install(pfd, stagedFile.length())
                }
            }

            onProgress(1f)
            InstallResultMapper.map(rawResult, metadata)
        } catch (e: kotlinx.coroutines.TimeoutCancellationException) {
            InstallResult.Failure(
                reason = FailureReason.TIMEOUT,
                userMessage = "The installation timed out. Check your app list to see whether the app finished installing.",
                technicalDetail = "Timeout during Shizuku bind/install: ${e.message}"
            )
        } catch (e: SecurityException) {
            InstallResult.Failure(
                reason = FailureReason.PERMISSION_DENIED,
                userMessage = "Android denied installation access. Check Shizuku permissions and OEM security settings.",
                technicalDetail = "SecurityException: ${e.message}"
            )
        } catch (e: Exception) {
            InstallResult.Failure(
                reason = FailureReason.UNKNOWN,
                userMessage = "Could not complete installation through Shizuku. Check your app list and try again.",
                technicalDetail = "${e::class.java.simpleName}: ${e.message}"
            )
        } finally {
            boundConnection?.let { conn ->
                runCatching { Shizuku.unbindUserService(userServiceArgs, conn, true) }
            }
            apkValidator.deleteStagedFile(metadata.stagedFilePath)
        }
    }

    private fun computeSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(STREAM_BUFFER_SIZE)
        FileInputStream(file).use { input ->
            while (true) {
                val read = input.read(buffer)
                if (read == -1) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString(separator = "") { "%02x".format(it) }
    }

    companion object {
        private const val SERVICE_VERSION = 1
        private const val STREAM_BUFFER_SIZE = 64 * 1024
        private const val BIND_TIMEOUT_MS = 15_000L
        private const val INSTALL_TIMEOUT_MS = 120_000L
    }
}
