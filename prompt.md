# Caisse Desktop (v3.0.0) — Master Engineering Prompt for Rust + `gpui-kit` (`0.12.0`)

> **Role:** Act as a Principal Rust Systems & Desktop UI Engineer. Build **Caisse Desktop v3.0.0** — a 100% offline-first, ultra-fast, native Indian Rupee (`₹` / INR) Cash Register, Till Reconciliation, Business Calculator, and Ledger Analytics desktop application in **Rust** using **`gpui-kit = "0.12.0"`** (`https://gpui-kit.com/`).
>
> This specification is a **1:1 functional, visual, and architectural desktop counterpart** to **Caisse Android v3.0.0**, purposefully engineered for **legacy Windows laptops** down to **Intel Core i3-3310M (Ivy Bridge)**, **Intel HD Graphics 4000 (DirectX 11.0 FL 11_0)**, and **8 GB DDR3 RAM**, running on **Windows 10 Version 1903 (OS Build 18362)** through **Windows 11 (24H2/25H2+)**.

---

## 1. Platform Baseline, Dependencies & Target Hardware Envelope

### 1.1 Minimum Operating System Support (Lowest Working Windows 10 → Windows 11)
- **Target Triple:** `x86_64-pc-windows-msvc` (64-bit native Win32/DX11 binary; zero Electron, zero WebView2, zero Node.js, zero JVM).
- **Minimum Supported Windows OS:** **Windows 10 Version 1903 (OS Build 18362)** through **Windows 11 (21H2, 22H2, 23H2, 24H2, 25H2+)**.
  - *Why Build 18362 (1903)?* It is the lowest practical Windows 10 version officially required by the upstream **GPUI** Windows runtime (`DirectX 11` + `DirectComposition` swap-chain VSync + `DirectWrite` text shaping + `SetProcessDpiAwarenessContext(DPI_AWARENESS_CONTEXT_PER_MONITOR_AWARE_V2)` + Rust Tier-1 `x86_64-pc-windows-msvc`).
  - **Graceful Degradation for Pre-20H1 Dark Titlebar:** Dynamically probe `DwmSetWindowAttribute` (`DWMWA_USE_IMMERSIVE_DARK_MODE`: attribute `20` on Build ≥ 19041, fallback attribute `19` on Build 18362–19039). Never hard-panic if an optional Windows 11 DWM attribute (`DWMWA_WINDOW_CORNER_PREFERENCE`, `DWMWA_SYSTEMBACKDROP_TYPE`) returns `E_INVALIDARG` on Windows 10 1903.
  - **Windows 10/11 DPI Manifest:** Embed an application manifest (`caisse.exe.manifest`) declaring `<dpiAwareness>PerMonitorV2, PerMonitor</dpiAwareness>`, `<longPathAware>true</longPathAware>`, and `<supportedOS>` GUIDs for Windows 10 & Windows 11.

### 1.2 Target Hardware Profile & Strict Resource Budgets
Tune every macro architecture choice and micro hot-path instruction specifically for:
- **CPU:** **Intel Core i3-3310M** (3rd Gen Ivy Bridge, 2 physical cores / 4 logical threads, 2.4 GHz base, **3 MB L3 cache**, **SSE4.2 + AVX1 ONLY — NO AVX2, NO FMA3, NO BMI2**).
  - **CRITICAL COMPILER RULE:** Never emit AVX2/FMA3 instructions (`target-cpu=native` on a newer dev machine will crash with `0xC000001D STATUS_ILLEGAL_INSTRUCTION` on Ivy Bridge!). Compile portable releases with standard `x86-64` + optional `+sse4.2` only, or test explicitly against `target-cpu=ivybridge`.
- **GPU:** **Intel HD Graphics 4000** (Gen7 Ivy Bridge iGPU, **DirectX 11.0 / Feature Level 11_0 ONLY**, 16 Execution Units, shared DDR3 system bandwidth, **no DX12**, **no Windows Vulkan**, legacy Intel `15.40` WDDM driver).
  - **CRITICAL GPU RULE:** GPUI drives the UI through DirectX 11. On Intel HD 4000, excessive full-window repaints, layered translucent blur/acrylic/Mica backdrops, multi-pass drop shadows, and unbounded animations cause immediate GPU saturation and fan spin. Design **flat, opaque, crisp 1px-bordered surfaces** with **zero backdrop blur**, **zero idle frame ticks (0% GPU/CPU when idle)**, and **minimal draw-call / glyph-atlas churn**.
- **RAM:** **8 GB DDR3-1600** (shared between Windows, CPU, and HD 4000 VRAM).
  - **Hard Performance & Memory Budgets:**
    - Cold Start to First Paint (interactive Counter ready): **`< 250 ms`**
    - Idle CPU usage (no user input): **`0.0%`** (pure event-driven `WM_PAINT` / GPUI redraws; zero polling timers!)
    - Idle Resident Set Size (RSS): **`< 35 MB`**
    - Active RSS with 10,000 slips in history: **`< 65 MB`**
    - Single keystroke / denomination step latency (input → totals → re-render): **`< 4 ms`**
    - SQLite query for 50-record history page: **`< 3 ms`**
    - Release binary size (stripped + LTO): **`< 14 MB`**

### 1.3 Core `Cargo.toml` Dependencies
```toml
[dependencies]
gpui-kit = "0.12.0"            # Official umbrella crate (https://gpui-kit.com/) — re-exports gpui, gpui-base, gpui-component, assets
rusqlite = { version = "0.32", features = ["bundled", "modern_sqlite"] } # Local SQLite WAL DB (or bundled-sqlcipher if encrypted at rest)
num-bigint = "0.4"             # Overflow-safe arbitrary-precision integer fallback (mirrors Android BigInteger)
num-traits = "0.2"
rust_decimal = "1.36"          # Exact decimal business math for Calculator (GST, Reverse GST, Discount, Margin)
serde = { version = "1.0", features = ["derive"] }
serde_json = "1.0"
aes-gcm = "0.10"               # .caisse v3 AES-256-GCM passphrase-protected backup compatibility
pbkdf2 = { version = "0.12", features = ["hmac", "sha2"] }
sha2 = "0.10"                  # SHA-256 integrity verification (.caisse v2 & v3)
hmac = "0.12"
rand = "0.8"
zeroize = { version = "1.8", features = ["derive"] } # Deterministic memory wiping for passphrases/keys
chrono = { version = "0.4", default-features = false, features = ["clock", "std"] }
smallvec = "1.13"              # Stack-allocated small collections to avoid heap churn
compact_str = "0.8"            # Inline SSO strings (<=24 bytes on stack, zero heap allocation for formatted amounts!)
parking_lot = "0.12"           # Fast, compact non-poisoning mutexes
rfd = "0.15"                   # Native Win32 IFileSaveDialog / IFileOpenDialog for PDF/CSV/.caisse export & restore
printpdf = "0.7"               # Pure-Rust native A4 PDF generation (Single Slip, Audit Report, Calc Tape)
windows = { version = "0.58", features = [
    "Win32_Foundation",
    "Win32_Graphics_Gdi",
    "Win32_Graphics_Dwm",
    "Win32_UI_Shell",
    "Win32_UI_WindowsAndMessaging",
    "Win32_UI_HiDpi",
    "Win32_System_Power",
] }

[profile.release]
opt-level = 3                  # Maximum runtime speed
lto = "fat"                    # Full cross-crate link-time optimization (critical for GPUI/Rust monomorphization)
codegen-units = 1              # Optimal inlining & LLVM instruction scheduling
panic = "abort"                # Eliminates unwind tables, shrinks binary & L3 cache pressure
strip = "symbols"              # Strips debug symbols for small binary and fast cold-load page-in
```
*(Reference `https://gpui-kit.com/llms.txt` and `https://gpui-kit.com/llms-full.txt` for exact `gpui-kit = "0.12.0"` component imports, theme hooks, and virtual-list APIs.)*

---

## 2. Exact Windows Taskbar, Multi-Monitor & Viewport Detection (MANDATORY)

Desktop cashiers run on 1366×768 (classic Ivy Bridge laptops!), 1600×900, 1920×1080 (100% / 125% / 150% DPI), and dual-monitor setups, with Windows taskbars docked **bottom, top, left, right, or auto-hidden**. Caisse Desktop **MUST NEVER** clip behind the Windows taskbar, spawn off-screen, or miscalculate viewport bounds.

### 2.1 Win32 Work Area & Taskbar Detection Module (`platform/win32_viewport.rs`)
Implement a dedicated, safe Win32 wrapper using the `windows` crate:
1. **Monitor Work Area Query (`rcWork` vs `rcMonitor`):**
   - Resolve the active monitor with `MonitorFromWindow(hwnd, MONITOR_DEFAULTTONEAREST)` (or `MonitorFromPoint` on first launch using cursor position).
   - Call `GetMonitorInfoW(hmonitor, &mut MONITORINFO)` to extract:
     - `rcMonitor`: Full physical monitor bounds.
     - `rcWork`: Exact **usable desktop viewport excluding the Windows Taskbar and all docked AppBars** (top, bottom, left, or right!).
2. **Explicit Taskbar Geometry & Auto-Hide Detection:**
   - Query `SHAppBarMessage(ABM_GETTASKBARPOS, &mut APPBARDATA)` to determine taskbar edge (`ABE_LEFT`, `ABE_TOP`, `ABE_RIGHT`, `ABE_BOTTOM`) and pixel rectangle.
   - Query `SHAppBarMessage(ABM_GETSTATE, &mut APPBARDATA)` to detect `ABS_AUTOHIDE`. If auto-hide is enabled and the window is maximized, reserve a **2px edge inset** on the taskbar edge so the user can still trigger the auto-hide taskbar effortlessly.
3. **Per-Monitor DPI v2 Conversion (Physical Pixels ↔ Logical `px`):**
   - Query `GetDpiForWindow(hwnd)` (fallback `96` DPI). Convert physical Win32 `rcWork` pixels to GPUI logical pixels using `logical = physical * 96.0 / dpi`.
   - Subscribe to `WM_DPICHANGED`, `WM_DISPLAYCHANGE`, and `WM_SETTINGCHANGE` (`SPI_SETWORKAREA`) so moving Caisse between monitors, resizing the taskbar, or changing DPI scaling **immediately recalculates safe viewport bounds** without clipping.
4. **Smart Initial Window Placement & Persistence:**
   - Persist last `(x, y, width, height, maximized)` in `settings.json`.
   - On startup, **clamp saved bounds inside the nearest monitor's `rcWork`** (handles disconnected external monitors gracefully!).
   - Default launch size: `min(1180, work_w - 48) × min(760, work_h - 48)` centered inside `rcWork`, with strict minimum window size `720 × 540` (or `min(720, work_w) × min(540, work_h)` so 1366×768 laptops fit comfortably with zero horizontal overflow!).
   - Keep Screen Awake toggle (`keep_screen_awake`): call `SetThreadExecutionState(ES_CONTINUOUS | ES_DISPLAY_REQUIRED)` while counting cash, and restore `ES_CONTINUOUS` immediately when toggled off or on window close/minimize.

---

## 3. Architectural Principles (SOLID, KISS, YAGNI, DRY, Clean Architecture)

Structure the crate cleanly into decoupled layers with **zero business logic inside GPUI `Render` methods**:

```text
src/
├── main.rs                         # Fast cold-start bootstrap, DPI init, single-instance lock, GPUI app launch
├── core/
│   ├── models.rs                   # Pure immutable domain structs (DenominationSpec, CashCountRecord, DrawerTemplate, UserSettings)
│   ├── currency.rs                 # INR denominations, primitive i64 fast-path + BigInt fallback, Indian/Intl formatting + LRU cache
│   ├── number_to_words.rs          # 5-language exact converter: EN_IN, EN_INTL, Hindi, Malayalam, Tamil
│   ├── theme.rs                    # Light + Calm AMOLED Dark palettes, 4 Accent Colors (Emerald, Blue, Amber, Purple), soft hairlines
│   └── security.rs                 # Zeroize wrappers, passphrase strength validation, crash diagnostic sanitizer (zero PII!)
├── domain/                         # Pure Rust, zero GPUI/Win32 deps (100% unit-testable!)
│   ├── counter/
│   │   ├── counter_engine.rs       # Row-diff total calculation, 20-step Undo/Redo ring buffer, till variance math
│   │   ├── note_splitter.rs        # Exact Change & Bank Deposit partition solver (physical inventory invariant)
│   │   ├── bank_bundle.rs          # 100-note Indian bank bundle badge formatter ("2B + 15")
│   │   └── receipt_formatter.rs    # Plain-text formatted cash slip with optional Shop Name header
│   ├── calculator/
│   │   └── calc_engine.rs          # Shunting-yard exact Decimal parser (+, −, ×, ÷, %, +GST, −GST Reverse, −Discount, Margin, Round ₹)
│   ├── history/
│   │   ├── analytics_engine.rs     # Cash In/Out, Physical vs UPI/Card/Bank breakdown, daily/monthly buckets, top denominations
│   │   ├── slip_diff_engine.rs     # Side-by-side denomination + digital variance diff between any two slips
│   │   └── csv_exporter.rs         # RFC 4180 CSV with UTF-8 BOM + spreadsheet formula-injection sanitization
│   ├── backup/
│   │   └── backup_codec.rs         # .caisse v2 (SHA-256) & v3 (AES-256-GCM + PBKDF2-HMAC-SHA512), v1 retirement error, dedup keys
│   ├── export/
│   │   └── pdf_exporter.rs         # Native printpdf A4 Single Slip, Monthly/All-Time Audit Report, and Calculator Tape PDF
│   └── changelog/
│       └── changelog_parser.rs     # Structured Markdown release-notes parser + bundled v3.0.0 What's New
├── data/                           # Infrastructure implementations of domain traits (Dependency Inversion)
│   ├── sqlite_db.rs                # WAL mode, PRAGMA cache_size=-2000, synchronous=NORMAL, schema migrations, shrink_memory()
│   ├── repositories.rs             # Trait-backed CashCountRepo, CalcHistoryRepo, DrawerTemplateRepo, SettingsRepo
│   └── startup_cache.rs            # Tiny atomic startup snapshot (~2 KB JSON) so Frame 1 renders synchronously with zero DB wait
├── platform/
│   ├── win32_viewport.rs           # Taskbar detection, Monitor rcWork clamping, Per-Monitor DPI v2, DWM dark frame, Keep Awake
│   └── file_actions.rs             # Staged atomic temp-file export + native rfd Save/Open dialogs + clipboard copy
└── ui/                             # Thin gpui-kit = "0.12.0" views observing reactive Models/Entities
    ├── shell.rs                    # Adaptive NavigationRail (desktop wide) / Bottom Capsule Bar (narrow), keyboard shortcuts
    ├── components/                 # Reusable DRY widgets: HairlineCard, NumericBadge, ConnectedSegmentedBar, StepperInput
    ├── counter/                    # CounterView, HeroTotalCard, NotesAndCoinsGrid, RegisterEntryPane, FloatTemplatesModal, NoteSplitterModal
    ├── calculator/                 # CalculatorView, BusinessQuickKeys, KeypadGrid, MarginModal, CalcTapeDrawer
    ├── history/                    # HistoryView, AnalyticsCanvasPanel, WindowTabs, VirtualizedSlipList, SlipDetailModal, SlipCompareModal
    └── settings/                   # SettingsView, BrandHeroCard, AppearanceSection, WorkflowSection, SecurityExportsSection, ChangelogModal
```

### Mandatory Engineering Rules
- **Single Responsibility (SRP):** Every file stays focused and under ~400 lines; math/engines never import `gpui_kit`; UI components never touch `rusqlite`.
- **Open/Closed & Dependency Inversion (OCP / DIP):** Repositories are Rust `trait`s (`CashCountRepository`, `DrawerTemplateRepository`, `CalculatorHistoryRepository`, `PreferencesRepository`) injected into state controllers so all domain & controller logic is tested against fast in-memory fakes.
- **Interface Segregation (ISP):** Pass narrow read-only view structs/slices to sub-components rather than cloning entire app state.
- **KISS & YAGNI:** Zero speculative plugin systems, zero unused telemetry, zero artificial complexity, zero `unwrap()`/`expect()` in production paths (always return `Result<T, CaisseError>` with graceful UI toast recovery).

---

## 4. Visual Design System, Clean Spacing & Calm Dark Theme Specification

### 4.1 Typography & Spacing Scale (Clean, Neat, Tabular)
- **Primary UI Font:** System Segoe UI Variable / Segoe UI (zero font-download stall) + **Tabular Figures (`tnum`)** enforced on every rupee amount, piece count, subtotal, and calculator digit so numbers never jitter horizontally.
- **Strict 4px Spatial Grid:**
  - Outer window content padding: `12px` (compact) / `16px` (comfortable)
  - Card corner radius: `8px` (`rounded_md`), inner badge/chip/button radius: `4px` (`rounded_sm`), active navigation indicator: full capsule pill (`rounded_full`).
  - Card internal padding: `10px` (compact) / `12px` (comfortable)
  - Row spacing: `4px` (compact) / `6px` (comfortable); section gap: `10px` / `12px`.
  - Minimum interactive button height: `36px` (desktop compact) / `40px` (comfortable), with clear hover & focus rings for mouse + keyboard navigation.

### 4.2 Refined Color Palettes (Soft Hairlines + Calm Low-Green Dark Theme)
**CRITICAL DARK THEME RULE:** Avoid neon-green overload! In Dark Theme, use true AMOLED black (`#000000`) and deep charcoal cards (`#080A09`, `#0E1210`, `#141917`) with **soft neutral hairline borders (`#1F2422` default, `#2B3330` active)** and **crisp white/off-white amounts (`#FFFFFF` / `#F5F7F6`)**. Reserve the muted accent color **strictly** for the active navigation capsule pill, focused input ring, selected step label, and primary CTA buttons.

| Semantic Token | Light Theme (Emerald Default) | Calm Dark Theme (Emerald Default) |
|---|---|---|
| Window Background | `#F6F9F7` | `#000000` |
| Card Surface (Default / Active) | `#FFFFFF` / `#FFFFFF` | `#080A09` / `#0E1210` |
| Elevated Control / Input Fill | `#F1F5F3` / `#E2EAE5` | `#141917` / `#1B221F` |
| Soft Hairline Border (Default / Active) | `#DCE3DF` / `#C5D1CA` | `#1F2422` / `#2B3330` |
| Primary Text / Muted Label | `#111B21` / `#51625B` | `#F5F7F6` / `#98A39D` |
| Primary Accent (Muted Sage-Emerald) | `#126E4B` | `#34A876` |
| Accent Container / On-Container | `#CFF6DF` / `#0A4D2A` | `#11261F` / `#C4E8D5` |
| Hero Card Background / Text | `#C8F4DC` / `#062B1D` | `#000000` / `#FFFFFF` |
| Hero PCS Badge Background / Text | `#126E4B` / `#FFFFFF` | `#11261F` (1px `#2B3330` border) / `#C4E8D5` |
| Debit / Clear / Danger | `#BA2D45` (bg `#FFE6EA`) | `#FF6B81` (bg `#1C0C10`) |
| Navigation Bar BG / Divider | `#FFFFFF` / `#E6ECE8` | `#000000` / `#1B211E` |
| Active Nav Capsule Pill BG / Icon | `#D8FDD2` / `#0A4D2A` | `#112B22` / `#BCEAD0` |

- **4 Selectable Accent Color Themes** (affecting primary accent, capsule pill, focused rings, and Light Hero tint):
  1. **Emerald** (`#126E4B` light / `#34A876` dark)
  2. **Blue** (`#1D5BBF` light / `#60A5FA` dark)
  3. **Amber** (`#9A5B04` light / `#FBBF24` dark)
  4. **Purple** (`#6B3FA0` light / `#C084FC` dark)
- **Authentic INR Denomination Swatches** (white bold text on WCAG AA+ chips):
  - **Notes:** `₹500` (`#126E4B`), `₹200` (`#C65A2B`), `₹100` (`#5E47C9`), `₹50` (`#177688`), `₹20` (`#54731E`), `₹10` (`#8C4E42`) — *(Note: ₹2000 is intentionally excluded!)*
  - **Coins:** `₹20C` (`#946212`), `₹10C` (`#865032`), `₹5C` (`#766220`), `₹2C` (`#3A678C`), `₹1C` (`#8C3E63`)

### 4.3 Adaptive Desktop Navigation & Layout
- **Wide Desktop (`width >= 900px`):** Left **Navigation Rail** (`76px` wide) with capsule-pill active indicator + visible labels (`Counter`, `Calculator`, `History`, `Settings`), subtle 1px right divider, and **2-column split-pane workspace** on Counter (left: scrollable Notes & Coins; right: sticky Hero Total + Register Entry + Digital Settlement!) and History (left: virtualized slip list; right: live Slip Detail / Analytics!).
- **Compact Window (`width < 900px`):** Docked **Bottom Navigation Bar** matching Caisse v3.0.0's clean labeled capsule-pill style (pure `#FFFFFF` Light / `#000000` Dark, 1px top divider, `64×32px` rounded capsule behind active icon, bold active label).
- **Desktop Keyboard Shortcuts (Zero-Mouse Cashier Speed):**
  - `Ctrl+1..4`: Switch tabs (`Counter`, `Calculator`, `History`, `Settings`)
  - `Ctrl+Z` / `Ctrl+Y` (or `Ctrl+Shift+Z`): 20-step Counter Undo / Redo
  - `Ctrl+S`: Save Register Entry
  - `Ctrl+F`: Focus History search bar
  - `Enter` / `Tab` / `ArrowUp` / `ArrowDown`: Seamless focus jump across denomination inputs
  - `Escape`: Close active modal/sheet or clear search

---

## 5. Complete Feature Specification (1:1 Parity with Caisse v3.0.0)

### 5.1 Tab 1 — Cash Counter (`Counter`)
- **Top Header:** Caisse logo mark + `"Caisse"` title, **Undo** / **Redo** buttons (20-step history), and **Clear All** button (guarded by **Confirm Clear** modal when enabled).
- **Hero Total Card (`LIVE REGISTER`):**
  - Action pills: **Floats** (opens Opening Float & Drawer Templates modal), **Split** (opens Note & Bank Deposit Splitter modal), **Expected** (toggles Till Reconciliation input).
  - Auto-sizing single-line **Grand Total** (formatted in Indian `₹12,34,567` or International `₹1,234,567`), inline **Bank Bundles badge** (`"3 Bundles"` when any note ≥ 100), and **Pieces badge** (`"11,815 PCS"`).
  - Live **Cash + Digital** breakdown line when UPI/Card/Bank > 0.
  - Live **Amount in Words** in user-selected language (`EN_IN`, `EN_INTL`, Hindi `हिन्दी`, Malayalam `മലയാളം`, Tamil `தமிழ்`).
  - **Till Reconciliation:** Expected Cash input + live **Exact Match / Shortage (−₹X) / Excess (+₹X)** banner.
- **Separate Notes & Coins Containers:**
  - **Independent Step Presets:** `±1`, `+10`, `+50`, `+100` separately for Notes and Coins!
  - **Denomination Rows:** Colored denomination badge, **Bank Bundle micro-badge** (`"2B"` / `"2B + 15"` for notes ≥ 100), per-row clear `×` button when non-zero, live row subtotal, `−` button, **unlimited-digit** cursor-safe numeric input (primitive `i64` fast path seamlessly overflowing to `BigInt`), and `+` button.
  - **Custom Denomination Filter:** Respects user-hidden denominations from Settings, **except** any hidden denomination with a non-zero count is NEVER hidden until cleared.
- **Opening Float & Drawer Templates Modal:**
  - Drawer name field (e.g., `"Main Counter"`, `"Counter 2"`), save current counts as a reusable named float preset in SQLite `drawer_templates`, **Load** (replaces counts), **Deduct** (subtracts opening float from end-of-day drawer!), and delete.
- **Note & Bank Deposit Splitter Modal:**
  - **Exact Change Mode:** Enter target `₹` amount, toggle `Notes Only`, tap missing denominations to exclude, view optimal note/coin breakdown + remainder, and one-click **Load into Counter**.
  - **Bank Deposit Mode:** Enter `"Keep in Till"` target; partitions current physical drawer into **Keep in Till** + **Bank Deposit** strictly obeying `keep[d] + deposit[d] == drawer[d]` for every denomination!
- **Register Entry Card:**
  - Flow type segmented toggle: `Cash In`, `Cash Out`, `Count Only`.
  - Shift tags (`Morning Shift`, `Afternoon`, `Evening Shift`, `Closing Shift`, `Bank Deposit`) with optional **Auto-Detect Shift** by time of day (`< 14:00` Morning, `>= 14:00` Evening).
  - Collapsible **Digital Settlement (UPI / Card / Bank)** inputs for Z-Report shift closing.
  - Party Name input with **Frequent Party Quick Chips** (top 8 most-used parties from SQLite!), Remark input, **Copy Slip**, **Export Single Slip PDF**, and **Save Entry**.

### 5.2 Tab 2 — Business Calculator (`Calculator`)
- **Expression Engine:** Pure exact `rust_decimal::Decimal` evaluator supporting `+`, `−`, `×`, `÷`, chained `%` (`1000+18% = 1180`, `1000−10% = 900`), divide-by-zero protection, and live preview (`= 1,180`).
- **Business Quick Action Bar:**
  - **`+X% GST`** (dynamically reflects user's Default GST Rate `5% / 12% / 18% / 28%` from Settings!)
  - **`−X% GST` (Reverse GST):** Extracts pre-tax base (`gross / (1 + r/100)`) and logs tax amount (`Tax ₹...`) to calculation tape!
  - **`−10%` Discount**, **`Margin` Modal** (Cost Price & Selling Price → Profit `₹`, Margin `%`, Markup `%`, one-click load Profit or Sell Price into calculator), **`Round ₹`**, **`Reset Counts`**, **`Clear All`**.
- **Counter Bridges:** **Send to Counter** (sets Counter's Expected Till Target) & **Split Notes** (opens Note Splitter prefilled with calculator result).
- **Calculation Tape Drawer:** Last 50 SQLite-backed calculations, click-to-reuse, delete single/clear all, and **Export Calculation Tape PDF** (with Shop Name header).

### 5.3 Tab 3 — History & Analytics (`History`)
- **Summary Windows:** `Today`, `7 Days`, `30 Days`, **`This Month`**, and **`All Time`**.
- **Native GPUI Canvas Analytics Panel:** Cash In / Cash Out / Net Flow KPIs, **Physical Cash vs Digital (UPI/Card/Bank)** split bar, chronological bar chart (daily or monthly buckets), and **Top 5 Denominations** breakdown bars.
- **Filter & Virtualized Slip Feed:** Instant search across Party, Remark, Shift, Drawer, and Amount; Flow Type filter chips; **50-record windowed pagination** (`Load More`) inside `gpui-kit` virtualized list; **Compare Mode** (pick any 2 slips → opens **Side-by-Side Slip Compare Modal** highlighting exact denomination-by-denomination deltas & digital delta!).
- **Period Audit PDF Export:** One-click A4 PDF Audit Report for the currently selected time window (with Shop Name header).
- **Slip Detail View:** Full denomination breakdown, digital settlement lines, Copy Slip, Edit in Counter, Export Slip PDF, and Delete.

### 5.4 Tab 4 — Settings (`Settings`)
- **Clean & Focused (NO clutter, NO low-level storage jargon like "SQLite"/"SQLCipher"/"AES-256"/"Keystore" in user-facing UI labels!):**
  - **Brand Hero Card:** Caisse logo + tappable **`v3.0.0`** version badge + **"What's New in v3.0.0"** button opening a structured, categorized **Changelog Modal**.
  - **Appearance:** Theme (`System` / `Light` / `Dark`), **4 Accent Color Swatches** (`Emerald`, `Blue`, `Amber`, `Purple`), **Row Density** (`Comfortable` / `Compact`), **Default Startup Tab** (`Counter` / `Calculator` / `History`).
  - **Workflow & Language:** **Shop / Business Name** header (used on PDFs & slips), Show Coins toggle, **Keep Screen Awake** toggle, **Confirm Before Clear** toggle, **Auto-Detect Shift** toggle, **Default GST Rate** (`5% / 12% / 18% / 28%`), **Custom Denomination Filter** (tap pills to hide unused bills/coins), and **Amount in Words Language** (`English (India)`, `English (Intl)`, `हिन्दी`, `മലയാളം`, `தமிழ்`).
  - **Data, Backup & Exports:** **Auto-Backup Reminder** (`Off` / `Weekly` / `Monthly` with subtle overdue banner), **Export Cash PDF**, **Export CSV**, **Export Calc PDF**, **Export `.caisse` Backup** (plain v2 SHA-256 or passphrase-protected v3 AES-256-GCM — **100% file-format compatible with Caisse Android v3.0.0!**), **Restore Backup** (with pre-commit Preview modal showing slips/calcs/templates/duplicates skipped + atomic SQLite transaction + retired v1 error message), and **Clear All Saved Data** (with confirmation modal).

---

## 6. Heavy Macro & Micro Optimizations (Intel i3-3310M + HD 4000 + 8 GB DDR3)

Every optimization below is **mandatory** and must be verified by profiling & benchmarks:

### 6.1 Macro Optimizations (Architecture, Rendering, Startup & Memory)
1. **Zero-Idle-Frame Rendering (Critical for Intel HD 4000):**
   - Never register periodic tick timers, pulsing animations, or continuous `request_animation_frame` loops. Only call `cx.notify()` on genuine state mutations.
   - Disable backdrop blur, translucent Acrylic/Mica, and multi-pass Gaussian drop shadows completely — use crisp opaque surfaces with 1px solid borders to cut HD 4000 pixel fill-rate by **> 70%**.
2. **Synchronous Frame-1 Cold Start (`< 250 ms`):**
   - Read a tiny `< 2 KB` atomic `startup_snapshot.json` (theme, accent, density, startup tab, window bounds) synchronously on `main()` before opening the GPUI window so Frame 1 renders in the exact theme & viewport with **zero flash**.
   - Open SQLite (`rusqlite`) lazily on a single dedicated background I/O worker thread (`std::thread::Builder::new().name("caisse-db")`) after the first frame is presented. Never spawn Tokio's multi-threaded runtime (a single dedicated I/O channel + 1 compute worker fits the 2-core i3-3310M with zero context-switch thrashing!).
3. **Lazy On-Demand Tab Initialization:**
   - Only instantiate the active startup tab's state/data subscription on launch; `Calculator`, `History`, and `Settings` hydrate lazily on first tab visit and release transient search/chart buffers when inactive.
4. **Virtualized Rendering & Row Isolation:**
   - Use `gpui-kit` virtualized list (`uniform_list` / virtual table) for `History` so 10,000 slips allocate UI elements only for the ~12 visible rows.
   - Cache pre-formatted `SharedString` / `CompactString` per denomination row in `Counter`; when editing `₹500`, reuse untouched rows verbatim without reformatting sibling denominations.
5. **SQLite Tuning for Spinning HDDs & 8 GB DDR3:**
   - Apply pragmas on DB open: `PRAGMA journal_mode = WAL;`, `PRAGMA synchronous = NORMAL;`, `PRAGMA cache_size = -2000;` (hard 2 MB SQLite page cache cap), `PRAGMA temp_store = MEMORY;`, `PRAGMA mmap_size = 0;` (prevents unpredictable virtual-memory spikes on low-RAM Windows systems).
   - Run `PRAGMA shrink_memory;` when the window is minimized or loses focus for > 30 seconds.
   - Index `cash_counts(timestamp DESC)`, `cash_counts(flow_type)`, `calculations(timestamp DESC)`, `drawer_templates(updated_at_millis DESC)`.
   - Perform Backup Restore inside a single `BEGIN IMMEDIATE ... COMMIT` atomic transaction (100x faster on HDD/SATA SSD than per-row commits).

### 6.2 Micro Optimizations (Ivy Bridge 3 MB L3 Cache, Zero-Alloc Hot Paths)
1. **Primitive `i64` Fast Path with Seamless `BigInt` Overflow Fallback:**
   - Represent denomination counts as an enum `CountValue::Small(i64)` / `CountValue::Big(Box<BigInt>)` (16 bytes inline!). 99.99% of retail counts stay purely in CPU registers on the `i64` path with `checked_mul` / `checked_add`, eliminating heap allocations completely while preserving unlimited digit precision.
2. **Zero-Allocation Formatting & Stack Strings:**
   - Use `CompactString` (inline up to 24 bytes — `"₹99,99,99,99,999"` fits entirely on the stack!) and a fixed-capacity **128-entry ring/LRU cache** for formatted currency strings.
   - Use `[DenominationRowState; 11]` fixed stack arrays instead of `HashMap<String, BigInt>` inside the Counter hot calculation loop (`O(1)` direct array indexing by enum `DenomId`, fitting all 11 rows inside **2 L1 cache lines** on Ivy Bridge!).
3. **Zero-Copy & Pre-Allocated Buffers:**
   - Pre-size `String::with_capacity(...)` in `csv_exporter.rs` and `receipt_formatter.rs`.
   - Use `SmallVec<[DenominationDiffRow; 12]>` in `slip_diff_engine.rs` and `SmallVec<[AnalyticsTrendBucket; 12]>` in `analytics_engine.rs` to eliminate heap allocations on analytics recomputes.
4. **Input Debouncing & Draft Coalescing:**
   - Debounce SQLite/JSON draft persistence by `300 ms` on rapid keystrokes, with an immediate synchronous flush on `WM_CLOSE` / window minimize so zero counts are ever lost.
5. **Memory Safety & Zeroization:**
   - Wrap every backup passphrase and derived AES-256 key in `zeroize::Zeroizing<Vec<u8>>` / `Zeroizing<String>` so secrets are scrubbed deterministically on drop.
   - Strictly forbid `unsafe` outside the thin audited `platform/win32_viewport.rs` module (document every `// SAFETY:` invariant).

---

## 7. Verification & Acceptance Criteria

Before declaring completion, write and run automated verification suites proving:
1. **`cargo test` (100% Pass):**
   - Primitive `i64` fast path & `BigInt` overflow parity tests.
   - 5-language `NumberToWords` exact tests (`EN_IN`, `EN_INTL`, `HI`, `ML`, `TA`).
   - `NoteSplitterEngine` (Exact Change exclusions + Bank Deposit physical inventory invariant `keep + deposit == drawer`).
   - `BankBundleFormatter` (`99 -> None`, `100 -> "1B"`, `215 -> "2B + 15"`, coins ignored).
   - `CalculatorEngine` (`+GST`, Reverse `−GST`, Discount, Margin, divide-by-zero).
   - `BackupCodec` v2 SHA-256 & v3 AES-256-GCM cross-compatibility with Android `.caisse` JSON schema, wrong-passphrase rejection, AAD tamper rejection, and retired v1 upgrade error.
   - `HistoryCsvExporter` UTF-8 BOM + RFC 4180 + formula-injection neutralization.
   - `Win32Viewport` rect clamping tests (bottom/top/left/right taskbar, auto-hide 2px inset, disconnected monitor clamp, 1366×768 laptop fit, 125%/150% DPI scaling).
2. **Static Safety & Cleanliness Checks:**
   - `cargo clippy --all-targets -- -D warnings` passes with **0 warnings**.
   - Zero `unwrap()` / `expect()` in `src/` (outside `#[cfg(test)]`).
   - Zero technical storage jargon (`SQLite`, `SQLCipher`, `AES-256`, `Keystore`, `Encrypted`) in user-facing UI strings.
3. **Release Profile Verification:**
   - `cargo build --release --target x86_64-pc-windows-msvc` builds cleanly with zero AVX2 instructions emitted and meets the `< 14 MB` binary and `< 35 MB` idle RAM budgets.
