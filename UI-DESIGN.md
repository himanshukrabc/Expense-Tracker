# Midnight cards

The selected design uses a near-black canvas (`#05070B`), slate surfaces (`#11151B`), subtle borders (`#252B32`), off-white text, and mint (`#81DCA5`) actions. The light counterpart uses ivory (`#FAF9F5`), forest green (`#064B36`), and pale mint highlights.

The appearance icon opens System / Light / Dark. The preference is stored locally and survives activity recreation. System is the default. Status and navigation bar icon contrast follows the selected appearance.

Home emphasizes Money spent, with Inflow and Investment beneath it. Compact transaction cards retain the New badge, Approve action, and tappable Included / Excluded status. The compact Add button opens manual entry directly. Analytics uses bordered category cards with drill-down arrows and a spending-share bar; Investment, Savings, and CC show “Outside spending total” instead of a spending-share bar. The Import page contains SMS import, a Gmail connection/import card, and a compact action for manual entry.

Both ledger screens retain Day / Week / Month / Year controls, previous/next navigation, and period-specific pickers. Manual and import dates use the same themed calendar dialog. Import dates later than today are disabled.

Validation: debug and test APK builds, unit tests, and lint passed (no lint errors). Eleven focused emulator UI tests passed after adapting one legacy checkmark-label assertion to the new selected-segment semantics. Tests cover appearance persistence, period filtering and pickers, manual entry, transaction editing, review, inclusion status, and category drill-down. Light Home and dark Home / Import / Analytics were inspected on the emulator. Installation preserved all 149 Samsung transactions and 47 merchant rules in the before/after database comparison.

No database schema or parser changes are part of this UI update.

## Unified period picker

The approved preview is now the active picker on Home and Analytics; the preview card is removed. Tapping the date opens the same bottom sheet for Day / Week / Month / Year. Apply commits both mode and date, including transaction filtering and analytics ranges. Cancel, Close, Back, and outside dismissal discard changes. Each tab retains its independent reporting selection.

The sheet uses a consistent 500dp content height on normal phones, constrained to 85% of screen height on smaller devices. The selection body scrolls for large text. Day and Week share a six-row Monday-first calendar, Month uses a 3-column month grid, and Year uses a 3-column 12-year grid. Tapping the navigation heading opens the year grid inside the same sheet. Scroll position resets between modes.

Import and manual-entry dates use the same sheet, locked to Day. Future import dates are visibly disabled and cannot be applied; manual dates remain unrestricted. Original date-dialog implementations have been removed.

Tests cover fixed dimensions across reporting modes, cancel/apply behavior, filtering actual transactions, independent tab state, leap days, cross-year weeks, day-only form fields, and future import-date restrictions.

## Local AI removal

The optional local-model preview, model importer, and LiteRT-LM runtime have been removed. On startup, the app deletes its old `files/local-model` directory to reclaim imported model copies, including partial imports. Original model files outside the app are untouched. SMS parsing, learned merchant rules, and transaction storage remain independent of this removed feature.

## Manual-entry sheet

Home's outlined Add button and Import's Add transaction row open the same manual-entry bottom sheet. The form emphasizes the INR amount, provides a two-part Money out / Money in control, merchant input, usage-ranked category shortcuts with search/add, and a date row using the unified picker. Save transaction stays in the footer while fields scroll. Validation errors keep the sheet open; a successful save closes it and preserves the unapproved transaction flow. Cancel discards the unsaved draft. Rotation retains the in-progress fields.

## Gmail import card

The Gmail card uses the same bordered panel and date sheet as SMS import. It shows the supported SBI Card alert source, Connect Gmail / Import emails, Setup, a date selector, progress, and an import summary. The consent dialog explains mailbox-wide read authorization and the app's narrower sender/subject filtering. Unsupported formats are reported in the summary; possible cross-source duplicates appear as excluded New entries on Home. Email-backed transactions retain the existing editor and approval actions, with Original email evidence.
