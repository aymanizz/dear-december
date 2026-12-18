#!/bin/sh
set -eu
base="$(cd "$(dirname "$0")/.." && pwd)"
if [ "${SKIP_HOST_BUILD:-0}" != 1 ]; then
    (cd "$base/android" && ./gradlew -PcoreOnly -PappleHostCheck :core:linkDebugFrameworkMacosArm64)
fi
fw="$base/core/build/bin/macosArm64/debugFramework"
scratch="$(mktemp -d)"
app="$scratch/DearDecemberSmoke.app"
mkdir -p "$app/Contents/MacOS" "$app/Contents/Resources"
cp "$base/ios/Images/"*.png "$app/Contents/Resources/"
cp "$base"/ios/Images.xcassets/scene_*.imageset/*.jpg "$app/Contents/Resources/"
cat > "$app/Contents/Info.plist" <<'PLIST'
<?xml version="1.0" encoding="UTF-8"?>
<plist version="1.0"><dict>
<key>CFBundleIdentifier</key><string>app.deardecember.smoke</string>
<key>CFBundleExecutable</key><string>DearDecemberSmoke</string>
<key>CFBundleName</key><string>Dear December Smoke</string>
<key>CFBundlePackageType</key><string>APPL</string>
</dict></plist>
PLIST
swiftc -D DD_HOST_SMOKE -parse-as-library -F "$fw" -framework DearCore "$base"/ios/App/*.swift "$base/verification/HostSmoke.swift" -o "$app/Contents/MacOS/DearDecemberSmoke"
export DD_TEST_ROOT="$scratch/fixture"
"$app/Contents/MacOS/DearDecemberSmoke"
"$app/Contents/MacOS/DearDecemberSmoke"
