---
title: Caisse documentation index
description: Navigate setup, architecture, release, security, and performance docs for Caisse v3.3.0.
last_reviewed: 2026-12-21
owner: sir-siren
status: active
---

# Caisse documentation

Use this index to find setup guides, architecture diagrams, release instructions, and security references for Caisse `v3.3.0` (`versionCode = 30300`).

## Guides and references

| Document | Purpose |
| --- | --- |
| [Development guide](development.md) | Install packages on Windows, macOS, and Linux, run on phones, and execute tests and builds |
| [GitHub releases guide](github-releases.md) | Configure signing secrets, publish tagged ARM-only releases, and use the in-app updater |
| [Performance budgets](performance-budgets.md) | Check startup targets, 60/90/120 Hz frame limits, binary size caps, and profiling commands |
| [Security hardening](security-hardening.md) | Review logging sanitization, Keystore storage, `.caisse` v3 backups, and crash recovery |
| [Changelog](changelog.md) | Inspect notable changes across Caisse releases from `v3.0.0` through `v3.3.0` |
| [Font licenses](font-licenses.md) | Verify license terms for the bundled `Google Sans Flex` typeface |

## Architecture diagrams

The `docs/architecture/` directory splits system design into focused files with Mermaid diagrams:

- [Architecture overview](architecture/index.md): Layer boundaries, dependency direction, and module ownership.
- [Data and storage](architecture/data-and-storage.md): Room v4 schema, migrations, SQLCipher, and startup snapshot caching.
- [Startup and performance](architecture/startup-and-performance.md): Cold-start sequence, GPU UI vs CPU math split, and Battery Saver rules.
- [Security and backups](architecture/security-and-backups.md): Crash shield, emergency draft recovery, `.caisse` v3 archives, and updater flow.
- [Features and navigation](architecture/features-and-navigation.md): App shell, lazy tab lifecycle, features, and home widget behavior.
- [Testing and verification](architecture/testing-and-verification.md): JVM tests, Robolectric E2E, stress suites, and optional Lean 4 proofs.

## Repository policies

- [Contributing guide](../.github/CONTRIBUTING.md)
- [Security policy](../.github/SECURITY.md)
- [Code owners](../.github/CODEOWNERS)
