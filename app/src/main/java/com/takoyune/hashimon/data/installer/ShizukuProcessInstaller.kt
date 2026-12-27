package com.takoyune.hashimon.data.installer

import android.content.Context
import android.content.pm.PackageManager
import android.os.Environment
import com.takoyune.hashimon.data.apk.ApkMetadata
import com.takoyune.hashimon.data.apk.ApkValidator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import moe.shizuku.server.IShizukuService
import rikka.shizuku.Shizuku
import java.io.File
import java.io.FileInputStream
import java.io.InputStream
import java.security.MessageDigest

/**
 * Installs a validated, user-confirmed APK by executing fixed `pm install-*` session commands
 * directly through Shizuku's `IShizukuService.newProcess()` binder interface.
 *
 * Why this backend is used instead of Shizuku `UserService` on Android 16+:
 * - Upstream Shizuku 13.x `ServiceStarter` crashes inside `LoadedApk.makeApplicationInner()`
 *   with a `NullPointerException` on Android 16 / HyperOS devices.
 * - `newProcess()` bypasses `LoadedApk` completely, needs zero hidden-API bypasses, and starts
 *   in milliseconds instead of spawning a second `app_process`.
 *
 * Security invariants:
 * - Only runs fixed `pm install-create`, `install-write`, `install-commit`, `install-abandon`.
 * - Never passes file paths or caller-controlled command text to the shell process.
 * - Streams APK bytes directly to `pm install-write ... -` stdin.
 * - Re-verifies SHA-256 right before install (anti-TOCTOU) and deletes the staged APK in `finally`.
 */
class ShizukuProcessInstaller(
    private val context: Context,
    private val apkValidator: ApkValidator
) : ApkInstallerGateway {

    override suspend fun installApk(
        metadata: ApkMetadata,
        onProgress: (Float) -> Unit
    ): InstallResult = withContext(Dispatchers.IO) {
        val stagedFile = File(metadata.stagedFilePath)
        var sessionId: String? = null
        var committed = false

        try {
            // 1. Re-verify Shizuku binder & permission.
            val binder = runCatching { Shizuku.getBinder() }.getOrNull()
            if (binder == null || !runCatching { Shizuku.pingBinder() }.getOrDefault(false)) {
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

            onProgress(0.1f)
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

            val shizukuService = IShizukuService.Stub.asInterface(binder)
                ?: throw IllegalStateException("Failed to obtain IShizukuService interface.")

            val fileSize = stagedFile.length()
            if (fileSize <= 0L) {
                return@withContext InstallResult.Failure(
                    reason = FailureReason.INVALID_APK,
                    userMessage = "The selected APK file is empty.",
                    technicalDetail = "stagedFile.length() == $fileSize"
                )
            }

            onProgress(0.2f)

            val rawResult = withTimeout(INSTALL_TIMEOUT_MS) {
                // 4. Create PackageInstaller session.
                val created = runPm(
                    shizukuService,
                    "install-create", "-r", "--user", "current", "-S", "$fileSize"
                )
                val id = SESSION_ID_REGEX.find(created)?.groupValues?.get(1)
                    ?: return@withTimeout created
                sessionId = id

                // 5. Stream APK bytes directly into the session with progress updates.
                val written = FileInputStream(stagedFile).use { input ->
                    runPm(
                        shizukuService,
                        "install-write", "-S", "$fileSize", id, "base.apk", "-",
                        input = input,
                        totalBytes = fileSize,
                        onProgress = { streamFraction ->
                            onProgress(0.2f + streamFraction * 0.65f)
                        }
                    )
                }
                if (!written.startsWith("Success")) {
                    return@withTimeout written
                }

                onProgress(0.9f)

                // 6. Commit session.
                val commitOutput = runPm(shizukuService, "install-commit", id)
                committed = commitOutput.startsWith("Success")
                if (committed) InstallerService.RESULT_OK else commitOutput
            }

            onProgress(1f)
            InstallResultMapper.map(rawResult, metadata)
        } catch (e: kotlinx.coroutines.TimeoutCancellationException) {
            abandonQuietly(sessionId)
            InstallResult.Failure(
                reason = FailureReason.TIMEOUT,
                userMessage = "The installation timed out. Check your app list to see whether the app finished installing.",
                technicalDetail = "Timed out after ${INSTALL_TIMEOUT_MS}ms waiting for pm install"
            )
        } catch (e: SecurityException) {
            abandonQuietly(sessionId)
            InstallResult.Failure(
                reason = FailureReason.PERMISSION_DENIED,
                userMessage = "Android denied installation access. Check Shizuku permissions and OEM security settings.",
                technicalDetail = "SecurityException: ${e.message}"
            )
        } catch (e: Exception) {
            abandonQuietly(sessionId)
            InstallResult.Failure(
                reason = FailureReason.UNKNOWN,
                userMessage = "Could not complete installation through Shizuku. Open technical details for the exact error.",
                technicalDetail = "${e::class.java.simpleName}: ${e.message}"
            )
        } finally {
            if (!committed) {
                abandonQuietly(sessionId)
            }
            apkValidator.deleteStagedFile(metadata.stagedFilePath)
        }
    }

    private fun abandonQuietly(sessionId: String?) {
        val id = sessionId ?: return
        runCatching {
            val service = IShizukuService.Stub.asInterface(Shizuku.getBinder()) ?: return
            runPm(service, "install-abandon", id)
        }
    }

    private fun runPm(
        service: IShizukuService,
        vararg args: String,
        input: InputStream? = null,
        totalBytes: Long = 0L,
        onProgress: ((Float) -> Unit)? = null
    ): String {
        val cmd = (listOf("pm") + args).toTypedArray()
        val process = service.newProcess(cmd, null, null)
        try {
            val outputStream = android.os.ParcelFileDescriptor.AutoCloseOutputStream(process.outputStream)
            outputStream.use { out ->
                if (input != null) {
                    val buffer = ByteArray(STREAM_BUFFER_SIZE)
                    var written = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        out.write(buffer, 0, read)
                        written += read
                        if (totalBytes > 0L && onProgress != null) {
                            onProgress((written.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                        }
                    }
                    out.flush()
                }
            }

            val stdout = android.os.ParcelFileDescriptor.AutoCloseInputStream(process.inputStream)
                .bufferedReader()
                .use { it.readText() }
                .trim()
            val stderr = android.os.ParcelFileDescriptor.AutoCloseInputStream(process.errorStream)
                .bufferedReader()
                .use { it.readText() }
                .trim()
            process.waitFor()

            return listOf(stdout, stderr)
                .filter { it.isNotBlank() }
                .joinToString("\n")
        } finally {
            runCatching { process.destroy() }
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
        private const val STREAM_BUFFER_SIZE = 64 * 1024
        private const val INSTALL_TIMEOUT_MS = 120_000L
        private val SESSION_ID_REGEX = Regex("\\[(\\d+)]")
    }
}
