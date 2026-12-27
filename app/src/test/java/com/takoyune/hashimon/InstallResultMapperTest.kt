package com.takoyune.hashimon

import com.takoyune.hashimon.data.apk.ApkMetadata
import com.takoyune.hashimon.data.installer.FailureReason
import com.takoyune.hashimon.data.installer.InstallResult
import com.takoyune.hashimon.data.installer.InstallResultMapper
import com.takoyune.hashimon.data.installer.InstallerService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InstallResultMapperTest {

    private val sampleMetadata = ApkMetadata(
        displayName = "sample.apk",
        appLabel = "Sample App",
        packageName = "com.example.sample",
        versionName = "1.0.0",
        versionCode = 1L,
        minSdk = 26,
        targetSdk = 35,
        fileSizeBytes = 1024L,
        sha256Hex = "0".repeat(64),
        requestedPermissions = emptyList(),
        stagedFilePath = "/tmp/sample.apk"
    )

    @Test
    fun `OK maps to Success`() {
        val result = InstallResultMapper.map(InstallerService.RESULT_OK, sampleMetadata)
        assertTrue(result is InstallResult.Success)
        val success = result as InstallResult.Success
        assertEquals("com.example.sample", success.packageName)
        assertEquals("Sample App", success.appLabel)
    }

    @Test
    fun `UPDATE_INCOMPATIBLE maps to PACKAGE_CONFLICT`() {
        val result = InstallResultMapper.map(
            "Failure [INSTALL_FAILED_UPDATE_INCOMPATIBLE: signatures do not match]",
            sampleMetadata
        )
        assertTrue(result is InstallResult.Failure)
        assertEquals(FailureReason.PACKAGE_CONFLICT, (result as InstallResult.Failure).reason)
    }

    @Test
    fun `VERSION_DOWNGRADE maps to VERSION_DOWNGRADE`() {
        val result = InstallResultMapper.map(
            "Failure [INSTALL_FAILED_VERSION_DOWNGRADE]",
            sampleMetadata
        )
        assertEquals(FailureReason.VERSION_DOWNGRADE, (result as InstallResult.Failure).reason)
    }

    @Test
    fun `INSUFFICIENT_STORAGE maps to INSUFFICIENT_STORAGE`() {
        val result = InstallResultMapper.map(
            "Failure [INSTALL_FAILED_INSUFFICIENT_STORAGE]",
            sampleMetadata
        )
        assertEquals(FailureReason.INSUFFICIENT_STORAGE, (result as InstallResult.Failure).reason)
    }

    @Test
    fun `MISSING_SPLIT maps to MISSING_SPLIT`() {
        val result = InstallResultMapper.map(
            "Failure [INSTALL_FAILED_MISSING_SPLIT]",
            sampleMetadata
        )
        assertEquals(FailureReason.MISSING_SPLIT, (result as InstallResult.Failure).reason)
    }
}
