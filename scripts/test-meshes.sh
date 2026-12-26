#!/usr/bin/env bash
set -euo pipefail

ROOT=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
if [[ -z "${ANDROID_HOME:-}" ]]; then
    echo "ANDROID_HOME doit être défini pour compiler les tests de maillage." >&2
    exit 1
fi
ANDROID_JAR="$ANDROID_HOME/platforms/android-35/android.jar"
if [[ ! -f "$ANDROID_JAR" ]]; then
    echo "Plateforme Android absente: $ANDROID_JAR" >&2
    exit 1
fi
BUILD_DIR="$ROOT/build/mesh-tests"
rm -rf "$BUILD_DIR"
mkdir -p "$BUILD_DIR"
javac -cp "$ANDROID_JAR" -d "$BUILD_DIR" \
    "$ROOT/app/src/main/java/fruly/game/ShakerShape.java" \
    "$ROOT/app/src/main/java/fruly/game/CharacterAnimation.java" \
    "$ROOT/app/src/main/java/fruly/game/TipMotion.java" \
    "$ROOT/app/src/main/java/fruly/game/SkinCatalog.java" \
    "$ROOT/app/src/main/java/fruly/game/FruitBody.java" \
    "$ROOT/app/src/main/java/fruly/game/ArmMesh.java" \
    "$ROOT/app/src/main/java/fruly/game/GlassPour.java" \
    "$ROOT/app/src/main/java/fruly/game/Kitchen.java" \
    "$ROOT/app/src/main/java/fruly/game/KitchenHazards.java" \
    "$ROOT/app/src/main/java/fruly/game/MatchaProduct.java" \
    "$ROOT/app/src/main/java/fruly/game/Conservatory.java" \
    "$ROOT/app/src/main/java/fruly/game/Mesh.java" \
    "$ROOT/tests/MeshTest.java"
java -ea -cp "$BUILD_DIR:$ANDROID_JAR" fruly.game.MeshTest "$ROOT/app/src/main/res/raw/fourchette.glb"
