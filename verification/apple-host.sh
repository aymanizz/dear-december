#!/bin/sh
# Run Swift / Objective-C interop checks on an Apple Silicon Mac with Xcode.
set -eu
base="$(cd "$(dirname "$0")/.." && pwd)"
if [ "${SKIP_HOST_BUILD:-0}" != 1 ]; then
    (cd "$base/android" && ./gradlew -PcoreOnly -PappleHostCheck :core:macosArm64Test :core:linkDebugFrameworkMacosArm64)
fi
fw="$base/core/build/bin/macosArm64/debugFramework"
testlibs="$(xcode-select -p)/Platforms/MacOSX.platform/Developer/Library/Frameworks"
scratch="$(mktemp -d)"
trap 'rm -f "$scratch/BridgeTests.swift" "$scratch/Bridge.xctest/Contents/MacOS/Bridge"; rmdir "$scratch/Bridge.xctest/Contents/MacOS" "$scratch/Bridge.xctest/Contents" "$scratch/Bridge.xctest" "$scratch"' EXIT
cd "$scratch"
# The model and test class are compiled together, so no import of the iOS app is necessary.
sed '/@testable import DearDecember/d' "$base/ios/Tests/BridgeTests.swift" > BridgeTests.swift
libs="$(xcode-select -p)/Platforms/MacOSX.platform/Developer/usr/lib"
mkdir -p Bridge.xctest/Contents/MacOS
swiftc -emit-library -module-name Bridge -F "$fw" -framework DearCore -F "$testlibs" -framework XCTest -I "$libs" -L "$libs" -Xlinker -rpath -Xlinker "$libs" -Xlinker -rpath -Xlinker "$testlibs" "$base/ios/App/Model.swift" BridgeTests.swift -o Bridge.xctest/Contents/MacOS/Bridge
xcrun xctest "$scratch/Bridge.xctest"
