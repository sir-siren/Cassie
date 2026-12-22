---
title: Startup and performance architecture
description: Understand Caisse cold-start sequencing, GPU UI vs CPU math execution, profiles, and Battery Saver rules.
last_reviewed: 2026-12-21
owner: sir-siren
status: active
---

# Startup and performance architecture

Caisse prioritizes fast cold launch to Frame 1, zero main-thread blocking, and low battery draw across API 24 to 36 devices. Budget targets and real-device profiling commands live in [Performance budgets](../performance-budgets.md).

## Cold-start sequence to Frame 1

The sequence diagram below traces launch from process start through Frame 1 and staggered background warm-up. Font pre-loading and preference pre-warming run concurrently on IO threads while the main thread draws Counter using only its cached startup snapshot.

```mermaid
sequenceDiagram
  autonumber
  participant OS as Android OS
  participant App as CaisseApplication
  participant IO as IO Pool
  participant Act as MainActivity
  participant UI as Counter Frame 1

  OS->>App: onCreate()
  App->>App: Install CaisseCrashShield
  par Concurrent pre-warm
    App-)IO: Load Google Sans Flex font
    App-)IO: Pre-warm StartupSnapshotCache and DataStore
  end
  OS->>Act: onCreate()
  Act->>Act: Read cached snapshot and low-power state once
  Act->>UI: Compose Counter only (lazy factories and list state)
  UI-->>OS: ReportDrawnWhen(loadedSettings != null)
  Note over Act,IO: After Frame 1 + 180 ms idle delay (skipped in Battery Saver)
  Act-)IO: Open SQLCipher database warm-up
```

## GPU UI and CPU exact-math split

The diagram below shows why rendering work stays on the GPU while money math stays on the CPU. GPUs accelerate parallel approximate `float` pixels, whereas `BigInteger` and `BigDecimal` cash math requires exact integer arithmetic that finishes in microseconds on the CPU.

```mermaid
flowchart LR
  subgraph gpu["GPU RenderThread (60 / 90 / 120 Hz)"]
    layers["graphicsLayer transforms and fades"]
    canvas["Canvas toggles and trend charts"]
    blur["API 31+ RenderEffect backdrop blur"]
    odometer["Rolling odometer translations"]
  end

  subgraph cpu["CPU Workers (Dispatchers.Default / IO)"]
    math["BigInteger and BigDecimal math"]
    fmt["CurrencyFormatter (single-lock LRU, 128 max)"]
    analytics["Single-pass O(N) analytics"]
    io["Room, SQLCipher, PDF, CSV, and backups"]
  end

  gpu -.->|"Immutable UI state snapshots"| cpu
  cpu -->|"Formatted strings and totals"| gpu
```

## Hot-path optimizations

Three targeted mechanisms cut garbage collection and wasted frames without altering visuals:

1. **Pre-cached currency defaults:** `CashCounterUiState` caches zero-count note and coin row lists for all four currencies (`INR`, `USD`, `GBP`, `EUR`), and `CashCounterViewModel` reuses unchanged `DenominationRowState` instances by reference.
2. **Zero-substring formatting:** `CurrencyFormatter.formatDigits` checks a single-lock 128-entry LRU cache and formats Indian and international commas without allocating intermediate substrings.
3. **Tight profiles and R8 rules:** `baseline-prof.txt` covers real hot launch and tab journeys (not 16 package-wide wildcards), `startup-prof.txt` packs the Frame-1 Counter graph into primary `classes.dex`, and `proguard-rules.pro` strips `Log.v/d/i` plus Compose `sourceInformation` markers while keeping SQLCipher, Room, and Glance rules intact.

## Battery Saver and reduced motion behavior

`MainActivity` combines `PowerManager.isPowerSaveMode` with `Settings.Global.ANIMATOR_DURATION_SCALE == 0f` before Frame 1. When low-power mode is active:

- `ExpressiveMotionScheme` returns `snap()` specs to avoid extra GPU frames.
- `CaisseApp` skips post-Frame-1 idle tab pre-warming, skips background SQLCipher warm-up, and disables `RenderEffect` blur animations.
- `CounterRoute` suspends `FLAG_KEEP_SCREEN_ON` automatically until normal power mode returns.

Read [Features and navigation](features-and-navigation.md) for how tabs stay warm without re-measuring hidden lists.
