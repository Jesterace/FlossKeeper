# FlossKeeper for Android

Standalone Android version of FlossKeeper (DMC floss only, no syncing with the desktop app).

- Build the APK: `./gradlew assembleDebug` (needs the Android SDK; output in `app/build/outputs/apk/debug/`)
- Headless tests and screenshots (no emulator, no real screen): `./gradlew testDebugUnitTest -Proborazzi.test.record=true` (PNGs in `app/screenshots/`)
