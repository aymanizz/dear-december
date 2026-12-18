# Interaction design and design system

The following are actual screenshots from the platform-specific V4 HTML prototypes, iOS on the left and Android on the right. They are light-mode references, not native build captures. Dark mode is specified below. Use the bundled reference files for interaction context. Never embed the HTML inside the apps.

## First run

![The illustrated landscape anchors the first question. Four examples and a visible skip action keep the first decision small.](images/V4-Onboarding.png)

Keep the scenic illustration at the top, followed by one question, the wish field, four quick starts and the primary action. A chip goes to editable review. Free text goes through the same review, with one clarification when needed. No calendar, activity history or name is prefilled in production. On small screens let content scroll and preserve keyboard reachability.

**Example journey** — “Run 250 miles” → amount, unit, deadline, suggested weekly pace and optional sessions → save → Today. **Casual journey** — “Drink more water” → daily check-in → save → tap once. Keep dependencies, rewards and secondary schedules inside More options. Never show all goal types on entry.

## Today and navigation

![Today uses the landscape, a week strip, one progress row, a history entry and a letter invitation.](images/V4-Today.png)

Use five persistent destinations after onboarding. Preserve each stack and scroll position. Today opens goal detail from the row and logging from the trailing action. Goals shows pins, then expandable groups. My Year switches among Pixels, Bingo and Timeline. Insights leads with one supported finding. Letter collects the draft and memories. Profile opens preferences, including Data and privacy. Use a calm empty state with one useful action instead of fabricated progress.

## Logging

![A native sheet keeps the goal in view. Quantity, date and note precede the exact effects of saving.](images/V4-Logging.png)

Focus the amount field and display the unit outside the editable value. Support comma decimals, screen readers and hardware keyboards. Keep Save reachable above the keyboard. Close returns to the invoking row and announces the new amount. Unsaved edits require discard confirmation. Report database failure inline with Retry and retain input. Existing entries reuse this sheet with an explicit remove action.

## Native mapping

| Element | iOS | Android |
|---|---|---|
| Navigation | SwiftUI TabView, NavigationStack per tab, system back gesture | Compose Material 3 NavigationBar, NavHost, predictive back |
| Shell | SF system, centred entry brand, grouped surfaces, SF Symbols | Roboto, leading brand, tonal surfaces and Material icons |
| Input | Filled rounded fields, system pickers, decimal pad with Done | OutlinedTextField, Material date/time pickers, IME actions |
| Actions | Rounded 12 pt filled button and borderless secondary | Filled pill and text button, selected navigation pill |
| Sheet | Native detents, close affordance and dismissal confirmation | ModalBottomSheet with handle, Back and window insets |
| Feedback | Inline confirmation and optional success haptic | Snackbar with Undo and optional platform haptic |
| Files | File exporter and share sheet | Storage Access Framework and system share chooser |

Use native idioms even where screenshots differ. Preserve the user’s system chrome, font settings and back behaviour. No fake status bar, phone frame or demo date. On wide layouts centre reading content at 600 logical units and allow list/detail when room permits.

## Foundations

The executable palette lives in shared/tokens.json. Map roles to xcassets or semantic SwiftUI colours and Material ColorScheme. Keep fixed brand colours when Android dynamic colour would replace the woodland palette.

| Role | iOS light | Android light | Dark, both |
|---|---|---|---|
| Canvas | #F6F7F4 | #F9FAF3 | #101913 |
| Surface | #FFFFFF | #EEF2E9 | #1C2921 |
| Ink | #192720 | #19201C | #F0F5EF |
| Secondary | #56675E | #4D5D54 | #BBCBC0 |
| Primary / on primary | #17644A / white | #216A4D / white | #9EDBB8 / #133424 |
| Progress panel | #E2EFE6 | #DDEEE0 | #253F31 |
| Letter panel | #F6E9D4 | #F6E9D4 | #402F22 |
| Divider | #DFE5DF | #DCE3DA | #394B40 |
| Error | #983722 | #983722 | #FFB49E |

**Type.** Preserve the envelope and bold italic serif wordmark at 22–23. Reserve regular or italic serif at 30–32 for the landscape greeting. Use platform display 32, section 22, body 16–17, supporting 14 and caption 13. Treat sizes as starting points in pt or sp, scale with accessibility settings and wrap labels. Align numeric amounts using tabular digits.

**Layout.** Four-unit base, margins 16–20, row gaps 12, section gaps 20–24. Card radius 16–18, scene 20, bar 6 high. Minimum hit areas 44 pt or 48 dp. A small pixel grid also needs a navigable date list. Provide an accessible name, current value, hint and selected state for controls. Support RTL, 200% type, high contrast and reduced motion. Check text at 4.5:1 and critical non-text states at 3:1. Use outlines or labels for selection. Never rely on red/green alone.

**Artwork and motion.** Use shared landscape, envelope and spot assets extracted from V4. Keep cabin on the right. In dark mode retain the warm postcard as a bounded illustration with dark forest text on its light sky. Move text below the illustration if it cannot fit. No global inversion. Use a short native check animation that respects reduced motion. Decorative images stay out of the accessibility tree.

**Settings copy.** Show “Saved on this device” independently from Google status. Under Data and privacy, show Export file, Linked Google Sheet and Google Drive backup. Each connection displays account, last successful run, next eligible date and independent Off, Waiting, Running, Up to date, Needs attention states. A readable spreadsheet and an encrypted recovery copy have different privacy consequences. Explain them before consent.

Use [Apple accessibility guidance](https://developer.apple.com/design/human-interface-guidelines/accessibility) and [Compose accessibility defaults](https://developer.android.com/develop/ui/compose/accessibility/api-defaults) to validate implementation on each platform.

## Native review revision · 18 December

Today uses the seven illustrated landscapes. Preferences → Shuffle selects a different landscape each day. Turning Shuffle off keeps the current scene. Selecting a fixed landscape turns Shuffle off. The selected date affects the date label and journal only. The local app clock sets morning at 05:00, noon at 12:00, evening at 17:00 and night at 21:00. A single local record holds the day, landscape key and four random greeting choices. Each new day replaces that record. Changing weeks, switching tabs or restarting within the day preserves the choices.

Use the calendar control above the week to jump to a day or move one week at a time. Only the day number gets the selection circle. Previous activity appears inline and Today returns to the current date. The tab name stays familiar. The illustrated letter card keeps its supporting text and the empty log explains the first action.

Phones use portrait. Larger windows retain rotation. SwiftUI presents paired columns at tablet widths. Compose centres a reading column up to 680 dp. The banner uses the full column width. The title, navigation icon, profile action, controls and surfaces use native conventions. Android uses [Material 3 segmented buttons](https://developer.android.com/develop/ui/compose/components/segmented-button) for short mutually exclusive choices and [Material date pickers](https://developer.android.com/develop/ui/compose/components/datepickers) for calendar selection.

## Goal icons

Open a suggested plan or edit an existing goal. Choose Goal Icon on iOS or Change beside Goal icon on Android. The picker offers 20 labelled illustrations, shows the current selection and includes a shortcut to the suggestion for the current goal title. Selecting an icon returns to the draft. Confirm the plan to save or cancel to leave the goal unchanged.

The shared GoalIcons catalogue uses stable keys in the local journal. Existing Android goals without a choice retain title-based suggestions. iOS retains the original saved artwork. Custom choices survive title changes. Both native builds use the same PNG artwork generated from the SVG sources in shared.

## Navigation and dark appearance

Android uses [Material motion patterns](https://github.com/material-components/material-components-android/blob/master/docs/theming/Motion.md). Switching tabs fades the old content out before the new page fades in and scales from 96%. Nested pages shift 30 dp along the horizontal axis, reversing on Back and mirroring in right-to-left layouts. Transitions last 300 ms at normal animation speed. Each outgoing page keeps its original goal or date until the animation ends.

In dark appearance both apps use a deep slate overlay and warm white type at every hour. The overlay fades to 12% near the right edge. Light appearance and the underlying illustrations remain unchanged.
