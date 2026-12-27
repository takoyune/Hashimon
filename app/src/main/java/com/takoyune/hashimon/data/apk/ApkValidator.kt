package com.takoyune.hashimon.data.apk

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.StatFs
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.UUID
import java.util.zip.ZipFile

/**
 * Security-first APK staging and validation module.
 *
 * Checks performed before displaying the confirmation dialog:
 * 1. Accepts only `content://` URIs from the Storage Access Framework.
 * 2. Sanitizes the display name and enforces the `.apk` extension.
 * 3. Copies the APK to private app cache under a random UUID filename (prevents path traversal).
 * 4. Verifies file size limits and available storage space (`StatFs`).
 * 5. Verifies ZIP magic header (`PK\x03\x04`), entry count cap, Zip Slip safety, and `AndroidManifest.xml`.
 * 6. Computes a SHA-256 hash (re-verified right before install commit to prevent TOCTOU swaps).
 * 7. Parses official package metadata via `PackageManager.getPackageArchiveInfo()`.
 */
class ApkValidator(private val context: Context) {

    suspend fun validateAndStage(uri: Uri): ApkValidationResult = withContext(Dispatchers.IO) {
        if (uri.scheme != "content") {
            return@withContext ApkValidationResult.Invalid.UnsupportedUriScheme(
                "Rejected non-content URI scheme: ${uri.scheme}"
            )
        }

        val (rawDisplayName, reportedSize) = queryFileInfo(uri)
        val sanitizedDisplayName = sanitizeDisplayName(rawDisplayName)

        if (!isAllowedFileName(sanitizedDisplayName)) {
            return@withContext ApkValidationResult.Invalid.InvalidFileFormat(
                "Rejected non-.apk filename: $sanitizedDisplayName"
            )
        }

        if (reportedSize > MAX_APK_SIZE_BYTES) {
            return@withContext ApkValidationResult.Invalid.FileTooLarge(
                maxMb = MAX_APK_SIZE_BYTES / BYTES_PER_MB,
                actualMb = reportedSize / BYTES_PER_MB
            )
        }

        val stagingDir = getStagingDir(context)
        val availableBytes = getAvailableBytes(stagingDir)
        if (reportedSize > 0) {
            val requiredBytes = (reportedSize * STORAGE_SAFETY_MULTIPLIER).toLong()
            if (availableBytes < requiredBytes) {
                return@withContext ApkValidationResult.Invalid.InsufficientStorage(
                    requiredMb = (requiredBytes / BYTES_PER_MB).coerceAtLeast(1L),
                    availableMb = availableBytes / BYTES_PER_MB
                )
            }
        }

        // Clear any stale staged APK before copying the newly selected file.
        cleanupStagedDirectory(context)
        val stagedFile = File(getStagingDir(context), "${UUID.randomUUID()}.apk")

        // Defense-in-depth: confirm canonical path remains strictly inside stagingDir.
        if (!isInsideDirectory(stagedFile, getStagingDir(context))) {
            return@withContext ApkValidationResult.Invalid.CorruptOrUnsafeArchive(
                "Canonical path check failed for staged file."
            )
        }

        var actualBytesCopied = 0L

        try {
            val inputStream = context.contentResolver.openInputStream(uri)
                ?: return@withContext ApkValidationResult.Invalid.ReadFailure(
                    "ContentResolver returned null input stream."
                )

            val digest = MessageDigest.getInstance("SHA-256")
            val buffer = ByteArray(COPY_BUFFER_SIZE)
            var checkedMagicHeader = false

            inputStream.use { input ->
                FileOutputStream(stagedFile).use { output ->
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break

                        if (!checkedMagicHeader) {
                            if (read < 4 || !hasZipMagicHeader(buffer)) {
                                stagedFile.delete()
                                return@withContext ApkValidationResult.Invalid.InvalidFileFormat(
                                    "Invalid ZIP/APK magic header bytes."
                                )
                            }
                            checkedMagicHeader = true
                        }

                        actualBytesCopied += read
                        if (actualBytesCopied > MAX_APK_SIZE_BYTES) {
                            stagedFile.delete()
                            return@withContext ApkValidationResult.Invalid.FileTooLarge(
                                maxMb = MAX_APK_SIZE_BYTES / BYTES_PER_MB,
                                actualMb = actualBytesCopied / BYTES_PER_MB
                            )
                        }

                        digest.update(buffer, 0, read)
                        output.write(buffer, 0, read)
                    }
                    output.flush()
                }
            }

            if (actualBytesCopied == 0L) {
                stagedFile.delete()
                return@withContext ApkValidationResult.Invalid.InvalidFileFormat(
                    "Empty APK file (0 bytes)."
                )
            }

            val sha256Hex = digest.digest().joinToString(separator = "") { "%02x".format(it) }

            val archiveCheck = inspectZipStructure(stagedFile)
            if (archiveCheck != null) {
                stagedFile.delete()
                return@withContext archiveCheck
            }

            val packageInfo = getArchivePackageInfo(stagedFile.absolutePath)
                ?: run {
                    stagedFile.delete()
                    return@withContext ApkValidationResult.Invalid.ParseFailure(
                        "PackageManager.getPackageArchiveInfo returned null."
                    )
                }

            val appInfo = packageInfo.applicationInfo
            appInfo?.sourceDir = stagedFile.absolutePath
            appInfo?.publicSourceDir = stagedFile.absolutePath

            val appLabel = appInfo?.loadLabel(context.packageManager)?.toString()
                ?.takeIf { it.isNotBlank() }
                ?: packageInfo.packageName

            val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                packageInfo.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                packageInfo.versionCode.toLong()
            }

            val permissions = packageInfo.requestedPermissions?.toList().orEmpty().sorted()

            ApkValidationResult.Valid(
                ApkMetadata(
                    displayName = sanitizedDisplayName,
                    appLabel = appLabel,
                    packageName = packageInfo.packageName,
                    versionName = packageInfo.versionName ?: "Unknown",
                    versionCode = versionCode,
                    minSdk = appInfo?.minSdkVersion,
                    targetSdk = appInfo?.targetSdkVersion,
                    fileSizeBytes = actualBytesCopied,
                    sha256Hex = sha256Hex,
                    requestedPermissions = permissions,
                    stagedFilePath = stagedFile.absolutePath
                )
            )
        } catch (e: SecurityException) {
            stagedFile.delete()
            ApkValidationResult.Invalid.ReadFailure("SecurityException reading URI: ${e.message}")
        } catch (e: Exception) {
            stagedFile.delete()
            ApkValidationResult.Invalid.ReadFailure("Unexpected error while staging APK: ${e.message}")
        }
    }

    private fun inspectZipStructure(apkFile: File): ApkValidationResult.Invalid? {
        return try {
            ZipFile(apkFile).use { zip ->
                var hasManifest = false
                var entryCount = 0
                val entries = zip.entries()
                while (entries.hasMoreElements()) {
                    val entry = entries.nextElement()
                    entryCount++
                    if (entryCount > MAX_ZIP_ENTRIES) {
                        return ApkValidationResult.Invalid.CorruptOrUnsafeArchive(
                            "Archive exceeds maximum allowed entry count ($MAX_ZIP_ENTRIES)."
                        )
                    }
                    if (!isSafeZipEntryName(entry.name)) {
                        return ApkValidationResult.Invalid.CorruptOrUnsafeArchive(
                            "Unsafe ZIP entry path detected: ${entry.name}"
                        )
                    }
                    if (entry.name == "AndroidManifest.xml") {
                        hasManifest = true
                    }
                }
                if (!hasManifest) {
                    return ApkValidationResult.Invalid.MissingManifest(
                        "AndroidManifest.xml not found in APK root."
                    )
                }
                null
            }
        } catch (e: Exception) {
            ApkValidationResult.Invalid.CorruptOrUnsafeArchive(
                "Failed to read ZIP archive structure: ${e.message}"
            )
        }
    }

    private fun getArchivePackageInfo(apkPath: String): PackageInfo? {
        val flags = PackageManager.GET_PERMISSIONS
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageArchiveInfo(
                apkPath,
                PackageManager.PackageInfoFlags.of(flags.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageArchiveInfo(apkPath, flags)
        }
    }

    private fun queryFileInfo(uri: Uri): Pair<String, Long> {
        var name = "unknown.apk"
        var size = -1L
        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIdx >= 0 && !cursor.isNull(nameIdx)) {
                    name = cursor.getString(nameIdx)
                }
                if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                    size = cursor.getLong(sizeIdx)
                }
            }
        }
        return name to size
    }

    fun deleteStagedFile(path: String) {
        val stagingDir = getStagingDir(context)
        val target = File(path)
        if (isInsideDirectory(target, stagingDir) && target.exists()) {
            target.delete()
        }
    }

    companion object {
        private const val STAGING_FOLDER_NAME = "staged_apks"
        private const val COPY_BUFFER_SIZE = 64 * 1024
        private const val BYTES_PER_MB = 1024L * 1024L
        const val MAX_APK_SIZE_BYTES = 2L * 1024L * 1024L * 1024L // 2 GB
        const val MAX_ZIP_ENTRIES = 50_000
        private const val STORAGE_SAFETY_MULTIPLIER = 2.2

        fun getStagingDir(context: Context): File {
            return File(context.cacheDir, STAGING_FOLDER_NAME).apply {
                if (!exists()) mkdirs()
            }
        }

        fun cleanupStagedDirectory(context: Context) {
            val dir = File(context.cacheDir, STAGING_FOLDER_NAME)
            if (dir.exists() && dir.isDirectory) {
                dir.listFiles()?.forEach { file ->
                    runCatching { file.delete() }
                }
            }
        }

        fun getAvailableBytes(dir: File): Long {
            return runCatching {
                StatFs(dir.absolutePath).availableBytes
            }.getOrDefault(0L)
        }

        internal fun sanitizeDisplayName(rawName: String): String {
            return rawName
                .substringAfterLast('/')
                .substringAfterLast('\\')
                .replace("..", "")
                .trim()
                .ifBlank { "unknown.apk" }
        }

        internal fun isAllowedFileName(fileName: String): Boolean {
            return fileName.lowercase().endsWith(".apk")
        }

        internal fun hasZipMagicHeader(bytes: ByteArray): Boolean {
            return bytes.size >= 4 &&
                bytes[0] == 0x50.toByte() && // 'P'
                bytes[1] == 0x4B.toByte() && // 'K'
                bytes[2] == 0x03.toByte() &&
                bytes[3] == 0x04.toByte()
        }

        internal fun isSafeZipEntryName(entryName: String): Boolean {
            if (entryName.isBlank()) return false
            if (entryName.startsWith("/") || entryName.startsWith("\\")) return false
            val normalized = entryName.replace('\\', '/')
            if (normalized.split('/').any { it == ".." }) return false
            return true
        }

        internal fun isInsideDirectory(file: File, directory: File): Boolean {
            val dirCanonical = directory.canonicalPath
            val fileCanonical = file.canonicalPath
            return fileCanonical.startsWith(dirCanonical + File.separator)
        }
    }
}
