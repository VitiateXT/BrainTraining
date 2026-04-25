#!/usr/bin/env bash

set -euo pipefail

SCRIPT_DIR=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)
REPO_ROOT=$(cd -- "$SCRIPT_DIR/.." && pwd)
APK_PATH="$REPO_ROOT/app/build/outputs/apk/debug/app-debug.apk"
PACKAGE_NAME="de.moritz.braintraining"

SERIAL=""
SKIP_BUILD=0

# Print the supported flags and common usage patterns.
usage() {
    cat <<'EOF'
Usage: ./scripts/install-debug-apk.sh [--serial DEVICE_SERIAL] [--skip-build]

Options:
  --serial DEVICE_SERIAL   Install to a specific connected Android device.
  --skip-build             Reuse an existing app/build/outputs/apk/debug/app-debug.apk.
  --help                   Show this help text.

Examples:
  ./scripts/install-debug-apk.sh
  ./scripts/install-debug-apk.sh --serial R58N12345AB
  ./scripts/install-debug-apk.sh --skip-build
EOF
}

while [[ $# -gt 0 ]]; do
    case "$1" in
        --serial)
            if [[ $# -lt 2 ]]; then
                echo "Missing value for --serial." >&2
                usage
                exit 1
            fi
            SERIAL="$2"
            shift 2
            ;;
        --skip-build)
            SKIP_BUILD=1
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

if ! command -v adb >/dev/null 2>&1; then
    echo "adb was not found in PATH. Install Android Platform Tools first." >&2
    exit 1
fi

if [[ "$SKIP_BUILD" -eq 0 ]]; then
    "$SCRIPT_DIR/build-debug-apk.sh"
elif [[ ! -f "$APK_PATH" ]]; then
    echo "APK not found at $APK_PATH. Run without --skip-build or build it first." >&2
    exit 1
fi

adb start-server >/dev/null

# Only fully authorized devices are eligible for install.
mapfile -t DEVICE_LINES < <(adb devices | awk 'NR > 1 && $2 == "device" { print $1 }')

if [[ -n "$SERIAL" ]]; then
    ADB_ARGS=(adb -s "$SERIAL")
elif [[ ${#DEVICE_LINES[@]} -eq 1 ]]; then
    ADB_ARGS=(adb -s "${DEVICE_LINES[0]}")
elif [[ ${#DEVICE_LINES[@]} -eq 0 ]]; then
    echo "No authorized Android device detected." >&2
    echo "Connect your phone, unlock it, enable USB debugging, and accept the RSA prompt." >&2
    exit 1
else
    echo "Multiple Android devices are connected. Pass --serial with one of these values:" >&2
    printf '  %s\n' "${DEVICE_LINES[@]}" >&2
    exit 1
fi

# Reinstall the debug build and grant runtime permissions in one step.
echo "Installing $APK_PATH ..."
"${ADB_ARGS[@]}" install -r -g "$APK_PATH"

echo
echo "Installed package: $PACKAGE_NAME"
echo "You can launch it from your phone's app drawer."
