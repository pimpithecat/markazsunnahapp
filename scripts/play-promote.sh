#!/usr/bin/env bash
# Promotes a completed release from one Play track to another without rebuilding.
#
#   scripts/play-promote.sh internal production 0.1
#   scripts/play-promote.sh internal production
#
# By default the versionCode in app/build.gradle.kts is promoted. Set
# PROMOTE_VERSION_CODE to override it. The script waits up to 5 minutes for that
# version to finish processing in the source track.
set -euo pipefail

package=id.markazsunnah.app
from_track=${1:-internal}
to_track=${2:-production}
fraction=${3:-}

: "${ACCESS_TOKEN:?ACCESS_TOKEN is not set (the workflow mints it from PLAY_SERVICE_ACCOUNT_JSON)}"
command -v jq >/dev/null || { echo "play-promote: jq is required" >&2; exit 1; }

if [ -n "$fraction" ]; then
    awk -v f="$fraction" 'BEGIN { exit !(f + 0 > 0 && f + 0 <= 1) }' || {
        echo "play-promote: rollout fraction must be > 0 and <= 1, got '$fraction'" >&2
        exit 1
    }
fi

want_code=${PROMOTE_VERSION_CODE:-}
if [ -z "$want_code" ] && [ -f app/build.gradle.kts ]; then
    want_code=$(sed -n 's/.*versionCode = \([0-9]*\).*/\1/p' app/build.gradle.kts | head -1)
fi

api="https://androidpublisher.googleapis.com/androidpublisher/v3/applications/$package"
auth=(-H "Authorization: Bearer $ACCESS_TOKEN" -H "Content-Type: application/json")

edit=""
release=""
status="missing"

cleanup() {
    if [ -n "$edit" ] && [ "$edit" != "null" ]; then
        curl -fsS -X DELETE "${auth[@]}" "$api/edits/$edit" >/dev/null 2>&1 || true
    fi
}
trap cleanup EXIT

for attempt in $(seq 1 30); do
    edit=$(curl -fsS -X POST "${auth[@]}" "$api/edits" | jq -r .id)
    [ -n "$edit" ] && [ "$edit" != "null" ] || {
        echo "play-promote: could not open a Play edit" >&2
        exit 1
    }

    track=$(curl -fsS "${auth[@]}" "$api/edits/$edit/tracks/$from_track" || true)
    if [ -z "$track" ]; then
        status="track-unavailable"
    elif [ -n "$want_code" ]; then
        status=$(jq -r --arg vc "$want_code" \
            '(.releases // []) | map(select((.versionCodes // []) | index($vc))) | (.[0].status // "missing")' \
            <<<"$track")
        release=$(jq -c --arg vc "$want_code" \
            '(.releases // []) | map(select((.versionCodes // []) | index($vc))) | map(select(.status == "completed")) | .[0] // empty' \
            <<<"$track")
    else
        release=$(jq -c '(.releases // []) | map(select(.status == "completed")) | max_by((.versionCodes // []) | max // 0)' <<<"$track")
        status=$(jq -r '(.releases // []) | map(select(.status == "completed")) | max_by((.versionCodes // []) | max // 0) | .status // "missing"' <<<"$track")
    fi

    if [ -n "$release" ]; then
        break
    fi

    echo "play-promote: versionCode ${want_code:-newest} is $status in $from_track (attempt $attempt/30)"
    cleanup
    edit=""
    sleep 10
done

if [ -z "$release" ]; then
    echo "play-promote: versionCode ${want_code:-newest} is not completed in $from_track yet" >&2
    exit 1
fi

release=$(jq -c 'del(.status, .userFraction)' <<<"$release")
versions=$(jq -r '.versionCodes | join(", ")' <<<"$release")

if [ -z "$fraction" ] || [ "$fraction" = "1" ] || [ "$fraction" = "1.0" ]; then
    body=$(jq -c --arg track "$to_track" --argjson release "$release" \
        '{track: $track, releases: [$release + {status: "completed"}]}')
else
    body=$(jq -c --arg track "$to_track" --argjson release "$release" --argjson fraction "$fraction" \
        '{track: $track, releases: [$release + {status: "inProgress", userFraction: $fraction}]}')
fi

curl -fsS -X PUT "${auth[@]}" -d "$body" "$api/edits/$edit/tracks/$to_track" >/dev/null
curl -fsS -X POST "${auth[@]}" "$api/edits/$edit:commit" >/dev/null
edit=""
trap - EXIT

echo "Promoted versionCode $versions from $from_track to $to_track${fraction:+ (rollout $fraction)}."
