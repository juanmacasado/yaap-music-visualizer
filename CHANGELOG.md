# Changelog

Notable changes to YAAP Music Visualizer. Versions follow [Semantic Versioning](https://semver.org/); release notes for each tag are in [docs/releases](docs/releases).

## Unreleased

## 0.4.0-alpha.3 – 2026-12-08

### Changed

- The album color now matches the color of Android's media player, such as its play and pause button. Like the player, it comes from Material You: a seed color picked from the artwork and the light tone of its palette. Before, it was an average of the artwork's most colorful pixels.

## 0.4.0-alpha.2 – 2026-12-08

### Changed

- Blur goes up to 200 %, twice the previous maximum, for a softer background. The default stays at 100 %.

## 0.4.0-alpha.1 – 2026-12-08

### Added

- Nine Pulse styles: solid bars, fading blocks, neon glow, analog meter, minimal wave, sparkles, Matrix, particles and waveform. They follow the Pulse visualizer of AxionAOSP, crDroid and Lunaris AOSP, as shipped in Infinity X.
- Bass vibration: a light tick on bass beats, only while Pulse is shown or whenever music plays. It follows Android's media vibration setting.
- Pulse color modes: album artwork, system accent, lava lamp and custom color. The "Match album colors" switch becomes the album artwork mode; existing settings carry over.

### Changed

- Recommended defaults once the effects are enabled: full blur, 45 % dimming, 32 solid bars 280 dp high at the bottom edge, 15 updates per second and album colors. Both effects still start off. Settings you changed keep their values; settings you never touched take the new defaults. If SystemUI cannot read the settings, both effects stay off.

## 0.3.0-alpha.4 – 2026-11-30

### Fixed

- Artwork and Pulse no longer flicker every second with players that publish their playback position often, such as YouTube and AntennaPod. The same song was taken for a new one on every update.

## 0.3.0-alpha.3 – 2026-11-28

### Changed

- The package ID is now `io.github.juanmacasado.musicvisualizer`. Disable and uninstall `dev.yaap.musicenhancer` (0.3.0-alpha.2 and earlier) before installing.
- New launcher icon.
- Settings are excluded from cloud backup and device transfer.
- Settings texts are string resources, ready for translation.
- README rewritten with requirements, troubleshooting and an unofficial-project notice.

### Development

- Gradle with wrapper for development and Android Studio. Unit tests (JUnit), Android lint and a format check (google-java-format, AOSP style) run in CI.
- Each setting is declared once with its key, default and range.
- Everything used from SystemUI is declared in one contract, verified at startup and exported for the static OTA check.
- The lock screen safety decision is plain Java with unit tests.
- Issue and pull request templates, and Dependabot for actions and Gradle plugins.

## 0.3.0-alpha.2 – 2026-11-28

### Added

- Artwork and Pulse follow the lock screen privacy settings. Hiding sensitive notification content keeps the artwork.

### Fixed

- Artwork URIs are opened only when the player itself may read them.
- Each Pulse bar reads its own frequency range; low bars no longer move in pairs.
- After an FFT failure, Pulse waits 30 seconds before retrying, also across screen off and on.

### Development

- Releases are published from a draft after CI checks the signed APK against a rebuild of the tagged source.

## 0.3.0-alpha.1 – 2026-11-28

First public prerelease: full-screen lock screen album artwork and an FFT visualizer for YAAP on OnePlus 12.
