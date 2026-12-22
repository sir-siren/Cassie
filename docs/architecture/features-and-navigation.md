---
title: Features and navigation architecture
description: Review Caisse screen hierarchy, warm-mounted tab switching, adaptive layouts, and home widget behavior.
last_reviewed: 2026-12-21
owner: sir-siren
status: active
---

# Features and navigation architecture

Caisse uses one Activity (`MainActivity`) and a lazy, warm-mounted tab shell (`CaisseApp.kt`). Adaptive layouts switch between a bottom `NavigationBar` on phones and a `NavigationRail` on expanded screens such as foldables and tablets.

## Root routing and tab lifecycle

The flowchart below shows how `MainActivity` gates access through startup state, App Lock, and Onboarding before mounting the four primary destinations.

```mermaid
flowchart TD
  start["MainActivity launch"]
  lock{"App Lock<br/>enabled?"}
  auth["AppLockOverlay<br/>(Biometric / PIN)"]
  onb{"Onboarding<br/>completed?"}
  onb_ui["OnboardingScreen<br/>(3 pages)"]
  shell["CashLedgerAppShell"]
  counter["Counter<br/>(mounted on Frame 1)"]
  calc["Calculator<br/>(lazy on visit or idle)"]
  hist["History<br/>(Ledger and Analytics)"]
  settings["Settings<br/>(exports, backups, updates)"]

  start --> lock
  lock -->|"Locked"| auth
  auth -->|"Unlocked"| onb
  lock -->|"Off or unlocked"| onb
  onb -->|"No"| onb_ui
  onb_ui -->|"Complete"| shell
  onb -->|"Yes"| shell
  shell --> counter
  shell -.-> calc
  shell -.-> hist
  shell -.-> settings
```

Each visited tab stays mounted in memory inside a custom `layout {}` block that skips placement when hidden (`0` GPU draw cost, `0` touch hit-testing) while preserving scroll state. Inactive tabs receive `ViewModelProvider.Factory` and `LazyListState` instances only when mounted.

## Feature ownership summary

Each feature follows a strict `Route` (collects state), `Screen` (stateless UI), `ViewModel`, and immutable `UiState` split:

| Feature | Core capabilities | Key cross-tab actions |
| --- | --- | --- |
| Counter | `INR`, `USD`, `GBP`, `EUR` notes and coins, minor-unit math, rolling odometer, minimizable Expected Cash target, 20-step Undo/Redo, Note Splitter, share drawer (Image, PDF, CSV) | Receives targets from Calculator and editable slips from History |
| Calculator | `BigDecimal` recursive-descent engine, smart percentages (`1000+18%`), configurable GST (`5/12/18/28`), Reverse GST, Margin/Markup, persistent history, A4 PDF export | Sends calculated target or note split to Counter |
| History | **Ledger** (Today summary, search, filters, Slip Compare) and **Analytics** (`Today`, `7 Days`, `30 Days`, `Month`, `All Time` charts, channel mix, Top 5 denominations, Period Audit PDF) | Reloads any saved slip into Counter for editing |
| Settings | Currency, words language (5 formats), Light/OLED Dark theme, Compact/Comfortable density, haptics, Keep Screen Awake, Privacy Screen, App Lock, `.caisse` v3 backups, GitHub updates | Triggers full Clear Data (keeps exported backup files) |
| Onboarding | 3-page setup: multi-currency mini register preview, privacy trust stack, live-updating theme/currency/words selector | Writes initial preferences and completes onboarding |

## Quick Register home widget

The Jetpack Glance widget (`widget/CaisseQuickRegisterWidget.kt`) displays the latest register total, piece count, slip count, and shortcuts to Counter, Calculator, and History. Whenever **App Lock** or **Privacy Screen** is enabled, the widget masks amounts and party names automatically.

Incoming shortcut intents are strictly allowlisted in `MainActivity.parseAllowedLaunchTab` against `AppDestination.entries`. Unrecognized actions or extras are ignored.
