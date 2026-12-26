#!/usr/bin/env bash
set -euo pipefail

ROOT=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
BUILD_DIR="$ROOT/build/player-tests"
rm -rf "$BUILD_DIR"
mkdir -p "$BUILD_DIR"
javac -d "$BUILD_DIR" \
    "$ROOT/app/src/main/java/fruly/game/PlayerName.java" \
    "$ROOT/app/src/main/java/fruly/game/MatchaProduct.java" \
    "$ROOT/app/src/main/java/fruly/game/LaboratoryState.java" \
    "$ROOT/app/src/main/java/fruly/game/CharacterAnimation.java" \
    "$ROOT/app/src/main/java/fruly/game/SkinCatalog.java" \
    "$ROOT/app/src/main/java/fruly/game/SkinInventory.java" \
    "$ROOT/app/src/main/java/fruly/game/ProgressSave.java" \
    "$ROOT/tests/ProgressSaveTest.java" \
    "$ROOT/tests/PlayerNameTest.java" \
    "$ROOT/tests/MatchaProductTest.java" \
    "$ROOT/tests/LaboratoryStateTest.java" \
    "$ROOT/tests/CharacterAnimationTest.java" \
    "$ROOT/tests/SkinCatalogTest.java"
java -ea -cp "$BUILD_DIR" fruly.game.PlayerNameTest
java -ea -cp "$BUILD_DIR" fruly.game.MatchaProductTest
java -ea -cp "$BUILD_DIR" fruly.game.LaboratoryStateTest
java -ea -cp "$BUILD_DIR" fruly.game.CharacterAnimationTest
java -ea -cp "$BUILD_DIR" fruly.game.SkinCatalogTest
java -ea -cp "$BUILD_DIR" fruly.game.ProgressSaveTest
