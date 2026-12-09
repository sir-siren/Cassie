# Changelog

All notable changes to **Caisse** are documented in this file.

## [3.0.0] - 2026-12-09

### New Features
- **Counter Power Suite**: 20-step Undo & Redo history, optional Confirm-Before-Clear safety dialog, and Keep Screen Awake while counting.
- **Opening Float & Multi-Drawer Templates**: Save, load, or deduct reusable drawer float templates in one tap.
- **Bank Bundle Mode**: Automatic `100B + loose` bundle badges on every active banknote row and total card summary.
- **Change & Bank Deposit Note Splitter**: Solve exact change mixes or keep a fixed float while preparing bank deposits, and load results directly into Counter.
- **Shift Closing Report (Z-Report)**: Record UPI, Card, and Bank totals inside Counter for a live Shift Grand Total & variance check.
- **Frequent Party Quick Chips & Auto-Detect Shift**: One-tap top recurring parties and automatic Morning / Afternoon / Evening shift detection.
- **Business Calculator Upgrades**: Dynamic Default GST rate (`5% / 12% / 18% / 28%`), one-tap Reverse GST (`−X% GST`), `−10%` Discount, Margin & Markup helper sheet, and direct Split to Note Splitter.
- **History Analytics, Extended Windows & Slip Compare**: `Month` and `All Time` summary windows, Period Audit PDFs, interactive Cash Flow Trend & Channel Mix charts, Top 5 Denominations share, and side-by-side Slip Comparison.
- **Settings Upgrades & In-App Changelog**: 4 Accent Color Themes (Emerald, Blue, Amber, Purple), Compact vs Comfortable Row Density, Default Startup Tab, Shop Name header for exported PDFs & receipts, Custom Denomination Filter, Weekly/Monthly Auto-Backup Reminders, and structured offline/online What's New Changelog Viewer.

### Visual Upgrades
- **Capsule-Pill Labeled Bottom Navigation Bar** in pure Dark and Light themes with zero tap flash.
- Calmer low-glare Dark Theme surfaces and soft subtle hairline borders in both Dark and Light modes.

### Performance & Memory Safety
- Instant zero-blank-frame cold start using `StartupSnapshotCache` + async preference pre-warming.
- Lazy on-demand per-tab ViewModels, DEX startup profile (`startup-prof.txt`), 16 KB page-aligned uncompressed JNI packaging, R8 class repackaging, and automatic background memory cleanup.
- Hardened passphrase-protected backup codec with `SensitiveBuffer` zeroization and zero force-unwraps (`!!`) in production code.

### Fixes & Removals
- Locked tactile haptics to a single calibrated Medium profile (removed strength calibrator and wave test panel).
- Removed Auto-Clear Clipboard (45s) timer.
- Retired legacy schema v1 `.caisse` backups (`v2` and passphrase-protected `v3` supported).
