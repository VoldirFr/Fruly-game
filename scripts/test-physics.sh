#!/usr/bin/env bash
set -euo pipefail

ROOT=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
BUILD_DIR="$ROOT/build/physics-tests"
rm -rf "$BUILD_DIR"
mkdir -p "$BUILD_DIR"
javac -d "$BUILD_DIR" \
    "$ROOT/app/src/main/java/fruly/game/GamePhysics.java" \
    "$ROOT/tests/GamePhysicsTest.java"
java -ea -cp "$BUILD_DIR" fruly.game.GamePhysicsTest
