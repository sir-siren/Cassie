---
title: Security hardening summary
description: Review Caisse v3.4.0 logging sanitization, storage encryption, backup cryptography, crash recovery, and updater verification.
last_reviewed: 2026-12-21
owner: sir-siren
status: active
---

# Security hardening summary

Caisse `v3.4.0` keeps all financial slips, calculation history, settings, and encrypted keys on the user's device with zero cloud sync, telemetry, or ad SDKs. This summary records the active security controls and how automated tests verify them.

## Active security controls

- **Sanitized diagnostics and logging:** Raw exception logging across platform I/O, backup, and Settings screens routes through `SafePlatformActions.logSafeWarning` and `SafePlatformActions.logSafeError`. Logs keep only the operation summary and exception class name, stripping `content://` URIs, local file paths, financial amounts, and passphrases.
- **On-device storage and memory hygiene:** Room runs inside SQLCipher backed by a random 256-bit key wrapped by an `AndroidKeyStore` AES-256-GCM master key (StrongBox preferred, TEE fallback). Passphrases and staging buffers wipe in `finally` blocks via `SensitiveBuffer.wipe`. Optional Privacy Screen (`FLAG_SECURE`), Biometric/PIN App Lock, and masked home widget totals protect balances at rest and on screen.
- **Authenticated encrypted backups and atomic restores:** Schema `v3` `.caisse` files derive keys with `PBKDF2-HMAC-SHA512` (`120,000` iterations) and encrypt payloads with `AES-256-GCM` bound to header metadata via AAD. Restores show a preview summary before committing Room writes inside one atomic transaction.
- **Scoped file sharing and staged exports:** Exports stage into temporary app cache files, truncate-write to user-selected SAF destinations, clean staging caches in `finally`, reject path traversal and dotfile names, and share strictly via read-only `FileProvider` URIs.
- **Fail-closed self-updater:** Update checks allow only official GitHub HTTPS hosts, revalidate every redirect hop, enforce a `120 MB` cap, verify SHA-256 digests against `SHA256SUMS.txt` before installation, and confine APK installs to `cacheDir/updates/`.
- **Crash recovery with emergency draft saving:** `CaisseCrashShield` flushes active Counter and Calculator drafts atomically into app-private `no_backup` storage (32 KB cap) before process exit, restores them on `Dispatchers.IO` after relaunch, and generates sanitized **Report Issue on GitHub** URLs (max 1,800 chars, zero user financial data).

## Automated verification summary

All 107 JVM and Robolectric tests run locally via `./gradlew :app:testDebugUnitTest --console=plain`:

| Control area | Verified test cases |
| --- | --- |
| Log and crash sanitization | `safePlatformLogFormatterStripsUrisPathsAndSensitiveMessages`, `crashShieldSanitizesExceptionMessageAndDetectsCrashLoop`, `crashShield_gitHubIssueUrlIsValidatedCappedAndSanitized` |
| Backup confidentiality and tamper rejection | `encryptedV3BackupRoundTripWrongPassphraseAndTamperRejection`, `backupCodec_tamperTruncationAndSchemaV1Rejected` |
| File confinement and cache cleanup | `safePlatformActionsSanitizesTempPrefixFilenamesAndWipesExportCaches`, `apkInstallerRejectsTraversalDirectoriesAndEmptyFiles` |
| Emergency draft recovery and formatter safety | `emergencyDraftStore_roundTripExpiryMalformedAndOversizeSafety`, `allFourCurrencies_shareCachedDefaultRowLists`, `currencyFormatter_zeroSubstringGroupingExactAcrossLengths` |
| UI, multi-currency, and stress suites | `CaisseUiAndE2eTest`, `MultiCurrencyUiTest`, `BattleAndStressTest` (10,000-cycle fuzzing, 5,000-slip analytics, 8-thread LRU contention) |

For the full architectural diagrams, read [Security and backups architecture](architecture/security-and-backups.md). To report a vulnerability, read [Security policy](../.github/SECURITY.md).
