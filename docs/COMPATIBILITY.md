# Compatibility and OTA checks

| Branch | Minimum evidence | What is still unknown |
| --- | --- | --- |
| [YAAP Android 15](https://github.com/yaap/frameworks_base/tree/9ab65f600375e61dc1426aee60b63480cd6461cd) | Source-based `NotificationMediaManager` alias, full UDFPS method signatures and older window-state fixture | Device APK verification and runtime behavior |
| [YAAP Android 16](https://github.com/yaap/frameworks_base/tree/5e14009d3ff7f8b8d4b80d317cddc246b63f3028) | Source-based window-state fixture and full UDFPS signatures | Device APK verification and runtime behavior |
| [YAAP Android 17](https://github.com/yaap/frameworks_base/tree/ce9ef34bf4908e6b57eefc914ce6f488a0c9b84d) | One OnePlus 12 build verified during development for lock screen artwork and pause/resume, with PIN and fingerprint checked in passive mode. Public alpha checked against that SystemUI APK. | Other OTA builds, PIN and fingerprint with artwork active, the public alpha at runtime, and per-route FFT behavior |

The device identifier is [YAAP's OnePlus 12 `waffle` product](https://github.com/yaap/device_oneplus_waffle). The bootstrapping code checks the fingerprint family rather than a dated build ID. It verifies required class, field and method signatures before it installs hooks. Known Android 15 and 16 differences are conditional. Required safety signals remain mandatory. The hook installer can use either verified shade attachment method and selects the full UDFPS handlers by signature. Missing optional media-art fields only affect that artwork source. The app never rewrites SystemUI or intercepts input for its overlay.

## Checking an OTA

Obtain `SystemUI.apk` locally from the build you want to check. On an already connected device, `adb shell pm path com.android.systemui` prints its path and `adb shell getprop ro.build.version.sdk` prints its SDK. Pull the APK from that path with `adb pull` or use a copy extracted from the OTA. Keep the APK local.

```bash
python3 scripts/check-reference.py /path/to/SystemUI.apk --sdk 37
```

Use SDK 35 for Android 15 and 36 for Android 16. The checker reads class definitions from DEX and compares them with `scripts/systemui-contract.json`, the same contract the module verifies at startup. It reports missing required and optional members. A static pass is a prerequisite for further testing. It cannot establish ART hook execution, view composition, biometric behavior or audio capture. After an OTA, open Vector and keep both effects off for the first runtime check.

## Runtime checklist

| Test | Expected behavior |
| --- | --- |
| Load with both effects off | No overlay or FFT capture. Normal sleep, wake, PIN and fingerprint. |
| Artwork only | Artwork shows while playing, leaves the original background on pause and returns on resume. |
| Track change and no artwork | Show the current track's cover when available. Leave the original background for a track without a readable cover. |
| PIN, fingerprint press, AOD, quick settings and unlock | Effects are hidden during these states. The fingerprint region is clear when the layer is allowed. |
| Lock screen privacy settings | Hiding notifications or lock screen media hides both effects. With sensitive content hidden, artwork and album colors still show. |
| Resolution change and rotation | Render only with valid, aligned sensor geometry. |
| Pulse only | Bars respond to locally played audio. Silence or unavailable FFT produces no fabricated bars. |
| Bluetooth, USB, Hi-Res or offload | Verify each route separately. The module does not switch audio routing. |
| Bass vibration | "Only while Pulse is shown" ticks only with Pulse on screen; "Whenever music plays" also ticks with the screen off or unlocked. Turning off media vibration in Android silences both. |
| Both effects | Artwork and FFT work together after the independent checks pass. |
