<div align="center">

<img src="docs/hashimon-logo.svg" width="88" height="88" alt="Hashimon logo" />

# Hashimon 橋門

**Sideload APKs without handing your phone to an ad-filled installer.**

An offline, zero-root Android APK installer powered by [Shizuku](https://shizuku.rikka.app/).<br/>
No internet permission. No storage permission. No silent installs.

<p>
  <a href="https://github.com/takoyune/Hashimon/releases/tag/v0.3.0"><img src="https://img.shields.io/badge/Download-v0.3.0%20Preview-0369A1?style=flat-square" alt="Download v0.3.0 Preview" /></a>
  <a href="https://github.com/takoyune/Hashimon/actions"><img src="https://github.com/takoyune/Hashimon/actions/workflows/ci.yml/badge.svg?style=flat-square" alt="Android CI" /></a>
  <img src="https://img.shields.io/badge/Android-8.0%E2%80%9316%20(API%2026--36)-1E293B?style=flat-square" alt="Android 8.0 to 16" />
  <img src="https://img.shields.io/badge/License-Apache%202.0-15803D?style=flat-square" alt="Apache 2.0 License" />
</p>

</div>

---

## The Problem

Installing an external `.apk` on Android shouldn't force you to choose between:
1. Sketchy third-party "APK Installer" apps asking for **all-files access, internet, and trackers**, or
2. Plugging your phone into a laptop just to run `adb install`.

## The Hashimon Idea

*Hashi* (**橋**, bridge) + *Mon* (**門**, gate) is a **verify-first bridge** between a local APK file and Android's package manager:

1. **Inspect before trusting** — See the real app name, package ID, version, SDK target, requested permissions, and a readable **SHA-256 fingerprint**.
2. **Prove it didn't change** — Hashimon copies your file into private cache under a random UUID and **re-checks its SHA-256** right before installing (anti-TOCTOU).
3. **Install through Shizuku** — Uses fixed `pm install-*` sessions over Shizuku with **no root** and **no internet**.

<p align="center">
  <img src="docs/screenshots/hashimon-home.png" width="280" alt="Hashimon running on Android 16 (HyperOS)" />
</p>

---

## How Hashimon Compares

| | Hashimon (橋門) | Typical APK Installers | PC `adb install` |
|---|---|---|---|
| Needs a computer each time | **No** (after Shizuku pairing) | No | Yes |
| Needs root | **No** | No | No |
| `INTERNET` permission | **None (100% offline)** | Usually yes (ads/telemetry) | N/A |
| Broad storage permission | **None (SAF picker)** | Often `MANAGE_EXTERNAL_STORAGE` | N/A |
| Pre-install SHA-256 check | **Yes (checked twice)** | Rare | Manual |
| Zip Slip & path traversal guard | **Yes** | Varies | No |
| Respects Play Protect | **Yes** | Varies | Yes |

---

## Who It's For

- **Everyday Android users** who want to install trusted standalone APKs cleanly without ads, clutter, or scary permissions.
- **Privacy-minded tinkerers** who already use Shizuku and want a transparent, auditable, open-source installer.
- **Android developers** looking for a clean Kotlin + Jetpack Compose + Shizuku reference architecture that actually works on **Android 16 / HyperOS**.

**Not for:** bypassing Google Play Protect, silent background installs, or installing `.apks` / `.xapk` bundles (yet — see Roadmap).

---

## Install & Use

### Option 1: Try the Preview APK
1. Install and start **[Shizuku](https://shizuku.rikka.app/)** (Wireless Debugging on Android 11+, or USB ADB).
2. Download `Hashimon-v0.3.0-debug.apk` from **[Releases](https://github.com/takoyune/Hashimon/releases/tag/v0.3.0)** and install it.
3. Open **Hashimon**, tap **Grant permission**, and approve Shizuku.
4. Pick a standalone `.apk`, check the details & SHA-256, and tap **Install**.

### Option 2: Build From Source
```bash
git clone https://github.com/takoyune/Hashimon.git
cd Hashimon
./gradlew testDebugUnitTest assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```
*(Windows: use `gradlew.bat`.)* See [SETUP.md](SETUP.md) for SDK 36 setup, Wireless Debugging pairing, and signed `.aab` release steps.

---

## Under the Hood

```mermaid
flowchart LR
    A["System File Picker (SAF)"] --> B["ApkValidator"]
    B -->|"UUID cache · Zip Slip · SHA-256"| C["Confirmation Sheet"]
    C -->|"Explicit Install tap"| D["ShizukuProcessInstaller"]
    D -->|"Re-verify SHA-256"| E["pm install-* via Shizuku"]
    E --> F["Result & Cache Cleanup"]
```

Why `IShizukuService.newProcess()` instead of `UserService`?  
Upstream Shizuku 13.x `UserService` currently crashes inside `LoadedApk.makeApplicationInner()` on **Android 16 / HyperOS**. Using fixed `pm install-create` / `install-write` / `install-commit` / `install-abandon` arguments through `newProcess()` avoids that crash, needs zero hidden-API bypasses, and streams APK bytes directly over stdin.

---

## Honest Limits

- **Play Protect is never bypassed.** On Android 14–16, APKs targeting older SDKs can still trigger a Play Protect warning — Hashimon warns you beforehand when `targetSdk < 33` and respects the OS decision.
- **Standalone `.apk` only** in `v0.3.0`.
- **Debug preview:** `v0.3.0` is a preview build while we finish localization and split-APK design.

---

## Roadmap

- [ ] Extract UI text into `res/values/strings.xml` for translations (`ja`, `id`, and more)
- [ ] Validated split APK bundle support (`.apks` / `.xapk`)
- [ ] Optional local-only install history (never leaves the device)
- [ ] F-Droid / IzzyOnDroid reproducible build metadata (`fastlane/metadata/`)
- [ ] Re-evaluate `UserService` once upstream Shizuku fixes Android 16

---

## Docs

[SETUP.md](SETUP.md) · [ARCHITECTURE.md](ARCHITECTURE.md) · [CONTRIBUTING.md](CONTRIBUTING.md) · [SECURITY.md](SECURITY.md) · [PRIVACY_POLICY.md](PRIVACY_POLICY.md) · [DATA_SAFETY.md](DATA_SAFETY.md) · [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md) · [CHANGELOG.md](CHANGELOG.md)

---

<div align="center">
  <sub>Licensed under <a href="LICENSE">Apache 2.0</a> · Built by <strong>TakoYune</strong> for the Android &amp; <a href="https://github.com/RikkaApps/Shizuku">Shizuku</a> community.</sub>
</div>
