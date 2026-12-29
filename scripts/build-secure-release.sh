#!/usr/bin/env bash
set -euo pipefail

ROOT=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
cd "$ROOT"
source "$ROOT/scripts/versioning.sh"

missing=0
for name in FRULY_KEYSTORE FRULY_KEY_ALIAS FRULY_STORE_PASSWORD FRULY_KEY_PASSWORD; do
    if [[ -z "${!name:-}" ]]; then
        printf 'Variable requise: %s\n' "$name" >&2
        missing=1
    fi
done
if (( missing )); then
    exit 1
fi
if [[ "$FRULY_KEYSTORE" != /* || ! -f "$FRULY_KEYSTORE" ]]; then
    echo 'FRULY_KEYSTORE doit être un chemin absolu vers un keystore existant.' >&2
    exit 1
fi
if [[ -z "${ANDROID_HOME:-}" ]]; then
    echo 'ANDROID_HOME doit être défini.' >&2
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

VERSION_FILE=${FRULY_VERSION_FILE:-$ROOT/version.properties}
OUTPUT_DIR=${FRULY_OUTPUT_DIR:-$ROOT/apk/runner}
if [[ ! -f "$VERSION_FILE" ]]; then
    echo "Fichier de version absent: $VERSION_FILE" >&2
    exit 1
fi
current_version=$(sed -n 's/^currentVersion=//p' "$VERSION_FILE")
next_version=$(next_version_tag "$current_version")
code=${next_version#v}
previous_release="$OUTPUT_DIR/Fraise-Runner-$current_version-release.apk"
exported_apk="$OUTPUT_DIR/Fraise-Runner-$next_version-release.apk"
if [[ -e "$exported_apk" ]]; then
    echo "Refus d’écraser une release existante: $exported_apk" >&2
    exit 1
fi

./scripts/test-security.sh
./scripts/test-versioning.sh
./scripts/test-player.sh
./scripts/test-runner.sh

printf '\nCompilation signée de %s (versionCode %s), après %s\n' \
    "$next_version" "$code" "$current_version"
./gradlew clean assembleRelease -PfrulyVersion="$next_version"
built_apk="$ROOT/app/build/outputs/apk/release/app-release.apk"
if [[ ! -f "$built_apk" ]]; then
    echo 'APK release absent après la compilation.' >&2
    exit 1
fi

badging=$("$AAPT" dump badging "$built_apk")
if ! grep -q "versionCode='$code' versionName='$next_version'" <<< "$badging"; then
    echo "Métadonnées incorrectes pour $next_version" >&2
    exit 1
fi
"$APKSIGNER" verify "$built_apk"
signer=$("$APKSIGNER" verify --print-certs "$built_apk" | awk -F': ' '/Signer #1 certificate SHA-256 digest:/ {print $2}')
if [[ -z "$signer" ]]; then
    echo 'Empreinte du signataire release illisible.' >&2
    exit 1
fi
if [[ -f "$previous_release" ]]; then
    previous_signer=$("$APKSIGNER" verify --print-certs "$previous_release" | awk -F': ' '/Signer #1 certificate SHA-256 digest:/ {print $2}')
    if [[ -z "$previous_signer" || "$signer" != "$previous_signer" ]]; then
        echo 'Le signataire doit être identique à celui de la release précédente.' >&2
        exit 1
    fi
else
    printf 'Première release signée: aucun signataire release précédent à comparer.\n'
fi

mkdir -p "$OUTPUT_DIR"
cp "$built_apk" "$exported_apk"
printf 'currentVersion=%s\n' "$next_version" > "$VERSION_FILE"
following_version=$(next_version_tag "$next_version")
printf '\nRelease signée %s générée: %s\n' "$next_version" "$exported_apk"
printf 'Version courante: %s. Prochaine release: %s.\n' "$next_version" "$following_version"
