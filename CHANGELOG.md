# Changelog

All notable changes to **Caisse** are documented in this file.

## [3.2.1] - 2026-12-18

### New Features

- **Complete Currency Denominations (INR, USD, EUR, GBP)**: Updated banknotes and coins across Counter and Settings to match exact circulation — including US cents (`1¢`, `5¢`, `10¢`, `25¢`, `50¢*`, `$1*`) and `$2*` note, Euro cents (`1c`–`50c`) and coins (`€1`, `€2`), and British pence (`1p`–`50p`) and coins (`£1`, `£2`) with exact minor-unit math, formatting, and amount-in-words.
- **Rare Legal Tender Footnote**: Added `*Valid legal tender, but rarely seen in everyday circulation.` in Counter and Settings whenever rare denominations are active (USD).
- **Removed Discontinued `€500` Note**: Removed the discontinued `€500` banknote from Eurozone registers.

### Visual Upgrades

- **Smooth Backdrop Blur Exit**: Moved root modal blur onto a single GPU `graphicsLayer` `RenderEffect` pass and disabled competing OS `FLAG_BLUR_BEHIND` so sheets and dialogs fade out smoothly with no snap or lag.
- **Clean Analytics View**: Removed the duplicate Net Flow hero card from History → Analytics so the tab cleanly displays the period selector, dates/days, and trend bar graph.
- **Consistent Calculator History Labels**: Renamed Calculator popup headings, empty states, clear dialogs, PDF labels, and backup copy from "Tape" to "History".

### Fixes & Security

- **Complete Clear Data (Backups Preserved)**: Settings → Clear All Saved Data now wipes all slips, templates, calculator history, counter drafts, undo/previous tally stacks, expected cash target, filters, and pending restore prompts while keeping exported `.caisse` backup files safe.
- **Exact Minor-Unit Exports & Diffs**: Updated `ReceiptFormatter`, `CashSlipPdfExporter`, `CashSlipImageExporter`, `HistoryCsvExporter`, `HistoryViewModel`, `HistoryDetailSheet`, `SlipCompareSheet`, `NoteSplitterSheet`, `SlipDiffEngine`, and `CaisseWidgetUpdater` to compute and format cents/pence cleanly (and fixed `SlipDiffEngine` shift grand delta consistency when digital settlements exist).
- **Removed Redundant Currency Copy**: Removed `"Rupee words are for Indian Rupee only"` wording from Settings and Onboarding.

## [3.1.1] - 2026-12-18

### New Features

- **Multi-Currency Register Support (`INR ₹`, `USD $`, `GBP £`, `EUR €`)**: Added full denomination profiles, currency-aware formatting, and international short-scale / localized Amount in Words across Counter, History, PDF exports, CSV exports, and Home Widget views.
- **Rolling Odometer Total Animation**: Added smooth digit-by-digit rolling odometer transitions and subtle scale feedback whenever the Live Register grand total updates, automatically governed cleanly under Battery Saver.
- **Minimizable Expected Cash Panel**: Added an inline minimize control and toggleable `Target` pill so you can collapse the Expected Cash input panel once set without losing live Excess / Shortage tracking.

### Visual Upgrades

- **Streamlined Calculator Quick Bar**: Removed the redundant top `Clear` quick chip above the Calculator keypad (keeping `AC` directly below on the keypad) and balanced `+GST` and `Round` evenly across the row.

### Performance & Security

- **Faster Cold Startup**: Added synchronized `AppContainer` initialization, tri-state `hasSavedDraftHint` tracking to skip empty DataStore draft reads at launch, a 180ms post-Frame-1 stagger before SQLCipher/Keystore background warm-up, trimmed unused numeric font weights, and expanded Baseline/Startup Profiles.
- **GPU & Older-Device (API 24–28) Rendering Optimizations**: Converted `CaisseToggle` and privacy indicators to zero-recomposition `Canvas` drawing, moved `ExpressiveMorphButton` background animations into `drawBehind` with static shapes, shifted button/key/chip press feedback to GPU `graphicsLayer` transforms, replaced `BoxWithConstraints` subcomposition in the root shell and rolling odometer with `Box` + `onSizeChanged`, and bypassed `RenderEffect` backdrop blur animation overhead on API < 31 and Battery Saver.
- **Sanitized Platform Logging**: Replaced all raw `Throwable` Logcat calls across `SafePlatformActions`, `SettingsRoute`, and `SettingsViewModel` with `logSafeWarning` / `logSafeError`, logging exception class names only and never exposing document URIs, file paths, or financial details.

### Fixes & Removals

- Removed the duplicate top `Clear` chip from Calculator and updated UI/unit tests to verify keypad `AC`, sanitized platform logging, and cold-start draft-hint skip behavior.

## [3.1.0] - 2026-12-11

### New Features

- **Caisse Quick Register Home Screen Widget**: Added a resizable Material 3 Jetpack Glance home screen widget (compact toolbar & expanded register layouts) displaying your latest cash total, piece count, slip count, and one-tap shortcuts to **Counter**, **Calculator**, and **History**, with automatic live updates whenever you save, edit, or clear slips.
- **Privacy-Aware Widget Redaction**: Automatically masks balances and party names on the home screen widget whenever **App Lock** or **Privacy Screen** is enabled.
- **Predictive Back Navigation**: Upgraded tab back handling to AndroidX `NavigationEvent` with live, directional edge-swipe scale and shift feedback when returning from Calculator, History, or Settings to Counter.

### Visual Upgrades

- **Buttery Interruptible Cross-Glide Tab Switching**: Replaced abrupt tab swaps with a zero-flash, GPU-only spring cross-glide for both entering and exiting tabs, paired with phase-deferred bottom navigation bar pill motion and icon tinting (zero per-frame recompositions).
- **Refined Edge-to-Edge & Keyboard Insets**: Disabled system navigation bar contrast scrims on Android 10+, added proper window inset consumption across compact and tablet layouts, padded the App Lock screen for cutouts and system bars, and ensured modal bottom sheets with text fields lift cleanly above the keyboard.

### Performance & Security

- **Instant First-Time Tab Switches**: Added staggered post-first-frame idle tab pre-warming and cached-measure unplaced inactive tabs so returning to or visiting any tab skips layout thrashing without slowing down cold start.
- **Background-Only Memory Cleanup & ANR Prevention**: Moved database memory shrinking off the main thread onto an IO maintenance scope.
- **Hardened Intent & State Preservation**: Added strict incoming tab-intent allowlisting (`singleTop` + `onNewIntent`), diagnostic extra sanitization on crash recovery, `rememberSaveable` state retention across rotations for modal sheets and calculator tools, and streamlined R8 shrink rules.

### Fixes & Polish

- Fixed a 1-frame visual flash at the start of tab-switch transitions and eliminated per-frame recompositions on bottom bar icon tint animations.
- Eliminated a layout-phase backwards write in segmented controls and composition-time state mutations in root navigation.
- Verified Android 18 forward-compatibility and zero Android Lint warnings across all modules.

## [3.0.6] - 2026-12-11

### New Features

- **Unified Counter & Calculator Settings Card**: Moved the **Amount in Words** language selector (`English`, `Indian English`, `हिन्दी`, `മലയാളം`, `தமிழ்`) directly inside the **Counter & Calculator** container in Settings so every counter preference lives in one cohesive card.
- **Warm-Mounted Tab Navigation**: Visited tabs (**Counter**, **Calculator**, **History**, **Settings**) stay hot in memory after first visit, preserving scroll state and switching instantly without rebuilding lists from scratch.

### Visual Upgrades

- **Rock-Solid Live Register Card Height**: Locked the Live Register amount row height and reserved a fixed 2-line footprint for **Amount in Words** so the card and the **Notes** section below never jump or shift as totals cross from lakhs into crores.
- **Dark Black Progress Bars**: Updated the **Physical Cash** progress bar and legend dot in **History → Analytics → Payment Channel Mix**, as well as update and operation progress bars in **Settings**, from green to crisp dark black (`#141414`) with clean contrast in both Light and OLED Dark themes.
- **Crisp, Ghost-Free Tab Transitions & Synchronized Pill Glide**: Replaced overlapping translucent tab cross-fades with a clean GPU-only directional entrance glide paired with a faster, critically-damped sliding pill on the bottom navigation bar.

### Performance & Memory Safety

- **Native-Speed Cold Startup**: Matched the Light Theme launch window background directly to Caisse cream (`#FFFBEE`), cached startup settings in memory, pre-warmed the bundled variable font off the main thread, eliminated startup lock contention, and deferred non-essential system queries and local storage loading until strictly after Frame 1.
- **Zero-Relayout Navigation Bar Motion**: Switched the active bottom bar pill to pure GPU `graphicsLayer` translation to eliminate per-frame layout passes during tab switches.

### Fixes & Removals

- Fixed Live Register card height jumping whenever the formatted amount in words wrapped from 1 line to 2 lines.
- Fixed tab-switching stutter, frame drops, and translucent ghosting when tapping rapidly between Counter, Calculator, History, and Settings.
- Fixed green progress bar color mismatches in Analytics Channel Mix and Settings progress bars.
- Scoped **Keep Screen Awake** strictly to when the Counter tab is actively visible.

## [3.0.4] - 2026-12-10

### New Features

- **Real Analytics Bar Charts Across Every Time Range**: History Analytics now displays real cash-flow bar charts for **Today** (4-hour intervals), **7 Days** (daily bars), **30 Days** (5-day spans), **Month** (weekly spans), and **All Time** (adaptive daily, monthly, and multi-year breakdowns).
- **Calculator History Confirm-Before-Clear**: When **Confirm Before Clear** is enabled in Settings, clearing the Calculator history tape now opens a themed, blurred confirmation dialog before deleting saved calculations.
- **Non-Crashing Failsafe Info Chip Card**: Unexpected or interrupted actions (such as failed exports or unreadable backup files) now surface a clear floating info chip card explaining what happened with a one-tap **×** close button instead of failing abruptly.

### Visual Upgrades

- **Universal Background Blur on Every Popup & Drawer**: All confirmation dialogs, bottom sheets, backup dialogs, share drawers, and the What's New sheet softly blur the screen behind them when open—with zero rendering cost when closed.
- **3/4-Screen Draggable What's New Drawer**: The **What's New** sheet now opens cleanly at 3/4 screen height and expands smoothly to full screen only when you drag the top handle upward.
- **Sleeker Medium Bottom Navbar & Full-Green Settings Toggles**: Trimmed the bottom navigation bar height to a balanced medium profile, and updated the **Counter & Calculator** toggle cards in Settings so active tiles turn fully green to match the rest of the app.
- **Working Compact vs Comfortable Row Density**: Switching **Row Density** in Settings now visibly adjusts row heights, padding, stepper button sizing, and spacing across Counter, History, and Settings.
- **Focused Calculator Quick Chips & Smart 50% Standby State**: Kept only **Clear**, **+GST**, and **Round** in the Calculator quick bar with theme-matched Light & Dark colors; when no number is entered yet, action buttons stay softly dimmed at 50% opacity and light up as soon as you type.

### Performance & Memory Safety

- **Single-Pass `O(N)` Analytics & Zero-Allocation Chart Drawing**: Unified History Analytics into one single-pass aggregation engine and precomputed chart bar geometry outside Canvas draw passes for buttery-smooth scrolling and lower battery draw.
- **Native Cold/Hot Start & Battery-First Motion**: Cached default denomination rows, kept lazy per-tab initialization, eliminated idle background animations, and enforced zero force-unwraps across production code for rock-solid memory safety.

### Fixes & Removals

- Removed the **Shop / Business Header** field from Settings Appearance.
- Removed **Petty Cash** and **Bank Deposit** shift tags from the Counter screen, keeping **Morning Shift** and **Evening Shift**.
- Removed extra Calculator quick chips (**Reset**, **Split**, **−GST**, **−10%**, **Margin**) and fixed light/white background mismatches on Calculator chips.

## [3.0.3] - 2026-12-10

### New Features

- **Blurred Share Drawer with Image, PDF & CSV Export**: Streamlined the Counter register footer to two bold actions—a green **Copy** button and a violet **Share** button—opening a 2/3-height blurred share drawer with a close button and one-tap **Export as Image**, **Export as PDF**, and **Export as CSV File**.
- **Dedicated Analytics Controls in History**: Moved the date-range chips (`Today`, `7 Days`, `30 Days`, `Month`, `All Time`) and the `7 Days` / `30 Days` cash-flow bar charts exclusively into the **Analytics** tab, keeping the **Ledger** view clean and focused on today's summary and saved slips.

### Visual Upgrades

- **New White-Theme Image & PDF Exports**: Redesigned exported cash slip images and printable A4 PDFs with crisp ink borders, signature lime headers & total cards, pastel denomination pills, and refined spacing—always exporting in the clean white theme across both Light and Dark app modes.
- **Uniform Side Margins & Rhythm Across Every Tab**: Aligned **Calculator**, **History**, and **Settings** side margins (`8dp` on phones, `10dp` on top headers and dual-pane screens) and `16dp` primary card radii to match the **Counter** screen seamlessly.
- **Crisp Counter Proportions & Smooth Sliding Controls**: Tuned the Live Register card height and counter sub-card spacing for comfortable scanning, and upgraded the **Ledger / Analytics** toggle in History to a smooth sliding pill switcher matching Settings.
- **Harmonized Calculator Keypad**: Refined keypad typography weights (`AC` aligned with digits & operators), `8dp` grid spacing, and tactile `8dp → 12dp` press corner morphing.

### Performance & Memory Safety

- Decoupled Ledger's Today summary flow from Analytics window selections so switching between `7 Days`, `30 Days`, `Month`, and `All Time` charts never disturbs Ledger scroll position or summary totals.

### Fixes & Removals

- Fixed Calculator display layout jumping and spacing shifts when pressing `=` to evaluate an expression.
- Fixed off-center vertical and horizontal text alignment inside the History period chips (`Today`, `7 Days`, `30 Days`, `Month`, `All Time`), `N SLIPS` / `Audit PDF` pills, Settings version & backup badges, and Counter pieces/party pills.
- Fixed the GitHub Actions release workflow YAML indentation error in `.github/workflows/release.yml`.

## [3.0.0] - 2026-12-10

### New Features

- **Counter Power Suite**: 20-step Undo & Redo history, themed Confirm-Before-Clear safety dialog, and Keep Screen Awake while counting.
- **Frequent Party Quick Chips & Auto-Detect Shift**: One-tap top recurring parties and automatic Morning / Afternoon / Evening shift detection.
- **Business Calculator Upgrades**: Dynamic Default GST rate (`5% / 12% / 18% / 28%`), one-tap Reverse GST (`−X% GST`), `−10%` Discount, Margin & Markup helper sheet, and PDF tape export.
- **History Analytics, Extended Windows & Slip Compare**: `Month` and `All Time` summary windows, Period Audit PDFs, interactive Cash Flow Trend & Channel Mix charts, Top 5 Denominations share, and side-by-side Slip Comparison.
- **Settings Upgrades & In-App Changelog**: Compact vs Comfortable Row Density, Shop Name header for exported PDFs & receipts, Weekly/Monthly Auto-Backup Reminders, and structured offline/online What's New viewer.

### Visual Upgrades

- **Unified Light & OLED Dark Redesign**: Matching crisp Light and deep OLED Dark themes across Counter, Calculator, History, Settings, and all confirmation dialogs with unified lime accents and tactile borders.
- **Buttery Smooth Spring Animations**: Fluid spring press feedback, sliding toggle pills, and smooth transitions across buttons, switches, and navigation tabs.
- **Half-Expanded What's New Sheet**: Opens cleanly at half height with smooth drag-to-expand and categorized release highlights.
- **Expanded History Viewport**: Compact collapsible search, filter, and summary chrome giving your saved slips significantly more breathing room on screen.

### Performance & Memory Safety

- Instant zero-blank-frame cold start directly onto the Counter screen with async preference pre-warming.
- Lazy on-demand per-tab initialization, startup optimization, and automatic background memory cleanup for smoother everyday use.
- Hardened passphrase-protected backup engine with automatic sensitive buffer clearing and zero force-unwraps in production code.

### Fixes & Removals

- Fixed the per-denomination `×` clear button shrinking or disappearing at 100+ counts, and removed `1B` bundle badges for a cleaner row layout.
- Removed the Main Counter & Split buttons and Digital Settlement panel from the Counter home screen so the live denomination counter fills the viewport.
- Unified the Auto-Detect Shift toggle switch to match the crisp sliding pill switch style across Settings.
- Streamlined tactile haptics to a single calibrated Medium profile, removed Auto-Clear Clipboard timer, and retired legacy v1 backups (`v2` and passphrase-protected `v3` supported).
