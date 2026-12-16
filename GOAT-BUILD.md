# GOAT 1.0.0

Modified 2026-12-14 from IMD TV v1.1.0 (b0e9472da35174bf00b5de28dd41299332442741), https://github.com/majorleeevil/imd-tv. GPL-3.0; original LICENSE and README retained. Original website and support links refer to upstream, not GOAT.

Changes: application ID com.goat.iptv, version 1.0.0, project name GOAT, app text and provisional launcher/banner/logo artwork. Original Kotlin namespace retained for compatibility. Upstream automatic update checks disabled until an independent GOAT release feed exists. Playback and navigation implementation retained.

## Build on macOS
Install Android Studio, Android SDK Platform 35 and JDK 17 (Android Studio embedded JDK may work). Open this folder as a project and allow Gradle sync. In Terminal from this folder run:

    chmod +x gradlew
    ./gradlew assembleDebug

APK: app/build/outputs/apk/debug/app-debug.apk. For a release use a dedicated signing key and GOAT_KEYSTORE_PROPERTIES; see app/build.gradle.kts. Keep the key safe.

Install using Android Studio device manager or adb install app/build/outputs/apk/debug/app-debug.apk after connecting your Google TV via wireless debugging. Use authorized IPTV sources only.

Build and device testing have not been completed in the preparation environment. Original IMD TV and GOAT use separate app storage; existing playlists do not automatically migrate.
