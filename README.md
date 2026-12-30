# Expense Tracker

Native Android app built with Kotlin, Jetpack Compose, Room, and WorkManager.

## Screens

- **Home** opens on the current calendar month, with a Day / Week / Month / Year picker, previous/next period controls, a full-width Inflow / Money spent / Investment summary and transaction history. Tap any transaction to assign a standard category or create your own.
- **Analytics** supports day, Monday–Sunday week, calendar month, and calendar year reports. Arrows navigate periods. Every category with outgoing transactions gets a card under Spending by category, including Savings and Investment. Income has its own breakdown. Home lists transactions; Analytics category cards open transaction lists scoped to the selected date range, with editing, approval, and exclusion. The compact spending trend chart uses daily buckets and monthly buckets for the year view; tap a bar for its amount. Empty category sections and the explanatory footer are hidden in Analytics.
- **Import ↓** contains SMS permissions, historical import, and a manual transaction form. Choose a From date to import through today, inclusive from local midnight. The date defaults to 30 days ago and your selection is remembered; reimports skip existing transactions. Recognized completed INR transactions save automatically with a saved merchant rule when one matches; otherwise as Uncategorized. Home’s Needs review filter shows unapproved transactions for the selected period; the editor offers merchant-based suggestions that only apply when selected and saved. Existing categories are preserved. OTPs/nonfinancial messages are ignored; uncertain financial messages remain excluded from totals and are not shown in the Import tab. Import summaries show newly imported, unresolved, and skipped counts.

Every transaction has one category. Defaults include Food, Entertainment, Commute, Shopping, Bills, Health, Savings, Investment, Salary, and Uncategorized. Custom categories persist and can be reused. Suggestions require confirmation and currently use a small set of merchant keywords; user corrections automatically update merchant rules for future matches.

## Accounting and dates

Excluded transfers do not affect totals. Refunds reduce spending rather than increase income. Outgoing Savings, Investment, and CC (credit-card repayment) transactions appear as allocations, separately from spending. Net cash flow is income minus spending minus allocations. Category cards include outgoing allocations alongside other spending categories.

SMS imports use receipt dates; Gmail purchases use the transaction date in the alert; manual entries use the selected transaction date. Calendar periods use the phone's local timezone, including Monday-start weeks spanning year boundaries. Old transactions migrate to Uncategorized without data loss. Source evidence and treatment controls remain available in Import's unresolved-message workflow. Automatic transfer pairing and refund-to-purchase linking remain future work.

## Run

Open this directory in Android Studio, use JDK 17 for Gradle, install SDK Platform 36 and Build Tools 35.0.0, then run `app` on an Android 8.0+ device or API 36 ARM64 emulator.

On this Mac, SDK and JDK are in the chat workspace's `work/android-sdk` and `work/jdk17`. Keep those folders while using the local configuration. `./dev-build.sh` builds and lints using those tools.

```sh
./dev-build.sh :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

Some existing workspace build caches have stalled file reads. The current milestone is validated from an identical clean source checkout under `/private/tmp/expense-tracker-monthly`, using the same SDK and JDK with incremental compilation disabled.

## Data and permissions

SMS access is opt-in. Background workers recheck permissions, and live capture can be stopped in Import. Repeated import and duplicate-reference checks avoid double counting. Resolved source identities remain as tombstones, so reimport does not resurrect deleted imports. Unresolved alerts retained by the earlier review-only version are converted when a recognized message is reimported.

Data is app-private and backups are disabled. Internet access is used for Google authorization and Gmail requests; no app analytics integration is configured. SMS parsing remains on-device and works without Gmail. Database-level encryption has not been added. Use synthetic/anonymized messages while testing. Store distribution with SMS access requires the applicable Google Play permission declaration and review.

## Tests

Unit tests cover parser edge cases, period boundaries, refunds, transfer exclusions, allocations, and custom-category totals. Emulator tests cover upgrading version 2 to 3 without losing amounts, category persistence after reopening the database, automatic tagged import and deduplication, tab navigation, period controls, and creating a custom category through the transaction editor. Migration tests use disposable test databases; focused UI tests remove only their own synthetic transactions.

## Latest validation

33 unit tests pass, covering the parser and monthly analytics. Four focused emulator tests pass, covering category migration, persistence, automatic tagged import/deduplication, navigation, and custom-category editing. The final editor UI tests also pass with treatment controls present. Debug build and lint pass. The updated app is installed on the emulator and opens on Home.

## Manual transactions

Use Add on Home or Add transaction in Import for cash payments or missing transactions. Both open a compact bottom sheet with a fixed Save transaction button. Enter a positive INR amount (at most two decimals), money in/out, merchant/description, transaction date, and a standard or custom category. Date defaults to today. Each manual entry has its own identity, is saved locally, and contributes to Home and Analytics for its chosen calendar period. Original evidence is labeled Added manually.

## Searchable category picker

Category selection appears first in transaction details and manual entry. Food, Entertainment, Bills, and Investment are the four starting choices, followed by categories previously used/saved in the app. Search is case-insensitive. Selecting a match reuses it; Add uses your search text as a new category, persisted when the transaction is saved. Original SMS evidence is explicitly labeled and separated from category controls.

Each Home transaction card has an Exclude switch. Exclusion removes it from summary and analytics totals without deleting it. Switching it off restores its previous normal/refund treatment. The switch state is persisted and the card interaction is verified by an emulator test.

Transaction details allows correcting Money out / Money in alongside name and category. Saving updates monthly totals and analytics while retaining the original SMS. Changing a refund to Money out clears its refund treatment.

Category selection shows up to eight wrapping quick-select chips ranked by usage, followed by a search/add field. Only categories used in saved transactions appear as shortcuts, ranked by transaction count with alphabetical tie breaking. Counts update as transactions are edited or deleted; Uncategorized is omitted. The selected category is shown in the label and highlighted when it is among the top eight.

## Remembered merchant rules

Room schema 4 adds a merchant_rules table and a non-destructive 3→4 migration. Rules store the normalized original SMS merchant, money direction, preferred name, and category. Matching folds case and repeated spaces, uses exact merchant identities, and skips generic Payment names. Money in and money out are separate identities. New live SMS and historical imports both apply matching rules before insertion; duplicates remain protected by the existing ingestion checks. Unknown merchants remain Uncategorized.

Saving transaction details or assigning a category automatically creates or updates the merchant rule. There is no opt-in checkbox. Manual entries with an identifiable merchant also teach a rule. Setting a merchant back to Uncategorized removes the applicable category rule. Imports apply existing rules but do not teach new ones themselves. Saved rules automatically fill matching Uncategorized entries when the app opens and whenever a merchant assignment is saved. Existing category assignments, names, and review status are preserved; there is no Apply rules button. Learning from a source month skips conflicting categories or names, and never overrides an explicit remembered rule.

For the authorized Samsung rollout, December 2026 produced 44 rules. Applying them to November updated 18 of 73 transactions; 55 remained Uncategorized. A before/after comparison verified that only the 18 tags changed. Production code contains no user's merchant map or hardcoded month.

## Transaction approval

Room schema 5 adds persistent reviewed status. Upgrade 4→5 marks all existing transactions reviewed without changing their other fields. Every newly saved transaction, including live SMS, Gmail purchases, first-time historical imports, and manual entries, starts unreviewed even when a merchant rule assigns a category. Home shows a New badge, an Approve button, and a Needs review filter with a count for the selected period. Needs category has been removed. Approval clears the badge and pending filter; edits, exclusion, and rule application do not approve transactions. New transactions remain included in totals under the existing spending/exclusion rules. Reimporting an approved transaction does not reset its status.

## Analytics category drill-down

Tap a Spending by category or Income by category card to open its transactions for the current Day, Week, Month, or Year range. Details reuse Home’s compact transaction card, New badge, Approve button, Included / Excluded action, and editor. Saving changes updates the category total immediately; moving a transaction to another category removes it from the current list. Excluded outgoing entries remain visible in the spending detail list so they can be restored, while their values stay out of the total. Investment/CC category totals include their outgoing allocations, which remain separate from Money spent. The Analytics overview still has no general transaction list. The back button or Android Back returns to the overview with the selected period and scroll position preserved.

Home and Analytics keep their own picker/date selections and scroll state when switching tabs. Home’s summary, transaction list, and Needs review count all use the selected calendar period. Month remains the initial default; weeks start on Monday.

Tap the date/range between the navigation chevrons on Home or Analytics to choose a period. Day opens a calendar; Week lists Monday–Sunday ranges for the browsed month; Month shows a month grid with a year selector; Year shows a year grid. Week headers include both complete dates and years (for example, 28 Dec, 2026 - 3 Jan, 2027). Choose commits a selection and Cancel leaves the existing range unchanged. Calendar-day selections use UTC picker milliseconds converted back to a LocalDate to avoid timezone date shifts.

Import uses compact outlined inputs without extra floating-label space, denser quick-category rows,. The single-line inputs retain a 48dp minimum height. Category editing outside Import keeps its normal-size controls. Manual form feedback appears once, inside its card.

Rule application is automatic: live/history SMS uses rules on ingestion; the tracker backfills matching Uncategorized history at startup; and saving a user assignment immediately fills matching Uncategorized entries across history. A guarded SQL update protects existing assignments. Manual entries with no chosen category also use a matching saved rule by default. Automatic categorization never approves a transaction.

Transaction cards use tappable Included / Excluded text instead of a switch. Tapping changes whether the transaction counts in totals, independently of approval; restoring a refund keeps its prior refund treatment.

## Gmail imports

Import → Gmail supports SBI Card purchase alerts from `onlinesbicard@sbicard.com`. Connect a Google account with read-only Gmail authorization, select a start date, and tap Import emails. The Android OAuth client must be registered first; follow [GMAIL-SETUP.md](GMAIL-SETUP.md). Imports are user-triggered, not background polling.

Gmail message IDs prevent repeat imports. The parser targets the purchase sentence rather than advertisement amounts, and records the purchase date. Purchases use saved merchant/category rules and begin unreviewed. Card repayments, statements, and unsupported formats aren't added as purchases. Potential SMS/email duplicates without a strong reference are added excluded, with a review note; include them only if they are separate purchases.

Room schema 6 adds source/import-note fields and an email-import ledger through a non-destructive migration. Existing amounts, directions, dates, names, categories, treatments, and reviewed status are retained. Transaction details show Original email for Gmail entries. No private mail fixtures or OAuth secrets are included in the project.
