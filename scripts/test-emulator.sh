#!/usr/bin/env bash
# Jalankan emulator uji MarkazSunnah, build debug, install, dan buka aplikasi.
#
#   scripts/test-emulator.sh                 # build + install + buka, jendela emulator tampil
#   scripts/test-emulator.sh --no-build      # pakai APK debug yang sudah ada
#   scripts/test-emulator.sh --fresh         # hapus data aplikasi (mulai dari onboarding)
#   scripts/test-emulator.sh --headless      # tanpa jendela (untuk screenshot/CI lokal)
#   scripts/test-emulator.sh --stop          # matikan hanya emulator uji ini
#
# Emulator memakai AVD terpisah (default: markaztest35) dan tidak menyentuh
# emulator proyek lain, misalnya emulator-5564.
set -euo pipefail

ROOT=$(cd "$(dirname "$0")/.." && pwd)
cd "$ROOT"

SDK=${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Android/Sdk}}
ADB="$SDK/platform-tools/adb"
EMULATOR="$SDK/emulator/emulator"
AVDMANAGER="$SDK/cmdline-tools/latest/bin/avdmanager"
AVD=${MARKAZ_TEST_AVD:-markaztest35}
PORT=${MARKAZ_TEST_PORT:-5554}
PKG=id.markazsunnah.app.debug
ACTIVITY=com.alfaazplus.sunnah.ui.activities.MainActivity
IMAGE=${MARKAZ_TEST_IMAGE:-system-images;android-35;google_apis;x86_64}

build=1
fresh=0
headless=0
stop=0

for arg in "$@"; do
    case "$arg" in
        --no-build) build=0 ;;
        --fresh) fresh=1 ;;
        --headless) headless=1 ;;
        --stop) stop=1 ;;
        -h|--help)
            sed -n '2,14p' "$0" | sed 's/^# \{0,1\}//'
            exit 0
            ;;
        *)
            echo "Argumen tidak dikenal: $arg" >&2
            exit 2
            ;;
    esac
done

[ -x "$ADB" ] || { echo "adb tidak ditemukan di $ADB" >&2; exit 1; }
[ -x "$EMULATOR" ] || { echo "emulator tidak ditemukan di $EMULATOR" >&2; exit 1; }

# AVD bisa berada di ~/.config/.android/avd atau ~/.android/avd.
for dir in "${ANDROID_AVD_HOME:-}" "$HOME/.config/.android/avd" "$HOME/.android/avd"; do
    if [ -n "$dir" ] && [ -f "$dir/$AVD.ini" ]; then
        export ANDROID_AVD_HOME="$dir"
        break
    fi
done

serial_for_avd() {
    for s in $("$ADB" devices | awk 'NR > 1 && $2 == "device" { print $1 }'); do
        name=$("$ADB" -s "$s" shell getprop ro.boot.qemu.avd_name 2>/dev/null | tr -d '\r' || true)
        if [ "$name" = "$AVD" ]; then
            echo "$s"
            return 0
        fi
    done
    return 1
}

if [ "$stop" = 1 ]; then
    serial=$(serial_for_avd || true)
    if [ -n "$serial" ]; then
        "$ADB" -s "$serial" emu kill >/dev/null 2>&1 || true
        echo "Emulator uji ($AVD, $serial) dimatikan."
    else
        echo "Emulator uji $AVD tidak sedang berjalan."
    fi
    exit 0
fi

if [ "$build" = 1 ]; then
    echo "== Build debug =="
    ./gradlew :app:assembleDebug --no-daemon --console=plain
fi

APK=$(ls -t app/build/outputs/apk/debug/*.apk 2>/dev/null | head -1 || true)
[ -n "$APK" ] && [ -f "$APK" ] || {
    echo "APK debug tidak ditemukan. Jalankan tanpa --no-build." >&2
    exit 1
}

serial=$(serial_for_avd || true)
if [ -z "$serial" ]; then
    if ! "$EMULATOR" -list-avds 2>/dev/null | grep -qx "$AVD"; then
        echo "AVD '$AVD' belum ada; membuat dari $IMAGE ..."
        echo no | "$AVDMANAGER" create avd -n "$AVD" -k "$IMAGE" -d pixel_7 --force >/dev/null
        for dir in "$HOME/.config/.android/avd" "$HOME/.android/avd"; do
            if [ -f "$dir/$AVD.ini" ]; then
                export ANDROID_AVD_HOME="$dir"
                break
            fi
        done
    fi

    # Pilih port yang belum dipakai emulator lain.
    while "$ADB" devices | awk 'NR > 1 { print $1 }' | grep -qx "emulator-$PORT"; do
        PORT=$((PORT + 2))
    done
    serial="emulator-$PORT"

    args=(-avd "$AVD" -port "$PORT" -no-snapshot -no-boot-anim -no-audio -gpu host)
    [ "$headless" = 1 ] && args+=(-no-window)

    echo "== Menyalakan $AVD di $serial =="
    nohup "$EMULATOR" "${args[@]}" >"/tmp/opencode/markaz-test-emulator-$PORT.log" 2>&1 &
    echo $! >"/tmp/opencode/markaz-test-emulator-$PORT.pid"

    "$ADB" -s "$serial" wait-for-device
    for _ in $(seq 1 90); do
        boot=$("$ADB" -s "$serial" shell getprop sys.boot_completed 2>/dev/null | tr -d '\r' || true)
        [ "$boot" = "1" ] && break
        sleep 2
    done
    if [ "$("$ADB" -s "$serial" shell getprop sys.boot_completed 2>/dev/null | tr -d '\r' || true)" != "1" ]; then
        echo "Emulator belum selesai boot. Cek log: /tmp/opencode/markaz-test-emulator-$PORT.log" >&2
        exit 1
    fi
else
    echo "== Memakai emulator yang sudah berjalan: $serial =="
fi

echo "== Install $APK =="
"$ADB" -s "$serial" install -r "$APK"

if [ "$fresh" = 1 ]; then
    echo "== Hapus data aplikasi (mulai dari onboarding) =="
    "$ADB" -s "$serial" shell pm clear "$PKG" >/dev/null
fi

"$ADB" -s "$serial" shell am start -W -n "$PKG/$ACTIVITY" >/dev/null

echo
echo "MarkazSunnah siap diuji di $serial."
echo "  Package : $PKG"
echo "  Log     : adb -s $serial logcat"
echo "  Screenshot: adb -s $serial exec-out screencap -p > /tmp/opencode/test.png"
echo "  Matikan : scripts/test-emulator.sh --stop"
