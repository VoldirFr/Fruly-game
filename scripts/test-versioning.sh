#!/usr/bin/env bash
set -euo pipefail

ROOT=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
BUILD_DIR="$ROOT/build/version-tests"
rm -rf "$BUILD_DIR"
mkdir -p "$BUILD_DIR"
javac -d "$BUILD_DIR" \
    "$ROOT/app/src/main/java/fruly/game/VersionUtils.java" \
    "$ROOT/tests/VersionUtilsTest.java"
java -ea -cp "$BUILD_DIR" fruly.game.VersionUtilsTest

source "$ROOT/scripts/versioning.sh"
shell_checks=0

check_next_version() {
    local current=$1
    local expected=$2
    local actual
    actual=$(next_version_tag "$current")
    if [[ "$actual" != "$expected" ]]; then
        printf 'Incrément incorrect pour %s: %s au lieu de %s\n' "$current" "$actual" "$expected" >&2
        exit 1
    fi
    shell_checks=$((shell_checks + 1))
}

check_invalid_version() {
    if next_version_tag "$1" >/dev/null 2>&1; then
        printf 'Version invalide acceptée: %s\n' "$1" >&2
        exit 1
    fi
    shell_checks=$((shell_checks + 1))
}

check_next_version v1 v2
check_next_version v3 v4
check_next_version v4 v5
check_next_version v9 v10
check_next_version v99 v100
check_invalid_version v0
check_invalid_version v03
check_invalid_version v2147483647
printf 'VersioningScriptTest: %d checks passed\n' "$shell_checks"
