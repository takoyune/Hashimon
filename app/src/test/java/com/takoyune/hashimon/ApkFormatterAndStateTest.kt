package com.takoyune.hashimon

import com.takoyune.hashimon.data.apk.ApkFormatter
import com.takoyune.hashimon.data.shizuku.ShizukuState
import com.takoyune.hashimon.ui.InstallPhase
import com.takoyune.hashimon.ui.MainUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ApkFormatterAndStateTest {

    @Test
    fun `formatSha256Grouped splits 64-char digest into two lines of 8 blocks`() {
        val digest = "0123456789abcdef".repeat(4)
        val expected = "0123 4567 89ab cdef 0123 4567 89ab cdef\n" +
            "0123 4567 89ab cdef 0123 4567 89ab cdef"
        assertEquals(expected, ApkFormatter.formatSha256Grouped(digest))
    }

    @Test
    fun `formatSha256Grouped handles blank digest`() {
        assertEquals("Unavailable", ApkFormatter.formatSha256Grouped("   "))
    }

    @Test
    fun `formatBytes formats bytes, KB, MB, and GB consistently`() {
        assertEquals("Unknown", ApkFormatter.formatBytes(-1L))
        assertEquals("512 B", ApkFormatter.formatBytes(512L))
        assertEquals("1.5 KB", ApkFormatter.formatBytes(1536L))
        assertEquals("2.00 MB", ApkFormatter.formatBytes(2L * 1024L * 1024L))
        assertEquals("1.00 GB", ApkFormatter.formatBytes(1024L * 1024L * 1024L))
    }

    @Test
    fun `ShizukuState modeLabel identifies shell and root UIDs`() {
        assertEquals("Wireless ADB / Shell (UID 2000)", ShizukuState.Ready(2000, 13).modeLabel)
        assertEquals("Root (UID 0)", ShizukuState.Ready(0, 13).modeLabel)
        assertEquals("UID 12345", ShizukuState.Ready(12345, 13).modeLabel)
    }

    @Test
    fun `MainUiState canPickApk is true only when Shizuku ready and phase idle`() {
        assertFalse(MainUiState(ShizukuState.ServiceNotRunning, InstallPhase.Idle).canPickApk)
        assertFalse(MainUiState(ShizukuState.Ready(2000, 13), InstallPhase.ValidatingApk).canPickApk)
        assertTrue(MainUiState(ShizukuState.Ready(2000, 13), InstallPhase.Idle).canPickApk)
    }
}
