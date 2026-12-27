# Hashimon (橋門)

**Developer:** TakoYune · **Package:** `com.takoyune.hashimon` · **Target SDK:** API 36 (Android 16)

A clean, security-first Android starter app (Kotlin + Jetpack Compose + Material 3) for installing external `.apk` files through **Shizuku** (Wireless Debugging / ADB) without root access.

## Highlights
- **No root required** — installs via Shizuku's privileged `UserService` IPC (`ParcelFileDescriptor` + fixed `pm install-*` sessions).
- **No hidden-API bypasses or reflection** — clean AIDL contract resilient across Android versions.
- **Zero unnecessary permissions** — works 100% offline with Android's Storage Access Framework (`ACTION_OPEN_DOCUMENT`).
- **Security-first validation** — checks URI scheme, `.apk` extension, size cap, free space, ZIP magic header, Zip Slip safety, `AndroidManifest.xml`, and SHA-256 fingerprint (re-verified right before install to prevent TOCTOU swaps).
- **Explicit user consent** — displays app label, package name, version, SDK levels, grouped monospace SHA-256 hash, and requested permissions before installing.
- **Process-death & release hardened** — `SavedStateHandle` resilience, `isDebuggable = false`, R8 + resource shrinking, log stripping, and 16 KB page-size alignment.

## Documentation
- [SETUP.md](SETUP.md) — SDK 36 setup, build/release `.aab` guide, and Wireless Debugging + Shizuku pairing.
- [ARCHITECTURE.md](ARCHITECTURE.md) — workflow details and folder overview.
- [PRIVACY_POLICY.md](PRIVACY_POLICY.md) — offline-only privacy policy.
- [DATA_SAFETY.md](DATA_SAFETY.md) — Google Play Data Safety summary & SDK inventory.
- [CHANGELOG.md](CHANGELOG.md) — version history.
