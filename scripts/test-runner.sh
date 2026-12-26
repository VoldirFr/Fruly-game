#!/usr/bin/env bash
set -euo pipefail

ROOT=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
BUILD_DIR="$ROOT/build/runner-tests"
rm -rf "$BUILD_DIR"
mkdir -p "$BUILD_DIR"
javac -d "$BUILD_DIR" \
    "$ROOT/app/src/main/java/fruly/game/CharacterAnimation.java" \
    "$ROOT/app/src/main/java/fruly/game/TipMotion.java" \
    "$ROOT/app/src/main/java/fruly/game/RunnerPose.java" \
    "$ROOT/app/src/main/java/fruly/game/ShakerShape.java" \
    "$ROOT/app/src/main/java/fruly/game/MatchaProduct.java" \
    "$ROOT/app/src/main/java/fruly/game/IntroCamera.java" \
    "$ROOT/app/src/main/java/fruly/game/RunnerGame.java" \
    "$ROOT/tests/RunnerGameTest.java"
java -ea -cp "$BUILD_DIR" fruly.game.RunnerGameTest
