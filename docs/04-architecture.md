# Technical specification

## Implemented architecture

A single Gradle build includes the Android app and Kotlin Multiplatform module. Kotlin 2.2.21, Gradle 8.11.1, Android Gradle Plugin 8.10.1 and the Kotlin Compose compiler plugin are pinned. The JVM target supplies Android. iosArm64, iosSimulatorArm64 and iosX64 export the static DearCore framework. SwiftUI imports it through Xcode’s Gradle integration. Keep all three directories together.

    SwiftUI → Codable adapter ─┐
                               ├→ commonMain / GoalEngine + Planner → new records + projections
    Compose → Kotlin adapter ──┘
                  ↓ after validation
       native atomic version 1 files

**Implemented in source.** Both apps include first-run suggestions and plan review, Today, Goals, My year, Insights and Letter. The shared planner supports daily, weekly and monthly check-ins, quantity targets, limits, measurements, projects, one-offs and linked amounts. Native screens handle pinning, reminders, goal relationships, dated corrections, yearly views, reflection and letter writing. Journals remain local. Google Sheets publishing and encrypted Drive backup are specified separately and have no active connections. Shared suggestions, daily toggle, validated upsert, removal, exact decimal accumulation and Monday-based session totals. Activity edits, notes, backdating and undo use the native interfaces. JVM BigDecimal and Foundation Decimal stop at their adapters. Existing local records are read in place. Calendar day keys and record IDs survive edits. There is no online migration or shared database in this slice.

**Release design.** The persistence engines, jobs, credentials and domain contracts below are targets for later milestones. The initial stores are atomic JSON on each OS. No Sheets or Drive jobs are active.

## Platform baseline

| Layer | Android | iOS |
|---|---|---|
| Baseline proposal | Android 8 / API 26+, Kotlin, Gradle Kotlin DSL, JDK 17 compatible toolchain | iOS 17+, Swift, Xcode, Swift Package Manager |
| UI | Compose Material 3, ViewModel, StateFlow, Navigation Compose | SwiftUI, Observation, NavigationStack, structured concurrency |
| Persistence | Room over SQLite, migrations and transactions | SwiftData on device only, explicit schema migrations, CloudKit disabled |
| Work | Coroutines, WorkManager for durable network jobs, local notifications | Actors, BGTaskScheduler plus foreground reconciliation, UserNotifications |
| Auth and secrets | Google Identity authorization client, Android Keystore | Google Sign-In incremental scopes, Keychain device-only items |
| Verification | JVM tests, Room migration tests, Compose UI tests | XCTest or Swift Testing, in-memory store tests, XCUITest |

Pin SDK and dependency versions in project files. Confirm store target requirements at release. The native apps currently use a versioned atomic local file behind the repository boundary. Migrate those records before switching engines. Never expose database files as exports.

## Data flow

    SwiftUI / Compose
        ↓ user command                 ↑ observable committed revision
    Feature model → use case → local repository → protected store
                                   ├─ goals, events, memories, settings
                                   └─ transaction revision + pending work
    OS triggers → independent job runners → immutable snapshot
                                         ├─ CSV / Sheets
                                         └─ encrypted Drive archive

The store is authoritative. Views use local projections only. No server, web runtime or Google dependency in the first-run or activity-write path. ADR 001 places cross-platform rules in Kotlin Multiplatform. The native clients map records and run local transactions. The baseline storage choices can stay platform-specific behind repository interfaces. Partition modules by feature with Domain, Persistence, Scheduler and Integrations adapters. Inject clock, calendar, ID provider, credentials and file/network transports.

## Logical records

| Entity | Key fields and invariants |
|---|---|
| Profile | UUID, locale, weekStart, appearance, firstRunComplete, optional name, ordered pin IDs ≤3 |
| Goal | UUID, kind, title, category, unit code, amount, baseline, startDay, optional endDay, state, reward and plan revision |
| Schedule | goalID, cadence, weekdays, session quota, local time, pause intervals, pace segments with inclusive boundaries |
| Link | sourceID, destinationID, kind, decimal factor, period. Validate acyclic graph and same profile |
| Step | stable ID, goalID, sort index, label, dueDay, completing event ID |
| Event | UUID, commandID unique, goalID, localDay, zoneID, value, unit, note, optional stepID, createdUTC, modifiedUTC, removedRevision |
| Journal | year, draft, sealedAt, openedAt, memories with date and optional originating event, board squares and links |
| Integration | feature, opaque account ID, destination ID, cadence, enabled, config generation, acknowledged revision, last success and error category |
| Job | feature, config generation, revision, idempotency key, attempt, status, nextEligibleUTC. No contents in logs |

Use UUIDs, UTC instants and ISO local dates. Persist decimal strings or validated scaled integers with explicit scale, never binary floats for money. Retain unit metadata, compare currencies exactly, reject unsupported precision before commit. Index live events by goal and day, job by feature and generation, daily and once completions by unique scope. Make deletions reversible briefly, then purge personal content while retaining only required tombstones.

## Domain boundaries

- **Suggest(text, locale)** returns a reviewable draft or a clarification. Prioritise explicit frequency, then cap and count semantics. Currency, periods and units are separate tokens. Local rules handle common phrases. Unrecognised text opens manual choices.
- **Apply(commandID, expectedRevision, mutation)** validates, writes once and queues eligible publication in one transaction. Return the committed revision and affected goal IDs. Replaying a command returns its original result. A stale edit reloads the record and requests review. No partially committed aggregates.
- **Observe(day, settings)** derives deduplicated totals from live event IDs, including contributions but excluding supporting habits. For a measurement, break same-day ties by instant then ID. Rebuild projections after restore, midnight and calendar changes.
- **Snapshot(revision, selection)** reads a consistent transaction. A job completing revision R must leave later changes dirty. Classify cancelled, invalid input, permission, offline, conflict, quota, capacity, auth and integrity errors. Retry transient errors only.
- **Restore(stagedArchive, expectedStoreRevision)** validates before a single swap. Do not accept writes against the old revision while replacing. On success rebuild notifications, reset integrations and keep local history. On failure reopen the previous store.

## Time and pacing

Current week respects profile start. Use calendar arithmetic through leap years and daylight changes. Historical local days remain fixed. For duplicate local reminder times deliver once. For a missing time choose the first valid later time. Revalidate pending reminders on resume.

Remaining amount = max(0, target − distinct credited amount). Spread over eligible days including today and deadline. Multiply by seven for a weekly display or divide by remaining monthly buckets. Round displayed suggestions upward to the smallest supported increment. Never add rounded suggestions back into progress. With no eligible day, offer deadline review. Four-week recovery adds deficit divided by four to the base week for four weeks, then returns to base. Recompute a capped final period with exact remaining amount. Example: 10 planned, 6 logged, next four full weeks 11 each then 10. No schedule changes without confirmation.

## Quality and operations

Target p95 local save feedback below 200 ms on a representative mid-tier device with 10,000 events. Cold offline Today under 2 seconds. Profile before shipping. Paginate histories, stream exports and do file I/O off the UI thread. Test full storage, process kill, locked device and cancelled picker. Keep personal fields, notes, tokens and Google identifiers out of analytics, crash payloads and debug logs. Use supported OS file protection and exclude personal stores, caches and credentials from incidental platform cloud backup. Verify restore and transfer behaviour on real devices. No custom network calls before consent.


## Toolchain references

Check the [Kotlin compatibility matrix](https://kotlinlang.org/docs/multiplatform/multiplatform-compatibility-guide.html), [Android Kotlin support](https://developer.android.com/build/kotlin-support) and [Xcode direct integration](https://kotlinlang.org/docs/multiplatform/multiplatform-direct-integration.html) when updating pins. Kotlin 2.2.21 lists Xcode 26.0 in its tested matrix. Revalidate all Apple targets when using a newer Xcode.
