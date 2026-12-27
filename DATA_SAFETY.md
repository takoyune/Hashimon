# Google Play Data Safety Declaration — Hashimon (橋門)

**Developer:** TakoYune  
**Package Name:** `com.takoyune.hashimon`

## Summary
- **Does your app collect or share any of the required user data types?** No.
- **Does your app transmit data off the device?** No (no `INTERNET` permission).
- **Is data encrypted in transit?** Not applicable (zero network traffic).
- **Can users request data deletion?** Not applicable (no accounts or remote storage).

## Third-Party SDKs Included
| SDK / Library | Purpose | Network / Data Collection |
|---|---|---|
| AndroidX Core / Activity / Lifecycle / Compose Material 3 | UI & lifecycle framework | None |
| Kotlin Coroutines (`kotlinx-coroutines-android`) | Async work off the main thread | None |
| Shizuku API & Provider (`dev.rikka.shizuku:*:13.1.5`) | Local IPC with Shizuku Manager | None (local binder IPC only) |

## Policy Note Before Submitting to Google Play
Google Play enforces strict policies on third-party APK installation apps and tools that install executable packages outside Google Play. Before submitting **Hashimon (橋門)** to Google Play, verify compliance with the latest **Google Play Device and Network Abuse** and **Request Install Packages** policies.
