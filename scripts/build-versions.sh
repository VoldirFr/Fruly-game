#!/usr/bin/env bash
set -euo pipefail

ROOT=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
cd "$ROOT"

if [[ -z "${ANDROID_HOME:-}" ]]; then
    echo "ANDROID_HOME doit être défini." >&2
    exit 1
fi

BUILD_TOOLS="$ANDROID_HOME/build-tools/35.0.0"
AAPT="$BUILD_TOOLS/aapt"
APKSIGNER="$BUILD_TOOLS/apksigner"
for tool in "$AAPT" "$APKSIGNER"; do
    if [[ ! -x "$tool" ]]; then
        echo "Outil Android absent: $tool" >&2
        exit 1
    fi
done

./scripts/test-versioning.sh
./scripts/test-runner.sh
mkdir -p apk/runner
expected_signer=""

for version in v1 v2 v3; do
    code=${version#v}
    printf '\nCompilation de %s (versionCode %s)\n' "$version" "$code"
    ./gradlew clean assembleDebug -PfrulyVersion="$version"
    built_apk="$ROOT/app/build/outputs/apk/debug/app-debug.apk"
    exported_apk="$ROOT/apk/runner/Fraise-Runner-$version-debug.apk"
    cp "$built_apk" "$exported_apk"

    badging=$("$AAPT" dump badging "$exported_apk")
    if ! grep -q "versionCode='$code' versionName='$version'" <<< "$badging"; then
        echo "Métadonnées incorrectes pour $version" >&2
        exit 1
    fi
    "$APKSIGNER" verify "$exported_apk"
    signer=$("$APKSIGNER" verify --print-certs "$exported_apk" | awk -F': ' '/Signer #1 certificate SHA-256 digest:/ {print $2}')
    if [[ -z "$signer" ]]; then
        echo "Empreinte du signataire illisible pour $version" >&2
        exit 1
    fi
    if [[ -z "$expected_signer" ]]; then
        expected_signer="$signer"
    elif [[ "$signer" != "$expected_signer" ]]; then
        echo "Les APK doivent être signés avec la même clé pour se mettre à jour." >&2
        exit 1
    fi
done

printf '\nAPK runner v1, v2 et v3 générés dans %s/apk/runner avec le même signataire.\n' "$ROOT"
