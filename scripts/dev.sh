#!/usr/bin/env bash
# Mode "dev" untuk Markaz Sunnah: setiap kali file di app/src berubah, build
# incremental, install ulang APK, lalu buka aplikasinya lagi.
#
#   scripts/dev.sh                 mulai watch mode
#   scripts/dev.sh --clear         hapus data aplikasi dulu (onboarding muncul lagi)
#   scripts/dev.sh --skip-onboarding  lewati onboarding otomatis setelah launch
#
# Ini bukan hot reload seperti `npm run dev`. Android/Compose tidak punya hot
# reload lewat CLI; yang terdekat adalah Live Edit di Android Studio. Skrip ini
# memberi siklus build+install cepat (biasanya 10-30 detik tergantung perubahan).
set -euo pipefail
cd "$(dirname "$0")/.."

SDK=${ANDROID_HOME:-$HOME/Android/Sdk}
ADB=$SDK/platform-tools/adb
APP_ID=com.markazsunnah.app.debug
ACTIVITY=com.alfaazplus.sunnah.ui.activities.MainActivity

clear_data=0
skip_onboarding=0
for arg in "$@"; do
    case $arg in
        --clear) clear_data=1 ;;
        --skip-onboarding) skip_onboarding=1 ;;
        *) echo "unknown option: $arg" >&2; exit 2 ;;
    esac
done

[ -x "$ADB" ] || { echo "adb not found at $ADB (set ANDROID_HOME)" >&2; exit 1; }
command -v inotifywait >/dev/null || {
    echo "inotifywait tidak ditemukan. Install inotify-tools." >&2
    exit 1
}

latest_apk() {
    find app/build/outputs/apk/debug -name '*.apk' -printf '%T@ %p\n' 2>/dev/null \
        | sort -nr | head -1 | cut -d' ' -f2-
}

skip_onboarding_if_needed() {
    [ "$skip_onboarding" = 1 ] || return 0

    sleep 2
    "$ADB" shell dumpsys activity activities 2>/dev/null | grep -q "OnboardingActivity" || return 0

    size=$("$ADB" shell wm size | tr -d '\r' | awk -F'[: x]+' '/Physical size/ {print $4" "$5}')
    w=${size%% *}; h=${size##* }
    [ -n "$w" ] && [ -n "$h" ] || return 0

    "$ADB" shell input tap $((w * 86 / 100)) $((h * 8 / 100))
    sleep 2
    echo "Onboarding dilewati."
}

echo "== Build awal =="
./gradlew :app:assembleDebug --console=plain

echo "== Menyiapkan emulator =="
"$PWD/scripts/try-on-pc.sh" --no-build

if [ "$clear_data" = 1 ]; then
    echo "== Menghapus data aplikasi =="
    "$ADB" shell pm clear "$APP_ID" >/dev/null
    "$ADB" shell am start -W -n "$APP_ID/$ACTIVITY" >/dev/null
fi

skip_onboarding_if_needed

echo
echo "== Watch mode aktif =="
echo "Edit file di app/src; setiap perubahan akan di-build dan di-install ulang."
echo "Tekan Ctrl+C untuk berhenti."
echo

inotifywait -q -m -r \
    -e close_write,create,delete,move \
    app/src app/build.gradle.kts build.gradle.kts settings.gradle.kts gradle/libs.versions.toml \
| while IFS= read -r changed; do
    # Gabungkan perubahan yang berdekatan (editor sering menulis beberapa event).
    while IFS= read -r -t 0.4 extra; do
        changed=$extra
    done

    echo
    echo ">> $changed"
    echo ">> build…"

    if ! ./gradlew :app:assembleDebug --console=plain; then
        echo ">> build gagal; menunggu perubahan berikutnya."
        continue
    fi

    apk=$(latest_apk)
    if [ -z "$apk" ] || [ ! -f "$apk" ]; then
        echo ">> APK tidak ditemukan."
        continue
    fi

    echo ">> install $apk"
    if ! "$ADB" install -r "$apk" >/dev/null; then
        echo ">> install gagal."
        continue
    fi

    "$ADB" shell am start -W -n "$APP_ID/$ACTIVITY" >/dev/null
    echo ">> aplikasi dibuka kembali."
    skip_onboarding_if_needed
done
