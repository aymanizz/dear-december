# Dear December · Android

This Gradle project contains the native Material 3 Jetpack Compose app and references the sibling **../core** Kotlin Multiplatform module. Keep those directories together. Android consumes the JVM artifact of the shared module. SwiftUI consumes its Apple framework.

## Build

Open this directory in Android Studio. Use JDK 17, SDK Platform 36 and Build Tools 35.0.0. Set ANDROID_HOME or provide sdk.dir in an untracked local.properties. Dependencies and toolchains require network access on first build.

```sh
./gradlew -PcoreOnly -PadapterCheck :core:jvmTest :verification:test
./gradlew :app:testDebugUnitTest :app:assembleDebug
./gradlew :app:installDebug
```

The app targets a development device or emulator running API 26+. No signing secret or Google credentials are required. Review target SDK, signing and application ID before distribution.

## Included

- Both apps include first-run suggestions and plan review, Today, Goals, My year, Insights and Letter. The shared planner supports daily, weekly and monthly check-ins, quantity targets, limits, measurements, projects, one-offs and linked amounts. Native screens handle pinning, reminders, goal relationships, dated corrections, yearly views, reflection and letter writing. Journals remain local. Google Sheets publishing and encrypted Drive backup are specified separately and have no active connections. Light and dark appearances use the V4 palette.
- Android adapters in Domain.kt map the original journal to shared GoalEngine rules. Suggestions, totals, weekly counts, habit toggles, upserts and removal go through the shared code.
- **Activity history** opens each goal’s dated check-ins. Choose Add activity to backdate, or tap an entry to edit the date, amount and optional note. Removal requires confirmation and offers Undo. The original ID survives edits.
- The local journal keeps its version 1 structure and file location in noBackupFilesDir. Notes are additive. An older entry without a note decodes as an empty string. Saves use AtomicFile on an IO dispatcher before publishing state. The app has no internet permission. Manual backups use the system document picker. A user-selected cloud provider may sync an exported file.

## Verification

Run the release checks in the [store guide](../store/README.md). The optional SDK-free adapter check is a subset of the normal build. See the [validation record](../docs/06-validation.md) for runtime coverage.

On a clean install, select Run 250 miles and save 4 miles. Expect one session and 4 of 250. In Activity history change the amount to 6, add a note and move it to the previous Sunday. Expect a lifetime 6 and zero sessions this week. Relaunch and confirm the note survived. Remove the record, then use Undo. Add water, check in, undo and switch system theme. For upgrade testing repeat using an M1 journal and check existing IDs, dates and amounts after the first save.

## Remaining scope

Verify reminder delivery, accessibility, migration and performance on physical devices before release.
