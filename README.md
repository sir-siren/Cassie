# Caisse

Caisse (`v3.4.0`, `versionCode = 30400`) is an offline-first Android cash counter, till reconciler, and business calculator for Indian Rupee (`INR`), US Dollar (`USD`), British Pound (`GBP`), and Euro (`EUR`) notes and coins.
It keeps every cash slip, calculation, and drawer template encrypted on disk with Room and SQLCipher, with no ads, no accounts, and no telemetry.
Release builds target ARM (`arm64-v8a` and `armeabi-v7a`) on Android API 24 to 36 using Kotlin 2.4, Jetpack Compose, and Material 3.

## What Caisse does

- **Counts cash across four currencies.** Supports `INR`, `USD`, `GBP`, and `EUR` banknotes and coins (discontinued `€500` excluded) with `BigInteger` totals, `±1`/`+10`/`+50`/`+100` step presets, 20-step undo/redo, and amount-in-words output in five formats (`Indian English`, `International English`, `Hindi`, `Malayalam`, `Tamil`).
- **Reconciles tills and computes GST.** Compares counted cash against an expected target for Exact Match, Excess, or Shortage status, runs `BigDecimal` percentage and GST math (`5%`, `12%`, `18%`, `28%`), and sends calculator totals straight to the Counter target.
- **Protects records and recovers from crashes.** Encrypts the Room v5 database via SQLCipher with StrongBox-preferred Android Keystore keys, exports passphrase-protected `.caisse` v3 backups (`v2` compatible), saves emergency drafts before process exit, and launches a crash report screen with a prefilled GitHub issue button.

## Run locally

Install JDK 21 and the Android SDK (`API 36` platform and build tools), then clone and build:

```bash
git clone https://github.com/sir-siren/Cassie.git
cd Cassie
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug --console=plain
```

Expected result: unit and Robolectric tests report `114` passing tests (`0` failed), Android Lint exits `0`, and Gradle writes `app/build/outputs/apk/debug/app-debug.apk`.

To install a debug build on a connected Android phone or run the optional Lean 4 proofs (`verification/lean/`):

```bash
./gradlew :app:installDebug --console=plain
```

```bash
cd verification/lean && lake build
```

For full Windows, macOS, and Linux setup plus signed ARM release builds, read [docs/development.md](docs/development.md).

## Key specifications

| Area | Value | Source |
| :--- | :--- | :--- |
| Version and SDK | `3.4.0` (`30400`), API `24` to `36` | `app/build.gradle.kts` |
| Release ABIs | `arm64-v8a`, `armeabi-v7a` | `app/build.gradle.kts` |
| Local database | Room `version = 5` + SQLCipher | `app/src/main/java/com/cashcounter/ledger/core/database/AppDatabase.kt` |
| Backup format | `.caisse` schema `v3` (`v2` compatible), AES-256-GCM | `app/src/main/java/com/cashcounter/ledger/domain/settings/backup/BackupCodec.kt` |
| Formatter cache | Bounded `128`-entry LRU | `app/src/main/java/com/cashcounter/ledger/core/common/CurrencyFormatter.kt` |
| History paging | `50` slips per page | `app/src/main/java/com/cashcounter/ledger/feature/history/HistoryViewModel.kt` |
| Automated updater | GitHub HTTPS allowlist + `SHA-256` check | `app/src/main/java/com/cashcounter/ledger/data/update/GitHubAppUpdateRepository.kt` |

## Documentation

| Guide | Purpose |
| :--- | :--- |
| [Documentation index](docs/index.md) | Browse every guide and reference in `docs/`. |
| [Development guide](docs/development.md) | Install tools on Windows, macOS, and Linux, run debug builds, and sign releases. |
| [Architecture overview](docs/architecture/index.md) | Inspect layer boundaries, database schema, cold start, crash recovery, and test layers. |
| [Performance budgets](docs/performance-budgets.md) | Review cold-start targets, Battery Saver rules, and frame-time budgets. |
| [Security hardening](docs/security-hardening.md) | Check encryption, backup validation, key handling, and updater verification. |
| [GitHub releases](docs/github-releases.md) | Configure secrets, bump versions, and publish ARM release tags. |
| [Changelog](docs/changelog.md) | Track added, changed, and fixed entries per release. |
| [Font licenses](docs/font-licenses.md) | Verify license terms for bundled `Google Sans Flex`. |
| [Contributing](.github/CONTRIBUTING.md) | Follow pull request, comment, documentation, and local test rules. |
| [Security policy](.github/SECURITY.md) | Report vulnerabilities privately and review supported versions. |
| [Formal proofs](verification/lean/README.md) | Build optional Lean 4 (`v4.15.0`) proofs for financial and backup invariants. |

## License

MIT licensed. Read [LICENSE](LICENSE) for full terms.
