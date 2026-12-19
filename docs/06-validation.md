# Verification and engineering handoff

Build the common tests first, then test both native adapters against the shared implementation. Use the shared assets and palette with a local repository. Do not add a WebView, sign-in, sample history, fixed dates or real external writes. Include build instructions, tests, limitations and an implementation status. Preserve a path to the full release model. The cases below are acceptance criteria, not claims about passing tests.

| Test | Requirements | Given and expected result |
|---|---|---|
| T01 | F01–04 | Clean install offline, skip, replay, choose water. Save once through rapid taps. Relaunch shows one goal and no account dialog. |
| T02 | F02–06 | Enter “Run 250 miles”. Set three sessions. Log 4 miles. Expect 4/250, 1.6%, weekly 4 and one run. Edit to 6. Count stays one. Move to previous week. Total stays 6, current week zero. |
| T03 | F07–11 | £500 cap with £285 spent leaves £215. 80 → 75 against 70 yields 50%. Two hours at 20 yields 40 minutes. Reject a cycle or currency mismatch. Rename a completed step and preserve its ID. |
| T04 | F12–15 | Add 20 goals, pin three and pause one. No paused reminder. A 4-unit deficit over four full weeks adds one per week then expires. Archive and restore retain events. |
| T05 | F13, F16–17 | Leap day review, timezone travel, midnight, Monday and month reset. No historical date drift. Denied notification permission leaves goal usable. Check removal and undo across pixels, bingo and totals. |
| T06 | F18–20 | Empty Insights contains no invented streak. Seal and reopen at year boundary. Screen reader exposes dates and amounts. Switch system appearance during sheet entry at 200% text with keyboard open. |
| T07 | F21–22 | Export Unicode, commas, newlines, formula-like names and negative measurements. Parse without evaluation. Repeat publish, edit, delete, cancel mid-stage and relink. Same row IDs, no private text, no unrelated cell changes. |
| T08 | F22–23 | Enable either connection alone. Change accounts while offline. Revoke permission or return 429. Jobs never cross accounts and local logging continues. Disconnect cancels retries. |
| T09 | F23–24 | Restore Android to iOS and reverse using a disposable tenant. Wrong key, corrupt tag, bad references, unsupported version and interrupted swap leave local records intact. Verify the selected revision and no immediate outbound writes. |
| T10 | All | Run offline first, system light and dark, compact and large screens, changed locale, screen reader, interrupted launch and storage exhaustion. Record device, OS, build, outcome and residual issues. |

## Delivery order

1. Both platforms implement T01 and the first log in T02. Use platform-specific V4 screens and shared images. Record real build/test output.
2. Add migrations, full relationships, dates and lifecycle. Complete T02–06 before touching production Google data.
3. Use fake transports for T07–09, then developer-owned test accounts only. Obtain signing, OAuth registrations, security review and privacy approval before distribution.

Shared machine-readable scenarios live in shared/scenarios.json. Use the supplied clock only in tests. The short event keys identify fixture objects and should map deterministically to UUIDs in the test adapter.


## Migration gates

- Build core JVM tests without an Android SDK using the coreOnly project property. Check that both native adapters import the same GoalEngine.
- Load a v1 journal with old IDs and a missing Android note. Add a dated note, relaunch and ensure every previous entry is unchanged. Verify corrections across Sunday/Monday, rejected duplicates and cancel/undo.
- Use the iOS bridge tests for Swift name mapping and v1 JSON round trips. Build the Android application and both Apple architecture families. Apply T01–04 to light and dark themes on real devices before release.

## Native verification · 18 December 2026

| Check | Observed result |
|---|---|
| Shared rules | 12 common cases passed on JVM and the same 12 on Kotlin/Native macOS ARM64. |
| Android | SDK 34 debug APK assembled. All 6 app unit tests passed. |
| Apple frameworks | Debug device ARM64, simulator ARM64 and macOS ARM64 built. |
| Swift bridge | 4 XCTest cases passed against the generated macOS framework, including an older journal and V4 planning. |
| iOS | A fresh iPhone 16 simulator running iOS 27.3 launched the SwiftUI app. Four hosted XCTest cases passed with zero failures. |
| SwiftUI host | Two macOS launches with an isolated test journal. The harness checked a visible window, saved a four-mile activity, selected all five tabs and verified the activity after relaunch. |

The Apple host harness changes application state programmatically. It does not test touch gestures, iOS file protection or notification delivery. The simulator run below covers SwiftUI launch and the Kotlin bridge. Physical iPhone testing, notification delivery and gesture coverage remain outstanding.

### Scope and release checks

Both apps include first-run suggestions and plan review, Today, Goals, My year, Insights and Letter. The shared planner supports daily, weekly and monthly check-ins, quantity targets, limits, measurements, projects, one-offs and linked amounts. Native screens handle pinning, reminders, goal relationships, dated corrections, yearly views, reflection and letter writing. Journals remain local. Google Sheets publishing and encrypted Drive backup are specified separately and have no active connections.

Use T01–06 to verify each interaction, especially ambiguous wishes, relationship edits, calendar boundaries, notification delivery, large text and screen readers. The current rules use Monday weeks and pattern-based English suggestions. The local files hold a current letter, a read-only letter archive and a board. Database migration, multi-year retention and integration tests T07–09 remain release work. Build commands are in the platform READMEs.

## Android emulator walkthrough

Captured on Android 11 (API 30, ARM64, 720 × 1520). The debug APK installed on a clean virtual device. Selecting the running example opened a 250-mile plan with three weekly sessions. Saving four miles, force-stopping the process and launching again restored the four-mile entry. System dark mode applied across all five tabs. The Android crash log remained empty during this run.

| First launch | Plan review | Activity |
|---|---|---|
| ![Welcome](images/Android-Welcome.png) | ![Suggested plan](images/Android-Wish.png) | ![Logging four miles](images/Android-Amount.png) |

| After restart | Dark appearance | Goals |
|---|---|---|
| ![Restored activity](images/Android-Restored.png) | ![Today in dark mode](images/Android-Dark.png) | ![Goal list](images/Android-Goals.png) |

| My year | Insights | Letter |
|---|---|---|
| ![One active day](images/Android-Year.png) | ![Insight summary](images/Android-Insights.png) | ![Letter](images/Android-Letter.png) |


## iOS simulator walkthrough

Captured on a fresh iPhone 16 simulator with iOS 27.3 (ARM64, 1179 × 2556). The first build rendered blank illustration areas. Compiling the seven images into an Apple asset catalogue restored the landscape, envelope and activity art. The Xcode project now includes Images.xcassets. The simulator package uses the same native binaries with that compiled catalogue. The following captures and tests used the corrected package.

| First launch · light | Onboarding · dark |
|---|---|
| ![iPhone onboarding in light mode](images/iOS-Welcome.png) | ![iPhone onboarding in dark mode](images/iOS-Dark.png) |

A version 1 journal fixture was placed directly in the isolated app container while the app was stopped. It contained one four-mile run against a 250-mile goal with three weekly sessions. The first launch and a separate cold launch in dark mode both showed 4 of 250 miles, one of three sessions and the note “Park loop”. This verifies reading and redisplaying existing local data. No touch entry was simulated.

| Today · seeded journal | Today · after restart |
|---|---|
| ![iPhone Today with test journal](images/iOS-Today.png) | ![iPhone Today in dark mode after relaunch](images/iOS-TodayDark.png) |

Xcode test-without-building ran four hosted bridge tests. They exercised daily check-ins and savings parsing, existing journal compatibility, planner and journal round-trip, and corrected activity totals across a weekly boundary after a file reload. All four passed. These are integration tests and do not establish full end-to-end UI coverage.

## Native review build · 18 December 2026

The galleries above show the previous V4 builds. The current review build adds a calendar above the week, highlights only the selected day number, restores the letter caption and first-log help, and puts the date on the changing illustration.

| Check | Result |
|---|---|
| Shared JVM rules | 14 passed, including the hour boundaries and daily greeting variants |
| Android adapter | 7 passed, including a plan crossing into January |
| Pixel 7 Pro | Debug APK installed as an update over wireless ADB. Package manager confirmed the update. |
| iOS 27.3 | The ARM64 simulator app and test bundle built from source, including the asset catalogue. All 5 hosted XCTest cases passed. |
| iPhone 16 simulator | Verified the existing journal opened in Today with the morning scene, day selection and empty-log instructions. |

For hands-on review, open a past date, return to Today, create a next-year goal and use the profile debug clock to compare 31 December with 1 January. Check the Android keyboard gap, touch feedback, larger font sizes and tablet layouts on representative devices. Automated tests cover the planner and native data adapters. They do not exercise every gesture or confirm notification delivery.

## Week controls and sheet actions · 18 December 2026

The latest Android review build passed 9 app tests and 14 shared JVM tests. Isolated emulator checks confirmed that a four-mile entry stayed on the selected Friday, advancing one week restored Today, and name and appearance changes survived a cold restart without a Save button. The Pixel received an in-place wireless update. The Android launcher uses the same envelope artwork as iOS with the platform launcher mask.

The iPhone simulator build passed 5 hosted integration tests. Six editors use Cancel and Done in the top toolbar. Preferences, details, history and celebration use Close. The tests cover data and planning logic. Interactive sheet review remains manual. See [Apple’s sheet guidance](https://developer.apple.com/design/human-interface-guidelines/sheets).

For routine regression checks use unit tests, compiler diagnostics, package metadata and concise text reports. Reserve screenshot capture for explicit visual review requests.

## Seasonal update

The shared JVM suite passed 19 tests, Android passed 16 local tests and the iOS simulator passed 12 hosted tests. Cases include daily selection recovery and rotation, December planning defaults, focus ordering after logging and undo, sealed-letter transitions, archive persistence and reminder eligibility. The SDK-free adapter run repeats Android cases. No screenshots were used. Delivery on a live 1 December and visual effects remain manual checks.

## Version 1.0.0 release preparation · 19 December 2026

| Check | Result |
| --- | --- |
| Kotlin Multiplatform | 19 JVM tests passed |
| Android | 22 debug and 22 release tests passed. API 36 bundle built. Lint reported 0 errors, 19 warnings and one hint. |
| Android signing | A temporary test key signed a local bundle. Jarsigner verified the signature. The bundle was then rebuilt unsigned. No production key is in the repository. |
| Android Files | A separate API 30 emulator exported a sample journal with three goals and 259 entries, erased local data and restored from onboarding. All JSON fields matched after restart. The final Android build also recovered the earlier export after deletion and a cold restart, with identical fields. |
| iOS | 15 hosted simulator tests and 15 host tests passed. Xcode 27.3 produced an unsigned ARM64 device archive with the app icon catalog, licenses and privacy manifest. |
| iOS Files | UI automation on an isolated iPhone 17 Pro Max simulator exported through Files, selected the saved backup and confirmed restore. A second run deleted the sample data in About, restored from onboarding and confirmed the running goal remained accessible after restarting. |
| Metadata | Both builds use app.deardecember, version 1.0.0 and build 1. The local package check passed. The Android release manifest contains no internet permission. |

The [release guide](../store/README.md) covers physical devices, signing, store validation and remaining review work. The unsigned artifacts are local development outputs. No public install packages are attached to the repository.
