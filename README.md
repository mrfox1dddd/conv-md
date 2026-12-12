<p align="center">
  <img src="conv-md-banner.svg" alt="conv.md" width="640">
</p>

# conv.md

A local file converter for Android and desktop (Linux, Windows, macOS). It converts images, documents, audio and video on your device. Files are never uploaded anywhere.

Built with Kotlin Multiplatform and Compose Multiplatform.

## Contents

- [Features](#features)
- [Supported formats](#supported-formats)
- [Privacy](#privacy)
- [Install](#install)
- [Desktop and ffmpeg](#desktop-and-ffmpeg)
- [Build from source](#build-from-source)
- [GitHub Actions and releases](#github-actions-and-releases)
- [Android signing](#android-signing)
- [Limitations](#limitations)
- [Third-party components](#third-party-components)
- [License](#license)

## Features

- Pick several files at once and set a target format for each one.
- Choose the quality for JPG and WebP output.
- "Download all" puts the results into one ZIP file.
- Russian and English interface. The default follows the system locale.
- Light and dark themes.

## Supported formats

| Category  | Input                               | Output                   |
|-----------|-------------------------------------|--------------------------|
| Images    | PNG, JPG, JPEG, WebP, GIF, BMP, SVG | PNG, JPG, WebP           |
| Documents | MD, HTML, HTM, TXT                  | MD, HTML, TXT            |
| Audio     | MP3, WAV, OGG, FLAC, M4A, AAC       | MP3, WAV, OGG, FLAC, M4A |
| Video     | MP4, WebM, MKV, MOV, AVI, GIF       | MP4, WebM, MKV, GIF      |

- SVG is input only. It is rasterized to PNG, JPG or WebP with the long side set to 2048 px.
- PDF and DOCX are not supported.
- Audio and video go through FFmpeg (see [Desktop and ffmpeg](#desktop-and-ffmpeg)).

## Privacy

- Files stay on your device. Nothing is sent over the network.
- No accounts, no cloud, no telemetry.
- The Android app does not request the `INTERNET` permission.

## Install

Builds are on the [Releases](../../releases) page (`https://github.com/USER/conv-md/releases`).

### Android

Download the APK, open it, and allow installs from unknown sources if Android asks.

Or install with ADB:

```bash
adb install -r convmd.apk
```

If an older build with a different signature is already installed, remove it first:

```bash
adb uninstall pw.shitcode.convmd
```

Requires Android 8.0 (API 26) or newer. The APK is large, about 175 MB, because FFmpeg is built in via FFmpegKit.

### Linux

Download `convmd-linux-x64.tar.gz` (or the `.deb` / `.rpm`) from Releases, then:

```bash
tar -xzf convmd-linux-x64.tar.gz
./convmd/bin/convmd
```

The archive includes its own JRE, so you don't need Java installed. For audio and video you need `ffmpeg` in `PATH`.

Optional: to start it from the application menu, create `~/.local/share/applications/convmd.desktop`:

```ini
[Desktop Entry]
Type=Application
Name=conv.md
Exec=/home/USER/apps/convmd/bin/convmd
Icon=/home/USER/apps/convmd/lib/convmd.png
Terminal=false
Categories=Utility;
```

Adjust the paths to where you unpacked the archive. Any PNG works as the icon, for example `app/icons/convmd.png` from the sources.

### Windows and macOS

Download from Releases:

- Windows: `.msi` or `.exe`
- macOS: `.dmg` or `.pkg`

The installers are not signed yet, so Windows SmartScreen or macOS Gatekeeper may warn you on first launch. You will have to allow the app manually.

For audio and video you need `ffmpeg` in `PATH`.

## Desktop and ffmpeg

On desktop, audio and video are converted with the system `ffmpeg`. It is not bundled and is not downloaded automatically. Install it yourself:

| OS      | Command                                               |
|---------|-------------------------------------------------------|
| Linux   | `sudo pacman -S ffmpeg` or `sudo apt install ffmpeg`  |
| macOS   | `brew install ffmpeg`                                 |
| Windows | `winget install --id Gyan.FFmpeg -e`                  |

The app looks for `ffmpeg` in `PATH`. On Linux and macOS it also checks `/opt/homebrew/bin`, `/usr/local/bin`, `/usr/bin` and `/bin`. If it can't find `ffmpeg` and your list has audio or video files, the app shows a banner with the install command for your OS. Restart the app after installing. Images and documents don't need `ffmpeg`.

## Build from source

You need:

- a JDK with `jpackage` (for desktop packages; CI uses Temurin 25)
- the Android SDK, with `ANDROID_HOME` set or `sdk.dir` in `local.properties`
- nothing else for Gradle, the wrapper is in the repo

```bash
# Android debug APK
./gradlew :app:assembleDebug

# Compile the desktop code
./gradlew :app:compileKotlinDesktop

# Desktop packages for the current OS
./gradlew :app:packageDistributionForCurrentOS

# Unpacked app with a bundled JRE (what the Linux tar.gz is made from)
./gradlew :app:createDistributable
```

Desktop output goes to `app/build/compose/binaries/main/`.

If `jpackage` isn't found automatically, point Gradle at a JDK:

```bash
./gradlew :app:packageDistributionForCurrentOS -PcomposeJavaHome=/path/to/jdk
```

### Version

The version is set in `app/build.gradle.kts`:

```kotlin
val appVersion = "1.0.0"
```

It is used for Android (`versionName`) and for the desktop packages. The current version is `1.0.0` (`versionCode 1`). Before a release, bump `appVersion` and `versionCode` (the latter is in `android.defaultConfig` in the same file).

## GitHub Actions and releases

The workflow is `.github/workflows/build.yml` ("Build & Release"). It runs:

- when you push a tag matching `v*`
- manually, from **Actions → Build & Release → Run workflow**

It builds:

| Platform | Artifacts                                 |
|----------|-------------------------------------------|
| Android  | APK                                       |
| Linux    | `.deb`, `.rpm`, `convmd-linux-x64.tar.gz` |
| Windows  | `.msi`, `.exe`                            |
| macOS    | `.dmg`, `.pkg`                            |

On a tag push it also creates a GitHub Release and attaches everything:

```bash
git tag v1.0.0
git push origin v1.0.0
```

Without signing secrets, the Android job builds a debug APK.

## Android signing

For a signed release APK (`convmd.apk`), add these in **Settings → Secrets and variables → Actions**:

- `ANDROID_KEYSTORE_BASE64`: the keystore in base64 (for example `base64 -w0 release.jks`)
- `ANDROID_KEYSTORE_PASSWORD`
- `ANDROID_KEY_ALIAS`
- `ANDROID_KEY_PASSWORD`

For local builds, set these environment variables:

- `ANDROID_KEYSTORE_PATH`
- `ANDROID_KEYSTORE_PASSWORD`
- `ANDROID_KEY_ALIAS`
- `ANDROID_KEY_PASSWORD`

```bash
./gradlew :app:assembleRelease
```

Never commit the keystore or its passwords.

## Limitations

- No PDF or DOCX support.
- SVG is input only. There is no raster-to-SVG vectorization.
- No iOS version, and none planned.
- On desktop, audio and video need `ffmpeg` installed separately.
- Windows and macOS installers are unsigned.
- The Android APK is about 175 MB.
- Distributed through GitHub Releases only.

## Third-party components

Details and license texts are in [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

- Google Sans (SIL Open Font License 1.1)
- FFmpeg and FFmpegKit (LGPL), used on Android
- AndroidSVG (Apache License 2.0), SVG rasterization on Android
- Apache Batik (Apache License 2.0), SVG rasterization on desktop

## License

This project is licensed under the GNU General Public License, version 3 or
later (GPL-3.0-or-later). See [LICENSE](LICENSE) for the full text.

You may use, modify and redistribute the project, including commercially, but
if you distribute the program or a modified version, you must also make the
complete corresponding source code available under the same license and keep
the same freedoms for everyone who receives it.

The software is provided without any warranty, to the extent permitted by law.