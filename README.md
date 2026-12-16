# GOAT IPTV

Android TV and Google TV IPTV player, based on the open-source [IMD TV v1.1.0](https://github.com/majorleeevil/imd-tv/releases/tag/v1.1.0) project (upstream commit `b0e9472da35174bf00b5de28dd41299332442741`).

GOAT is a rebranded GPL-3.0 derivative, with application ID `com.goat.iptv`. The original app code and license are retained; GOAT is independent of the upstream maintainers. Original support links refer to upstream.

## Download and update
Install a permanently signed APK from [GOAT Releases](https://github.com/longfellacool/GOAT/releases). GOAT checks for updates on startup and under Settings → About → Version. The first signed release requires a one-time reinstall if you installed the old 1.0.0 debug APK; back up settings before uninstalling.

## Build and publish
Use [GitHub Actions](https://github.com/longfellacool/GOAT/actions) → **Build GOAT APK (debug)** for testing or **Publish GOAT release** for a permanently signed update. See [GOAT-BUILD.md](GOAT-BUILD.md) for the one-time signing-key setup and release instructions. Never release a debug-signed APK as an update.

See [GOAT-BUILD.md](GOAT-BUILD.md), [LICENSE](LICENSE), and the [original upstream README](UPSTREAM-README.md). The upstream project's demonstration website and test suite are not included in this public app-build checkout; they remain available at the pinned upstream revision. The full prepared GOAT archive is retained separately.

Use only IPTV sources you are authorized to access.
