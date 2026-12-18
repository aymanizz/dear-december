# DearCore

One Kotlin Multiplatform module for Android and iOS. The Gradle root remains in ../android to preserve Android Studio setup and use one wrapper. Run from android/ with JDK 17 on PATH. The first build downloads dependencies.

```sh
./gradlew -PcoreOnly :core:jvmTest :core:jvmJar
# macOS with Xcode, Apple Silicon
./gradlew -PcoreOnly :core:linkDebugFrameworkIosSimulatorArm64
./gradlew -PcoreOnly :core:iosSimulatorArm64Test
# Device library
./gradlew -PcoreOnly :core:linkReleaseFrameworkIosArm64
```

Omit -PcoreOnly for the Android application. Xcode runs its own Gradle phase. JVM 17 bytecode is intentional. The library uses only portable Kotlin, and Android packages that artifact through its usual D8 pipeline. The Apple static framework name is DearCore. Nothing here renders screens.

## Public contract

Planner.suggest maps English wishes to editable PlanSpec values. Planner.progress derives current values, time windows, sessions, pace and catch-up estimates. Planner.priority scores Today items. Both clients supply local dates and the relevant related records. GoalEngine handles the underlying dated event operations and decimal totals. Suggestions use deterministic patterns and can misinterpret ambiguous or multilingual input.

ActivityRecord carries an opaque stable ID, a Gregorian local day in YYYY-MM-DD, a plain positive decimal and an optional note represented by an empty string. The host supplies the clock and generates IDs. Never convert instants in the shared core or send formatted currency symbols in numeric inputs.

- summary takes events from one goal and a target string. Total and weekTotal are decimal strings. Only fraction uses Double for the progress bar. Weekly counts span Monday up to the selected day inclusive. Future events are excluded.
- upsert uses the event ID as identity. Corrections replace rather than append. Invalid dates, future entries, duplicate habit days and invalid amounts return unchanged records. The UI verifies acceptance before closing.
- toggle accepts a fresh ID for a new gesture. Replaying an existing entry ID while checked has no effect. Removal and correction use the stored ID. A durable command ledger for replay after deletion remains a release requirement.
- remove leaves the other events unchanged. Undo restores the original record through upsert.

The current full-list mapping favours small local journals. Profile 10,000 entries before release. Keep tests in commonTest and native bridge tests next to their app. Keep platform adapters thin. Do not fork the calculation paths.

## Optional host checks

The adapterCheck property adds a small SDK-free JVM project that compiles the actual Android adapter. Run from android/ with the same Gradle wrapper.

```sh
./gradlew -PcoreOnly -PadapterCheck :core:jvmTest :verification:test
```

On an Apple Silicon Mac with Xcode, run ../verification/apple-host.sh. The opt-in macOS target runs common Kotlin/Native tests and exports the same API for Swift tests without launching a phone simulator. This checks the model and bridge, not SwiftUI or iOS file protection.
