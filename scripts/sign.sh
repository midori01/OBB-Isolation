#!/usr/bin/env bash
# Release builds require an explicit private key; they never fall back to a debug key.
set -euo pipefail
input="${1:?APK path required}"
mode="${2:?Signing mode required}"
version="${3:?Version required}"
sign_tool="${OBB_BUILD_TOOLS:+$OBB_BUILD_TOOLS/}apksigner"
if [[ "$mode" == release ]]; then
    : "${OBB_KEYSTORE:?Set OBB_KEYSTORE}"
    : "${OBB_KEY_ALIAS:?Set OBB_KEY_ALIAS}"
    : "${OBB_STORE_PASSWORD:?Set OBB_STORE_PASSWORD}"
    : "${OBB_KEY_PASSWORD:?Set OBB_KEY_PASSWORD}"
    output="dist/OBB-Isolation-$version.apk"
elif [[ "$mode" == debug ]]; then
    mkdir -p build
    export OBB_KEYSTORE=build/debug.keystore OBB_KEY_ALIAS=androiddebugkey
    export OBB_STORE_PASSWORD=android OBB_KEY_PASSWORD=android
    if [[ ! -f "$OBB_KEYSTORE" ]]; then
        keytool -genkeypair -keystore "$OBB_KEYSTORE" -alias "$OBB_KEY_ALIAS" \
            -storepass:env OBB_STORE_PASSWORD -keypass:env OBB_KEY_PASSWORD \
            -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Android Debug" >/dev/null 2>&1
    fi
    output="dist/OBB-Isolation-$version-debug.apk"
else
    echo "Unknown signing mode: $mode" >&2; exit 2
fi
mkdir -p dist
"$sign_tool" sign --ks "$OBB_KEYSTORE" --ks-key-alias "$OBB_KEY_ALIAS" \
    --ks-pass env:OBB_STORE_PASSWORD --key-pass env:OBB_KEY_PASSWORD --out "$output" "$input"
"$sign_tool" verify "$output"
(cd dist && sha256sum "$(basename "$output")" > "$(basename "$output").sha256")
printf 'Signed %s\n' "$output"
