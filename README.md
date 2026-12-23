# GOAT IPTV

Android TV and Google TV IPTV player, based on the open-source [IMD TV v1.3.1](https://github.com/majorleeevil/imd-tv/releases/tag/v1.3.1) project (upstream tree `b893398c6a9bedcdc403950e76ceb793d30be2fc`).

GOAT is a rebranded GPL-3.0 derivative, with application ID `com.goat.iptv`. The original app code and license are retained; GOAT is independent of the upstream maintainers. Original support links refer to upstream. GOAT keeps its own branding, starter playlist, sports feed matching, managed login and release signing. Theme previews are GOAT illustrations, not upstream screenshots. HTTPS certificate validation remains enabled.

## Download and update
Install a permanently signed APK from [GOAT Releases](https://github.com/longfellacool/GOAT/releases). GOAT checks for updates on startup and under Settings → About → Version. The first signed release requires a one-time reinstall if you installed the old 1.0.0 debug APK; back up settings before uninstalling.

## Build and publish
Use [GitHub Actions](https://github.com/longfellacool/GOAT/actions) → **Build GOAT APK (debug)** for testing or **Publish GOAT release** for a permanently signed update. See [GOAT-BUILD.md](GOAT-BUILD.md) for the one-time signing-key setup and release instructions. Never release a debug-signed APK as an update.

See [GOAT-BUILD.md](GOAT-BUILD.md), [LICENSE](LICENSE), and the [original upstream README](UPSTREAM-README.md). The upstream demonstration website remains available at the pinned upstream revision. The app source and available tests are retained. The full prepared GOAT archive is retained separately.

Use only IPTV sources you are authorized to access.
