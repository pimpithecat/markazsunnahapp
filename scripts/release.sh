#!/usr/bin/env bash
# Builds the Play Store artefacts for the version in app/build.gradle.kts:
#
#   app/build/outputs/bundle/release/1.0.0-release.aab   → upload to Play
#   app/build/outputs/apk/release/1.0.0-release.apk      → phone check
#
# Signing uses keystore.properties (git-ignored). Keep the .jks backed up.
set -euo pipefail
cd "$(dirname "$0")/.."

if [ ! -f keystore.properties ]; then
    echo "keystore.properties is missing: copy keystore.properties.example and fill it in." >&2
    exit 1
fi

./gradlew :app:bundleRelease :app:assembleRelease

SDK="${ANDROID_HOME:-$HOME/Android/Sdk}"
BUILD_TOOLS="$(ls -d "$SDK"/build-tools/* | sort -V | tail -1)"
AAB=$(ls app/build/outputs/bundle/release/*.aab | head -1)
APK=$(ls app/build/outputs/apk/release/*.apk | head -1)

echo "Signed by:"
"$BUILD_TOOLS/apksigner" verify --print-certs "$APK" | grep -E "SHA-256|DN:" | sed 's/^/  /'
echo
"$BUILD_TOOLS/aapt" dump badging "$APK" | grep -E "^package:|^targetSdkVersion" | sed 's/^/  /'
echo
ls -la "$AAB" "$APK" | awk '{printf "  %6.1f MB  %s\n", $5/1048576, $9}'
