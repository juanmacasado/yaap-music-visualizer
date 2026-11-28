#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-3.0-only
# Runs the same checks as the Gradle job in CI. Requires ANDROID_HOME (or local.properties).
set -euo pipefail
project_dir=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)
cd "$project_dir"
gradle_args=()
if [[ -n ${XPOSED_API_JAR:-} ]]; then
    [[ -f "$XPOSED_API_JAR" ]]
    gradle_args+=("-PxposedApiJar=$XPOSED_API_JAR")
fi
./gradlew "${gradle_args[@]}" spotlessCheck :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
python3 scripts/check-packaging.py
