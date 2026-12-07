# WASP for Android • v0.1.1

A **server-first Android app** for WASP v18.8.0c and compatible WASP servers.

It is a small native Android shell around the **actual WASP mobile web player**, not a separate music downloader. The app does **not** bundle a song catalogue, a default music server, or user accounts. Users choose their own WASP instance.

## Install on Android

[Download WASP-Android.apk](https://github.com/KNDPZ/WASP-android/releases/latest/download/WASP-Android.apk) from [GitHub Releases](https://github.com/KNDPZ/WASP-android/releases/latest). Open the downloaded APK and follow Android’s installation prompts. The sideload build supports Android 8.0 and later.

## Features

- First-run server address entry; supports custom domains, HTTPS and `IP:port` servers.
- Verifies a reachable server, checks WASP page identity, and confirms before visiting an unrecognized page.
- HTTPS first. Non-TLS `http://` is blocked unless the user explicitly opts in and accepts a warning. The app never bypasses invalid TLS certificates.
- All website features use the server's v18.8 mobile UI: hamburger navigation, artists, playlists, listening, and the collapsible music player.
- Persistent WebView cookies, JavaScript, and DOM storage so login and settings can survive app restarts.
- Website links outside the selected server open in the device's browser.
- In-app reload, server switching, image/file upload chooser, downloads on Android 10+, and Android Back navigation.
- Original WASP bee app icon extracted from WASP v18.8.0c.
- No trackers, analytics SDKs, advertising, or bundled music.

## Build in Android Studio (Windows / macOS / Linux)

1. Install **Android Studio**, **Android SDK 36** and **JDK 17 or newer**.
2. Extract this ZIP and open the folder `WASP-Android-v0.1.0` in Android Studio.
3. Use **Gradle JDK 17+**. Run `gradlew.bat assembleDebug` in Windows Command Prompt or `./gradlew assembleDebug` on macOS/Linux. On first run, the script downloads Gradle's official Wrapper JAR and Gradle 9.6.0, then Android build dependencies. Internet is required for the first build. (If Android Studio sync complains about a missing wrapper JAR, run this command once in the Terminal, then sync.)
4. The installable debug APK will be created at `app/build/outputs/apk/debug/app-debug.apk`.
5. Transfer the APK to an Android phone or use **Run** in Android Studio with USB debugging enabled.
6. Enter your own WASP server address, such as `https://s1.playy.online`, and tap **Connect to WASP**.

### Build an APK without installing Android Studio (GitHub Actions)

1. Create a **separate** GitHub repository for this Android project (for example `WASP-Android`). Do **not** upload the Android project as a replacement for the existing WASP web server repository.
2. Upload **the contents inside** `WASP-Android-v0.1.0` (including `.github/workflows/android-debug-apk.yml`) to its `main` branch.
3. Open GitHub → **Actions** → **Build WASP Android debug APK** → **Run workflow** (or allow the push build to run).
4. Once the run completes, download the artifact **WASP-Android-v0.1.0-debug-APK** from the workflow run. It contains `app-debug.apk`, suitable for device testing.

This CI workflow is provided but **has not been executed here**. Debug APKs are for testing, not a signed Play Store release.

### Build a release APK

Android Studio → **Build → Generate Signed App Bundle / APK**. Use your own **private** signing keystore. Never publish a debug APK as a production release.

### App settings / package

- Package/application ID: `online.playy.wasp` (change before first Play Store publication if necessary)
- App version: `0.1.1` (`versionCode 2`)
- Min Android: 8.0 / API 26
- Target Android: 16 / API 36
- Build: Android Gradle Plugin 9.5.0 + Gradle 9.6.0
- Native code: Java; no external app runtime dependencies beyond the Android WebView provided by the OS

## Safety and practical limitations

- **HTTP is not secure**, even on a private network. Admin credentials and user login data can be exposed. Prefer trusted HTTPS.
- Users control the server they connect to. Do not enter passwords into untrusted servers. WASP and its server operator, not the Android app, determine which music, requests, or playlists are available.
- The app streams through Android **WebView**. Background/lock-screen playback and Android system media controls are **not guaranteed**. A full native media service and MediaSession are a separate development step.
- The app is **not a Subsonic or OpenSubsonic native client**; it displays the current WASP web player from your server.
- Files are not cached for offline playback, and no licensed demo music is bundled.
- Android app store publication requires your own app signing, privacy disclosures, server/content rights compliance, and testing on actual devices. This project has **not been submitted to Google Play**.
- `usesCleartextTraffic=true` is required only so the user can explicitly connect to a legacy HTTP `IP:port` server. The app itself gates this with opt-in and a warning. If you only want HTTPS, remove the HTTP option, set `usesCleartextTraffic=false`, and reject HTTP addresses.

## Tested here

The project was generated and the standalone Java URL/security tests executed. The Android SDK / Gradle toolchain is **not installed in this environment**, so an Android APK **could not be compiled or device-tested here**. Build it in Android Studio and test login, playlist upload, playback, back navigation, and server switching before wider use.

## File map

- `app/src/main/java/online/playy/wasp/ServerAddress.java` — URL validation and origin rules
- `app/src/main/java/online/playy/wasp/ServerProbe.java` — connection and WASP identity check
- `app/src/main/java/online/playy/wasp/MainActivity.java` — onboarding, WebView, app toolbar and uploads
- `app/src/main/AndroidManifest.xml` — permissions and Android entry point
- `app/src/main/res` — colors, dark theme, original bee launcher icon
- `tests/ServerAddressTest.java` — pure Java URL tests
- `gradlew.bat` / `gradlew` — first-run official Gradle Wrapper bootstrap
- `.github/workflows/android-debug-apk.yml` — optional GitHub Actions debug APK builder

**WASP webapp remains unchanged**; the Android app runs independently and connects to whatever WASP server the user selects.
