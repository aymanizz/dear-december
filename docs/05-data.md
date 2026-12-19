# Data ownership, export and recovery

## Manual backup and restore in version 1.0

The native journal remains private to the app and excluded from automatic system backup. The owner selects a destination using Android’s Storage Access Framework or Apple’s Files interface. Cloud destinations are managed by the selected provider. No Google account or network permission is needed by Dear December.

The file is UTF-8 JSON with `format` equal to `dear-december`, integer `version` 1, `platform` equal to `android` or `ios`, and a `journal` object using that platform’s version 1 persistence model. The models differ in dates, identifiers and project structure. Android accepts Android files. iPhone and iPad accept iOS files. Never edit the platform tag to transfer data.

Backups contain the full journal including notes, letters, memories, reminders and preferences. They exclude OS permission grants and the debug clock. Files are unencrypted. A sealed letter is readable outside the app. Save only to a trusted location and delete old exports separately.

A file may be at most 16 MiB. Restore is available during onboarding or in Preferences. The app checks compatibility and journal structure, then displays goal and entry counts before replacing the journal. Confirming commits an atomic replacement and updates reminders. Canceling or rejecting a file leaves existing records intact. Export the current journal first if both histories matter. The app cannot merge them. Preferences → About → Delete All Data resets the local journal after confirmation.

## Future integrations

The following proposals are separate from the implemented JSON recovery feature. No Google connection is provisioned.

## F21 · Export a readable file

Data and privacy → Export file → choose range and sections → preview row counts and included fields → save through the system file picker. Default to all-time goals and activities. Offer a single UTF-8 CSV per table or a ZIP of both with a schema manifest. Use RFC 4180 quoting, ISO dates, invariant decimals and headers even for zero records. Remove temporary files after completion, cancellation or next launch after interruption.

| Table | Columns in stable order |
|---|---|
| Goals | goal_id, title, category, kind, unit, target, start_day, deadline, state, current_value, revision |
| Activities | event_id, goal_id, local_day, amount, unit, step_id, updated_utc, revision, optional note |

Exclude letter text, memories, credentials, reminder details and recovery material. Notes require explicit opt-in. Warn that exported files contain readable data. Escape formula-like text beginning with =, +, -, @ or control prefixes after whitespace when writing CSV. Validate numeric cells separately. Include each original activity once, even if multiple goals receive credit. A CSV is an analysis file and cannot restore an account.

## F22 · Publish periodically to Google Sheets

1. Ask only on Link sheet. Authorise the chosen account for drive.file. Create a private spreadsheet or use an explicitly selected writable file accessible to the app. Do not request full Drive access. If an existing-file picker is unavailable, offer a new file and a link to open it. Show the destination and warn that existing collaborators can see published fields.
2. Preview sections, notes choice and cadence. Offer manual, daily, weekly and monthly. Default manual until confirmed. Send one initial snapshot on confirmation. Show Publish now, last successful revision, next eligible time, errors, account and Disconnect. Linking never grants backup consent.
3. Create uniquely named managed tabs for goals and activities. Store spreadsheet ID, numeric tab IDs and a metadata marker. Never clear an unrelated sheet, reuse a colliding title or overwrite user-created tabs. Explain that managed tabs are replaced on the next publication. User analysis belongs in separate tabs. External changes never alter local records.
4. Publish a full current snapshot into staging tabs in bounded chunks with typed literal values or RAW input. Preserve IDs as strings. Validate headers, row counts and revision. Use a single Sheets batchUpdate to copy staged values to the stable managed tab IDs, clear only stale managed cells and update the revision marker. Remove staging tabs. On interruption clean only identified app staging tabs. Rerunning one revision must not duplicate rows. Detect unexpected replacement or missing markers and require relink. Reject oversized exports with a range suggestion.
5. Opting out cancels queued work and leaves the readable sheet intact. Explain that previously shared copies remain outside app control. Offer Open sheet to manage sharing. Never silently recreate deleted files or change accounts.

## F23 · Optional Google Drive backup

The backup experience follows the familiar pattern of choosing an account, selecting frequency, backing up now and checking the last successful copy. This is recovery, not continuous cross-device synchronisation.

- Use separate consent for drive.appdata and the hidden appDataFolder. Register both native OAuth clients under the same Google Cloud application and prove cross-platform visibility in a test tenant. No backup is stored in a visible Sheet. Warn that removing app data or losing access to Google can remove recovery access.
- Show account, included categories, size estimate, last verified time, Back up now, frequency (off/manual/daily/weekly/monthly), Wi-Fi only and optional charging constraint. Include goals, links, activity, schedules, preferences, letters, memories, bingo and archived records. Never include OAuth tokens, device credentials, recovery code, pending jobs or platform-specific notification IDs.
- Require a generated user-held recovery code and confirmation before the first upload. Explain that Google sign-in alone cannot recover encrypted data and there is no operator bypass. Store a device-only key reference in Keychain or Android Keystore. No plaintext key in logs, analytics or backup.
- Proposed envelope for review: a versioned manifest and portable UTF-8 JSON, compressed before encryption. Use a vetted library for AES-256-GCM with a fresh random content key per archive. Wrap that key under the high-entropy recovery key with independent fresh nonces. Authenticate format version, archive ID and revision. Store only ciphertext, wrapped key and public decoding metadata. Require independent security review and shared compatibility vectors before release.
- Upload immutable generations. Download and verify authentication, manifest and record counts before marking success. Retain the newest three verified copies per device lineage. Prune only after a new verified success. Never delete another device’s generations. Expose last successful copy independently from last attempt.
- Disable stops future backups without deleting existing snapshots. A separate confirmed Delete backups action lists account and scope and deletes only this app’s selected snapshots. Disconnect clears local connection state. Explain uninstall, remote retention and the difference from erasing local data.

## F24 · Restore and failure handling

Offer Restore from Drive from onboarding via Explore first → Preferences and from existing settings. Choose account and snapshot, enter code, authenticate and decrypt privately into staging. Validate schema version, supported migration path, bounds, referential integrity, units and counts. Reject truncated, tampered, oversized or newer unsupported content. Preview source device, timestamp, counts and any newer local work before replacement. Require explicit confirmation. No automatic merge.

Pause all publishing before replacement. Retain a protected local rollback generation until the replacement opens and passes integrity checks. On cancellation, wrong code, failed migration, low storage or app termination recover the intact original. After success regenerate reminders, preserve device permission choices and require explicit re-enablement of remote jobs. A restore must never immediately replace a newer sheet or backup.

## Shared transport and schedule

Native Google authorisation uses supported SDKs and system user agents, incremental consent and PKCE where applicable. No embedded client secret. Isolate grants by feature and account. Before every job verify account ID, enabled flag and generation. Discard stale callbacks. Disconnecting one feature must not revoke shared access silently. If the provider revokes both, present separate reconnect actions.

Compute the next eligible local date, clamping monthly dates to month end. Use one unique network job per feature. iOS background tasks and Android WorkManager are opportunistic. Reconcile on launch, foreground, network recovery and OS callback. Coalesce missed intervals to one latest revision. Respect Wi-Fi and charging choices. Never claim an exact execution time. Retry 429, timeouts and 5xx with jittered exponential backoff and Retry-After. Stop on persistent permission, revoked account, missing destination, quota or integrity errors and show the specific corrective action. Upload failures never roll back local edits.

## Platform references

- [Google Drive application data](https://developers.google.com/workspace/drive/api/guides/appdata)
- [Google Sheets least-privilege scopes](https://developers.google.com/workspace/sheets/api/scopes)
- [Google Sheets literal value input](https://developers.google.com/workspace/sheets/api/reference/rest/v4/ValueInputOption)
- [Apple background strategies](https://developer.apple.com/documentation/backgroundtasks/choosing-background-strategies-for-your-app)
- [Android persistent work](https://developer.android.com/develop/background-work/background-tasks/persistent/getting-started/define-work)
- [Android backup rules](https://developer.android.com/identity/data/autobackup)
- [Apple exclusion from backup](https://developer.apple.com/documentation/foundation/urlresourcevalues/isexcludedfrombackup)
- [Google installed application OAuth](https://developers.google.com/identity/protocols/oauth2/native-app)
- [Atomic spreadsheet updates](https://developers.google.com/workspace/sheets/api/guides/batch)
- [Cell values and input options](https://developers.google.com/workspace/sheets/api/guides/values)
- [Android Keystore](https://developer.android.com/privacy-and-security/keystore)
- [Apple CryptoKit authenticated encryption](https://developer.apple.com/documentation/cryptokit/aes/gcm)
- [Apple Keychain](https://developer.apple.com/documentation/security/keychain-services)
- [Drive authorisation scopes](https://developers.google.com/workspace/drive/api/guides/api-specific-auth)
