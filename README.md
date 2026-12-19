# Dear December

A local-first goal journal for Android and iOS. Turn a New Year’s resolution into a plan, record small steps and write a letter to open in December.

[Website](https://aymanizz.github.io/dear-december/) · [Design and product handbook](Handbook.html) · [Report an issue](https://github.com/aymanizz/dear-december/issues)

![Mountain Journey at dusk](shared/landscapes/05-mountain-journey-evening.svg)

**Development preview.** Build from source to try it. The apps aren’t available in the app stores yet.

## What you can do

- Start with a wish like “Run 250 miles”. Adjust the target and weekly sessions. One run updates both.
- Track habits, amounts, limits, measurements, projects, one-offs and linked goals. Choose from 20 illustrated icons.
- Visit a past day, fix an entry or undo a check-in. Today moves logged goals below those still waiting.
- Explore your year in pixels, a bingo board or a timeline. Shuffle seven landscapes through four times of day.
- Seal a letter for 1 December, open it with confetti and keep it in a read-only archive. In December, new goals and letters default to the following year.

## Screenshots

| Today · Android | Today · iOS dark mode | My Year in Pixels · Android |
| :---: | :---: | :---: |
| [![Running, reading and meditation progress](site/screens/progress.png)](site/screens/progress.png) | [![Today’s focus beneath a moonlit mountain scene](site/screens/today.png)](site/screens/today.png) | [![205 active days marked in green through November 20](site/screens/pixels.png)](site/screens/pixels.png) |

## Your journal

No account is required. Journal data stays on the device. Removing the app may erase your data. Letter sealing is an app feature, not encryption. Debug builds include a clock override in Preferences that can affect real journal entries. Use a simulator or test device for date experiments.

Notifications are optional. Open Preferences to export a manual JSON backup through the system file picker. Keep it private. Anyone with the file can read your journal, including sealed letters. Restore on first launch or from Preferences. Restore replaces local data after confirmation. Android files work on Android, and Apple files work on iPhone and iPad. The limit is 16 MiB.

Preferences → About includes the app version, licenses, [privacy policy](https://aymanizz.github.io/dear-december/privacy/), [support](https://aymanizz.github.io/dear-december/support/) and local data deletion. Delete exported files separately. Automatic Google Drive backup and Google Sheets publishing remain [design proposals](docs/05-data.md).

## Build locally

Clone this repository and keep the sibling directories together. First builds require internet access for toolchain dependencies.

### Android

Use JDK 17, Android SDK Platform 36 and Build Tools 35.0.0. Set `ANDROID_HOME` or configure the SDK in Android Studio. Open the [android](android/README.md) directory, or connect an API 26+ device and run the following from the repository root.

```sh
cd android
./gradlew :core:jvmTest :app:testDebugUnitTest :app:assembleDebug
./gradlew :app:installDebug
```

### iOS

Use macOS, Xcode with an iOS 17+ simulator, and a JDK visible to the Xcode build process.

```sh
open ios/DearDecember.xcodeproj
```

Select the DearDecember scheme and an iPhone simulator. Run with ⌘R or test with ⌘U. Xcode builds the Kotlin framework automatically. For physical devices, configure your own signing team and bundle identifier. See the [iOS build notes](ios/README.md).

### Shared rules

The [Kotlin Multiplatform core](core/README.md) supplies planning, progress and calendar rules to SwiftUI and Jetpack Compose. To test it and the Android adapter without the Android SDK, run the following from the repository root.

```sh
cd android
./gradlew -PcoreOnly -PadapterCheck :core:jvmTest :verification:test
```

## Project guide

[Release instructions](store/README.md) · [Store listings and review notes](store/listings.md)

[Product brief](docs/01-product.md) · [Functional requirements](docs/02-functional.md) · [Design system](docs/03-design.md) · [Architecture](docs/04-architecture.md) · [Verification and remaining checks](docs/06-validation.md)

The specifications include future work. The [reference prototypes](reference/) and earlier screenshots document design iterations. The native apps are the current implementation.

## AI use disclosure

This codebase uses AI.

## License

Android interface symbols use [Material Symbols](https://github.com/google/material-design-icons) under the [Apache License 2.0](android/app/src/main/assets/licenses/material-symbols.txt). Third-party components retain their own licenses. Dear December is licensed under the [MIT License](LICENSE).
