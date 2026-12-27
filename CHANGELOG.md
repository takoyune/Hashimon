# Changelog

All notable changes to **Hashimon (橋門)** (`com.takoyune.hashimon`, DEV: **TakoYune**) will be documented in this file.

## [0.3.1] - 2026-12-27

### Added
- Added `docs/hashimon-logo.svg` and real Android 16 screenshot (`docs/screenshots/hashimon-home.png`) to the repository README.
- Open-source GitHub preparation: `LICENSE` (Apache 2.0, Copyright 2026 TakoYune), `CONTRIBUTING.md`, `CODE_OF_CONDUCT.md`, `SECURITY.md`.
- GitHub Actions workflow (`.github/workflows/ci.yml`) running JDK 17 `testDebugUnitTest`, `lintDebug`, and `assembleDebug` with artifact upload.
- Structured GitHub issue templates (`.github/ISSUE_TEMPLATE/bug_report.yml`, `feature_request.yml`) and `.github/pull_request_template.md`.

### Changed
- Upgraded `README.md` with clear product positioning (Problem → Idea → Comparison → Who It's For/Not For), centered SVG logo, live download/CI badges, real Android 16 screenshot, and clean developer docs.
- Removed personal local path from `SETUP.md`.

## [0.3.0] - 2026-12-27

### Added
- Custom geometric **Hashimon (橋門)** adaptive launcher icon (`ic_launcher_background`, `ic_launcher_foreground`, `ic_launcher_monochrome` for Android 13+ themed icons) and in-app vector mark (`ic_hashimon_mark.xml`).
- Informational older-`targetSdk` notice inside `ApkConfirmDialog` (`targetSdk < 33`) explaining that Google Play Protect may ask for confirmation (zero bypass).

### Changed
- Renamed app, project, and permanent Android package ID from `APKGate` (`com.takoyune.apkgate`) to **`Hashimon` (`com.takoyune.hashimon`)** (`versionCode = 2`, `versionName = "0.3.0"`).
- Polished `HomeScreen` with the Hashimon mark + muted `橋門` subtitle, a dedicated **Install a package** card wrapping the primary CTA, and a clean versioned footer (`Hashimon (橋門) · Built by TakoYune · v0.3.0`).

## [0.2.1] - 2026-12-27

### Fixed
- Fixed Android 16 (HyperOS) `UserService` bind timeout caused by upstream Shizuku 13.x `ServiceStarter` crashing inside `LoadedApk.makeApplicationInner()`. Added `ShizukuProcessInstaller` using `IShizukuService.newProcess()` with fixed `pm install-create/write/commit/abandon` commands and stdin APK streaming (no `LoadedApk` or hidden-API bypass required).
- Replaced deprecated `Icons.Rounded.OpenInNew` with `Icons.AutoMirrored.Rounded.OpenInNew` in `ShizukuStatusCard.kt`.
- Cleaned mangled em-dash comment in `IInstallerService.aidl` and added stable `.tag("apkgate_installer")` in `ShizukuUserServiceInstaller.kt`.

## [0.2.0] - 2026-12-27

### Added
- Initialized Git repository on `main`.
- Added [ApkFormatter.kt](app/src/main/java/com/takoyune/apkgate/data/apk/ApkFormatter.kt) with 4-character grouped SHA-256 checksum formatting and consistent byte-size formatting.
- Added [ApkFormatterAndStateTest.kt](app/src/test/java/com/takoyune/apkgate/ApkFormatterAndStateTest.kt) covering SHA-256 grouping, byte formatting, `ShizukuState.Ready.modeLabel`, and `MainUiState.canPickApk`.
- Added [PRIVACY_POLICY.md](PRIVACY_POLICY.md) and [DATA_SAFETY.md](DATA_SAFETY.md) signed by **TakoYune**.

### Changed
- Migrated permanent package name and `applicationId` from `com.apkgate.app` to **`com.takoyune.apkgate`**.
- Upgraded `compileSdk` and `targetSdk` to **36 (Android 16)** for Google Play readiness.
- Hardened release builds (`isDebuggable = false`, `isMinifyEnabled = true`, `isShrinkResources = true`, `Log.v/d/i` stripping in `proguard-rules.pro`, and `jniLibs.useLegacyPackaging = false` for 16 KB page-size alignment).
- Redesigned UI with `unslop` + `ui-ux-pro-max` direction: calm graphite-slate palette, security-blue accent (`#0369A1`), emerald status dot only for verified/ready states, `dynamicColor` removed, 1dp hairline borders, 4dp spacing rhythm, grouped monospace SHA-256 fingerprint, accessibility semantics, and `APKGate · Built by TakoYune` footer.
- Added `SavedStateHandle` persistence in `MainViewModel` for rotation and process-death resilience (preserves feedback and cleanly reports interrupted APK sessions).
- Updated [SETUP.md](SETUP.md) with API 36 requirements, signed `.aab` / Play App Signing steps, and 16 KB alignment verification.

## [0.1.0] - 2026-12-27

### Added
- Initial **APKGate** Android starter project combining Gradle 8.13 wrapper & Shizuku `UserService` IPC (`SafeApkInstaller.zip`) with `ApkValidator`, reactive `ShizukuManager`, Material 3 UI, and unit tests (`ShizuInstaller-Starter.zip`).
- Added `SETUP.md`, `ARCHITECTURE.md`, `README.md`, and `CHANGELOG.md`.
