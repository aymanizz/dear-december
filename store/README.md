# Dear December release guide

Version 1.0.0 uses build 1 on both platforms. Verify that the proposed identifier `app.deardecember` is available in both developer accounts before the first upload. The iOS debug build keeps `app.deardecember.prototype`. Its sandbox is separate from the production app. To move a test journal, export it before switching apps.

## Release material

- [Listing text, reviewer notes and proposed declarations](listings.md)
- [Play assets](play/) include the icon, feature graphic and five 1080 × 1920 native captures. Run `store/render.sh` on macOS with librsvg and Georgia installed to regenerate the icon and graphic.
- [Apple assets](apple/) contain screenshots for large iPhone and iPad displays. The 1024 × 1024 icon ships in the asset catalog.
- [Privacy](https://aymanizz.github.io/dear-december/privacy/) and [support](https://aymanizz.github.io/dear-december/support/) are served from the GitHub Pages branch. Keep them live and review them whenever data handling changes.

## Android

Install SDK Platform 36 and Build Tools 35.0.0. Use a JDK compatible with Gradle 8.11.1, such as JDK 17. From the repository root run the following.

```sh
cd android
./gradlew :core:jvmTest :app:testDebugUnitTest :app:testReleaseUnitTest :app:lintRelease :app:bundleRelease
cd ..
```

The output is `android/app/build/outputs/bundle/release/app-release.aab`. It is unsigned by default. For a Play upload, create or select a dedicated upload key using [Android Studio’s signing workflow](https://developer.android.com/studio/publish/app-signing). Keep the keystore and recovery credentials outside the checkout and retain a secure backup. Inject all four variables into the build environment from a secrets manager.

| Variable | Value |
| --- | --- |
| DD_STORE_FILE | Absolute path to the upload keystore |
| DD_STORE_PASSWORD | Keystore password |
| DD_KEY_ALIAS | Upload key alias |
| DD_KEY_PASSWORD | Private key password |

Run the bundle task again. Verify the signed bundle with `jarsigner -verify -verbose -certs` and compare the signer certificate with the expected upload certificate. Enable Play App Signing in Play Console. Never upload a bundle signed by a disposable or debug key. A debug APK using the same application ID cannot update a Play install signed by a different key. Export any test journal before uninstalling.

## iPhone and iPad

Use Xcode with the iOS SDK, a JDK visible to the build process and the Kotlin Gradle wrapper in the sibling Android project. Run the DearDecember scheme’s tests on an iPhone simulator. For an unsigned device build, run the following from the repository root.

```sh
xcodebuild -project ios/DearDecember.xcodeproj -scheme DearDecember \
  -destination 'generic/platform=iOS' -configuration Release \
  -archivePath "$PWD/ios/build/DearDecember.xcarchive" CODE_SIGNING_ALLOWED=NO archive
python3 store/check-release.py ios/build/DearDecember.xcarchive
```

The script checks the locally built AAB, merged release manifest and Apple archive. It does not sign, upload or certify either binary. To distribute, select the Apple developer team and registered identifier in Xcode. Archive the Release scheme again with signing enabled. Validate in Organizer, upload to App Store Connect and distribute through TestFlight. Confirm app privacy, export compliance, age ratings and contact information against the final signed build.

## Before public rollout

1. Install the signed builds via Play testing and TestFlight. Check clean installation, upgrades, large type, screen readers, tablet windows and permission denial on physical devices.
2. Use a disposable journal to export, cancel restore, delete and restore after relaunch. Include an existing sealed letter. Check reminders after restore and restart. Confirm the debug clock is absent.
3. Check day and year boundaries, December letter opening and archive, January plans and notification delivery. Keep real journal data out of screenshots and logs.
4. Review the listing copy, rights, support email, audience, pricing and territories. Complete any [required Play closed testing](https://support.google.com/googleplay/android-developer/answer/14151465) before requesting production access. Increase build numbers on subsequent uploads.
5. After approval, add the live store links to the website and README. Avoid announcing availability until each link works.
