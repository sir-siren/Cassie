---
title: Contributing guide
description: Follow Caisse coding, comment, documentation, and local verification standards before opening a pull request.
last_reviewed: 2026-12-21
owner: sir-siren
status: active
---

# Contributing guide

Welcome to Caisse. GitHub Actions publishes signed releases only, so every pull request must pass local compilation, tests, and Android Lint before review.

## Local setup and checks

Follow the [Development guide](../docs/development.md) to install JDK 21, Android SDK `36.1`, and optional Lean 4 tooling on Windows, macOS, or Linux.

Run all three checks before opening a pull request:

```bash
./gradlew :app:testDebugUnitTest --console=plain
./gradlew :app:lintDebug --console=plain
./gradlew :app:assembleDebug --console=plain
```

If you modify mathematical invariants modeled under `verification/lean/`, run `cd verification/lean && lake build` locally.

## Code, comment, and docs standards

Three rules keep pull requests clean and easy to review:

1. **Architecture and safety:** Keep UI screens free of Room, SQLCipher, and DataStore imports. Route money math through `BigInteger` or `BigDecimal`, keep heavy I/O off the main thread, and never log financial values, URIs, file paths, or passphrases.
2. **Code comments:** Open edited or new Kotlin files with a file-level KDoc header (`@module`, distinct 3 to 6 word `@fileoverview`, `@version`, `@since`, `@license MIT`). Write inline comments to explain why, not what, with zero em dashes, zero en dashes, and zero emojis.
3. **Documentation and diagrams:** Place docs under `docs/` using lowercase kebab-case filenames, one H1 per file, sentence case headings, and zero em or en dashes. Pair every Mermaid diagram with a 1 to 3 sentence plain-English summary and quote special-character labels.

## Pull request checklist

- Keep each pull request focused on one feature, fix, or doc update.
- Add or update tests under `app/src/test/` for every behavior change, bug fix, or Room migration.
- Update `docs/changelog.md` and affected files in `docs/architecture/` whenever behavior or schemas change.
- Never commit `.jks`, `.p12`, `.keystore`, `local.properties`, or real user data.
- Never touch `app/src/main/res/font/google_sans_flex.ttf` or release signing configs unless explicitly planned.

## Reporting bugs or requesting features

Use the [bug report](ISSUE_TEMPLATE/bug_report.md) or [feature request](ISSUE_TEMPLATE/feature_request.md) templates. For security vulnerabilities, follow the private reporting steps in [SECURITY.md](SECURITY.md).
