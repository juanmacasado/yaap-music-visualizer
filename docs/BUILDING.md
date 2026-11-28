# Building

There are two build paths that produce the same app:

- **Gradle** for development: Android Studio, unit tests and Android lint.
- **SDK script** (`scripts/build-sdk.sh`) for release APKs. It calls the SDK tools directly and produces byte-identical APKs from the same source and tools. CI checks this on every change.

Both need **JDK 21** and Android SDK Platform 36 with Build Tools 36.0.0. The SDK script also needs Python 3.11 or later. The [Xposed API 82](https://api.xposed.info/de/robv/android/xposed/api/82/api-82.jar) is used for compilation only and is never packaged.

## Development with Gradle

Open the project in Android Studio, or run from the repository root:

```bash
export ANDROID_HOME=/path/to/android-sdk
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

The debug APK is `app/build/outputs/apk/debug/app-debug.apk`. Gradle resolves the Xposed API from `api.xposed.info`. To use the checksum-verified JAR like CI, fetch it first and pass `-PxposedApiJar="$XPOSED_API_JAR"`:

```bash
mkdir -p build/deps
curl -fsSL --proto '=https' \
  https://api.xposed.info/de/robv/android/xposed/api/82/api-82.jar \
  -o build/deps/api-82.jar
sha256sum -c scripts/xposed-api-82.sha256
export XPOSED_API_JAR="$PWD/build/deps/api-82.jar"
```

`./gradlew spotlessApply` formats Java with google-java-format (AOSP style) and tidies the other text files. `bash scripts/check-local.sh` runs the same checks as the Gradle job in CI, including the format check, plus the packaging check. Unit tests live in `app/src/test` and run on the JVM against Android stubs, so code that touches Android at class construction fails there.

## Reproducible SDK build

With `XPOSED_API_JAR` set as above and a debug key created once:

```bash
keytool -genkeypair -keystore build/debug.p12 -storetype PKCS12 \
  -storepass android -keypass android -alias androiddebugkey \
  -dname 'CN=YAAP Music Visualizer Debug' -keyalg RSA -keysize 2048 -validity 10000
export YME_SIGNING_KEY="$PWD/build/debug.p12"
bash scripts/build-sdk.sh "$PWD/build/sdk-debug"
```

Keep the debug key private and reuse it for updates of your own debug builds. The command needs a new output directory and produces `build/sdk-debug/YAAP-Music-Visualizer.apk`. The script reads the application ID, SDK levels and version from `app/build.gradle`, so both paths stay in sync. CI builds twice with the same ephemeral key and compares the results, and checks that no Xposed implementation ships inside the APK.

## Release APKs

Releases are signed locally. The release key, its password and the signing lineage stay outside Git and CI. CI checks the signed APK against the tagged source before anything becomes public.

1. Add reviewed English notes in `docs/releases/<tag>.md`, pass **Verify** on `main` and push an annotated alpha or beta tag for that commit.
2. Get the unsigned APK for the tag commit. Each **Verify** run on `main` keeps it for 30 days as the `YAAP-Music-Visualizer-unsigned-<commit>` artifact. You can also build it with `YME_BUILD_TYPE=release bash scripts/build-sdk.sh "$PWD/build/sdk-release"`.
3. Sign it and attach it to a draft prerelease. Then start **Publish signed APK** on `main` with the tag and the signed APK's SHA-256.

```bash
tag=v0.3.0-alpha.1
commit=$(git rev-parse "$tag^{commit}")
gh run download -n "YAAP-Music-Visualizer-unsigned-$commit" -D build/ci-release
apk="build/YAAP-Music-Visualizer-${tag#v}.apk"
"$ANDROID_HOME/build-tools/36.0.0/apksigner" sign \
  --ks "$RELEASE_KEYSTORE" --ks-key-alias yaap-music-visualizer \
  --ks-pass "file:$RELEASE_PASSWORD_FILE" --lineage "$RELEASE_LINEAGE" \
  --rotation-min-sdk-version 28 --v1-signing-enabled false --v2-signing-enabled false \
  --v3-signing-enabled true --v4-signing-enabled false \
  --out "$apk" build/ci-release/YAAP-Music-Visualizer-unsigned.apk
bash scripts/check-release-apk.sh "$apk" "$tag"
gh release create "$tag" "$apk" --draft --prerelease --verify-tag --title "YAAP Music Visualizer ${tag#v}"
gh workflow run release.yml --ref main -f tag="$tag" -f sha256="$(sha256sum "$apk" | cut -d ' ' -f 1)"
```

APK signature scheme v3 supports the complete device support range, which starts at Android 15.

The workflow rebuilds the unsigned APK from the tag with the current build script and requires the signed APK to contain exactly the same files (`scripts/compare-apk-content.py`). It also checks the signing certificate, version and alignment, then adds `SHA256SUMS` and publishes the prerelease. If a check fails, the release stays a draft. The draft must contain only the APK. There is no size limit and no APK passes through repository secrets.
