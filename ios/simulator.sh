#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")/.."
dest=build/ios
app="$dest/Simulator.app"
phone=$(xcrun simctl list devices available -j | python3 -c 'import json,sys; print(next(d["udid"] for devices in json.load(sys.stdin)["devices"].values() for d in devices if d["name"].startswith("iPhone")))')
xcrun simctl bootstatus "$phone" -b
mkdir -p "$app"
cp "$dest/Payload/Fruly.app/"*.mesh "$dest/Payload/Fruly.app/Info.plist" "$app/"
xcrun --sdk iphonesimulator swiftc -parse-as-library -swift-version 5 -target arm64-apple-ios16.0-simulator \
    -sdk "$(xcrun --sdk iphonesimulator --show-sdk-path)" "$dest/Fruly.swift" -o "$app/Fruly"
codesign --force --sign - "$app"
xcrun simctl install "$phone" "$app"
pid=$(xcrun simctl launch "$phone" fruly.game.ios | awk '{print $NF}')
sleep 8
xcrun simctl io "$phone" screenshot "$dest/simulator.png"
kill -0 "$pid"
