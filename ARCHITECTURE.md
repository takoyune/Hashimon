# Hashimon (橋門) Architecture

## 1. End-to-End Workflow

```
User selects .apk (SAF ACTION_OPEN_DOCUMENT)
        │
        ▼
  ApkValidator  (IO dispatcher)
  • Enforces content:// scheme & .apk extension
  • Copies to private cache under a random UUID name (no path traversal)
  • Checks size cap (2 GB) & free storage (StatFs 2.2x safety factor)
  • Verifies ZIP magic header (PK\x03\x04), entry cap, Zip Slip safety, AndroidManifest.xml
  • Computes SHA-256 fingerprint & parses PackageManager.getPackageArchiveInfo()
        │
        ▼
  ApkConfirmDialog  (explicit user consent required)
  • Displays app label, package name, version, size, min/target SDK,
    SHA-256 hash, and expandable requested permissions
  • Cancel immediately deletes the staged APK
        │
        ▼  (only when user taps "Install")
  ShizukuUserServiceInstaller  (IO dispatcher)
  • Re-checks Shizuku binder & permission
  • Re-verifies staged file containment & SHA-256 (anti-TOCTOU)
  • Checks /data free space
  • Binds InstallerService via Shizuku.bindUserService()
  • Passes a read-only ParcelFileDescriptor (never file paths or commands)
        │
        ▼
  InstallerService  (Shizuku privileged shell UID process)
  • Fixed commands only: pm install-create → install-write → install-commit
  • On any failure before commit: pm install-abandon
        │
        ▼
  InstallResultMapper → MainViewModel → HomeScreen
  • Maps raw pm output into plain-language feedback + optional technical detail
  • Always deletes staged APK in finally block & on app startup / ViewModel clear
```

---

## 2. Key Design Decisions

### Why `UserService` + `ParcelFileDescriptor` instead of `HiddenApiBypass`?
Hashimon (橋門) combines the strongest parts of both starter architectures:
- Uses `Shizuku.bindUserService()` with a minimal AIDL contract (`IInstallerService.aidl`) instead of reflective `IPackageInstaller` wrapping.
- Eliminates the need for `org.lsposed.hiddenapibypass` and private Android API reflection.
- Prevents command/path injection completely by sending only a read-only `ParcelFileDescriptor` and byte size across the IPC boundary.
- Retains strict input validation, SHA-256 anti-TOCTOU verification, `ApkInstallerGateway` abstraction, and a modern Material 3 UI.

### Zero Unnecessary Permissions
- **No `INTERNET` permission** — Hashimon (橋門) works 100% offline.
- **No `READ_EXTERNAL_STORAGE` / `MANAGE_EXTERNAL_STORAGE`** — uses Android's Storage Access Framework (`OpenDocument`).
- Only declares `moe.shizuku.manager.permission.API_V23` and a targeted `<queries>` entry for `moe.shizuku.privileged.api`.

---

## 3. Folder & File Overview

```
Hashimon (橋門)/
├── build.gradle.kts                  # Root Gradle plugins
├── settings.gradle.kts               # Project name ("Hashimon (橋門)") & repositories
├── gradle.properties                 # JVM & AndroidX settings
├── gradlew / gradlew.bat             # Gradle wrapper executables
├── gradle/
│   ├── libs.versions.toml            # Centralized dependency version catalog
│   └── wrapper/                      # Gradle 8.13 wrapper JAR & properties
├── SETUP.md                          # Prerequisites, build steps, Wireless Debugging guide
├── ARCHITECTURE.md                   # This document
├── README.md                         # Quick overview
├── CHANGELOG.md                      # Project change history
└── app/
    ├── build.gradle.kts              # App module config (SDK 26–36, Compose, AIDL, 16KB packaging)
    ├── proguard-rules.pro            # R8 keep rules & release log stripping
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml   # Activity, ShizukuProvider, minimal permissions
        │   ├── aidl/com/takoyune/hashimon/data/installer/
        │   │   └── IInstallerService.aidl        # Privileged IPC contract
        │   ├── res/
        │   │   ├── values/           # strings.xml ("Hashimon (橋門)"), themes.xml
        │   │   └── xml/              # backup_rules.xml, data_extraction_rules.xml
        │   └── java/com/takoyune/hashimon/
        │       ├── HashimonApp.kt     # Startup cleanup of stale staged APKs
        │       ├── MainActivity.kt   # Edge-to-edge host & SAF document picker
        │       ├── data/
        │       │   ├── shizuku/
        │       │   │   ├── ShizukuState.kt       # Sealed Shizuku readiness states
        │       │   │   └── ShizukuManager.kt     # Reactive binder & permission listeners
        │       │   ├── apk/
        │       │   │   ├── ApkFormatter.kt       # Grouped SHA-256 & byte formatter
        │       │   │   ├── ApkMetadata.kt        # Parsed APK metadata model
        │       │   │   ├── ApkValidationResult.kt# Typed validation error hierarchy
        │       │   │   └── ApkValidator.kt       # Staging, magic-byte, Zip Slip, SHA-256
        │       │   └── installer/
        │       │       ├── InstallResult.kt      # Typed install result & failure reasons
        │       │       ├── InstallResultMapper.kt# Pure pm-output mapper (unit-tested)
        │       │       ├── ApkInstallerGateway.kt# Swappable installer interface
        │       │       ├── InstallerService.kt   # Shizuku UserService (shell UID)
        │       │       └── ShizukuUserServiceInstaller.kt # IPC binding + anti-TOCTOU
        │       └── ui/
        │           ├── MainUiState.kt            # UI phase & feedback models
        │           ├── MainViewModel.kt          # StateFlow + SavedStateHandle orchestration
        │           ├── theme/                    # Gate slate/blue palette, typography, theme
        │           └── screen/
        │               ├── HomeScreen.kt         # Main screen & feedback banners
        │               ├── ShizukuStatusCard.kt  # Live status dot & Shizuku actions
        │               └── ApkConfirmDialog.kt   # Explicit consent & grouped SHA-256 modal
        └── test/java/com/takoyune/hashimon/
            ├── ApkValidatorLogicTest.kt          # Unit tests for validation helpers
            ├── InstallResultMapperTest.kt        # Unit tests for pm output mapping
            └── ApkFormatterAndStateTest.kt       # Unit tests for formatter & UI/Shizuku state
```
