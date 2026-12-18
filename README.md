# Dear December

SwiftUI + Jetpack Compose · Kotlin Multiplatform · V4 design baseline

- [Product requirements and roadmap](docs/01-product.md)
- [Functional requirements](docs/02-functional.md)
- [Interaction design and design system](docs/03-design.md)
- [Architecture and domain contracts](docs/04-architecture.md)
- [Spreadsheet export and Google Drive recovery](docs/05-data.md)
- [Acceptance tests and developer handoff](docs/06-validation.md)
- [Native decision](docs/decisions/001-native.md) and [local data decision](docs/decisions/002-local.md)
- [iOS reference](reference/Dear-December-V4-iOS.html) and [Android reference](reference/Dear-December-V4-Android.html)
- [Design tokens](shared/tokens.json) and [artwork](shared/)

Read the product brief, then follow the release gates. Platform source directories contain native development builds. The specifications describe the complete target. No Google accounts or production credentials are required to review this package.


## Kotlin Multiplatform handoff

Open [the offline handbook](Handbook.html) for requirements and reference screenshots. Both apps now use the same [GoalEngine](core/src/commonMain/kotlin/app/deardecember/core/GoalEngine.kt). Preserve the sibling directories when importing the projects.

| Location | What it owns |
|---|---|
| [core](core/README.md) | Shared Planner, suggestions, decimal totals, weekly and monthly progress, daily check-ins, corrections, removal, common tests |
| [android](android/README.md) | Compose Material 3, native date picker, editable activity history, local files and the Gradle wrapper |
| [ios](ios/README.md) | SwiftUI, native sheets and dates, local files, history, draft letter and Xcode integration |
| verification | Android adapter checks and Apple bridge and SwiftUI smoke scripts |
| shared | V4 illustrations, light/dark token values and acceptance fixtures |

### Test without the Android SDK

From android/ use a compatible JDK, preferably 17. First resolution requires network access.

```sh
./gradlew -PcoreOnly -PadapterCheck :core:jvmTest :verification:test
```

Both apps include first-run suggestions and plan review, Today, Goals, My year, Insights and Letter. The shared planner supports daily, weekly and monthly check-ins, quantity targets, limits, measurements, projects, one-offs and linked amounts. Native screens handle pinning, reminders, goal relationships, dated corrections, yearly views, reflection and letter writing. Journals remain local. Google Sheets publishing and encrypted Drive backup are specified separately and have no active connections.

See the [run record](docs/06-validation.md) for verified builds, device availability and remaining release checks. The Android and iOS READMEs include platform build instructions.
