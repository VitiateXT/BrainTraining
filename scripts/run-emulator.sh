#!/usr/bin/env bash

set -euo pipefail

# Resolve the repository root from the script location so the script works from any cwd.
SCRIPT_DIR=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)
REPO_ROOT=$(cd -- "$SCRIPT_DIR/.." && pwd)

cd "$REPO_ROOT"

AVD_NAME="braintraining"
SYSTEM_IMAGE="system-images;android-35;google_apis;x86_64"
DEVICE_PROFILE="pixel_6"
PACKAGE_NAME="de.moritz.braintraining"
APK_PATH="$REPO_ROOT/app/build/outputs/apk/debug/app-debug.apk"
BOOT_TIMEOUT_SECONDS=300

SKIP_BUILD=0
HEADLESS=0
COLD_BOOT=0

# Print the supported flags and common usage patterns.
usage() {
    cat <<'EOF'
Usage: ./scripts/run-emulator.sh [--skip-build] [--headless] [--cold-boot]

Boots a local Android emulator and installs the debug build on it, so the app can be
tried on this machine without touching a physical device.

Options:
  --skip-build   Reuse an existing app/build/outputs/apk/debug/app-debug.apk.
  --headless     Run the emulator without a window (useful over SSH or for screenshots).
  --cold-boot    Discard the saved emulator state and boot from scratch.
  --help         Show this help text.

The emulator keeps running after the script exits. Stop it with:
  adb -s emulator-5554 emu kill
EOF
}

while [[ $# -gt 0 ]]; do
    case "$1" in
        --skip-build)
            SKIP_BUILD=1
            shift
            ;;
        --headless)
            HEADLESS=1
            shift
            ;;
        --cold-boot)
            COLD_BOOT=1
            shift
            ;;
        --help|-h)
            usage
            exit 0
            ;;
        *)
            echo "Unknown argument: $1" >&2
            usage
            exit 1
            ;;
    esac
done

SDK_ROOT="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-$HOME/Android/Sdk}}"
EMULATOR_BIN="$SDK_ROOT/emulator/emulator"
AVDMANAGER_BIN="$SDK_ROOT/cmdline-tools/latest/bin/avdmanager"
SDKMANAGER_BIN="$SDK_ROOT/cmdline-tools/latest/bin/sdkmanager"

if [[ ! -x "$EMULATOR_BIN" ]]; then
    echo "The emulator was not found at $EMULATOR_BIN." >&2
    echo "Install it with: $SDKMANAGER_BIN \"emulator\" \"$SYSTEM_IMAGE\"" >&2
    exit 1
fi

if ! command -v adb >/dev/null 2>&1; then
    echo "adb was not found in PATH. Install Android Platform Tools first." >&2
    exit 1
fi

# Without KVM the emulator falls back to software rendering and is unusably slow.
if [[ ! -r /dev/kvm || ! -w /dev/kvm ]]; then
    echo "No read/write access to /dev/kvm, so the emulator would run without acceleration." >&2
    echo "Fix it with: sudo usermod -aG kvm \"$USER\" (then log out and back in)." >&2
    exit 1
fi

# Create the AVD on first run so a fresh checkout only needs this one script.
if ! "$EMULATOR_BIN" -list-avds | grep -qx "$AVD_NAME"; then
    echo "Creating AVD '$AVD_NAME'..."
    echo no | "$AVDMANAGER_BIN" create avd \
        -n "$AVD_NAME" \
        -k "$SYSTEM_IMAGE" \
        -d "$DEVICE_PROFILE"
fi

if [[ "$SKIP_BUILD" -eq 0 ]]; then
    "$SCRIPT_DIR/build-debug-apk.sh"
elif [[ ! -f "$APK_PATH" ]]; then
    echo "APK not found at $APK_PATH. Run without --skip-build or build it first." >&2
    exit 1
fi

adb start-server >/dev/null

# The emulator launcher execs into qemu, so the live process carries the flags it was started with.
running_emulator_is_headless() {
    # Match the qemu binary path so an unrelated shell mentioning these flags cannot be picked up.
    pgrep -a -f '/qemu/[^ ]*/qemu-system-' 2>/dev/null \
        | grep -- "-avd $AVD_NAME" \
        | grep -q -- '-no-window'
}

# Waits for a serial to leave the device list so the next boot starts from a clean state.
wait_for_disconnect() {
    local serial="$1"
    local deadline=$((SECONDS + 30))
    while adb devices | awk 'NR > 1 { print $1 }' | grep -qx "$serial"; do
        if (( SECONDS > deadline )); then
            echo "Emulator '$serial' did not shut down within 30s." >&2
            exit 1
        fi
        sleep 1
    done
}

# Reuse an already running emulator instead of booting a second copy of the same AVD.
RUNNING_SERIAL=$(adb devices | awk 'NR > 1 && $1 ~ /^emulator-/ && $2 == "device" { print $1; exit }')

# A leftover headless emulator would otherwise be reused silently and leave no window to look at.
if [[ -n "$RUNNING_SERIAL" && "$HEADLESS" -eq 0 ]] && running_emulator_is_headless; then
    echo "Emulator '$RUNNING_SERIAL' is running headless. Restarting it with a window..."
    adb -s "$RUNNING_SERIAL" emu kill >/dev/null 2>&1 || true
    wait_for_disconnect "$RUNNING_SERIAL"
    RUNNING_SERIAL=""
elif [[ -n "$RUNNING_SERIAL" ]]; then
    echo "Reusing the emulator already running on $RUNNING_SERIAL."
fi

if [[ -z "$RUNNING_SERIAL" ]]; then
    EMULATOR_ARGS=("-avd" "$AVD_NAME" "-netdelay" "none" "-netspeed" "full")
    if [[ "$HEADLESS" -eq 1 ]]; then
        EMULATOR_ARGS+=("-no-window")
    fi
    if [[ "$COLD_BOOT" -eq 1 ]]; then
        EMULATOR_ARGS+=("-no-snapshot-load")
    fi

    echo "Starting emulator '$AVD_NAME'..."
    # Detach the emulator so it outlives this script and stays available between runs.
    nohup "$EMULATOR_BIN" "${EMULATOR_ARGS[@]}" >/tmp/braintraining-emulator.log 2>&1 &
    disown

    echo "Waiting for the emulator to appear..."
    adb wait-for-device

    RUNNING_SERIAL=$(adb devices | awk 'NR > 1 && $1 ~ /^emulator-/ { print $1; exit }')
fi

echo "Waiting for '$RUNNING_SERIAL' to finish booting..."
DEADLINE=$((SECONDS + BOOT_TIMEOUT_SECONDS))
until [[ "$(adb -s "$RUNNING_SERIAL" shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" == "1" ]]; do
    if (( SECONDS > DEADLINE )); then
        echo "The emulator did not finish booting within ${BOOT_TIMEOUT_SECONDS}s." >&2
        echo "See /tmp/braintraining-emulator.log for details." >&2
        exit 1
    fi
    sleep 2
done

echo "Installing $APK_PATH ..."
adb -s "$RUNNING_SERIAL" install -r -g "$APK_PATH"

echo "Launching $PACKAGE_NAME ..."
adb -s "$RUNNING_SERIAL" shell monkey -p "$PACKAGE_NAME" -c android.intent.category.LAUNCHER 1 >/dev/null

echo
echo "BrainTraining is running on $RUNNING_SERIAL."
echo "Toggle dark mode:  adb -s $RUNNING_SERIAL shell cmd uimode night yes|no"
echo "Take a screenshot: adb -s $RUNNING_SERIAL exec-out screencap -p > screen.png"
echo "Stop the emulator: adb -s $RUNNING_SERIAL emu kill"
