# Midnight cards

The selected design uses a near-black canvas (`#05070B`), slate surfaces (`#11151B`), subtle borders (`#252B32`), off-white text, and mint (`#81DCA5`) actions. The light counterpart uses ivory (`#FAF9F5`), forest green (`#064B36`), and pale mint highlights.

The appearance icon opens System / Light / Dark. The preference is stored locally and survives activity recreation. System is the default. Status and navigation bar icon contrast follows the selected appearance.

Home emphasizes Money spent, with Inflow and Investment beneath it. Compact transaction cards retain the New badge, Approve action, and tappable Included / Excluded status. Add transaction opens Import. Analytics uses bordered category cards with drill-down arrows and a spending-share bar; Investment, Savings, and CC show “Outside spending total” instead of a spending-share bar. The Import page contains SMS import, manual entry, and the existing optional local-model preview.

Both ledger screens retain Day / Week / Month / Year controls, previous/next navigation, and period-specific pickers. Manual and import dates use the same themed calendar dialog. Import dates later than today are clamped to today.

Validation: debug and test APK builds, unit tests, and lint passed (no lint errors). Eleven focused emulator UI tests passed after adapting one legacy checkmark-label assertion to the new selected-segment semantics. Tests cover appearance persistence, period filtering and pickers, manual entry, transaction editing, review, inclusion status, and category drill-down. Light Home and dark Home / Import / Analytics were inspected on the emulator. Installation preserved all 149 Samsung transactions and 47 merchant rules in the before/after database comparison.

No database schema or parser changes are part of this UI update.

## Standalone period-picker preview

Home now has a separate “Period picker preview” card below its existing date controls. “Try it” opens one themed bottom sheet for Day / Week / Month / Year. The sheet uses a consistent 500dp content height on normal phones, constrained to 85% of screen height on smaller devices; the selection body scrolls for large text. Day and Week share a six-row Monday-first calendar, Month uses a 3-column month grid, and Year uses a 3-column 12-year grid. Tapping the navigation heading opens the year grid inside the same sheet.

Apply saves only the preview's selection. Cancel, Close, Back, and dismiss leave that selection unchanged. Home's existing reporting period and transaction filters remain independent. Two targeted emulator tests verify stable dimensions across all four modes, selection/cancel behavior, and the existing Home period flow. Calendar tests cover leap day, contiguous dates, and cross-year weeks.
