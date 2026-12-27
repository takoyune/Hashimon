# Contributing to Hashimon (橋門)

Thank you for helping improve **Hashimon**! Whether you are fixing a bug, translating strings, tightening validation, or proposing a feature, contributions of all sizes are welcome.

## Project Ground Rules
Before opening a pull request, please make sure your change respects Hashimon's core invariants:
- **Zero network / storage permissions:** Never add `INTERNET`, `READ_EXTERNAL_STORAGE`, or `MANAGE_EXTERNAL_STORAGE`.
- **No security bypasses:** Do not add code that bypasses OS verification, disables Google Play Protect, hides permissions, or performs silent installs without explicit user consent.
- **Keep it honest & minimal:** Prefer clear Kotlin, flat Compose layouts, and pure JVM-testable logic over unnecessary abstractions or new dependencies.
- **Ask before big changes:** Open an issue before adding a new dependency, permission, or major architecture change.

## Development Setup
1. Fork the repository and clone your fork.
2. Open the project folder in **Android Studio** (JDK 17, Android SDK API 36).
3. Run unit tests before and after your changes:
   ```bash
   ./gradlew testDebugUnitTest
   ```
   (Windows: `gradlew.bat testDebugUnitTest`)
4. Build the debug APK to verify resources and AIDL compile cleanly:
   ```bash
   ./gradlew assembleDebug
   ```

## Submitting a Pull Request
1. Create a focused branch (`feat/split-apk-support`, `fix/hyperos-status`, `docs/translate-ja`).
2. Follow [Conventional Commits](https://www.conventionalcommits.org/) (`feat:`, `fix:`, `docs:`, `test:`, `refactor:`).
3. Add or update unit tests for any logic changes in `data/` or `ui/` state.
4. Keep UI text in sentence case, free of emojis or hype words, and consistent with the existing graphite-slate + security-blue theme.
5. Fill out the PR checklist so review is fast and smooth.

## Great First Issues
- Localize `res/values/strings.xml` into Japanese (`values-ja`), Indonesian (`values-in`), and other languages.
- Extract hardcoded UI strings in Compose screens into `strings.xml`.
- Add unit tests for edge-case `pm install` outputs in `InstallResultMapperTest.kt`.
- Improve empty/error states and TalkBack accessibility labels.
- Investigate safe, validated support for split APK bundles (`.apks` / `.xapk`).

## Reporting Bugs
Use the **Bug Report** issue template and include your Android version, device/OEM skin (e.g., HyperOS, One UI, Pixel), Shizuku version/mode, and relevant `logcat` lines (please scrub any personal info first).
