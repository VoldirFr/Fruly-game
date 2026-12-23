#!/usr/bin/env bash
set -euo pipefail

ROOT=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
BUILD_DIR="$ROOT/build/security-tests"
rm -rf "$BUILD_DIR"
mkdir -p "$BUILD_DIR"
javac -d "$BUILD_DIR" \
    "$ROOT/app/src/main/java/fruly/game/SecurityUtils.java" \
    "$ROOT/tests/SecurityUtilsTest.java"
java -ea -cp "$BUILD_DIR" fruly.game.SecurityUtilsTest

config_checks=0
check_config() {
    local pattern=$1
    local file=$2
    if ! grep -qF -- "$pattern" "$file"; then
        printf 'Configuration de sécurité absente: %s dans %s\n' "$pattern" "$file" >&2
        exit 1
    fi
    config_checks=$((config_checks + 1))
}

check_config 'android:allowBackup="false"' "$ROOT/app/src/main/AndroidManifest.xml"
check_config 'android:usesCleartextTraffic="false"' "$ROOT/app/src/main/AndroidManifest.xml"
check_config 'cleartextTrafficPermitted="false"' "$ROOT/app/src/main/res/xml/network_security_config.xml"
check_config "buildConfigField 'boolean', 'DEBUG_UPDATES_ENABLED', 'true'" "$ROOT/app/build.gradle"
check_config "buildConfigField 'boolean', 'DEBUG_UPDATES_ENABLED', 'false'" "$ROOT/app/build.gradle"
check_config '-PfrulyUpdateBranch="$update_branch"' "$ROOT/scripts/build-versions.sh"
printf 'SecurityConfigTest: %d checks passed\n' "$config_checks"

error_file="$BUILD_DIR/secure-build-error.txt"
if env -u FRULY_KEYSTORE -u FRULY_KEY_ALIAS -u FRULY_STORE_PASSWORD -u FRULY_KEY_PASSWORD \
    bash "$ROOT/scripts/build-secure-release.sh" >"$error_file" 2>&1; then
    echo 'Le build release a accepté une configuration sans keystore.' >&2
    exit 1
fi
if ! grep -q 'FRULY_KEYSTORE' "$error_file"; then
    echo 'Le build release ne documente pas la variable de keystore manquante.' >&2
    exit 1
fi
printf 'SecurityScriptTest: 1 checks passed\n'
