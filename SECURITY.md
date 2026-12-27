# Security Policy

## Scope & Supported Versions
Hashimon (橋門) is actively developed on the `main` branch (`v0.3.x`). Security fixes are applied to the latest release.

## Reporting a Vulnerability
Please **do not** disclose security vulnerabilities in public GitHub issues.

If you discover a bug affecting:
- APK validation (path traversal, Zip Slip, TOCTOU, parser crash)
- Shizuku IPC command safety (`ShizukuProcessInstaller` / `InstallerService`)
- Permission or exported-component exposure

Please use **GitHub Private Vulnerability Reporting** (`Security → Report a vulnerability`) once this repository is published on GitHub, and include reproduction steps, Android version, and Shizuku mode.

## Security Guarantees
- **100% offline:** Zero `INTERNET` permission.
- **No storage permissions:** Uses Android's Storage Access Framework (`ACTION_OPEN_DOCUMENT`).
- **Explicit user consent:** Every installation requires confirmation on `ApkConfirmDialog`.
- **Anti-TOCTOU staging:** APKs are copied to private cache under a random UUID and SHA-256 hashed both before confirmation and again immediately before installation.
- **No arbitrary shell commands:** Only fixed `pm install-create`, `install-write`, `install-commit`, and `install-abandon` arguments are ever invoked.

## Explicit Non-Goals (Out of Scope)
- Bypassing Google Play Protect or Android developer verification.
- Silent background installations without user interaction.
- Root exploits or hidden-API bypasses.
