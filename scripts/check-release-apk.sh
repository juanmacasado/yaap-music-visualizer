#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-3.0-only
set -euo pipefail
export LC_ALL=C
apk=${1:?Pass the signed APK path}
tag=${2:?Pass the Git release tag}
sdk_dir=${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}
tools_dir=${sdk_dir:?Set ANDROID_HOME}/build-tools/36.0.0
project_dir=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)
expected_signer=23b5f353ca2bfa964cbf6fa2257364c3993313742e3dca7a66f2ab5c8de3a52e
certs=$("$tools_dir/apksigner" verify --verbose --print-certs --Werr "$apk")
actual_signer=$(sed -n 's/^Signer #1 certificate SHA-256 digest: //p' <<< "$certs")
[[ "$actual_signer" == "$expected_signer" ]]
grep -Fx 'Number of signers: 1' <<< "$certs"
"$tools_dir/zipalign" -c 4 "$apk"
badging=$("$tools_dir/aapt2" dump badging "$apk")
package_line=$(sed -n '/^package: /p' <<< "$badging")
[[ "$package_line" == "package: name='io.github.juanmacasado.musicvisualizer' "* ]]
[[ "$package_line" == *" versionName='${tag#v}' "* ]]
grep -Fx "application-label:'YAAP Music Visualizer'" <<< "$badging"
if grep -q '^application-debuggable' <<< "$badging"; then
    printf 'The release APK must not be debuggable.\n' >&2
    exit 1
fi
python3 "$project_dir/scripts/check-apk.py" "$apk"
printf 'PASS: release identity, signing certificate and APK alignment\n'
