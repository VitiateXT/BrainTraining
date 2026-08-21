#!/usr/bin/env bash

set -euo pipefail

# Resolve the repository root from the script location so the script works from any cwd.
SCRIPT_DIR=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)
REPO_ROOT=$(cd -- "$SCRIPT_DIR/.." && pwd)

cd "$REPO_ROOT"

# Build the release variant before signing the generated APK.
echo "Building release APK..."
./gradlew assembleRelease

KEYSTORE_DIR="$REPO_ROOT/release-signing"
KEYSTORE_PATH="$KEYSTORE_DIR/braintraining-release.jks"
KEY_ALIAS="braintraining-release"
SIGNING_PASSWORD="braintraining-release"

UNSIGNED_APK="$REPO_ROOT/app/build/outputs/apk/release/app-release-unsigned.apk"
FALLBACK_UNSIGNED_APK="$REPO_ROOT/app/build/outputs/apk/release/app-release.apk"
ALIGNED_APK="$REPO_ROOT/app/build/outputs/apk/release/app-release-aligned.apk"
SIGNED_TMP_APK="$REPO_ROOT/app/build/outputs/apk/release/app-release-signed.apk"
FINAL_APK="$REPO_ROOT/app/build/outputs/apk/release/app-release.apk"

find_android_tool() {
    local tool_name="$1"

    if command -v "$tool_name" >/dev/null 2>&1; then
        command -v "$tool_name"
        return 0
    fi

    local sdk_root="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-}}"
    if [[ -z "$sdk_root" || ! -d "$sdk_root/build-tools" ]]; then
        return 1
    fi

    local build_tools_dir
    build_tools_dir=$(find "$sdk_root/build-tools" -mindepth 1 -maxdepth 1 -type d 2>/dev/null | sort -V | tail -n 1)
    if [[ -x "$build_tools_dir/$tool_name" ]]; then
        echo "$build_tools_dir/$tool_name"
        return 0
    fi

    return 1
}

ZIPALIGN=$(find_android_tool zipalign || true)
APKSIGNER=$(find_android_tool apksigner || true)

if [[ -z "$ZIPALIGN" || -z "$APKSIGNER" ]]; then
    echo "zipalign or apksigner was not found. Set ANDROID_SDK_ROOT or install Android build-tools." >&2
    exit 1
fi

if [[ -f "$UNSIGNED_APK" ]]; then
    SOURCE_APK="$UNSIGNED_APK"
elif [[ -f "$FALLBACK_UNSIGNED_APK" ]]; then
    SOURCE_APK="$FALLBACK_UNSIGNED_APK"
else
    echo "Release APK was not found after the Gradle build." >&2
    exit 1
fi

mkdir -p "$KEYSTORE_DIR"

# Generate a local signing key on first use so the release APK can be signed for distribution.
if [[ ! -f "$KEYSTORE_PATH" ]]; then
    keytool -genkeypair \
        -alias "$KEY_ALIAS" \
        -keyalg RSA \
        -keysize 2048 \
        -validity 10000 \
        -storetype JKS \
        -keystore "$KEYSTORE_PATH" \
        -storepass "$SIGNING_PASSWORD" \
        -keypass "$SIGNING_PASSWORD" \
        -dname "CN=BrainTraining, OU=Android, O=Moritz, L=Local, S=Local, C=DE"
fi

# Align first, then sign the aligned APK so the final file is ready for installation or release upload.
rm -f "$ALIGNED_APK" "$SIGNED_TMP_APK"
"$ZIPALIGN" -p 4 "$SOURCE_APK" "$ALIGNED_APK"
"$APKSIGNER" sign \
    --ks "$KEYSTORE_PATH" \
    --ks-key-alias "$KEY_ALIAS" \
    --ks-pass "pass:$SIGNING_PASSWORD" \
    --key-pass "pass:$SIGNING_PASSWORD" \
    --out "$SIGNED_TMP_APK" \
    "$ALIGNED_APK"

"$APKSIGNER" verify --verbose --print-certs "$SIGNED_TMP_APK"

mv -f "$SIGNED_TMP_APK" "$FINAL_APK"

echo
echo "Signed release APK available at:"
echo "  $FINAL_APK"
