# Changelog

All notable changes to **Caisse** are documented in this file.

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
