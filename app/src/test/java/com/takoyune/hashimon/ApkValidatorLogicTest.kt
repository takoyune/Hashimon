package com.takoyune.hashimon

import com.takoyune.hashimon.data.apk.ApkValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ApkValidatorLogicTest {

    @Test
    fun `sanitizeDisplayName strips path traversal segments`() {
        assertEquals("evil.apk", ApkValidator.sanitizeDisplayName("../../etc/evil.apk"))
        assertEquals("app.apk", ApkValidator.sanitizeDisplayName("C:\\Users\\test\\app.apk"))
        assertEquals("unknown.apk", ApkValidator.sanitizeDisplayName("   "))
    }

    @Test
    fun `isAllowedFileName accepts only apk extension`() {
        assertTrue(ApkValidator.isAllowedFileName("my_app_v1.apk"))
        assertTrue(ApkValidator.isAllowedFileName("MY_APP.APK"))
        assertFalse(ApkValidator.isAllowedFileName("payload.apk.zip"))
        assertFalse(ApkValidator.isAllowedFileName("script.sh"))
    }

    @Test
    fun `hasZipMagicHeader validates PK0304 signature`() {
        val validHeader = byteArrayOf(0x50, 0x4B, 0x03, 0x04, 0x14, 0x00)
        val invalidHeader = byteArrayOf(0x7F, 0x45, 0x4C, 0x46) // ELF binary
        assertTrue(ApkValidator.hasZipMagicHeader(validHeader))
        assertFalse(ApkValidator.hasZipMagicHeader(invalidHeader))
        assertFalse(ApkValidator.hasZipMagicHeader(byteArrayOf(0x50, 0x4B)))
    }

    @Test
    fun `isSafeZipEntryName blocks Zip Slip and absolute paths`() {
        assertTrue(ApkValidator.isSafeZipEntryName("AndroidManifest.xml"))
        assertTrue(ApkValidator.isSafeZipEntryName("lib/arm64-v8a/libnative.so"))
        assertFalse(ApkValidator.isSafeZipEntryName("../AndroidManifest.xml"))
        assertFalse(ApkValidator.isSafeZipEntryName("assets/../../evil.so"))
        assertFalse(ApkValidator.isSafeZipEntryName("/etc/passwd"))
        assertFalse(ApkValidator.isSafeZipEntryName("\\windows\\system32"))
    }
}
