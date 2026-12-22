---
title: Security policy
description: Report vulnerabilities privately, verify supported Caisse versions, and review data-privacy boundaries.
last_reviewed: 2026-12-21
owner: sir-siren
status: active
---

# Security policy

Caisse stores all cash slips, calculator history, and encryption keys locally on the device with zero ads, zero telemetry, and zero cloud accounts.

## Supported versions

Security fixes ship on the latest released SemVer line only.

| Version | Supported |
| --- | --- |
| `3.2.x` | Yes |
| `< 3.2.0` | No (upgrade via GitHub Releases) |

## Report a vulnerability

Do not open a public GitHub issue for suspected security flaws involving encryption keys, backup cryptography, SQLCipher, path traversal, or the in-app updater.

1. Open GitHub Security Advisories at `https://github.com/sir-siren/Cassie/security/advisories/new` to file a private report.
2. Include the Caisse version (`Settings > About`), Android API level, exact reproduction steps, and expected vs actual behavior.
3. Exclude real financial amounts, customer names, remarks, passphrases, and private keystore files from any report.

You should receive an initial acknowledgment within 7 days and a status update once the report is reproduced.

## Security invariants

Read [Security hardening summary](../docs/security-hardening.md) and [Security and backups architecture](../docs/architecture/security-and-backups.md) for active controls covering:

- `AndroidKeyStore` AES-256-GCM key wrapping and SQLCipher database encryption.
- `PBKDF2-HMAC-SHA512` (`120,000` iterations) and `AES-256-GCM` `.caisse` v3 backups.
- Sanitized crash diagnostics, `EmergencyDraftStore` isolation, and SHA-256-verified GitHub release updates.
