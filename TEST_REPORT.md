# WASP Android v0.1.0 Test Report

**Local test run:** December 7, 2026

- `ServerAddressTest`: 15 of 15 checks passed (schemes, IP ports, origin, HTTPS upgrade, rejects credentials, malformed hosts)
- `ServerProbeTest`: 3 of 3 integration checks passed using a local HTTP test server (WASP marker, unknown page, blocked cross-origin redirect)
- AndroidManifest.xml and five resource XML files: all parsed successfully
- Original WASP bee icon: loaded from WASP v18.8.0c source and generated for Android resource densities
- Source package: generated and ZIP integrity checked

**NOT tested:** No Gradle or Android SDK was present in this environment. APK compilation, WebView runtime behavior, physical Android devices, background audio, Play Store publication and live server sign-in remain untested. An optional GitHub Actions debug APK build workflow is included.
