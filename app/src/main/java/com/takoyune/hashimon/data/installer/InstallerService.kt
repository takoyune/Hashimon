package com.takoyune.hashimon.data.installer

import android.os.ParcelFileDescriptor
import java.io.InputStream
import kotlin.system.exitProcess

/**
 * Runs inside the Shizuku privileged process (shell UID 2000 or root UID 0).
 *
 * Security invariants:
 * - Only accepts a read-only [ParcelFileDescriptor] and expected byte size.
 * - Never accepts file paths or arbitrary command text from the caller.
 * - Uses fixed `pm install-create` / `install-write` / `install-commit` arguments.
 * - Always abandons the PackageInstaller session on any failure before commit completes.
 */
class InstallerService : IInstallerService.Stub() {

    override fun destroy() {
        exitProcess(0)
    }

    override fun install(apk: ParcelFileDescriptor, size: Long): String {
        if (size <= 0L) {
            return "ERROR: Invalid APK size ($size)."
        }

        var sessionId: String? = null
        var committed = false

        return try {
            ParcelFileDescriptor.AutoCloseInputStream(apk).use { input ->
                val created = runPm("install-create", "-r", "--user", "current", "-S", "$size")
                val id = SESSION_ID_REGEX.find(created)?.groupValues?.get(1) ?: return created
                sessionId = id

                val written = runPm("install-write", "-S", "$size", id, "base.apk", "-", input = input)
                if (!written.startsWith("Success")) {
                    return written
                }

                val result = runPm("install-commit", id)
                committed = result.startsWith("Success")
                if (committed) RESULT_OK else result
            }
        } catch (e: Exception) {
            "ERROR: ${e.message ?: e::class.java.simpleName}"
        } finally {
            if (!committed) {
                sessionId?.let { id ->
                    runCatching { runPm("install-abandon", id) }
                }
            }
        }
    }

    private fun runPm(vararg args: String, input: InputStream? = null): String {
        val process = ProcessBuilder(listOf("pm") + args)
            .redirectErrorStream(true)
            .start()
        try {
            process.outputStream.use { out ->
                input?.copyTo(out)
            }
            val output = process.inputStream.bufferedReader().readText().trim()
            process.waitFor()
            return output
        } finally {
            process.destroy()
        }
    }

    companion object {
        const val RESULT_OK = "OK"
        private val SESSION_ID_REGEX = Regex("\\[(\\d+)]")
    }
}
