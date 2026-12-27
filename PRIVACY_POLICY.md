# Privacy Policy — APKGate

**Developer:** TakoYune  
**Package Name:** `com.takoyune.apkgate`  
**Effective Date:** December 27, 2026

## Overview
APKGate is an offline Android utility that lets you inspect and install local `.apk` files through Shizuku. We built APKGate to collect **no personal data** and make **no network connections**.

## Data Collection & Sharing
- **Personal data collected:** None.
- **Data shared with third parties:** None.
- **Analytics, tracking, or advertising SDKs:** None.
- **Internet access:** APKGate does not request the `INTERNET` permission and cannot send data off your device.

## Permissions Used
- **Shizuku (`moe.shizuku.manager.permission.API_V23`):** Used solely to bind the local Shizuku `UserService` after you tap **Install** on the confirmation dialog.
- **Package query (`moe.shizuku.privileged.api`):** Used solely to check whether the Shizuku Manager app is installed.
- **No storage permission:** APK files are chosen through Android's system file picker (Storage Access Framework).

## Local Temporary Files
When you select an APK, APKGate copies it temporarily into the app's private cache directory (`cacheDir/staged_apks/`) under a random UUID filename so it can validate the archive and compute a SHA-256 fingerprint. This copy is deleted automatically when you cancel, when installation finishes or fails, when the ViewModel is cleared, and whenever the app starts.

## Backups
Automatic Android cloud backups and device transfers are disabled (`android:allowBackup="false"`).

## Accounts & Deletion
APKGate does not offer user accounts, login, or cloud storage, so there is no remote account data to delete. Uninstalling APKGate removes all local app data immediately.

## Contact
Developer: **TakoYune**  
For privacy questions or reports, update this section with your public support email or repository issue URL before publishing.
