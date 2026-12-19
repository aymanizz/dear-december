"""Check local build metadata before store signing. Run with an xcarchive path."""
import argparse
import plistlib
import xml.etree.ElementTree as ET
from pathlib import Path
from zipfile import ZipFile

root = Path(__file__).resolve().parents[1]
build = root / "android/app/build"
package = "app.deardecember"
android = "{http://schemas.android.com/apk/res/android}"


def require(condition, message):
    if not condition:
        raise SystemExit(message)


def check_android():
    manifest, = build.glob("intermediates/merged_manifests/release/*/AndroidManifest.xml")
    data = ET.parse(manifest).getroot()
    require(data.get("package") == package, "Unexpected Android package")
    require(int(data.find("uses-sdk").get(android + "targetSdkVersion")) >= 36, "Check target SDK")
    app = data.find("application")
    require(app.get(android + "debuggable", "false") == "false", "Debuggable Android build")
    require(app.get(android + "allowBackup") == "false", "Check automatic backup")
    permissions = {p.get(android + "name") for p in data.findall("uses-permission")}
    extra = permissions - {"android.permission.POST_NOTIFICATIONS", "android.permission.RECEIVE_BOOT_COMPLETED",
                           package + ".DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION"}
    require(not extra, f"Review permissions and privacy disclosures for {extra}")
    with ZipFile(build / "outputs/bundle/release/app-release.aab") as bundle:
        require(bundle.testzip() is None, "Corrupt Android bundle")
        for path in ("base/manifest/AndroidManifest.xml", "base/dex/classes.dex",
                     "base/assets/licenses/dear-december.txt", "base/assets/licenses/material-symbols.txt"):
            require(path in bundle.namelist(), "Missing " + path)
        require(not any(name.endswith(("/journal.json", "/local.json")) for name in bundle.namelist()),
                "Journal bundled in app")
    return data.get(android + "versionName"), data.get(android + "versionCode")


def check_apple(archive):
    app = archive / "Products/Applications/DearDecember.app"
    info = plistlib.loads((app / "Info.plist").read_bytes())
    require(info["CFBundleIdentifier"] == package, "Unexpected iOS release identifier")
    require(info["DTPlatformName"] == "iphoneos", "Expected iOS device archive")
    require(set(info["UIDeviceFamily"]) == {1, 2}, "Check iPhone and iPad support")
    for resource in ("LICENSE", "material-symbols.txt", "Assets.car", "DearDecember"):
        require((app / resource).is_file(), "Missing " + resource)
    privacy = plistlib.loads((app / "PrivacyInfo.xcprivacy").read_bytes())
    require(not privacy["NSPrivacyTracking"] and not privacy["NSPrivacyCollectedDataTypes"],
            "Revisit privacy declarations")
    require(any(item["NSPrivacyAccessedAPIType"] == "NSPrivacyAccessedAPICategoryUserDefaults"
                and "CA92.1" in item["NSPrivacyAccessedAPITypeReasons"]
                for item in privacy["NSPrivacyAccessedAPITypes"]), "Missing defaults reason")
    return info["CFBundleShortVersionString"], info["CFBundleVersion"]


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("archive", type=Path)
    args = parser.parse_args()
    play = check_android()
    apple = check_apple(args.archive)
    require(play[0] == apple[0], f"Marketing versions differ: {play}, {apple}")
    print(f"{package} {play[0]} · Android build {play[1]} · Apple build {apple[1]}")
    print("Local package checks passed. Signing and store validation are separate.")
