---
title: Caisse architecture overview
description: Explore Caisse layer boundaries, dependency direction, and links to focused architecture guides.
last_reviewed: 2026-12-21
owner: sir-siren
status: active
---

# Caisse architecture overview

Caisse `v3.4.0` (`versionCode = 30400`) ships as a single `:app` Gradle module under package `com.cashcounter.ledger`. It uses Kotlin, Jetpack Compose, Material 3, Room with SQLCipher, and DataStore preferences.

## Layer boundaries and dependency direction

The diagram below shows how Caisse separates UI features, pure domain logic, data adapters, and Android platform code. Arrows point toward contracts, so feature screens never import Room, SQLCipher, or DataStore directly.

```mermaid
flowchart LR
  subgraph ui["Presentation layer"]
    shell["MainActivity and CaisseApp"]
    features["Feature Routes and ViewModels"]
    ds["Design System and CaisseIcons"]
  end

  subgraph domain["Domain layer"]
    models["Core Domain Models"]
    engines["Math, Diff, and Backup Engines"]
    contracts["Repository Interfaces"]
  end

  subgraph data["Data and platform layer"]
    repos["Room and DataStore Repositories"]
    vault["SQLCipher DB and CryptoVault"]
    updater["GitHub Release Updater"]
    safety["Crash Shield and Emergency Drafts"]
  end

  shell --> features
  features --> ds
  features --> contracts
  features --> engines
  repos --> contracts
  repos --> vault
  shell --> safety
  features --> updater
  engines --> models
  contracts --> models
```

## Module ownership table

Every package has one primary job. Only `di/AppContainer.kt`, `MainActivity.kt`, and `CaisseApplication.kt` wire concrete implementations together.

| Layer | Path | Primary responsibility |
| --- | --- | --- |
| Entry points | `MainActivity.kt`, `CaisseApplication.kt`, `CaisseApp.kt` | Cold launch, window flags, tab shell, and lifecycle hooks |
| Dependency container | `di/AppContainer.kt` | Lazy process-scoped wiring for repositories, crypto, and DB |
| Domain | `domain/{calculator,counter,history,settings,update}` | Pure business math, codecs, analytics, and repository interfaces |
| Domain models | `core/model/DomainModels.kt` | Currencies (`INR`, `USD`, `GBP`, `EUR`), records, and settings types |
| Data | `data/{calculator,counter,settings,update}` | Room, DataStore, and HTTPS updater repository implementations |
| Persistence | `core/database/*`, `core/datastore/*` | Room schema v5, migrations, DataStore, and `StartupSnapshotCache` |
| Design system | `core/designsystem/*` | Warm cream light / OLED dark palettes, typography, motion, and `CaisseIcons` |
| Features | `feature/{counter,calculator,history,settings,onboarding}` | Stateless screens, route bindings, ViewModels, and UI state |
| Safety and export | `core/{safety,security,export,ui}` | Crash shield, emergency draft store, Keystore vault, PDF/CSV exporters |
| Home widget | `widget/*` | Jetpack Glance Quick Register widget and privacy redaction |

## Architecture guides

Read the focused guides below for each subsystem:

- [Data and storage](data-and-storage.md): Room v5 schema, SQLCipher encryption, DataStore, and startup snapshot caching.
- [Startup and performance](startup-and-performance.md): Cold launch sequence, GPU UI vs CPU math split, profiles, and Battery Saver rules.
- [Security and backups](security-and-backups.md): `.caisse` v3 backups, crash shield with GitHub issue reporting, and fail-closed updates.
- [Features and navigation](features-and-navigation.md): Tab shell, lazy mounting, Counter, Calculator, History, Settings, Onboarding, and widget.
- [Testing and verification](testing-and-verification.md): JVM tests, Robolectric E2E, stress suites, and optional Lean 4 proofs.

## Current technical constraints

Release builds ship ARM ABIs only (`arm64-v8a` and `armeabi-v7a`) while keeping SQLCipher and the full `Google Sans Flex` variable font intact. The retired `com.google.gms.google-services` plugin, `material-icons-core` dependency, and unused UI sheets (`CounterFloatTemplatesSheet`, `HistoryFlowChart`) were removed in `v3.2.1`.

For local setup and device testing commands, read [Development guide](../development.md).
