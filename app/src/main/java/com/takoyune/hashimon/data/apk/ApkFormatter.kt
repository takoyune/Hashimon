package com.takoyune.hashimon.data.apk

import java.util.Locale

/**
 * Pure formatting helpers for presenting APK security metadata clearly.
 */
object ApkFormatter {

    /**
     * Formats a hex SHA-256 string into readable 4-character blocks separated by spaces,
     * with a line break halfway through when it is a standard 64-character digest.
     */
    fun formatSha256Grouped(hex: String): String {
        val clean = hex.trim().lowercase(Locale.US)
        if (clean.isEmpty()) return "Unavailable"
        val groups = clean.chunked(4)
        return if (groups.size > 8) {
            groups.take(8).joinToString(" ") + "\n" + groups.drop(8).joinToString(" ")
        } else {
            groups.joinToString(" ")
        }
    }

    fun formatBytes(bytes: Long): String {
        if (bytes < 0L) return "Unknown"
        val kb = 1024.0
        val mb = kb * 1024.0
        val gb = mb * 1024.0
        return when {
            bytes >= gb -> String.format(Locale.US, "%.2f GB", bytes / gb)
            bytes >= mb -> String.format(Locale.US, "%.2f MB", bytes / mb)
            bytes >= kb -> String.format(Locale.US, "%.1f KB", bytes / kb)
            else -> "$bytes B"
        }
    }
}
