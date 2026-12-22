# FlossKeeper for Android

Standalone Android version of FlossKeeper (DMC floss only, no syncing with the desktop app).

- Build the APK: `./gradlew assembleDebug` (needs the Android SDK; output in `app/build/outputs/apk/debug/`)
- Backups: gear button > Save backup / Restore backup. A plain text file with the whole collection, saved wherever the phone's file picker can reach. Restoring replaces the collection; the theme isn't included.
- Headless tests and screenshots (no emulator, no real screen): `./gradlew testDebugUnitTest -Proborazzi.test.record=true` (PNGs in `app/screenshots/`)
