#!/bin/bash
# Build for physical iOS devices. Local signing still required.
set -euo pipefail
cd "$(dirname "$0")/.."
dest=build/ios
app="$dest/Payload/Fruly.app"
mkdir -p "$app"
sed 's/Bundle.module/Bundle.main/g' ios/Fruly.swiftpm/Fruly.swift > "$dest/Fruly.swift"
xcrun --sdk iphoneos swiftc -parse-as-library -swift-version 5 -target arm64-apple-ios16.0 -O \
    -sdk "$(xcrun --sdk iphoneos --show-sdk-path)" "$dest/Fruly.swift" -o "$app/Fruly"
cp ios/Fruly.swiftpm/Models/*.mesh "$app/"
cat >"$app/Info.plist" <<'PLIST'
<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE plist PUBLIC "-//Apple//DTD PLIST 1.0//EN" "http://www.apple.com/DTDs/PropertyList-1.0.dtd">
<plist version="1.0"><dict>
<key>CFBundleName</key><string>Fruly</string>
<key>CFBundleDisplayName</key><string>La course aux Früly</string>
<key>CFBundleExecutable</key><string>Fruly</string>
<key>CFBundleIdentifier</key><string>fruly.game.ios</string>
<key>CFBundlePackageType</key><string>APPL</string>
<key>CFBundleShortVersionString</key><string>0.2</string>
<key>CFBundleVersion</key><string>2</string>
<key>MinimumOSVersion</key><string>16.0</string>
<key>LSRequiresIPhoneOS</key><true/>
<key>UIDeviceFamily</key><array><integer>1</integer><integer>2</integer></array>
<key>UILaunchScreen</key><dict/>
<key>UISupportedInterfaceOrientations</key><array><string>UIInterfaceOrientationPortrait</string></array>
</dict></plist>
PLIST
plutil -lint "$app/Info.plist"
codesign --force --sign - "$app"
codesign --verify "$app"
cd "$dest"
ditto -c -k --keepParent Payload Fruly.ipa
unzip -tq Fruly.ipa
