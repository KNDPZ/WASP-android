# WASP for Android v0.1.2

- Added spacing above the Settings title and between server actions, and removed Open in browser.
- Moved About and Back to the bottom of Settings.
- App updates shows the installed version above the check button and displays release details below it when a newer release is available.

# WASP for Android v0.1.1

- Added a Settings gear to the sidebar and removed the native toolbar. Server domain changes, reload, browser access, and About are in Settings.
- The mobile sidebar displays the server’s branding and configured credits above the player.
- Settings checks GitHub Releases and offers an APK download when a newer stable release publishes a suitable APK.
- Download `WASP-Android.apk` from the [v0.1.1 release](https://github.com/KNDPZ/WASP-android/releases/tag/v0.1.1) for sideloading on Android 8.0 and later.

# WASP for Android v0.1.0 — Server-First Android Companion

Initial Android Studio source release for WASP, compatible with the current v18.8.0c mobile web interface.

## New
- Android launcher app with WASP bee icon and dark, lime-accented onboarding
- Manual HTTPS server URL entry, host/port normalization and connection validation
- Explicit opt-in for legacy HTTP servers, with a warning about unencrypted traffic
- WebView playback of the user's selected WASP instance (no preconfigured public catalogue)
- Preserved in-app website sessions, browsing, login, music library, and mobile navigation
- In-app reload, server switching and external-site browser handling
- Web uploads via native file picker and Android 10+ download integration
- GitHub Actions workflow to compile an installable **debug** APK without Android Studio

## Android sidebar
- The mobile sidebar displays the server’s branding and configured credits above the player.
- Mobile settings opens a placeholder dialog from the sidebar or the Android overflow menu.

## GitHub Actions build fix
- The debug APK workflow uses the Android SDK 36 already installed on GitHub's Ubuntu 24.04 runner.
- The workflow uses Java 25 to match Gradle and runs both build scripts through `sh` so they work without executable file permissions.

## Compatibility / safeguards
- Android 8.0+ (min API 26), Android 16 target (API 36)
- Uses Android Gradle Plugin 9.5.0 and Gradle 9.6.0
- Rejects invalid HTTPS certificates; no JavaScript bridge, no embedded accounts or songs
- Does not modify any existing WASP Docker service, server configuration, database, or web assets

## Validation
- Pure Java server URL/security test suite: 15 passed
- Local HTTP probe integration tests: 3 passed
- All Android resource XML files parsed successfully
- Gradle assembled the debug APK locally with Java 25
- Testing on a physical Android device is pending

## Known limitations
- Background / lock-screen playback and native MediaSession controls are not guaranteed with WebView
- No offline songs and no Subsonic-native audio playback in this first release
- No signed APK or Play Store deployment included

**GitHub release title:** `WASP for Android v0.1.0 — Server-First Companion`
