#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-3.0-only
set -euo pipefail
project_dir=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)
cd "$project_dir"
command -v java >/dev/null
command -v javac >/dev/null
check_dir=${CHECK_OUTPUT_DIR:-$project_dir/build/local-check}
mkdir -p "$check_dir/core" "$check_dir/android"
javac --release 17 -Xlint:all -d "$check_dir/core" app/src/main/java/dev/yaap/musicenhancer/core/*.java tests/CoreTests.java tests/ParseSources.java
java -cp "$check_dir/core" CoreTests
java -cp "$check_dir/core" ParseSources app/src/main/java
sdk_dir=${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}
if [[ -n "$sdk_dir" && -f "$sdk_dir/platforms/android-36/android.jar" ]]; then
    if [[ -n ${XPOSED_API_JAR:-} ]]; then
        [[ -f "$XPOSED_API_JAR" ]]
        mapfile -t complete_sources < <(find app/src/main/java -name '*.java' -print | sort)
        classpath="$sdk_dir/platforms/android-36/android.jar:$XPOSED_API_JAR"
        javac --release 17 -Xlint:all -Werror -cp "$classpath" -d "$check_dir/android" "${complete_sources[@]}" tests/EntryPointBootTest.java tests/LockscreenStateTest.java
        java -cp "$check_dir/android:$classpath" EntryPointBootTest
        java -cp "$check_dir/android:$classpath" dev.yaap.musicenhancer.hooks.LockscreenStateTest
    fi
    mapfile -t source_files < <(find app/src/main/java -name '*.java' ! -name EntryPoint.java -print | sort)
    javac --release 17 -Xlint:all -Werror -cp "$sdk_dir/platforms/android-36/android.jar" -d "$check_dir/android" "${source_files[@]}"
    printf '%s
' 'PASS: Android classes type-checked; EntryPoint excluded (requires real Xposed API).'
else
    printf '%s
' 'SKIP: Android class checks require an already installed SDK 36 (set ANDROID_HOME).'
fi
python3 scripts/check-packaging.py
