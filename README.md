# YAAP Music Visualizer

Full-screen lock screen album artwork and a real FFT visualizer for **YAAP on OnePlus 12 (`waffle`)**. This is an independent Xposed module. It requires a rooted device and a framework that supports the legacy Xposed API. Vector 2.2 with NeoZygisk 2.4 was used during development.

- Album artwork with live previews for blur and dimming in the English AMOLED settings screen.
- Independent Pulse effect with adjustable spectrum bars and optional album colors. It samples Android audio output, without capturing microphone audio.
- Both effects are off on a fresh installation. The module renders only on the awake lock screen during local playback, and keeps the fingerprint region clear. It follows Android's lock screen privacy settings: if the lock screen hides notifications or media, both effects stay off. Hiding sensitive notification content does not hide the artwork.

## Compatibility

| YAAP on OnePlus 12 | Status |
| --- | --- |
| Android 17 (API 37) | One development build verified on hardware for artwork, pause and resume. The public alpha passed the static check against that build. |
| Android 15 and 16 (API 35–36) | Compatibility paths based on YAAP source. Hardware validation is still needed. |
| Later Android versions | The runtime checks the available SystemUI interfaces and disables itself if a required interface is incompatible. Hardware validation is still needed. |

Other ROMs and devices are outside the support scope. The module checks for the YAAP `waffle` build family and recognizes builds without relying on an OTA date or build number. Compatibility with a new OTA still depends on its SystemUI implementation. See [Compatibility and OTA checks](docs/COMPATIBILITY.md) and [Recovery](docs/RECOVERY.md).

## Getting started

1. Download the signed `YAAP-Music-Visualizer-<version>.apk` from [GitHub Releases](../../releases). Each release includes the APK's SHA-256 checksum.
2. Open the APK on the phone. Set the module's scope to **SystemUI** (`com.android.systemui`) in Vector or your compatible framework. Follow the framework's instructions to reload SystemUI.
3. With both effects off, check that PIN and fingerprint unlock work. Enable **Full-screen album artwork** first and test with local playback. Test **Audio visualizer** separately.

The Android application ID is `io.github.juanmacasado.musicvisualizer`. Releases up to 0.3.0-alpha.2 used `dev.yaap.musicenhancer`. Android treats that as a different app, so disable it in Vector and uninstall it before installing a newer release. Updates within the same ID need the same signing certificate, so independently signed builds require reinstalling and reconfiguring the module.

Album artwork depends on what the player publishes to Android. Pulse requires a route that exposes FFT through Android's `Visualizer`. Direct, offload, USB and Bluetooth routes can behave differently. [Test coverage](docs/COMPATIBILITY.md#runtime-checklist) explains what has been verified.

[Build instructions](docs/BUILDING.md) · [Architecture](docs/ARCHITECTURE.md) · [Changelog](CHANGELOG.md) · [Contributing](CONTRIBUTING.md) · [Security](SECURITY.md)

Licensed under [GPL-3.0-only](LICENSE). See [NOTICE](NOTICE) for attribution and upstream references.
