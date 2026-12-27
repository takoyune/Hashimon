# Hashimon (橋門) Setup Guide

**Developer:** TakoYune  
**Package Name:** `com.takoyune.hashimon`

## 1. Required Tools & Versions

| Component | Version / Requirement |
|---|---|
| Android Studio | Ladybug / Narwhal or newer with Android 16 SDK support |
| JDK | 17 (Android Studio's bundled JBR works) |
| Android SDK | `compileSdk = 36`, `targetSdk = 36` (Android 16), `minSdk = 26` |
| Gradle Wrapper | 8.13 (included in `gradle/wrapper/`) |
| Android Gradle Plugin | 8.7.3 |
| Kotlin / Compose Compiler | 2.0.21 |
| Compose BOM | 2024.12.01 (Material 3) |
| Shizuku API & Provider | `dev.rikka.shizuku:api:13.1.5` & `provider:13.1.5` |
| Test Device App | Shizuku 13.x (`moe.shizuku.privileged.api`) from [shizuku.rikka.app](https://shizuku.rikka.app/) |

> **Local environment note:** This project targets **API 36 (Android 16)** for Google Play readiness. If your machine currently only has Android 34 installed, open **Android Studio → Tools → SDK Manager** and install **Android 16 (API 36)** and **Build-Tools 36** before running Gradle builds locally.

---

## 2. Build From Scratch

1. Open **Android Studio** → **Open** → the cloned repository folder (`Hashimon`).
2. Confirm **Gradle JDK** is set to **17** in **Settings → Build, Execution, Deployment → Build Tools → Gradle**.
3. Wait for **Gradle Sync** to finish.
4. Run unit tests:
   - Windows: `gradlew.bat testDebugUnitTest`
   - macOS / Linux: `./gradlew testDebugUnitTest`
5. Build a debug APK:
   - Windows: `gradlew.bat assembleDebug`
   - macOS / Linux: `./gradlew assembleDebug`
   - Output: `app/build/outputs/apk/debug/app-debug.apk`

---

## 3. Release Build & Signed App Bundle (`.aab`)

Release builds are configured with `isDebuggable = false`, `isMinifyEnabled = true`, `isShrinkResources = true`, log stripping in `proguard-rules.pro`, and `jniLibs.useLegacyPackaging = false` (16 KB page-size alignment).

1. Generate an upload keystore **outside** this repository and back it up securely. Never commit `.jks` / `.keystore` files or passwords (already ignored by `.gitignore`).
2. Increment `versionCode` and update `versionName` in `app/build.gradle.kts` for every release.
3. In Android Studio, select **Build → Generate Signed App Bundle / APK → Android App Bundle**, enroll in **Play App Signing**, and sign with your upload key.
4. Verify no bundled native `.so` libraries violate 16 KB page-size alignment using Android Studio's **APK/AAB Analyzer** whenever adding a new dependency.

---

## 4. Enabling Wireless Debugging & Linking Shizuku (Android 11+)

1. Install **Shizuku** from [shizuku.rikka.app](https://shizuku.rikka.app/) or Google Play.
2. Enable **Developer options**: **Settings → About phone → Build number** (tap 7 times).
3. Connect to Wi-Fi and enable **Settings → System → Developer options → Wireless debugging**.
4. Open **Shizuku → Pairing**, then select **Pair device with pairing code** in Wireless debugging.
5. Enter the 6-digit code in the Shizuku notification, return to Shizuku, and tap **Start**.
6. Launch **Hashimon (橋門)** and tap **Grant permission**.

### Android 8.0–10 Devices
Run `adb tcpip 5555` once over USB, then run the start command shown inside Shizuku.

### Device Notes
- After a reboot, non-root Shizuku must usually be restarted.
- Some OEM ROMs (e.g., Xiaomi MIUI/HyperOS) also require **USB debugging (Security settings)** in Developer options.

---

## 5. Known Limitations & Policy Notes

- **Google Play Policy:** Third-party APK installer apps using Shizuku/`pm install` face strict Play Store review rules (see [DATA_SAFETY.md](DATA_SAFETY.md)).
- **Android Developer Verification:** Newer Android policies restrict sideloading unverified apps in participating regions/stores. Never attempt to bypass OS verification or Play Protect warnings.
- **Split APKs:** `.apks` / `.xapk` bundles are not supported; only standalone `.apk` files are accepted.
- **Single Consent Step:** Shell-UID installs show no second system prompt. `ApkConfirmDialog` is the sole user consent checkpoint and must never be removed.
- **Security Hygiene:** Disable Wireless Debugging when not actively installing apps.
