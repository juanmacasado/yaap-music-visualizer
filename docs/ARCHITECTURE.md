# Architecture

- `hooks` performs typed structural checks before registering lifecycle callbacks. It observes YAAP's existing SystemUI code and does not replace implementation methods. It hides the overlay promptly at a safety boundary and schedules rendering after the originating callback returns.
- `media` follows SystemUI's selected active media controller. Album artwork can come from Android metadata or the image associated with the same player, session, user and track in the native media notification. Image decoding is bounded and runs off the UI thread.
- `ui` mounts a dedicated, non-interactive overlay below the lock screen content and above the backing scrim. Hiding it exposes the original wallpaper. A transparent region covers the optical fingerprint sensor and its margin.
- `audio` uses Android's output `Visualizer` to read packed FFT samples. It supports output mix capture and an experimental player-session path. Capture stops when playback or eligibility ends. The settings app does not request recording or network permissions.
- `config` provides a read-only snapshot to the SystemUI UID. Preferences stay in the settings app. The artwork preview uses a built-in sample and never reads a personal cover image. Settings launch in English.

The project design was informed by [YAAP SystemUI](https://github.com/yaap/frameworks_base), [crDroid Pulse](https://github.com/crdroidandroid/android_frameworks_base/commit/36f65dd6fe33), [Oxygen Customizer](https://github.com/DHD2280/Oxygen-Customizer), [Vector](https://github.com/JingMatrix/Vector) and the [Android Visualizer API](https://developer.android.com/reference/android/media/audiofx/Visualizer). No ROM, Xposed framework binary, music or personal diagnostic data is distributed here.
