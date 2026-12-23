#!/usr/bin/env bash
set -euo pipefail

ROOT=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
BUILD_DIR="$ROOT/build/player-tests"
rm -rf "$BUILD_DIR"
mkdir -p "$BUILD_DIR"
javac -d "$BUILD_DIR" \
    "$ROOT/app/src/main/java/fruly/game/PlayerName.java" \
    "$ROOT/app/src/main/java/fruly/game/MatchaProduct.java" \
    "$ROOT/tests/PlayerNameTest.java" \
    "$ROOT/tests/MatchaProductTest.java"
java -ea -cp "$BUILD_DIR" fruly.game.PlayerNameTest
java -ea -cp "$BUILD_DIR" fruly.game.MatchaProductTest
