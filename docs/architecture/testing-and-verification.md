---
title: Testing and verification architecture
description: See how Caisse combines JVM unit tests, Robolectric E2E suites, stress fuzzing, and optional Lean 4 proofs.
last_reviewed: 2026-12-21
owner: sir-siren
status: active
---

# Testing and verification architecture

GitHub Actions handles signed release builds and publishing only (`.github/workflows/release.yml`). All automated testing, static analysis, and formal proof checks run locally before pushing a release tag.

## Verification layers

The flowchart below shows the three verification layers covering math accuracy, real Android behavior, and optional mathematical proofs.

```mermaid
flowchart TD
  code["Kotlin source and Compose UI"]

  subgraph jvm["Layer 1: Local JVM and Robolectric (107 tests)"]
    unit["Domain math, codecs, and diff tests"]
    sec["Backup v3/v2, crash shield, and migration tests"]
    e2e["Compose UI E2E and multi-currency tests"]
    stress["BattleAndStressTest and SpeedAndCrashSafetyTest"]
  end

  subgraph static["Layer 2: Local static checks"]
    lint["Android Lint (0 errors target)"]
    prof["Baseline Profile and R8 release build"]
  end

  subgraph formal["Layer 3: Optional formal model"]
    lean["verification/lean (Lean 4 proofs)"]
  end

  code --> unit
  code --> sec
  code --> e2e
  code --> stress
  code --> lint
  code --> prof
  code -.->|"Models invariants separately"| lean
```

## Key automated test suites

All unit and UI suites run via `./gradlew :app:testDebugUnitTest --console=plain` with offline Robolectric SDK 36 support (no emulator required):

| Suite | What it proves |
| --- | --- |
| Domain and migration tests | Exact minor-unit counting, Indian and short-scale words, GST/margin math, Room `MIGRATION_2_3`, `MIGRATION_3_4`, `MIGRATION_4_5`, and `DenominationRowState` reuse |
| `ExpectedCashVarianceTest` | Expected cash target persistence, backup round-trip, receipt, CSV, PDF fallback, and PNG reconciliation rendering |
| Security and backup tests | `.caisse` v3 encryption round-trip, wrong passphrase/tamper rejection, atomic Room restore, sanitized platform logging, and path-traversal rejection |
| UI and E2E tests | Onboarding jargon check, multi-currency counting, Expected Cash minimize/expand, Calculator quick bar, Ledger/Analytics split, and Settings exports |
| `BattleAndStressTest` | 10,000-cycle `CountCodec` fuzzing, 100-digit `BigInteger` words in 5 languages, adversarial expressions/backups, 5,000-slip analytics, and 8-thread LRU contention |
| `SpeedAndCrashSafetyTest` | Cached 4-currency default row identity, zero-substring formatter parity, `EmergencyDraftStore` expiry/malformed/size checks, and GitHub issue URL sanitization |

## Optional Lean 4 proof project

`verification/lean/` holds a standalone Lean 4 project (`leanprover/lean4:v4.15.0`) proving minor-unit sums, variance sign and antisymmetry, undo/redo invariants, backup schema-v1 rejection, and GST conservation. It does not touch the APK and is strictly optional for builds; install `elan` locally and run `cd verification/lean && lake build` to type-check the proofs.

For exact commands and device debugging workflows, read [Development guide](../development.md).
