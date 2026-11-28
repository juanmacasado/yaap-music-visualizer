# Building

The supported build path uses **JDK 21**, Python 3.11 or later, Android SDK Platform 36, Android Build Tools 36.0.0 and the [official Xposed API 82](https://api.xposed.info/de/robv/android/xposed/api/82/api-82.jar). The SDK script uses Xposed for compilation only and verifies the JAR's SHA-256.

From the repository root, with the SDK already installed:

```bash
export ANDROID_HOME=/path/to/android-sdk
mkdir -p build/deps
curl -fsSL --proto '=https' \
  https://api.xposed.info/de/robv/android/xposed/api/82/api-82.jar \
  -o build/deps/api-82.jar
export XPOSED_API_JAR="$PWD/build/deps/api-82.jar"
sha256sum -c scripts/xposed-api-82.sha256

keytool -genkeypair -keystore build/debug.p12 -storetype PKCS12 \
  -storepass android -keypass android -alias androiddebugkey \
  -dname 'CN=YAAP Music Visualizer Debug' -keyalg RSA -keysize 2048 -validity 10000
export YME_SIGNING_KEY="$PWD/build/debug.p12"

bash scripts/check-local.sh
bash scripts/build-sdk.sh "$PWD/build/sdk-debug"
```

Create the debug key once, keep it private and reuse it for updates of your own debug builds. The last command requires a new output directory. The resulting APK is `build/sdk-debug/YAAP-Music-Visualizer.apk`. The build does not access a phone or start a Gradle daemon. CI verifies two builds with the same ephemeral key and tools, and checks that no Xposed implementation ships inside the APK.

The optional Gradle project uses AGP 9.1.0 and Gradle 9.3.1 or newer:

```bash
ANDROID_HOME=/path/to/android-sdk gradle -PxposedApiJar="$XPOSED_API_JAR" :app:assembleDebug :app:lintDebug
```

CI checks the SDK build and JVM tests. Android lint requires the optional Gradle path.

## Release APKs

Build an aligned, non-debuggable APK by running `YME_BUILD_TYPE=release bash scripts/build-sdk.sh "$PWD/build/sdk-release"`. For an older tag without release mode, use the current SDK build script in an extracted copy of that tag. Sign the unsigned APK locally with the project release key and its signing lineage. Keep the key and its password outside Git and CI.

```bash
tag=v0.3.0-alpha.1
apk="build/YAAP-Music-Visualizer-${tag#v}.apk"
"$ANDROID_HOME/build-tools/36.0.0/apksigner" sign \
  --ks "$RELEASE_KEYSTORE" --ks-key-alias yaap-music-visualizer \
  --ks-pass "file:$RELEASE_PASSWORD_FILE" --lineage "$RELEASE_LINEAGE" \
  --rotation-min-sdk-version 28 --v1-signing-enabled false --v2-signing-enabled false \
  --v3-signing-enabled true --v4-signing-enabled false \
  --out "$apk" build/sdk-release/YAAP-Music-Visualizer-unsigned.apk
bash scripts/check-release-apk.sh "$apk" "$tag"
```

APK signature scheme v3 supports the complete device support range, which starts at Android 15.

Add reviewed English notes in `docs/releases/<tag>.md`, pass **Verify** on `main` and push an annotated alpha or beta tag for the source commit. Stage the base64-encoded signed APK as two temporary `release-assets` environment secrets named `APK_PART_1` and `APK_PART_2`, in that order. Keep each part at or below 48 KiB, with no line breaks. Run **Publish signed APK** on `main` with the tag and APK SHA-256. After it succeeds, remove the temporary secrets. The workflow verifies the APK and publishes it with `SHA256SUMS`.
