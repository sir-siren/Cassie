---
title: Lean 4 Formal Verification
description: Type-check standalone Lean 4 proofs for Caisse minor-unit totals, variance math, undo/redo stacks, backup gates, and GST conservation.
last_reviewed: 2026-12-21
owner: sir-siren
status: active
---

# Caisse Lean 4 formal verification

This directory holds standalone Lean 4 (`v4.15.0`) machine-checkable proofs for five Caisse invariants in `CaisseProofs.lean`.
All theorems compile with zero `sorry` placeholders when run with a local Lean toolchain.

| Invariant | Theorems in `CaisseProofs.lean` |
| :--- | :--- |
| Exact integer minor-unit totals | `sumMinor_append`, `sumPieces_append`, `sumMinor_swap`, `sumMinor_zero_qty` |
| Till reconciliation variance | `exactMatch_iff_eq`, `variance_antisymm`, `excess_iff_gt`, `shortage_iff_lt` |
| Undo and redo stack integrity | `undo_after_edit_restores`, `redo_after_undo_restores` |
| Backup schema `v1` retirement gate | `schema_v1_rejected`, `schema_v2_supported`, `schema_v3_supported`, `below_min_always_rejected` |
| Exact GST conservation | `gst_conservation` |

## Run locally

Install `elan` (the Lean toolchain manager), then run `lake build` inside this directory:

```bash
cd verification/lean
lake build
```

For how these proofs fit alongside the `107` JVM and Robolectric tests, read [testing and verification](../../docs/architecture/testing-and-verification.md).
