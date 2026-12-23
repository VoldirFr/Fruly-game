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
