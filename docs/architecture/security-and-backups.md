---
title: Security, crash recovery, and backups architecture
description: Trace Caisse backup cryptography, zero-loss crash recovery with GitHub issue reporting, and fail-closed updates.
last_reviewed: 2026-12-21
owner: sir-siren
status: active
---

# Security, crash recovery, and backups architecture

Caisse keeps zero telemetry, zero ads, and zero cloud accounts. Security controls protect three boundaries: local crash recovery without losing active work, passphrase-encrypted `.caisse` v3 backups, and verified in-app updates from GitHub Releases.

## Failsafe crash shield and draft preservation

The flowchart below shows what happens if an unexpected fatal exception escapes recoverable error boundaries. Active Counter counts and Calculator expressions flush to app-private `no_backup` storage (capped at 32 KB) before exit, while the crash report strips all financial values, names, and remarks.

```mermaid
flowchart TD
  crash["Uncaught fatal exception"]
  loop_check{"Crash within<br/>10s loop window?"}
  os["Delegate to default OS handler"]
  flush["EmergencyDraftStore flush<br/>(no_backup JSON, max 32 KB)"]
  diag["Build sanitized diagnostic<br/>(Type, version, API, top 8 frames)"]
  recovery["CrashRecoveryActivity<br/>(no Room, no SQLCipher)"]
  relaunch["Relaunch Caisse<br/>(restore draft on IO)"]
  copy["Copy sanitized code"]
  gh["Report Issue on GitHub<br/>(validated URL, max 1,800 chars)"]

  crash --> loop_check
  loop_check -->|"Yes"| os
  loop_check -->|"No"| flush
  flush --> diag
  diag --> recovery
  recovery --> relaunch
  recovery --> copy
  recovery --> gh
```

`CashCounterViewModel` and `CalculatorViewModel` register `WeakReference`-backed suppliers so `EmergencyDraftStore` never leaks a destroyed ViewModel. On relaunch, recovery checks `caisse_emergency_draft.json` on `Dispatchers.IO`, restores any saved work once, and deletes the temporary file.

## Backup and restore pipeline

`.caisse` archives support two formats (`v2` plaintext with SHA-256 checksum and `v3` passphrase-encrypted). Legacy `v1` backups are retired and rejected (`MIN_SUPPORTED_SCHEMA_VERSION = 2`).

| Control | Schema v3 detail |
| --- | --- |
| Key derivation | `PBKDF2-HMAC-SHA512`, `120,000` iterations, 32-byte salt |
| Cipher and binding | `AES-256-GCM` (`AES/GCM/NoPadding`), 12-byte IV, header metadata bound via AAD |
| Memory cleanup | Derived keys, passphrases, and plaintext byte buffers wiped in `finally` via `SensitiveBuffer` |
| Restore safety | Preview summary confirmation followed by single atomic Room transaction rollback on failure |
| Export limits | Staged zero-permission SAF writes; `10 MB` max backup file; `10,000` records per table |

## Fail-closed GitHub release updater

The sequence diagram below shows the manual update flow triggered from **Settings > App Updates > Check for Updates**. Caisse never polls in the background and aborts immediately if any host redirect or SHA-256 digest fails verification.

```mermaid
sequenceDiagram
  autonumber
  participant User
  participant App as GitHubAppUpdateRepository
  participant GH as api.github.com / github.com
  participant Inst as Android Installer

  User->>App: Tap Check for Updates
  App->>GH: GET /repos/sir-siren/Cassie/releases/latest
  GH-->>App: Release JSON + asset URLs
  App->>App: Validate host allowlist and SemVer tag
  User->>App: Tap Download and Update
  App->>GH: Stream APK (120 MB cap, recheck redirects)
  App->>GH: Fetch SHA256SUMS.txt
  alt SHA-256 matches
    App->>Inst: Open cacheDir/updates/caisse-update.apk via FileProvider
  else Digest mismatch or error
    App->>App: Delete downloaded APK and show failsafe chip
  end
```

For full signing secret setup and release steps, read [GitHub releases guide](../github-releases.md). For vulnerability reporting, read [Security policy](../../.github/SECURITY.md).
