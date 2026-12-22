---
title: Performance budgets
description: Review Caisse v3.3.0 device tiers, startup and frame budgets, binary size limits, and profiling commands.
last_reviewed: 2026-12-21
owner: sir-siren
status: active
---

# Performance budgets

These targets define hardware tiers, startup and rendering budgets, active engineering guardrails, and verification steps for Caisse `v3.3.0` (`minSdk = 24`, `targetSdk = 36`).

## Target device tiers

| Tier | Representative profile | API range | Refresh rate | Frame budget |
| --- | --- | --- | --- | --- |
| Tier 1 (Low-end) | Entry Android Go, 2 to 3 GB RAM, 4-core Cortex-A53 | API 24-28 | 60 Hz | `16.67 ms` |
| Tier 2 (Mid-range) | Typical retail counter phone, 4 to 6 GB RAM | API 29-34 | 60 / 90 Hz | `16.67 ms` / `11.11 ms` |
| Tier 3 (Flagship) | High-refresh modern phone, 8 to 12 GB RAM | API 34-36 | 120 Hz | `8.33 ms` |
| Tier 4 (Large screen) | Unfolded foldable or 10-inch tablet (`Expanded`) | API 31-36 | 60 / 120 Hz | `16.67 ms` / `8.33 ms` |

## Startup budgets (TTID and TTFD)

`MainActivity` reports Time to Full Display (TTFD) via `ReportDrawnWhen { loadedSettings != null }` once startup preferences resolve and Compose renders Frame 1.

| Metric | Tier 1 | Tier 2 | Tier 3 |
| --- | --- | --- | --- |
| Cold TTID (p50 / p95) | `<= 700 ms` / `1100 ms` | `<= 450 ms` / `750 ms` | `<= 300 ms` / `500 ms` |
| Cold TTFD (p50 / p95) | `<= 900 ms` / `1400 ms` | `<= 600 ms` / `950 ms` | `<= 400 ms` / `650 ms` |
| Warm start (p95) | `<= 400 ms` | `<= 250 ms` | `<= 180 ms` |

Active startup guardrails:

- Concurrent IO pre-warm in `CaisseApplication.onCreate` loads `Google Sans Flex` and DataStore in parallel without blocking the main thread.
- Single-pass low-power mode detection (`isPowerSaveMode` and `ANIMATOR_DURATION_SCALE == 0f`) runs once before Frame 1 to avoid post-Frame-1 full theme recomposition.
- `CaisseApp` defers `ViewModelProvider.Factory` and `LazyListState` allocations until each tab mounts, memoizes `WindowSizeTier` and `WindowPosture`, and skips `animateFloatAsState` when blur is unsupported.
- Tight `baseline-prof.txt` covers real launch and tab journeys (not broad wildcards), and `startup-prof.txt` packs the Frame-1 Counter graph into primary `classes.dex`.
- Emergency crash draft recovery runs on `Dispatchers.IO`, keeping normal launches free of extra main-thread file checks.

## Rendering and interaction budgets

| Journey | Metric | Target |
| --- | --- | --- |
| Counter denomination list scroll | Janky frames | `< 1%` within tier frame budget |
| Keystroke or `+` / `-` update | Recomposition scope | Only changed `DenominationRowState` and hero summary |
| Tab switching | State preservation | Warm-mounted tabs skip hidden placement (`0` GPU draw) |
| History list scroll | Query latency | Windowed SQL (`LIMIT 50`) and indexed `timestamp` queries |

Active rendering guardrails:

- Pre-cached zero-count row lists for all four currencies (`INR`, `USD`, `GBP`, `EUR`) plus referential `DenominationRowState` reuse across keystrokes.
- Single-lock 128-entry LRU cache in `CurrencyFormatter` with zero-substring Indian and international grouping loops.
- GPU draw-phase paths: `Canvas` switches and privacy indicators, `drawBehind` morph buttons, `graphicsLayer` press feedback, static `Shape` constants, and `RenderEffect` blur bypassed on API < 31 and Battery Saver.
- `CounterRoute` suspends `FLAG_KEEP_SCREEN_ON` automatically in Battery Saver or reduced-motion mode, and `ExpressiveMotionScheme` returns `snap()`.
- Heavy Room/SQLCipher I/O, CSV/PDF exports, analytics, and backup cryptography run on `Dispatchers.IO` or `Dispatchers.Default`.

## Memory and binary size budgets

| Metric | Budget | Notes |
| --- | --- | --- |
| Release AAB size | `<= 15 MB` | Includes SQLCipher ARM ABIs (`arm64-v8a`, `armeabi-v7a`), full `Google Sans Flex` font, R8 + resource shrinking, and `META-INF` excludes |
| Per-ABI Play delivery | `<= 8 MB` | Play Store splits native libraries per device ABI |
| Steady-state Java/Kotlin heap | `<= 64 MB` | Bounded caches (`128` formatter entries, `50`-row History page) |
| Leaked Activities or ViewModels | `0` | Lifecycle-scoped flows and `WeakReference` crash draft suppliers |

## Verification status

Verified in this environment:

- `107` automated JVM and Robolectric tests passed (`0` failed, `0` errors) via `./gradlew :app:testDebugUnitTest --console=plain`, including `BattleAndStressTest` and `SpeedAndCrashSafetyTest`.
- Clean debug compilation verified.
- Optional Lean 4 proofs live in `verification/lean/` and require local `elan`/`lake` (`lean` is not pre-installed in this container).

Requires a physical phone or local emulator:

```bash
android profiler
android analyze release/caisse-v3.3.0-release.apk
android analyze release/caisse-v3.3.0-release.aab
adb shell am start-activity -W -n com.cashcounter.ledger/.MainActivity
```

Read [Startup and performance architecture](architecture/startup-and-performance.md) for the sequence and GPU/CPU compute diagrams.
