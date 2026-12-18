# Functional requirements

These are release requirements. All apply to Android and iOS. “Today” is the local civil date returned by an injectable clock. Use a Gregorian calendar, locale-aware labels, a configurable week start and Monday as the test default. Store the chosen calendar day with each entry to preserve intent across travel.

## First session and planning

| ID | Behaviour | Observable acceptance |
|---|---|---|
| F01 | Show first run once, with editable text, four examples and Skip. No sign-in, consent or notification prompts. | Skip opens empty Today. Replay never clears an existing goal. |
| F02 | Parse locally using locale-aware numbers, common units, frequencies, currency and intent. For ambiguity, offer choices and manual setup. | “Read more” asks books or habit. “Drink more water” offers daily. “Exercise three times a week” yields weekly 3. “Save £3,000” yields amount 3000 GBP. |
| F03 | Review and edit amount, unit, period, optional session count, category, deadline, reminder, reward and links. Only relevant fields appear. | Back preserves the draft. Reject blank titles, invalid dates, invalid decimal separators and nonpositive increments with inline text. A double tap creates one ID. |
| F04 | Save a goal locally before navigating to Today. Offer up to three pinned goals. | Newly added goals are accessible even with four actions visible. A plan can be renamed without rewriting history. |

## Goal semantics

| ID | Kind | Rule and example |
|---|---|---|
| F05 | Habit / weekly / monthly | Daily is one reversible check per date. Weekly and monthly count distinct check-in events. Multiple on one day are allowed for frequencies. A new period starts at zero. |
| F06 | Amount by date | Sum compatible entries through the deadline. Track optional sessions independently by distinct activity ID. One 4-mile run adds 4 miles and 1 run. Progress can exceed 100%, with the bar capped. |
| F07 | Limit | Show used, remaining or over by amount. No green success for spending the full allowance. Evaluate at period close. A zero limit is valid for avoidance. |
| F08 | Measurement | Use latest observation by local day then timestamp. Progress = (current − start) / (target − start), including decreasing values. Reject identical start and target. |
| F09 | Project / one-off | Stable step IDs, optional due dates and reversible completion. Three of four steps is 75%. A one-off has one completion date. |
| F10 | Linked amount | A ratio sets required output from a source within the same chosen window. Two hours worked at 20 minutes per hour requires 40 minutes. Zero source shows “No target yet”. |
| F11 | Relationship | Supports displays related routines without addition. Contributes adds unique matching-unit events to one parent. Reject cycles, mismatched units and duplicate paths. One level of aggregation in v1. |

## Daily use

- **F12 · Focus.** Rank by due or overdue, scheduled, pinned and recent, then stable creation order. Show four, count hidden actions and expose Show all. Surface imminent hidden reminders in a single accessible summary. Place goals with activity on the selected day and completed goals after outstanding items, preserving priority within both groups. Undo and corrections recalculate the order. Unpinning preserves the goal.
- **F13 · Activity.** One tap for binary events. Amount entry accepts date, optional note or book title, and shows affected totals before saving. Block future dates. Backdating before tracking began requires confirmation to extend the baseline. A save, edit, reassignment or confirmed removal updates all linked totals, session counts, history, insights, pixels and bingo atomically. Offer Undo for removal. A failed write keeps the draft.
- **F14 · History.** Order newest first with date and unit. Filter by goal and date. A contribution opens its source record. Removing a record never deletes the goal. Changing units with history requires a new goal or explicit compatible conversion.
- **F15 · Recovery.** Offer spread evenly, four-week catch-up when at least 28 days remain, or change target/date. Preview exact totals, let the user cap activity and show a shortfall if the cap prevents completion. Never intensify plans silently. Pause through a date or indefinitely, suppress reminders and streak penalties, preserve history and resume on the selected date. Archive hides without deleting.
- **F16 · Reminders.** Ask OS permission only when enabling a reminder. Schedule locally on preferred days and wall time. Reconcile on goal changes, reboot where supported, time-zone changes and app activation. Skip completed or paused occurrences. If denied, retain the plan and offer Settings. Default lock-screen copy omits goal content.

## Reflection and control

- **F17 · My Year.** Draw 365 or 366 dated pixels. Distinguish future, no log and activity using shape plus colour. Open a day to review or add an entry. Timeline orders upcoming milestones. Bingo has nine cells, a free centre, manual or linked squares and eight possible winning lines. Corrections reverse linked completion.
- **F18 · Insights.** Separate activity days, habit consistency and outcome progress. Denominators include only scheduled, eligible days. Suppress comparisons until there are two complete comparable windows. Present one dismissible observation with an action. Show underlying date range and counts. Never present a forecast as guaranteed.
- **F19 · Letter.** Show the opening date and ask for confirmation before sealing. Sealed letters stay unreadable and cannot be edited in the app until 1 December of their delivery year. Opening is explicit. Save a read-only copy in the archive before offering a new draft. A late opening is still eligible. Closing the letter or relaunching never removes the archive.
- **F20 · Settings.** Name optional. Appearance follows system by default. Manual light/dark choices persist. Manage reminders, week start, export, backup and replay separately. Local erasure requires explicit confirmation and explains that external copies remain.
- **F21–F24 · Data controls.** The export, linked publishing, backup and restore contracts in the data specification are normative. Each has its own settings state and test cases.

## Planning ahead and testing dates

- Default new goals to the current year from January through November and to next year throughout December. When reviewing a goal without activity, allow either year. A next-year goal appears in Goals, starts on 1 January and stays out of the active agenda and reminder queue until then. Existing journal entries keep their dates.
- In a debug build open the profile settings and choose Debug clock. Set a local date and time. The clock continues to advance and the offset persists across restarts. Reset to device time removes the offset. Release builds follow the system clock.
- The debug clock uses the real local journal. Changes to goals, activities and letters persist after resetting the clock. Use a disposable device for year-end tests involving sealed letters or reminders. The operating system controls actual notification delivery.

## December rollover

- Sealing a letter in December schedules it for 1 December of the next year. A letter sealed in November opens from 1 December of the same year. The date shown at confirmation controls delivery.
- Today offers a planning shortcut during December until a nonarchived goal exists for next year. Preferences includes an optional local reminder for 09:00 on 1 December. It needs notification permission. Android delivery is inexact. iOS schedules the next occurrence and refreshes on launch or foregrounding. A simulated clock suppresses the real planning alert.
- The letter lock is enforced by the app. It does not encrypt the journal or protect it from someone with access to the debug clock. Opening a letter while testing archives it permanently even when the clock is reset.
- Old iOS letters keep the delivery year of their saved deadline. Old Android files did not store a sealing date. The first upgrade infers the year from the journal modification date, which can differ from the year of sealing.
