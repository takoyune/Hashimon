# Hashimon (橋門)

> **A quiet bridge for inspecting and installing local APKs via Shizuku — zero root, zero internet, zero guesswork.**

![Platform](https://img.shields.io/badge/Android-8.0%20to%2016%20(API%2026--36)-0369A1?style=flat-square)
![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-38BDF8?style=flat-square)
![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-0284C7?style=flat-square)
![License](https://img.shields.io/badge/License-Apache%202.0-15803D?style=flat-square)
![Permissions](https://img.shields.io/badge/INTERNET-None-0F172A?style=flat-square)

**Package:** `com.takoyune.hashimon` · **Maintainer:** TakoYune · **Current Version:** `v0.3.0`

**Hashimon** (*hashi* 橋 = bridge, *mon* 門 = gate) is an open-source, security-first Android app built with Kotlin and Jetpack Compose. It pairs with **[Shizuku](https://shizuku.rikka.app/)** to inspect and install standalone `.apk` files cleanly without root access — and without asking for storage or network permissions.

---

## Why Hashimon?

- **100% offline:** Does not request `INTERNET`. Nothing leaves your device.
- **No storage permissions:** Uses Android's Storage Access Framework (`ACTION_OPEN_DOCUMENT`).
- **Validated before you ever see "Install":** Checks URI scheme, `.apk` extension, size cap, free space, ZIP magic header (`PK\x03\x04`), Zip Slip safety, `AndroidManifest.xml`, and SHA-256 hash.
- **Anti-TOCTOU staging:** Copies every picked APK into private cache under a random UUID and **re-verifies SHA-256** immediately before opening the install session.
- **Explicit user consent:** Displays app label, package name, version, SDK levels, grouped monospace SHA-256 fingerprint, expandable requested permissions, and an older-`targetSdk` Play Protect heads-up.
- **Android 16 / HyperOS compatible:** Uses `IShizukuService.newProcess()` with fixed `pm install-create` / `install-write` / `install-commit` / `install-abandon` arguments — avoiding the upstream Shizuku 13.x `UserService` crash in `LoadedApk.makeApplicationInner()`.

---

## How It Works

```mermaid
flowchart LR
    A["Pick .apk (SAF)"] --> B["ApkValidator (UUID cache + Zip Slip + SHA-256)"]
    B --> C["ApkConfirmDialog (Explicit User Consent)"]
    C -->|Install| D["ShizukuProcessInstaller (Re-check SHA-256)"]
    D --> E["IShizukuService.newProcess (pm install-*)"]
    E --> F["InstallResultMapper (Plain-language result)"]
    F --> G["Cleanup Staged APK"]
```

---

## Quick Start

1. Install **Shizuku** from [shizuku.rikka.app](https://shizuku.rikka.app/) and start it via Wireless Debugging (Android 11+) or USB ADB.
2. Build and install **Hashimon** (or grab a debug artifact from GitHub Actions once published):
   ```bash
   ./gradlew testDebugUnitTest assembleDebug
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```
3. Open **Hashimon**, tap **Grant permission**, and approve the Shizuku dialog.
4. Tap **Select APK file**, review the package details and SHA-256 fingerprint, and confirm **Install**.

Full setup, Android 16 SDK instructions, and signed `.aab` release steps live in [SETUP.md](SETUP.md).

---

## Honest Limits & Security Non-Goals

- **Play Protect is respected, never bypassed.** Shell installs on Android 14–16 can still trigger Play Protect warnings (especially for apps targeting older SDKs). Hashimon informs you before install and never suppresses OS security checks.
- **Standalone `.apk` only** in `v0.3.0` (split bundles like `.apks` / `.xapk` are on the roadmap).
- **No hidden-API bypasses or root exploits.**

See [SECURITY.md](SECURITY.md) for our vulnerability reporting guide and invariants.

---

## Roadmap

- [ ] Extract all Compose strings into `res/values/strings.xml` for community translations (`ja`, `id`, etc.)
- [ ] Validated support for split APK bundles (`.apks` / `.xapk`)
- [ ] Optional local-only install history (no network, cleared with app data)
- [ ] F-Droid / IzzyOnDroid reproducible build metadata (`fastlane/metadata/`)
- [ ] Re-evaluate `UserService` backend once upstream Shizuku fixes Android 16 `LoadedApk.makeApplicationInner()`

---

## Documentation

- [SETUP.md](SETUP.md) — SDK 36 setup, build/release `.aab` guide, and Wireless Debugging pairing
- [ARCHITECTURE.md](ARCHITECTURE.md) — module layout and design decisions
- [CONTRIBUTING.md](CONTRIBUTING.md) — how to report bugs, open PRs, and pick first issues
- [SECURITY.md](SECURITY.md) — security guarantees and vulnerability disclosure
- [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md) — community standards
- [PRIVACY_POLICY.md](PRIVACY_POLICY.md) & [DATA_SAFETY.md](DATA_SAFETY.md) — offline-only privacy disclosures
- [CHANGELOG.md](CHANGELOG.md) — release history

---

## License

Licensed under the [Apache License 2.0](LICENSE) · Copyright 2026 **TakoYune**.

Built for the Android & [Shizuku](https://github.com/RikkaApps/Shizuku) community.
