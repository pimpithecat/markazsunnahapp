#!/usr/bin/env bash
# Publish app resource bundles to the `resources` branch of the fork.
#
#   scripts/publish-resources.sh
#
# Copies every app/src/main/assets/translations/*.pb.gz to the resource branch,
# bumps the `in` translation version, commits and pushes. The Android app reads
# the branch through raw.githubusercontent.com (see ApiConfig.MARKAZ_RESOURCES_ROOT).
set -euo pipefail
cd "$(dirname "$0")/.."

REMOTE=${RESOURCES_REMOTE:-git@github.com:pimpithecat/markazsunnahapp.git}
BRANCH=${RESOURCES_BRANCH:-resources}
TMP=$(mktemp -d)
trap 'rm -rf "$TMP"' EXIT

echo "== clone $BRANCH =="
git clone --quiet --branch "$BRANCH" --depth 1 "$REMOTE" "$TMP/resources"

echo "== copy translation bundles =="
mkdir -p "$TMP/resources/translations"
cp app/src/main/assets/translations/*.pb.gz "$TMP/resources/translations/"

echo "== bump versions =="
python3 - "$TMP/resources/inventory/versions/resources_versions.json" <<'PY'
import json, sys
path = sys.argv[1]
with open(path) as f:
    data = json.load(f)
translations = data.setdefault("translations", {})
translations["in"] = int(translations.get("in", 0)) + 1
for lang in ("ur", "bn", "fr", "en"):
    translations.setdefault(lang, 1)
with open(path, "w") as f:
    json.dump(data, f, separators=(",", ":"))
    f.write("\n")
print(data)
PY

cd "$TMP/resources"
if git diff --quiet && git diff --cached --quiet; then
    echo "Tidak ada perubahan."
    exit 0
fi

git add -A
git -c user.name=pimpithecat -c user.email=hi@pimpi.dev \
    commit -q -m "Update MarkazSunnah app resources"
git push origin "$BRANCH"
echo "Selesai: https://raw.githubusercontent.com/pimpithecat/markazsunnahapp/$BRANCH/"
