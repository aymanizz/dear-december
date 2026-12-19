# Dear December for iOS

## Build the app

Keep the ios, android and core directories together. Use Xcode with iOS 17+ SDK support and a JDK 17 visible to the Xcode build process. With multiple JDKs, set org.gradle.java.home in your user Gradle properties. The first build needs network access for Gradle and Kotlin/Native tooling.

Open DearDecember.xcodeproj, select the DearDecember scheme and run on an iOS 17+ simulator. For a device build, select your signing team. Debug builds use `app.deardecember.prototype`. Release builds use `app.deardecember` (1.0.0, build 1). Confirm that this ID is available before registration. The two builds have independent journals. The generated project is checked in. Use XcodeGen to regenerate from project.yml if you add source files.

The first Xcode build phase invokes the adjacent Gradle wrapper with -PcoreOnly and the :core:embedAndSignAppleFrameworkForXcode task. The build uses the SDK, architecture and configuration selected by Xcode. No Android SDK is required for this phase. Xcode links the static DearCore framework from core/build/xcode-frameworks. Do not copy binaries into the project or run the Xcode-specific task in a plain terminal.

## Responsibilities

SwiftUI owns the screens, accessibility, date picker, locale presentation, image resources, light/dark appearance and sheet navigation. The existing version 1 Codable file stays in Application Support/Journal/local.json, written atomically with iOS file protection and backup exclusion. The journal stays on this device unless the user exports a copy. No Google authorisation is required.

App/Model.swift adapts UUIDs, decimal strings, local calendar dates and notes for GoalEngine and Planner. Kotlin Multiplatform owns suggestions, deduplication, check-in rules, summary calculations, weekly windows, edits and removals. No independent Swift implementation of these rules is bundled.

## Verify

Run Product → Test on the DearDecember scheme. Tests/BridgeTests.swift exercises the real KMP bridge, including a legacy version 1 record, JSON reload, dated correction across week boundaries, removal, duplicate check-in, invalid future day and savings amount parsing. The tests write to an isolated temporary directory.

Try Run 250 miles, save 4 miles, and open History from Today. Select the activity to edit its amount, note or date. Moving it to the previous week should preserve the cumulative value and decrease the current-week count. Removal requires confirmation. Undo restores the entry with its original identifier until dismissal or the next goal change. Use My year → Review day to add a missed activity. Relaunch to verify persistence.

## V4 flows

- First-run suggestions, daily and recurring check-ins, amounts and session counts, limits, measurements, projects, one-offs and dependent goals. Under More options choose a category, deadline, related goal, time and reward. Contributions use the same unit and one level of nesting.
- Today shows a ranked agenda, week strip and recent logs. Goals groups by category, handles pins, pausing and archive. Tap a goal name to view or change its plan. My year contains pixels, bingo and deadlines.
- Insights provides activity comparisons and pace controls. Letter supports drafts, sealing, December opening and a read-only archive, editable memories and monthly reflection. The profile button controls name, theme and onboarding replay.
- iOS local reminders request permission on first opt-in. A bounded queue schedules up to 32 occurrences per goal and 60 notifications in total, replenished when the app reopens or an activity changes. Reminders use generic text. No notifications are scheduled by the macOS smoke host.

Verify actual delivery, accessibility, foreground and background calendar transitions and dark mode on a physical iPhone. The app stores one current letter, archived letters and one bingo board. Native app signing, store submission, Google Sheets and automatic Drive backup remain outside this implementation.

On Apple Silicon, ../verification/apple-host.sh runs the real bridge cases without an iOS simulator. macOS tests do not validate iOS file protection or device signing.

Run ../verification/swiftui-host.sh on Apple Silicon to exercise the SwiftUI window and journal across two launches using isolated test data. The iOS simulator or device remains necessary for iOS-specific testing.

## Journal backup and recovery

In Preferences → Backup & Restore, choose Export Backup and select a private Files destination. A version 1 backup contains the complete native Codable journal in a JSON envelope with `format` set to `dear-december` and `platform` set to `ios`. Sealed letters are readable in the unencrypted file. Keep backups private and remove older exports manually.

On an iPhone or iPad, choose Restore Backup during onboarding, in Backup & Restore, or if the local journal cannot open. Only iOS backups up to 16 MiB are supported. After validation the app shows counts and asks before replacing the entire journal. Restoring also clears undo state and recomputes local reminders. OS permissions and the debug clock are excluded.

Preferences → About includes the version, privacy and support links, bundled licenses and Delete All Data. Deletion writes an empty journal and clears notification requests. Copies exported to Files are independent.

For a release smoke test, export a journal containing a sealed letter, a linked goal and a dated activity. Check cancellation, an invalid file and a valid restore after reinstalling on another test device. Verify that reminders, appearance and entries survive relaunch. Confirm deletion returns to onboarding and leaves the exported copy intact.
