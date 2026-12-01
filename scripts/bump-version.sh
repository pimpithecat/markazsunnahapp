#!/usr/bin/env bash
# Sets versionName and versionCode in app/build.gradle.kts.
#
#   scripts/bump-version.sh 1.0.0 1
#
# versionCode must always increase for every Play upload, including failed uploads.
set -euo pipefail

NAME=${1:?usage: bump-version.sh <versionName e.g. 1.0.0> <versionCode e.g. 1>}
CODE=${2:?usage: bump-version.sh <versionName e.g. 1.0.0> <versionCode e.g. 1>}
[[ $NAME =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]] || { echo "versionName must look like 1.0.0, got '$NAME'" >&2; exit 1; }
[[ $CODE =~ ^[0-9]+$ ]] || { echo "versionCode must be a whole number, got '$CODE'" >&2; exit 1; }

ROOT=$(cd "$(dirname "$0")/.." && pwd)
cd "$ROOT"

perl -pi -e "s/versionCode = \d+/versionCode = $CODE/; s/versionName = \"[^\"]+\"/versionName = \"$NAME\"/" \
    app/build.gradle.kts

echo "Version is now $NAME ($CODE):"
grep -Hn "versionCode\|versionName" app/build.gradle.kts
