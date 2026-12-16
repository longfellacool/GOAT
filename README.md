# GOAT IPTV

Android TV and Google TV IPTV player, based on the open-source [IMD TV v1.1.0](https://github.com/majorleeevil/imd-tv/releases/tag/v1.1.0) project (upstream commit `b0e9472da35174bf00b5de28dd41299332442741`).

GOAT v1.0.0 is a rebranded GPL-3.0 derivative, with application ID `com.goat.iptv`. The original app code and license are retained; GOAT is independent of the upstream maintainers. Original support links refer to upstream.

## Build
Use [GitHub Actions](https://github.com/longfellacool/GOAT/actions) → **Build GOAT APK**, or run `./gradlew assembleDebug` using Android SDK 35 and JDK 17. The workflow produces `GOAT-v1.0.0.apk` as a debug-signed artifact suitable for testing. It is not a production-signed release.

See [GOAT-BUILD.md](GOAT-BUILD.md), [LICENSE](LICENSE), and the [original upstream README](UPSTREAM-README.md). The upstream project's demonstration website and test suite are not included in this public app-build checkout; they remain available at the pinned upstream revision. The full prepared GOAT archive is retained separately.

Use only IPTV sources you are authorized to access.
