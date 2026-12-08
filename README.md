# YAAP Music Visualizer

[![Verify](https://github.com/juanmacasado/yaap-music-visualizer/actions/workflows/verify.yml/badge.svg)](https://github.com/juanmacasado/yaap-music-visualizer/actions/workflows/verify.yml)
[![Release](https://img.shields.io/github/v/release/juanmacasado/yaap-music-visualizer?include_prereleases&sort=semver)](https://github.com/juanmacasado/yaap-music-visualizer/releases)
[![License: GPL-3.0-only](https://img.shields.io/badge/license-GPL--3.0--only-blue)](LICENSE)

Full-screen album artwork and a real FFT audio visualizer on the lock screen of **YAAP on the OnePlus 12 (`waffle`)**, as an Xposed module for SystemUI.

> **Unofficial project.** YAAP Music Visualizer is independent and is not affiliated with, or endorsed by, the YAAP team. Please report problems here, not to YAAP.

## Features

- **Album artwork** fills the lock screen while music plays, with adjustable blur and dimming previewed live in the settings.
- **Pulse** draws the spectrum of the audio Android is playing in nine styles (solid bars, fading blocks, neon glow, analog meter, minimal wave, sparkles, Matrix, particles and waveform), colored from the album artwork, the system accent, a cycling lava lamp or a custom color. Bass beats can also tick the vibration motor, following Android's media vibration setting. It reads the output FFT through Android's `Visualizer` and never records the microphone.
- **Safe by default.** Both effects start off and stay off whenever the settings cannot be read. Once enabled, they use a recommended setup (full blur, 280 dp of solid bars at the bottom edge, 15 updates per second, album colors). They only render on the awake lock screen during local playback, hide for PIN entry, fingerprint, quick settings, AOD and unlocking, and keep the fingerprint sensor area clear. If a SystemUI update changes anything the module relies on, it installs no hooks at all.
- **Private.** The app requests no permissions and makes no network connections. Settings stay on the device, excluded from backups. The effects follow Android's lock screen privacy settings: if the lock screen hides notifications or media, both effects stay off.

## Requirements

- OnePlus 12 (`waffle`) running YAAP based on Android 15, 16 or 17.
- Root with Zygisk, and an Xposed framework that supports the legacy Xposed API. Development used Vector 2.2 with NeoZygisk 2.4.

Other ROMs and devices are not supported. The module recognizes YAAP `waffle` builds without depending on an OTA date, but each OTA's SystemUI still has to match. See [compatibility and OTA checks](docs/COMPATIBILITY.md).

| YAAP on OnePlus 12 | Status |
| --- | --- |
| Android 17 (API 37) | Verified on hardware with 0.3.0-alpha.2: artwork and Pulse during playback, pause and resume. |
| Android 15 and 16 (API 35–36) | Supported from YAAP source; not yet verified on hardware. |
| Later versions | Checked at startup; the module disables itself if SystemUI changed. |

## Installation

1. Download `YAAP-Music-Visualizer-<version>.apk` from [Releases](https://github.com/juanmacasado/yaap-music-visualizer/releases). `SHA256SUMS` next to it has the checksum.
2. Install it and enable the module for **System UI** (`com.android.systemui`) in your Xposed manager. Reload SystemUI or reboot.
3. With both effects still off, check that PIN and fingerprint unlock work. Then enable **Full-screen album artwork** and **Audio visualizer** in the app and play some music; they start with a recommended setup that you can adjust.

**Upgrading from 0.3.0-alpha.2 or earlier:** those releases used the package ID `dev.yaap.musicenhancer`. Android treats the new ID `io.github.juanmacasado.musicvisualizer` as a different app, so disable the old module in your Xposed manager, uninstall it, then install the new release and set your options again.

## Troubleshooting

- **Artwork does not appear:** artwork depends on what the music app publishes to Android. Check that the lock screen shows notifications and media at all.
- **Pulse shows no bars:** some audio routes (offload, USB DACs, some Bluetooth codecs) do not expose an FFT. Silence produces no bars on purpose.
- **Something misbehaves:** open the app and tap **Disable both effects**, or disable the module in your Xposed manager. [Recovery](docs/RECOVERY.md) also covers doing it over ADB.
- **Reporting a bug:** include the short output of `adb logcat -s YAAPMusicVisualizer` in a [bug report](https://github.com/juanmacasado/yaap-music-visualizer/issues/new/choose). The log never contains song titles.

## Development

Open the project in Android Studio or run `bash scripts/check-local.sh`. Start with [Building](docs/BUILDING.md), [Architecture](docs/ARCHITECTURE.md) and [Contributing](CONTRIBUTING.md). Changes are listed in the [changelog](CHANGELOG.md), and security issues go through [private reporting](SECURITY.md).

## License

[GPL-3.0-only](LICENSE). See [NOTICE](NOTICE) for attribution. YAAP, Android, Vector and Poweramp are separate projects and trademarks of their owners.
