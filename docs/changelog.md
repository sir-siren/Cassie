---
title: Changelog
description: Review notable features, visual updates, performance work, and fixes across Caisse releases.
last_reviewed: 2026-12-21
owner: sir-siren
status: active
---

# Changelog

All notable changes to Caisse are documented here using Semantic Versioning (`MAJOR.MINOR.PATCH`).

## [3.4.0] - 2026-12-23

### Added

- **Expected cash variance in slips, history, backups, and exports:** Upgraded Room to schema v5 (`MIGRATION_4_5`) with a lossless `expectedAmount` column, derived variance and status helpers on `CashCountRecord`, kept `.caisse` v3 backups backward-compatible with optional validated targets, restored targets when editing saved slips, added semantic reconciliation cues and a detail card in History, and rendered expected cash and excess/shortage/match variance across PNG slips, native and fallback PDFs (single slip and multi-page report), plain-text receipts, and CSV exports (`Expected`, `Variance`, `Reconciliation_Status`).
- **Live variance delta on minimized Expected Cash pill:** Displays `Target <amount> · +<delta> / −<delta> / Match` with semantic color tinting, leading icon, and narrow-screen ellipsis while collapsed on the Counter hero card.
- **Automated reconciliation test coverage:** Added `ExpectedCashVarianceTest` covering arbitrary-precision variance math, Room entity mapping, backup round-trip and legacy compatibility, receipt, CSV, PDF fallback, and PNG height assertions, and updated `CaisseViewModelAndDbTest` to verify `MIGRATION_4_5`, pill delta labels, and edit round-trips.

### Changed

- **Version bump to `3.4.0` (`versionCode = 30400`):** Updated `app/build.gradle.kts`, `.github/workflows/release.yml` (default `workflow_dispatch` tag `v3.4.0`), `mise.toml`, `README.md`, `ChangelogParser` What's New notes, `docs/`, `baseline-prof.txt`, `startup-prof.txt`, `verification/lean/CaisseProofs.lean`, and `@version` KDoc headers.

## [3.3.0] - 2026-12-21

### Changed

- **Version bump to `3.3.0` (`versionCode = 30300`):** Updated `app/build.gradle.kts`, `.github/workflows/release.yml` (default `workflow_dispatch` tag `v3.3.0`), `mise.toml`, `README.md`, `docs/`, `baseline-prof.txt`, `startup-prof.txt`, `verification/lean/CaisseProofs.lean`, and `@version` KDoc headers.

### Removed

- Confirmed `walkthrough.md` is absent from the repository root and tracked codebase.

## [3.2.1] - 2026-12-21

### Added

- **Complete currency denominations (`INR`, `USD`, `EUR`, `GBP`):** Added circulation-accurate notes and coins, including US cents (`1¢` to `$1*`) and `$2*`, Euro cents (`1c` to `50c`) and coins (`€1`, `€2`), and British pence (`1p` to `50p`) and coins (`£1`, `£2`), with exact minor-unit math and amount-in-words.
- **Rare legal tender footnote:** Shows `*Valid legal tender, but rarely seen in everyday circulation.` in Counter and Settings when rare denominations are active.
- **Zero-loss crash recovery and GitHub reporting:** `EmergencyDraftStore` flushes active Counter and Calculator drafts atomically into app-private `no_backup` storage (32 KB cap) during a fatal crash, restores them on `Dispatchers.IO` after relaunch, and adds a **Report Issue on GitHub** button in `CrashRecoveryActivity` with a strictly sanitized, length-capped URL.
- **Stress and safety test suites:** Added `BattleAndStressTest` (10,000-cycle codec fuzzing, 100-digit words across 5 languages, adversarial inputs, 5,000-slip analytics, 8-thread LRU contention) and `SpeedAndCrashSafetyTest` (cached currency defaults, zero-substring formatter parity, emergency draft safety, and URL validation).
- **Optional Lean 4 proof project:** Added standalone proofs under `verification/lean/` (`leanprover/lean4:v4.15.0`) covering minor-unit sums, variance laws, undo/redo bounds, backup schema-v1 rejection, and GST conservation.
- **Multi-file documentation and GitHub policies:** Organized documentation under `docs/` with Mermaid diagrams in `docs/architecture/`, and added `.github/CODEOWNERS`, `.github/SECURITY.md`, `.github/CONTRIBUTING.md`, PR template, and issue templates.

### Changed

- **Redesigned 3-page onboarding:** Updated `OnboardingScreen` to match Caisse warm cream and OLED obsidian palettes with lime accents, a multi-currency mini register preview (`₹12,500` sample), a 3-row privacy stack free of technical storage jargon, a live-updating setup preview, `WindowInsets.safeDrawing`, and `48dp` minimum touch targets.
- **Unified `CaisseIcons` vector pack:** Replaced the final 14 Material Core icon imports across 16 files with custom `CaisseIcons` vectors and dropped `androidx.compose.material:material-icons-core`.
- **Faster cold start and lower GC churn:** Parallelized font and preferences pre-warming in `CaisseApplication`, read low-power mode once before Frame 1 in `MainActivity`, deferred inactive tab `ViewModelProvider.Factory` and `LazyListState` allocations, skipped blur animation state when unsupported, pre-cached default rows for all 4 currencies, switched `CurrencyFormatter` to single-lock zero-substring grouping, and tightened `baseline-prof.txt`, `startup-prof.txt`, and `proguard-rules.pro`.
- **Battery Saver and reduced motion hardening:** Automatically suspends `FLAG_KEEP_SCREEN_ON` in Counter, switches `ExpressiveMotionScheme` to `snap()`, and treats `ANIMATOR_DURATION_SCALE == 0f` as low-power mode.
- **Release-only GitHub Actions and ARM packaging:** Removed broken `.github/workflows/ci.yml`, updated `.github/workflows/release.yml` to build and publish signed ARM-only (`arm64-v8a`, `armeabi-v7a`) releases (keeping SQLCipher and `Google Sans Flex`), added `packaging.resources.excludes` for redundant `META-INF` files, and simplified `mise.toml`.
- **Smooth backdrop blur exit and clean Analytics:** Moved root modal blur to a single GPU `graphicsLayer` `RenderEffect` pass without competing `FLAG_BLUR_BEHIND`, removed the duplicate Net Flow hero card in History Analytics, and renamed Calculator "Tape" labels to "History".

### Fixed

- **Removed discontinued `€500` note** from Eurozone registers and removed redundant rupee-only copy from Settings and Onboarding.
- **Clamped Calculator discounts** in `CalculatorEngine.computeDiscount` to `0..100` to prevent negative totals or unintended markups.
- **Complete Clear Data (backups preserved):** Settings Clear All Saved Data now wipes slips, templates, calculator history, drafts, undo stacks, expected targets, filters, and pending restore prompts while leaving exported `.caisse` files untouched.
- **Exact minor-unit exports and diffs:** Updated exporters, ViewModels, `SlipDiffEngine`, `NoteSplitterSheet`, and `CaisseWidgetUpdater` to format cents and pence cleanly.
- **Removed dead code and retired plugins:** Deleted `CounterFloatTemplatesSheet`, `HistoryFlowChart`, unused Counter ViewModel methods, unused helpers, `com.google.gms.google-services`, and stale `googleServices.missing.passthrough` from `gradle.properties`. Room schema v4 and `.caisse` v3 `DrawerTemplate` compatibility stay intact.

## [3.1.1] - 2026-12-18

### Added

- Multi-currency register support (`INR`, `USD`, `GBP`, `EUR`) with international short-scale and localized amount-in-words.
- Rolling odometer total animation on the Live Register card (governed by Battery Saver).
- Minimizable Expected Cash panel with compact `Target` status pill.

### Changed

- Removed the duplicate top `Clear` chip above the Calculator keypad (keeping `AC` on the keypad) and balanced `+GST` and `Round` chips.
- Added synchronized `AppContainer` initialization, tri-state `hasSavedDraftHint()` startup bypass, GPU `Canvas` switches, `drawBehind` morph buttons, and `graphicsLayer` press feedback.
- Replaced raw exception Logcat calls across platform I/O and Settings with sanitized class-name-only helpers.

## [3.1.0] - 2026-12-11

### Added

- Resizable Jetpack Glance Quick Register home widget with automatic balance/party redaction when App Lock or Privacy Screen is enabled.
- Predictive Back navigation using AndroidX `NavigationEvent` with directional swipe feedback.

### Changed

- Upgraded tab transitions to interruptible GPU spring cross-glides with staggered post-first-frame tab pre-warming and background-only SQLite memory shrinking.
- Hardened incoming tab intents (`singleTop` + allowlist), `rememberSaveable` retention across rotations, and edge-to-edge inset handling.

## [3.0.6] - 2026-12-11

### Added

- Unified Counter and Calculator preferences card in Settings including Amount in Words language selection.
- Warm-mounted tab navigation preserving scroll state across switches.

### Fixed

- Locked Live Register amount and 2-line Amount in Words height to prevent layout jumps, updated Channel Mix and Settings progress bars to dark ink (`#141414`), and scoped Keep Screen Awake to the visible Counter tab.

## [3.0.4] - 2026-12-10

### Added

- Real cash-flow bar charts across every History Analytics window (`Today`, `7 Days`, `30 Days`, `Month`, `All Time`).
- Calculator History Confirm-Before-Clear dialog and floating failsafe info chip card (`FailsafeEventBus`).
- Universal backdrop blur on popups, 3/4-screen draggable What's New sheet, working Compact vs Comfortable Row Density, and 50% standby dimming on Calculator quick chips.

## [3.0.3] - 2026-12-10

### Added

- Streamlined Counter footer (**Copy** and **Share**) opening a blurred share drawer with Image, PDF, and CSV export.
- Dedicated Analytics controls separated cleanly from the Ledger view.
- White-theme slip Image and PDF exports regardless of app Light/Dark mode.

## [3.0.0] - 2026-12-10

### Added

- 20-step Undo/Redo, Confirm-Before-Clear, Keep Screen Awake, Frequent Party chips, and Auto-Detect Shift.
- Dynamic GST (`5%`, `12%`, `18%`, `28%`), Reverse GST, Margin/Markup helper, `Month`/`All Time` analytics, Period Audit PDFs, and Slip Compare.
- Unified Light and OLED Dark Material 3 Expressive themes, Row Density, backup reminders, and retired legacy `.caisse` schema v1 backups (`v2` and passphrase-protected `v3` supported).
