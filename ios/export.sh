#!/bin/bash
set -eu
cd "$(dirname "$0")/.."
bash scripts/test-meshes.sh
cp="build/mesh-tests:$ANDROID_HOME/platforms/android-35/android.jar"
javac -cp "$cp" -d build/mesh-tests ios/Export.java
java -cp "$cp" fruly.game.Export
