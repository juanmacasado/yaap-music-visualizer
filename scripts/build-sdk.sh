#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-3.0-only
set -euo pipefail
export LC_ALL=C TZ=UTC PYTHONDONTWRITEBYTECODE=1
project_dir=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)
cd "$project_dir"
sdk_dir=${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}
build_dir=${1:?Usage: build-sdk.sh /absolute/path/to/new-output-directory}
api_jar=${XPOSED_API_JAR:?Point XPOSED_API_JAR to the official Xposed API 82 jar}
build_type=${YME_BUILD_TYPE:-debug}
aapt_flags=()
case "$build_type" in
    debug)
        signing_key=${YME_SIGNING_KEY:?Point YME_SIGNING_KEY to the local debug keystore}
        [[ -f "$signing_key" ]]
        aapt_flags+=(--debug-mode)
        ;;
    release) ;;
    *) printf 'Unsupported build type: %s\n' "$build_type" >&2; exit 1 ;;
esac

# Read application/version settings from the Gradle project so both build paths agree.
settings_text=$(python3 -c '
from pathlib import Path
import re
gradle = Path("app/build.gradle").read_text()
for name in ["applicationId", "compileSdk", "buildToolsVersion", "minSdk", "targetSdk", "versionCode", "versionName"]:
    value = re.search(rf"^\s*{name} +(?:\x27([^\x27]+)\x27|(\d+))\s*$", gradle, re.MULTILINE)
    if value is None:
        raise SystemExit(f"Missing literal {name} in app/build.gradle")
    print(value.group(1) or value.group(2))
')
mapfile -t settings <<< "$settings_text"
[[ ${#settings[@]} == 7 && -n "$sdk_dir" && "$build_dir" = /* ]]
tools_dir=$sdk_dir/build-tools/${settings[2]}
android_jar=$sdk_dir/platforms/android-${settings[1]}/android.jar
[[ -f "$android_jar" && -f "$api_jar" ]]
[[ $(sha256sum "$api_jar" | cut -d ' ' -f 1) == f48c635f1c7469fdec0e00ad2ea0b7a6b2f5b55065784a35b7ca3a84615e8e25 ]]
mkdir -- "$build_dir"
mkdir -- "$build_dir/classes" "$build_dir/dex" "$build_dir/gen"

# Resources first: aapt2 generates R.java for the Java sources.
python3 - "$build_dir/AndroidManifest.xml" "${settings[0]}" <<'PY'
import sys
from pathlib import Path
manifest = Path('app/src/main/AndroidManifest.xml').read_text()
Path(sys.argv[1]).write_text(manifest.replace('<manifest ', f'<manifest package="{sys.argv[2]}" ', 1))
PY
"$tools_dir/aapt2" compile --dir app/src/main/res -o "$build_dir/resources.zip"
"$tools_dir/aapt2" link -I "$android_jar" --manifest "$build_dir/AndroidManifest.xml" \
    --min-sdk-version "${settings[3]}" --target-sdk-version "${settings[4]}" \
    --version-code "${settings[5]}" --version-name "${settings[6]}" "${aapt_flags[@]}" \
    -A app/src/main/assets --java "$build_dir/gen" -o "$build_dir/resources.apk" "$build_dir/resources.zip"

mapfile -d '' -t sources < <(find app/src/main/java "$build_dir/gen" -name '*.java' -print0 | sort -z)
javac --release 17 -Xlint:all -Werror -cp "$android_jar:$api_jar" -d "$build_dir/classes" "${sources[@]}"
mapfile -d '' -t bytecode < <(find "$build_dir/classes" -name '*.class' -print0 | sort -z)
"$tools_dir/d8" "--$build_type" --min-api "${settings[3]}" --lib "$android_jar" --classpath "$api_jar" \
    --output "$build_dir/dex" "${bytecode[@]}"
python3 - "$build_dir" <<'PY'
import sys
from pathlib import Path
from zipfile import ZIP_DEFLATED, ZipFile, ZipInfo
build = Path(sys.argv[1])
with ZipFile(build / 'resources.apk') as resources, ZipFile(build / 'unaligned.apk', 'w') as apk:
    for name in sorted(resources.namelist()):
        item = ZipInfo(name)
        item.compress_type = resources.getinfo(name).compress_type
        apk.writestr(item, resources.read(name))
    for source in sorted((build / 'dex').glob('classes*.dex')):
        item = ZipInfo(source.name)
        item.compress_type = ZIP_DEFLATED
        apk.writestr(item, source.read_bytes())
PY
"$tools_dir/zipalign" -f 4 "$build_dir/unaligned.apk" "$build_dir/aligned.apk"
if [[ "$build_type" == release ]]; then
    mv -- "$build_dir/aligned.apk" "$build_dir/YAAP-Music-Visualizer-unsigned.apk"
    python3 scripts/check-apk.py "$build_dir/YAAP-Music-Visualizer-unsigned.apk"
    sha256sum "$build_dir/YAAP-Music-Visualizer-unsigned.apk"
    exit 0
fi

"$tools_dir/apksigner" sign --ks "$signing_key" --ks-key-alias androiddebugkey --ks-pass pass:android \
    --key-pass pass:android --v1-signing-enabled false --v2-signing-enabled true --v3-signing-enabled true \
    --v4-signing-enabled false --out "$build_dir/YAAP-Music-Visualizer.apk" "$build_dir/aligned.apk"
"$tools_dir/zipalign" -c 4 "$build_dir/YAAP-Music-Visualizer.apk"
"$tools_dir/apksigner" verify --verbose --print-certs "$build_dir/YAAP-Music-Visualizer.apk"
python3 scripts/check-apk.py "$build_dir/YAAP-Music-Visualizer.apk"
sha256sum "$build_dir/YAAP-Music-Visualizer.apk"
