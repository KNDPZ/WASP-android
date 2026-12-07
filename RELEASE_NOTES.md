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

## Compatibility / safeguards
- Android 8.0+ (min API 26), Android 16 target (API 36)
- Uses Android Gradle Plugin 9.5.0 and Gradle 9.6.0
- Rejects invalid HTTPS certificates; no JavaScript bridge, no embedded accounts or songs
- Does not modify any existing WASP Docker service, server configuration, database, or web assets

## Validation
- Pure Java server URL/security test suite: 15 passed
- Local HTTP probe integration tests: 3 passed
- All Android resource XML files parsed successfully
- **Android build and device test NOT RUN:** SDK/Gradle were not installed in this environment

## Known limitations
- Background / lock-screen playback and native MediaSession controls are not guaranteed with WebView
- No offline songs and no Subsonic-native audio playback in this first release
- No signed APK or Play Store deployment included

**GitHub release title:** `WASP for Android v0.1.0 — Server-First Companion`
