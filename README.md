# Expense Tracker — sample-message prototype

Native Android app using Kotlin, Jetpack Compose, and Room. Paste an INR banking SMS, preview the parsed transaction, save it, and inspect local transaction history. Inbox permissions are not requested.

## Open and run

1. Install Android Studio from https://developer.android.com/studio and complete its setup wizard.
2. Select **Open** and choose this `expense-tracker` folder (not the `app` folder).
3. In **Settings → Build, Execution, Deployment → Build Tools → Gradle**, select/download **JDK 17** as the Gradle JDK. The project's Gradle 8.13 must not run on Java 25/26.
4. In **Tools → SDK Manager**, install Android SDK Platform 36, Android SDK Build-Tools 35.0.0, Platform-Tools, and Android Emulator. Accept SDK license prompts.
5. Sync the project. The first sync downloads Gradle and Maven dependencies and requires internet access.
6. In **Tools → Device Manager**, create a phone emulator with an API 36 system image. On Apple Silicon, choose an ARM64 image.
7. Select the `app` configuration and your emulator, then click Run.

Expected result: **Expense Tracker**, money-in/out totals, and a sample-message input. Use the steps below to test it.

Alternatively, connect an Android 8.0+ phone with USB debugging enabled, approve its debugging prompt, select the phone, and click Run.

## Command-line build

Set JAVA_HOME to a JDK 17 installation. Let Android Studio create `local.properties` with your SDK path, or set ANDROID_HOME to your Android SDK directory.

```sh
./gradlew :app:assembleDebug
./gradlew :app:lintDebug
```

APK location after a successful build: `app/build/outputs/apk/debug/app-debug.apk`.

## Version control

From this directory:

```sh
git init
git add .
git commit -m "Create Android Compose starter"
```

The ignore file excludes SDK paths, build output, and IDE-specific files. No signing keys or machine-specific SDK paths are included.

## Setup on this Mac

Android Studio is installed in `/Applications/Android Studio.app`. Local SDK and JDK 17 installations are stored in the chat workspace's `work/android-sdk` and `work/jdk17` directories. Keep `work/` while using this setup. Machine-specific project settings point to these installations and are ignored by Git.

Run `./dev-build.sh` from this directory to build and lint with the configured tools. This helper is specific to the current workspace; use the standard setup above when moving the project to another computer.


## Try the sample-message workflow

1. Tap **Debit** to fill a synthetic INR 500 bank alert. Tap **Parse message**.
2. Confirm money out, INR 500, account suffix 1234, and the reference. The INR 12,000 available balance must not become an expense.
3. Tap **Save transaction**. Money out becomes INR 500 and history shows one entry.
4. Tap Save again: the app reports an existing transaction; totals remain unchanged. Whitespace/case variants are also duplicates.
5. Try **Credit**, parse, and save: money in becomes INR 25,000.
6. Try **OTP**: it is ignored and has no Save action.
7. Paste a pending, failed, refunded, or ambiguous multi-amount message: it needs review and does not enter totals.
8. Reopen the app: saved history and totals persist. Dates shown are recording dates, not extracted bank transaction dates.
9. Use **View message** to inspect source evidence. **Delete** asks for confirmation and updates totals.

## Architecture

- `parser/SmsParser.kt`: Android-independent, deterministic INR parser; explicit success/ignored/review outcomes, integer paise, normalized message fingerprint.
- `data/ExpenseDatabase.kt`: Room schema with a unique message fingerprint and insert-ignore duplicate protection. Schema snapshots are committed under `app/schemas`.
- `ui/TrackerViewModel.kt`: asynchronous saving/deletion and observable Room history.
- `ui/TrackerScreen.kt`: sample input, extraction preview, summary cards, history, source-message details, and deletion.

## Verification commands

```sh
./dev-build.sh :app:testDebugUnitTest :app:assembleDebug :app:lintDebug
./dev-build.sh :app:connectedDebugAndroidTest
```

Run connected tests only on a disposable emulator: the workflow test clears the app's transaction history at the start and end. It checks parsing, save, duplicate rejection, and history after Activity recreation. Parser tests cover amount precision, grouping, balance filtering, OTPs, unsupported states, ambiguity, and fingerprints.

## Prototype limits

This is a sample-message prototype, not a complete bank ledger. Only supported INR wording is parsed. Review extracted fields before saving; sender names are not authenticated. Duplicate detection identifies identical normalized messages, not separate alerts for the same real-world payment. Transfers between owned accounts, card repayment reconciliation, refunds, categorization, and statement reconciliation are future work.

Room currently uses standard app-private storage, **without database-level encryption**. Android backup is disabled. There are no SMS or internet permissions, no cloud processing, and no analytics. Use anonymized messages until database encryption and retention controls are added before connecting a real inbox.

## Verified for this milestone

- 28 parser unit tests passed.
- Emulator workflow test passed: parse, save, duplicate rejection, and history after Activity recreation.
- Debug build and lint passed (16 warnings, no errors).
- Manually saved the synthetic Fresh Mart INR 500 debit in the embedded emulator, force-stopped the app, and relaunched it. The screen still showed one saved transaction and INR 500 money out.
- The emulator preview contains that one synthetic transaction for exploration.

## SMS import and review

Enable SMS access in the app, continue through its explanation, then grant Android's SMS permission. Live capture is opt-in and can be stopped in the app. Import last 30 days runs a unique WorkManager job; financial alerts go into review before affecting totals. OTPs and nonfinancial messages are ignored. Repeating import keeps resolved alerts resolved. Multipart live SMS are combined before processing. Permissions are checked again by background workers.

Review each alert, correct its INR amount and direction, then confirm or dismiss it. Mark own-account transfers and card repayments as Transfer (excluded). For a full reversal, exclude the original and dismiss its reversal alert. Mark completed incoming refunds as Refund; refunds reduce money out instead of inflating income. Saved entries expose Count, Exclude, and Refund under View message so mistakes can be corrected.

Duplicate protection covers source-message identity and matching references with the same account, direction, and amount. Alerts without shared references require manual review; no fuzzy auto-merging is performed. Transfer pairing and refund-to-purchase linking are not automatic yet. Sender IDs are not authenticated.

Database version 2 includes a nondestructive migration and a persistent SMS review table. Both history and review are currently stored without database-level encryption. Use synthetic emulator messages while testing. Publishing an SMS-reading app on Google Play requires the applicable money-management permission declaration and review.

Emulator test: enable SMS capture in the app, then run `adb emu sms send 12345 "INR 700 debited from A/c XX1234. Ref TEST700123."`. The alert should appear in review and leave totals unchanged until confirmed. Stop capture, send a different alert, and verify it is not collected live. Import history to collect financial alerts missed while capture was disabled.

## Verified for SMS integration

The clean temporary checkout builds successfully, all 28 parser tests pass, lint has no errors, and all three SMS instrumentation tests pass (schema migration, idempotent staging with live/inbox timestamp skew, repeated historical import). A synthetic emulator SMS reached review without changing saved transactions. With capture disabled, a new synthetic alert was not staged. Existing saved history was preserved.

Automatic transfer pairing and refund-to-original linking remain future work; the current implementation provides explicit review and treatment controls. The build was validated in `/private/tmp/expense-tracker-validation` because existing workspace build caches were blocking file reads.
