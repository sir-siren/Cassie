# Caisse Desktop (Rust + GPUI) — Development & Build Guide

Complete instructions for setting up your environment, developing, testing, linting, and building **Caisse v3.0.4 Desktop** in pure Rust with [GPUI 0.3](https://gpui.rs/docs/).

---

## 1. Prerequisites (64-bit Windows)

1. **Rust Toolchain (`1.85+` / Edition 2024)**
   - Install from [rustup.rs](https://rustup.rs/) using the default **`x86_64-pc-windows-msvc`** host toolchain.
   - Verify in PowerShell or Command Prompt:
     ```powershell
     rustc --version
     cargo --version
     rustup component add clippy rustfmt
     ```

2. **Visual Studio Build Tools (Required for GPUI on Windows)**
   - Install **Visual Studio Build Tools 2022** (or Visual Studio Community) and select the **Desktop development with C++** workload, including:
     - MSVC v143 x64/x86 build tools
     - Windows 10 or Windows 11 SDK (provides Direct3D 11 & DirectWrite headers/libs used by GPUI)

3. **`mise` Task Runner (Recommended)**
   - Install `mise` ([mise.jdx.dev](https://mise.jdx.dev/)) so you can run all tasks defined in `mise.toml`:
     ```powershell
     winget install jdx.mise
     ```

---

## 2. Quick Start

Open a terminal inside the `Cassie rust` folder:

```powershell
cd "Cassie rust"
```

### Using `mise`
```powershell
mise tasks                 # List all available build/test/lint commands
mise run run               # Build & launch Caisse Desktop (release mode)
mise run check             # Full quality gate: fmt-check + clippy + tests + release build
```

### Using `cargo` directly
```powershell
cargo run --release -p caisse-desktop
```

---

## 3. Building the Windows Executable (`caisse.exe`)

### Option A — Tuned Specifically for Intel Core i3-3310 + HD 4000 (Recommended for your PC)
Uses Ivy Bridge codegen (SSE4.2 + AVX1, **no AVX2/FMA** so it never triggers illegal-instruction crashes on Ivy Bridge) and statically links the MSVC runtime (`+crt-static`) for instant cold start:

```powershell
mise run build-ivybridge
```
Or directly in PowerShell:
```powershell
$env:RUSTFLAGS = "-C target-cpu=ivybridge -C target-feature=+crt-static"
cargo build --release --target x86_64-pc-windows-msvc -p caisse-desktop
```

### Option B — Portable 64-bit Windows MSVC Release Build
Runs on any 64-bit Windows PC with SSE4.2 (including Intel i3-3310 and newer CPUs):

```powershell
mise run build-windows
```
Or directly:
```powershell
cargo build --release --target x86_64-pc-windows-msvc -p caisse-desktop
```

### Option C — Fast Local Debug Build (While Developing)
```powershell
mise run dev
# or: cargo build -p caisse-desktop
```

### Where to Find the Built Binary
- **Release (target-explicit):** `target\x86_64-pc-windows-msvc\release\caisse.exe`
- **Release (default host):** `target\release\caisse.exe`
- **Debug:** `target\debug\caisse.exe`

Release binaries compile with `opt-level = 3`, `lto = "fat"`, `codegen-units = 1`, `panic = "abort"`, `strip = "symbols"`, and `#![windows_subsystem = "windows"]` (no background console window on launch).

---

## 4. Testing, Linting & Formatting

The workspace enforces strict memory and crash safety (`unsafe_code = "forbid"`, and Clippy denies `unwrap_used`, `expect_used`, `panic`, `todo`, `unimplemented`, and `dbg_macro`):

| Goal | `mise` Command | Direct `cargo` Command |
| :--- | :--- | :--- |
| Run all unit & integration tests | `mise run test` | `cargo test --workspace` |
| Run strict Clippy (0 warnings) | `mise run lint` | `cargo clippy --workspace --all-targets -- -D warnings` |
| Auto-format all Rust files | `mise run fmt` | `cargo fmt --all` |
| Check formatting (CI mode) | `mise run fmt-check` | `cargo fmt --all -- --check` |
| Run full quality gate | `mise run check` | Runs `fmt-check`, `lint`, `test`, and `build` |

---

## 5. Workspace Architecture

```text
Cassie rust/
├── Cargo.toml                  # Workspace manifest, safety lints & release optimization profile
├── .cargo/config.toml          # Static CRT & Ivy Bridge-safe SSE4.2 flags (no AVX2)
├── mise.toml                   # All build, Windows, Ivy Bridge, run, test & lint tasks
└── crates/
    ├── caisse-core/            # Pure-Rust, UI-independent business engine
    │   └── src/
    │       ├── models.rs       # INR denominations, CashCountRecord, CalculationRecord, Settings
    │       ├── currency.rs     # Indian & Intl grouping + 128-entry bounded LRU cache
    │       ├── words.rs        # 5-language Amount in Words (EN_IN, EN_INTL, HI, ML, TA)
    │       ├── counter.rs      # Denomination counter, 20-step Undo/Redo, variance & slip text
    │       ├── calculator.rs   # Exact 128-bit Decimal evaluator with smart % & GST/Round
    │       ├── analytics.rs    # Real-data calendar bucketing across all 5 ranges + slip diff
    │       ├── backup.rs       # Android-compatible .caisse v2 (SHA-256) & v3 (AES-256-GCM)
    │       ├── export.rs       # Pure-Rust White-Theme A4 PDF, PNG slip renderer & RFC-4180 CSV
    │       ├── storage.rs      # Atomic write-then-rename local JSON store
    │       └── changelog.rs    # Bundled v3.0.4 release notes
    └── caisse-desktop/         # Pure-Rust GPUI 0.3 Windows desktop frontend
        └── src/
            ├── main.rs         # GPUI app bootstrap + HD 4000 idle/low-power frame intervals
            ├── app.rs          # Root shell (responsive Navigation Rail / medium Bottom Nav + modals)
            ├── state.rs        # Central reactive state, keyboard shortcuts & failsafe notices
            ├── theme.rs        # Exact Caisse Light (#FFFBEE) & OLED Obsidian Dark (#000000) tokens
            ├── motion.rs       # Critically-damped GPUI springs (0 idle GPU frames once settled)
            ├── components.rs   # Sliding segmented controls, full-green toggles, failsafe chips
            └── views/
                ├── counter.rs
                ├── calculator.rs
                ├── history.rs
                └── settings.rs
```

---

## 6. Local Data, Exports & Backups on Windows

Caisse Desktop stores all files cleanly under your local Windows AppData folder:
- **Store:** `%LOCALAPPDATA%\cashcounter\caisse\data\caisse_store_v3.json`
- **Exports (PDF / PNG / CSV):** `%LOCALAPPDATA%\cashcounter\caisse\data\exports\`
- **Backups (`.caisse` v2 & v3):** `%LOCALAPPDATA%\cashcounter\caisse\data\backups\`

Backups created on Desktop can be restored directly on Android Caisse v3.0.4 and vice versa.

---

## 7. Hardware Tuning & Troubleshooting

- **Intel Core i3-3310 (Ivy Bridge):** Do **not** pass `-C target-feature=+avx2` or `-C target-cpu=haswell` — Ivy Bridge supports SSE4.2 and AVX1, not AVX2. Both `mise run build-windows` and `mise run build-ivybridge` are pre-configured safely for this CPU.
- **Intel HD Graphics 4000:** GPUI uses Direct3D 11 (`11_0`), which HD 4000 supports natively. Make sure you have the latest Intel HD 4000 Windows driver installed (not the Microsoft Basic Display Adapter) for smooth 60fps spring animations.
- **8 GB DDR3 RAM:** First-time release builds with `lto = "fat"` can temporarily use ~2–3 GB RAM during final linking. If RAM is tight while other apps are open, close browsers during the first release build or run `cargo build --release -j 2 -p caisse-desktop`.
- **Linker error (`link.exe not found`):** Re-run Visual Studio Installer and confirm **Desktop development with C++** + **Windows SDK** are checked, then restart your terminal.
