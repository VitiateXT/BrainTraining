#!/usr/bin/env bash

set -euo pipefail

# Resolve the repository root from the script location so the script works from any cwd.
SCRIPT_DIR=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)
REPO_ROOT=$(cd -- "$SCRIPT_DIR/.." && pwd)

cd "$REPO_ROOT"

# Build the current debug variant used for local device installs and smoke testing.
echo "Building debug APK..."
./gradlew assembleDebug

echo
echo "Debug APK available at:"
echo "  $REPO_ROOT/app/build/outputs/apk/debug/app-debug.apk"
