# Changelog

All notable changes to **Caisse** are documented in this file.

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
