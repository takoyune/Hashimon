package com.takoyune.hashimon.data.installer;

import android.os.ParcelFileDescriptor;

/**
 * Minimal IPC contract between Hashimon (app UID) and InstallerService (Shizuku shell UID).
 * Only accepts a read-only ParcelFileDescriptor and its expected byte length -- never file paths
 * or arbitrary shell commands.
 */
interface IInstallerService {
    void destroy() = 16777114;
    String install(in ParcelFileDescriptor apk, long size) = 1;
}
