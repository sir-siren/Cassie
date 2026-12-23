---
title: Data and storage architecture
description: Inspect Caisse Room schema v5, SQLCipher encryption, DataStore preferences, and startup snapshot caching.
last_reviewed: 2026-12-23
owner: sir-siren
status: active
---

# Data and storage architecture

Caisse keeps all user records on the device with zero cloud database or account system. Financial records live inside a SQLCipher-encrypted Room database (schema v5), while settings live in DataStore mirrored by a small non-sensitive startup snapshot.

## Room schema v5 entities

The entity diagram below lists all three tables inside `cash_counter_vault.db`. Each table stands alone with no foreign keys; `drawer_templates` remains in schema v5 so `.caisse` v3 backups and older databases migrate cleanly.

```mermaid
erDiagram
  CASH_COUNTS {
    long id PK
    string currencyCode
    string countsSerialized
    long cashTotal
    long grandTotal
    int totalPieces
    string flowType
    string shiftTag
    string partyName
    string remark
    long timestamp
    string upiAmount
    string cardAmount
    string bankAmount
    string drawerName
    string expectedAmount
  }
  CALCULATIONS {
    long id PK
    string expression
    string result
    long timestamp
  }
  DRAWER_TEMPLATES {
    long id PK
    string name
    string drawerName
    string countsSerialized
    string totalAmount
    long updatedAtMillis
  }
```

## Indexes and migrations

Room maintains targeted indexes for fast history browsing and non-destructive upgrades:

| Table | Indexes | Migration notes |
| --- | --- | --- |
| `cash_counts` | `timestamp`, `flowType` | `MIGRATION_2_3` adds `shiftTag`; `MIGRATION_3_4` adds `upiAmount`, `cardAmount`, `bankAmount`, and `drawerName`; `MIGRATION_4_5` adds `expectedAmount` |
| `calculations` | `timestamp` | Stores Calculator history entries ordered by newest first |
| `drawer_templates` | `updatedAtMillis` | Created in `MIGRATION_3_4` for backup and schema v5 compatibility |

## Encryption and preference layering

The flowchart below shows how `AppContainer` protects database keys and keeps cold startup free of blocking SQLCipher initialization.

```mermaid
flowchart TD
  app["AppContainer"]
  snapshot["StartupSnapshotCache<br/>(SharedPreferences, under 150 bytes)"]
  ds["PreferencesStore<br/>(DataStore)"]
  vault["CryptoVault<br/>(AndroidKeyStore AES-256-GCM)"]
  cipher["SQLCipher Helper<br/>(WAL mode)"]
  db[("cash_counter_vault.db")]

  app --> snapshot
  app --> ds
  ds -.->|"Mirrors launch flags"| snapshot
  app -.->|"Deferred until after Frame 1"| vault
  vault -->|"Unwrapped 256-bit key"| cipher
  cipher --> db
```

`CryptoVault` prefers hardware StrongBox and falls back to TEE when unavailable. `AppDatabase.buildEncryptedDatabase` passes `clearPassphrase = true` so SQLCipher zeros the key buffer immediately after opening the file, and `onMemoryTrim` shrinks SQLite page cache on a background IO scope.

## Known storage trade-offs

Two deliberate follow-ups remain open in `core/database/`:

- `fallbackToDestructiveMigration(dropAllTables = true)` stays until a confirmed v1-to-v2 migration history is verified.
- History paging currently grows `LIMIT 50`, `100`, `150` instead of calling the existing keyset query `getPageBefore`.

Read [Security and backups](security-and-backups.md) for how `.caisse` v3 archives export and restore these tables atomically.
