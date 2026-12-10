# Caisse v3.0.4 — Pure Rust + GPUI Windows Desktop Edition

A pure-Rust, GPU-accelerated Windows 64-bit desktop rebuild of **Caisse v3.0.4** built with [GPUI 0.3](https://gpui.rs/docs/) (`gpui` + `gpui_platform`).

## Hardware Optimization Profile
Specifically engineered and tuned for:
- **CPU**: Intel Core **i3-3310** (Ivy Bridge, 64-bit, SSE4.2 + AVX1 — **no AVX2/FMA** instructions required so the binary runs natively with zero illegal-instruction crashes).
- **GPU**: **Intel HD Graphics 4000** (Direct3D 11 Feature Level `11_0` via GPUI's native Windows D3D11 + DirectWrite backend):
  - Critically-damped GPUI spring animations that settle quickly to **0 idle GPU frames**.
  - Single-pass frosted modal scrims instead of expensive multi-pass shader blurs.
  - Throttled inactive (`66 ms`), low-power (`33 ms`), and thermal (`33 ms`) frame intervals.
- **RAM**: **8 GB DDR3 (64-bit)**:
  - `opt-level = 3`, `lto = "fat"`, `codegen-units = 1`, `panic = "abort"`, `strip = "symbols"`.
  - Bounded 128-entry currency formatting LRU cache, cached analytics snapshots, and atomic local JSON persistence.
  - `#![forbid(unsafe_code)]` and Clippy-denied `unwrap`/`expect`/`panic` across the entire workspace.

## Building with `mise`
```bash
cd "Cassie rust"

# Full quality gate (format check + Clippy + tests + release build)
mise run check

# Build 64-bit Windows MSVC binary
mise run build-windows

# Build Ivy Bridge tuned binary for Intel Core i3-3310
mise run build-ivybridge

# Launch desktop app
mise run run
```
