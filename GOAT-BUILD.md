# GOAT build and GitHub updates

GOAT is based on IMD TV v1.1.0 (upstream commit `b0e9472da35174bf00b5de28dd41299332442741`), licensed GPL-3.0. GOAT's package ID is `com.goat.iptv`. Original source attribution and license are retained.

## One-time setup: release signing

GOAT 1.0.0 was an ephemeral debug-signed test build. It cannot be upgraded in place to the first permanently signed release. If installed, export/back up your playlists and settings before uninstalling it; uninstalling removes its local app data. Then install the first permanently signed APK, restore your backup, and retain the same signing key forever.

1. Download [scripts/setup-signing-key-macos.sh](scripts/setup-signing-key-macos.sh), review it, and run it locally on your Mac using Terminal: `bash ~/Downloads/setup-signing-key-macos.sh generate`. It uses OpenSSL (no Android Studio required), creates the encrypted PKCS#12 keystore and random password in `~/.config/goat-iptv`, and refuses to overwrite existing keys.
2. Back up `goat-signing.p12` and its password privately, ideally separate secure backups. Never commit them or share them in chat.
3. Open [repository Actions secrets](https://github.com/longfellacool/GOAT/settings/secrets/actions). Run `bash ~/Downloads/setup-signing-key-macos.sh copy-key`, then create the repository secret `GOAT_KEYSTORE_BASE64` and paste the clipboard contents into its value.
4. Run `bash ~/Downloads/setup-signing-key-macos.sh copy-password`, then create repository secret `GOAT_KEYSTORE_PASSWORD` and paste the clipboard contents. Run `bash ~/Downloads/setup-signing-key-macos.sh clear-clipboard` afterward.
5. Go to [Actions](https://github.com/longfellacool/GOAT/actions), choose **Publish GOAT release**, click **Run workflow**, choose `main`, and select the publish checkbox. Unchecked produces a signed test artifact without publishing. The first published version is GOAT 1.0.1.

## Future updates

1. Make your desired source changes on main, and increase **both** `versionName` (e.g. 1.0.2) and `versionCode` (e.g. 3) in [app/build.gradle.kts](app/build.gradle.kts).
2. Run **Publish GOAT release** on main with the publish checkbox selected.
3. CI builds with the permanent key, verifies the signature and package ID, and publishes a new versioned release containing `GOAT.apk`, a checksum, and release metadata. It rejects reused release tags, a lower version, or a different signing certificate.
4. Installed GOAT checks [GitHub Releases](https://github.com/longfellacool/GOAT/releases) on launch and via Settings → About → Version. It downloads a newer release after verifying the GitHub asset's size and SHA-256 digest, package ID, version and signing certificate. Android will ask the user to confirm installation; first time may require allowing installs from GOAT.

The ordinary push workflow produces a **debug-signed APK for testing only**. Never distribute it as an update to the signed release. Do not rename a debug artifact to GOAT.apk or publish it to Releases.

The update feed requires the public repository and release assets to remain accessible. No GitHub account or token is needed by the installed app. Use only authorized IPTV services.
