# Product requirements

**Dear December · Native v1 · Proposed for delivery**  
The first session should end with a goal the person recognises and one obvious way to record progress. Core tracking works in airplane mode, without registration. Google is optional throughout.

## Who we are designing for

A casual resolver wants to drink more water and mark it done. A planner wants to run 250 miles, three times a week, and recover after a missed week. A data-oriented user wants to open a spreadsheet and analyse the year. A returning user wants to restore a lost phone without giving up local control.

The [original research thread](https://www.reddit.com/r/selfimprovement/comments/1hoefa8/best_apps_to_track_progress_of_my_new_years/) is one qualitative signal. Its examples inform the requirements. Prior coverage scores were design estimates, not usability evidence.

## Product promises

- Start with a wish. Offer a reversible suggestion and show only the fields needed to make the next decision.
- Keep daily work short. A checked habit records consistency. Finishing a book records an outcome. Reading for 20 minutes never silently becomes a completed book.
- Respect interrupted routines. Past entries can be corrected, goals paused and pace revised without erasing effort.
- Keep the letter, the landscape and the year-end ritual. Use memories as a reason to return even after a difficult month.
- Give the owner separate controls over local data, readable exports and private recovery. A failed remote job never blocks a local save.

## Scope and sequencing

| Delivery | Required result | Exit evidence |
|---|---|---|
| M1 · First native slice | Native first run, quick suggestions, habit and numeric plan, Today, log, persistent local state, light and dark | Create a goal offline, record progress, kill and relaunch. No duplicate entry. |
| M2 · Tracking parity | All goal types, priority, links, history, reminders, recovery, My Year, Insights, Letter, accessible native presentation | Run the behavioural cases on both platforms with identical fixtures. |
| M3 · Portability | Local CSV, independently authorised Sheets publication, encrypted Drive backup and replacement restore | Verify offline retries, account switches, revocation, restore to another OS and failure rollback. |
| Release | M1–M3 plus store disclosures, accessibility and migration gates | Signed builds, physical-device test report, Google consent configuration and recovery drill. |

M1 is a starting point. The V4 HTML references demonstrate design and behaviour. Their fixed calendar, browser storage, sample values and in-page timer must not become production dependencies. Neither Google feature requires a new visual prototype.

## Success measures

In moderated first-use tests, aim for at least 8 of 10 participants to create a first goal unaided within 30 seconds, log in under 10 seconds and fix a mistaken entry within 20 seconds. Ask each to explain why a progress figure changed. Include casual and advanced users, both platforms and assistive technology. Time from first rendered screen to durable confirmation, excluding system permission prompts. Report failures as well as medians. No behavioural telemetry by default.

Release gates include zero silent data loss in interrupted migrations, no outbound requests during offline core journeys, and matching totals on shared fixtures. Measure background freshness against the last eligible execution opportunity. Never promise an exact overnight upload.

## Boundaries and decisions to validate

No social feed, bank integration, remote AI, hosted account, automatic sharing or live multi-device merge. The proposed first release uses one local profile, a calendar year with date-based deadlines, one Google destination per integration and a user-held recovery code. Confirm store identifiers, languages, minimum device coverage, encryption review and support policy before distribution. No monetisation decision is assumed.
