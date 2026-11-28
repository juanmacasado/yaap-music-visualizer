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
