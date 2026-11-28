# Contributing

Run `bash scripts/check-local.sh` (see [Building](docs/BUILDING.md)) and describe the tested Android version, device codename and scope of the change. For changes to SystemUI hooks, explain how required safety signals remain verified and include a static check on a relevant APK kept locally. For hardware reports, use the [runtime checklist](docs/COMPATIBILITY.md#runtime-checklist).

Format the code with `./gradlew spotlessApply` before committing. CI rejects unformatted Java (google-java-format, AOSP style). Add user-visible changes to the Unreleased section of [CHANGELOG.md](CHANGELOG.md). Keep changes focused. Use English for code comments, UI labels, issues, pull requests and release notes. Do not attach full SystemUI APKs, signing keys, unredacted logs, account names, device serials or media titles. Include the shortest redacted log excerpt that demonstrates the failure.
