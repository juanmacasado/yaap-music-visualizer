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

To make a signed production APK in a future release, use `:app:assembleRelease` and sign the output with a dedicated release key. Private keys and passwords belong outside Git. The initial public prerelease ships source. CI checks the SDK build and JVM tests. Android lint requires the optional Gradle path.

## Source prereleases

Add reviewed English notes in `docs/releases/<tag>.md`, pass the **Verify** workflow on `main`, then push an annotated alpha or beta tag for that commit. Run **Publish source prerelease** on `main` with the existing tag. GitHub Actions authors the prerelease and GitHub provides the source archives. The workflow does not need signing keys.
