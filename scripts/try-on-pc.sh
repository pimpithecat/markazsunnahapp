#!/usr/bin/env bash
# Menjalankan build debug Markaz Sunnah di emulator Android PC ini.
# Diadaptasi dari ~/code/salat-app/scripts/try-on-pc.sh.
#
#   scripts/try-on-pc.sh              build, nyalakan emulator, install, buka
#   scripts/try-on-pc.sh --no-build   install APK yang sudah ada
#   scripts/try-on-pc.sh --headless   tanpa jendela (untuk screenshot/smoke test)
#   scripts/try-on-pc.sh --screenshot ambil screenshot ke /tmp setelah app terbuka
#   scripts/try-on-pc.sh --stop       matikan emulator
#
# AVD: memakai AVD yang sudah ada (termasuk yang dibuat Android Studio di
# ~/.config/.android/avd), atau membuat "markazsunnah" dari system image x86_64.
# Override dengan MARKAZ_AVD=<nama>, MARKAZ_IMAGE=<sdk package>, MARKAZ_GPU=<mode>.
set -euo pipefail
cd "$(dirname "$0")/.."

SDK=${ANDROID_HOME:-$HOME/Android/Sdk}
ADB=$SDK/platform-tools/adb
EMULATOR=$SDK/emulator/emulator
AVDMANAGER=$SDK/cmdline-tools/latest/bin/avdmanager
AVD=${MARKAZ_AVD:-}
APP_ID=com.markazsunnah.app.debug
ACTIVITY=com.alfaazplus.sunnah.ui.activities.MainActivity
LOG=${TMPDIR:-/tmp}/markazsunnah-emulator.log
SHOT=${TMPDIR:-/tmp}/markazsunnah-home.png

[ -x "$ADB" ] || { echo "adb not found at $ADB (set ANDROID_HOME)" >&2; exit 1; }
[ -x "$EMULATOR" ] || { echo "emulator not found at $EMULATOR (set ANDROID_HOME)" >&2; exit 1; }

build=1
headless=0
screenshot=0
skip_onboarding=0
for arg in "$@"; do
    case $arg in
        --no-build) build=0 ;;
        --headless) headless=1 ;;
        --screenshot) screenshot=1; headless=1 ;;
        --skip-onboarding) skip_onboarding=1 ;;
        --stop)
            "$ADB" -s emulator-5554 emu kill >/dev/null 2>&1 || pkill -f "qemu-system.*${AVD:-emulator}" || true
            echo "emulator stopped"
            exit 0
            ;;
        *) echo "unknown option: $arg" >&2; exit 2 ;;
    esac
done

# --- 1. Cari AVD yang layak dipakai -----------------------------------------
avd_dirs=("${ANDROID_AVD_HOME:-}" "$HOME/.config/.android/avd" "$HOME/.android/avd")
find_avd() {
    avd_dir=""
    for d in "${avd_dirs[@]}"; do
        if [ -n "$d" ] && [ -f "$d/$1.ini" ]; then avd_dir=$d; return 0; fi
    done
    return 1
}

if [ -n "$AVD" ]; then
    find_avd "$AVD" || { echo "AVD '$AVD' (MARKAZ_AVD) tidak ditemukan." >&2; exit 1; }
elif find_avd markazsunnah; then
    AVD=markazsunnah
else
    AVD=""
    for d in "${avd_dirs[@]}"; do
        [ -n "$d" ] || continue
        for ini in "$d"/*.ini; do
            [ -f "$ini" ] || continue
            AVD=$(basename "$ini" .ini); avd_dir=$d; break 2
        done
    done
fi

if [ -z "$AVD" ]; then
    AVD=markazsunnah
    image=${MARKAZ_IMAGE:-$(find "$SDK/system-images" -type d -name x86_64 2>/dev/null | head -1 \
        | sed "s|$SDK/system-images/||; s|/|;|g")}
    [ -n "$image" ] || {
        echo "Tidak ada system image x86_64 di $SDK/system-images." >&2
        echo "Install lewat Android Studio Device Manager atau sdkmanager." >&2
        exit 1
    }
    echo "Membuat AVD '$AVD' dari $image"
    echo no | "$AVDMANAGER" create avd -n "$AVD" -k "$image" -d pixel_7 --force
    for d in "$HOME/.config/.android/avd" "$HOME/.android/avd" "${ANDROID_AVD_HOME:-}"; do
        if [ -n "$d" ] && [ -f "$d/$AVD.ini" ]; then avd_dir=$d; break; fi
    done
    [ -n "$avd_dir" ] || { echo "AVD dibuat tetapi .ini-nya tidak ditemukan." >&2; exit 1; }
fi

# --- 2. Nyalakan emulator ----------------------------------------------------
# emulator -list-avds tidak melihat AVD di ~/.config/.android/avd; jadi arahkan
# ANDROID_AVD_HOME ke folder tempat AVD ditemukan.
if ! "$ADB" devices | grep -q "^emulator-5554[[:space:]].*device"; then
    args=(-avd "$AVD" -no-snapshot -no-boot-anim -no-audio -gpu "${MARKAZ_GPU:-host}")
    [ "$headless" = 1 ] && args+=(-no-window)
    echo "Menyalakan $AVD (boot pertama bisa 1-2 menit)…"
    ANDROID_AVD_HOME="$avd_dir" nohup "$EMULATOR" "${args[@]}" >"$LOG" 2>&1 &
    ready=0
    for _ in $(seq 1 300); do
        if [ "$("$ADB" -s emulator-5554 shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = "1" ]; then
            ready=1
            break
        fi
        sleep 2
    done
    [ "$ready" = 1 ] || {
        echo "Emulator tidak selesai boot dalam 10 menit; lihat $LOG" >&2
        echo "Matikan dengan: scripts/try-on-pc.sh --stop" >&2
        exit 1
    }
fi

# --- 3. Build ----------------------------------------------------------------
if [ "$build" = 1 ]; then
    ./gradlew :app:assembleDebug
fi

APK=$(find app/build/outputs/apk/debug -name '*.apk' -printf '%T@ %p\n' 2>/dev/null \
    | sort -nr | head -1 | cut -d' ' -f2-)
[ -n "$APK" ] && [ -f "$APK" ] || { echo "APK debug tidak ditemukan; jalankan tanpa --no-build." >&2; exit 1; }

# --- 4. Install dan buka -----------------------------------------------------
"$ADB" install -r "$APK"
"$ADB" shell am start -W -n "$APP_ID/$ACTIVITY" >/dev/null

# Onboarding appears once per fresh install. Its "Skip" control sits at the top
# right; taping it saves a few manual steps during preview.
if [ "$skip_onboarding" = 1 ]; then
    sleep 3
    if "$ADB" shell dumpsys activity activities 2>/dev/null | grep -q "OnboardingActivity"; then
        size=$("$ADB" shell wm size | tr -d '\r' | awk -F'[: x]+' '/Physical size/ {print $4" "$5}')
        w=${size%% *}; h=${size##* }
        if [ -n "$w" ] && [ -n "$h" ]; then
            "$ADB" shell input tap $((w * 86 / 100)) $((h * 8 / 100))
            sleep 3
            echo "Onboarding dilewati."
        fi
    fi
fi

echo "Markaz Sunnah terbuka di emulator."

if [ "$screenshot" = 1 ]; then
    sleep 4
    "$ADB" exec-out screencap -p > "$SHOT"
    echo "Screenshot: $SHOT"
fi
