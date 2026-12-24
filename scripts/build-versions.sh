#!/usr/bin/env bash
set -euo pipefail

ROOT=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
cd "$ROOT"
source "$ROOT/scripts/versioning.sh"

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

VERSION_FILE="$ROOT/version.properties"
if [[ ! -f "$VERSION_FILE" ]]; then
    echo "Fichier de version absent: $VERSION_FILE" >&2
    exit 1
fi
current_version=$(sed -n 's/^currentVersion=//p' "$VERSION_FILE")
next_version=$(next_version_tag "$current_version")
code=${next_version#v}
previous_apk="$ROOT/apk/runner/Fraise-Runner-$current_version-debug.apk"
exported_apk="$ROOT/apk/runner/Fraise-Runner-$next_version-debug.apk"
if [[ ! -f "$previous_apk" ]]; then
    echo "APK de la version courante absent: $previous_apk" >&2
    exit 1
fi
if [[ -e "$exported_apk" ]]; then
    echo "Refus d’écraser une version existante: $exported_apk" >&2
    exit 1
fi

./scripts/test-security.sh
./scripts/test-versioning.sh
./scripts/test-player.sh
./scripts/test-runner.sh
./scripts/test-meshes.sh
mkdir -p apk/runner

update_branch=${FRULY_UPDATE_BRANCH:-}
if [[ -z "$update_branch" ]]; then
    update_branch=$(git symbolic-ref --short -q HEAD 2>/dev/null || true)
fi
if [[ -z "$update_branch" ]]; then
    update_branch=main
fi

printf '\nCompilation de %s (versionCode %s), après %s, canal debug %s\n' \
    "$next_version" "$code" "$current_version" "$update_branch"
./gradlew clean assembleDebug \
    -PfrulyVersion="$next_version" \
    -PfrulyUpdateBranch="$update_branch"
built_apk="$ROOT/app/build/outputs/apk/debug/app-debug.apk"

badging=$("$AAPT" dump badging "$built_apk")
if ! grep -q "versionCode='$code' versionName='$next_version'" <<< "$badging"; then
    echo "Métadonnées incorrectes pour $next_version" >&2
    exit 1
fi
"$APKSIGNER" verify "$built_apk"
signer=$("$APKSIGNER" verify --print-certs "$built_apk" | awk -F': ' '/Signer #1 certificate SHA-256 digest:/ {print $2}')
previous_signer=$("$APKSIGNER" verify --print-certs "$previous_apk" | awk -F': ' '/Signer #1 certificate SHA-256 digest:/ {print $2}')
if [[ -z "$signer" || -z "$previous_signer" ]]; then
    echo "Empreinte du signataire illisible." >&2
    exit 1
fi
if [[ "$signer" != "$previous_signer" ]]; then
    echo "Le nouvel APK doit être signé avec la même clé que $current_version." >&2
    exit 1
fi

cp "$built_apk" "$exported_apk"
printf 'currentVersion=%s\n' "$next_version" > "$VERSION_FILE"
following_version=$(next_version_tag "$next_version")
printf '\nAPK runner %s généré dans %s/apk/runner avec le même signataire que %s.\n' \
    "$next_version" "$ROOT" "$current_version"
printf 'Version courante: %s. Prochaine compilation versionnée: %s.\n' "$next_version" "$following_version"
