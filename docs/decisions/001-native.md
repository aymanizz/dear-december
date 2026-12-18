# ADR 001 · Native presentation with a shared domain

**Status** — Accepted and implemented in the starters. The user selected Kotlin Multiplatform for common domain code while retaining native presentation. This supersedes the original independent rule implementations.

## Why share the domain

A 4-mile run must count exactly once after a correction, a change of week or a device restore. Repeating parsing, dates, projections, reward logic and backup compatibility in two languages creates a continuing verification cost. The original M1 implementations illustrated the risk. Android recognised an explicit distance in a wish, while iOS could infer a running target even when no distance is specified. The native designs also deliberately diverge on sheets, control shapes and navigation. Those differences are valuable.

| Approach | Best fit | Cost for this product |
|---|---|---|
| Independent Swift and Kotlin | Teams with separate roadmaps or very little shared logic | Parallel implementation of every calculation and migration, plus drift testing |
| Kotlin Multiplatform core, SwiftUI and Compose UI | Matching data rules with distinct platform interfaces | Gradle and Xcode integration, Kotlin/Swift interop, native screens still built twice |
| Flutter with adaptive components | One Dart team, rapid shared screen development and willingness to use a common presentation layer | Existing native views need rewriting. Some platform choices still need explicit adaptations and native service integration. |

## Module boundaries and next steps

- **commonMain** — plain data and domain types, parser, date and unit validation, schedule math, relationships, goal projections, CSV mappings, archive schema and migration rules. Expose small immutable results and typed failures. Represent money with scaled integers and explicit rounding. Do not leak JVM-only BigDecimal or java.time into portable code.
- **Platform adapters in each app** — bridge local persistence and clock, cryptographic key custody, provider authorisation, notifications and OS work queues through narrow interfaces. Initially retain platform repositories and migrate local records explicitly before changing storage.
- **Apps** — SwiftUI and Compose retain view state, accessibility, routes, typography, localisation, keyboard behaviour and system pickers. Use a Swift wrapper for exported Kotlin types. A Swift view should be previewable with a fake domain.
- **Shared persistence candidate** — evaluate Room KMP after the domain trial if schema drift warrants a single database. Avoid changing persistence and UI integration in one release.

## Implementation and rollback

The Gradle root in android includes the sibling core module. The application depends on its pure JVM artifact. Xcode builds a static DearCore framework for the selected SDK. Both clients send immutable records to GoalEngine. The shared tests cover T01, T02 and decimal and calendar boundaries. Higher-level use cases will move into commonMain as implemented.

The release gate remains a clean-cache build, simulator and physical checks, legacy journal round trips and parity on calendar boundaries. Existing native version 1 stores are retained. No bulk conversion runs on launch. Android notes are additive. A rollback build must preserve this new field before editing a migrated journal. Restore the previous app and journal together from a protected development snapshot for a failed upgrade test. Do not roll back by clearing local data.

## Evidence

Google describes [supported KMP sharing boundaries](https://developer.android.com/kotlin/multiplatform). JetBrains documents [incremental extraction of shared logic](https://kotlinlang.org/docs/multiplatform/multiplatform-integrate-in-existing-app.html). Flutter documents [automatic and app-selected platform adaptations](https://docs.flutter.dev/ui/adaptive-responsive/platform-adaptations). See also [Room on Kotlin Multiplatform](https://developer.android.com/kotlin/multiplatform/room).
