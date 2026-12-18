# Cassie architecture

Status: updated 2026-12-18 for **Caisse v3.1.1** (`versionCode = 30101`). Single `:app` Gradle module
(package `com.cashcounter.ledger`), Kotlin + Jetpack Compose + Room/SQLCipher + DataStore.
No wholesale package moves are planned in-session; moves happen one package per PR on a
clean branch when the trigger in §4 fires (rules.md §2/§5).

## 1. Current ownership (actual, not target)

| Area | Location | Notes |
|---|---|---|
| Entry points | `MainActivity.kt`, `CaisseApplication.kt`, `CaisseApp.kt` (root) | `CaisseApp.kt` is the app shell/composition, target `app/` package deferred |
| DI | `di/AppContainer.kt` | Manual lazy container; only `MainActivity`/`CaisseApplication` touch it. No service-locator use in features |
| Domain | `domain/{calculator,counter,history,settings,update}` | Pure engines + repository interfaces. Money is `BigInteger`/`BigDecimal`; no `Float`/`Double` money math except display-only callers being migrated to permille |
| Domain models | `core/model/DomainModels.kt` | All business models live here (34 `core.model` imports from `domain/`). Target `domain/model` deferred — see §4 |
| Data | `data/{calculator,counter,settings,update}` | Repository implementations map entities → domain models. Feature code has **zero** DAO/Room/DataStore imports (grep-verified) |
| Persistence (legacy home) | `core/database/*` (Room/SQLCipher, v4, migrations 2→3, 3→4), `core/datastore/*` (DataStore + startup snapshot) | Target `data/local/room` + `data/local/preferences` deferred — §4. Pure count codecs live in `domain/counter/math/CountCodec.kt`; `EntityMappers` delegates to them |
| Design system | `core/designsystem/*` (flat) | Tokens + expressive components; by design no empty `components/*` subfolders until a second feature needs the same component |
| Features | `feature/{counter,calculator,history,settings,onboarding}` | Route (collects state) / Screen (stateless) / ViewModel / UiState split already in place |
| Navigation | `navigation/*` | Routes only, no business logic |
| Platform/security | `core/{security,ui,export,update,safety}` | Target `core/platform/*` deferred — naming only |

Dependency direction is already correct where it matters:
`feature → domain contracts ← data`, wired only in `di/AppContainer.kt` + root shell.

## 2. Safety-critical surfaces

- **Database:** Room v4 under SQLCipher. Migrations 2→3 and 3→4 are non-destructive.
  `fallbackToDestructiveMigration(dropAllTables = true)` in `AppDatabase` is a known
  gap (prompt.md §11): removing it requires confirming whether DB v1 ever shipped and
  adding `MIGRATION_1_2` + migration tests first. Do not remove blindly.
- **Backup:** `.caisse` v3 = AES-256-GCM + PBKDF2-HMAC-SHA512, v2/v1 readable.
  v2 plaintext integrity is an unkeyed SHA-256 checksum (anyone can recompute it) —
  treat v2 imports as unauthenticated input. Restore commits Room writes in one
  transaction; settings/draft writes after commit are compensated by ordering +
  honest failure reporting in `SettingsViewModel`.
- **Updater:** GitHub Releases only, exact host allowlist, redirects revalidated,
  SHA-256 against the release `SHA256SUMS.txt` is **mandatory (fail-closed)** and
  installation requires an explicit tap — no auto-launch.
- **Signing:** release keystore/credentials come from CI secrets or local env only.
  Generic secret patterns (`*.jks`, `*.keystore`, `*.p12`, `*.pem`, `*.env`) are
  gitignored. Debug builds use AGP's automatic debug keystore.

## 3. Debt register (ranked, evidence in audit)

1. **History Ledger vs Analytics separation (v3.0.3–v3.0.4):** Ledger tracks Today's
   summary via a dedicated `SummaryWindow.TODAY` flow and hides date-range selectors
   and flow bar charts; Analytics owns the `Today / 7 Days / 30 Days / Month / All Time`
   selectors and single-pass `HistoryAnalyticsEngine.analyzeForRange` real-data bar charts
   (`TrendBarChartCard`) across every window. Remaining
   follow-up: migrate `All-Time` Analytics aggregation to SQL `SUM`/`GROUP BY`
   (`observeFlowTotalsSince`) so large histories avoid full-table materialization.
2. History paging grows `LIMIT 50→100→…` re-querying the prefix (O(N²)); a keyset
   query (`getPageBefore`) exists unused. Fix: keyset accumulation + SQL search.
3. Whole-DB in-memory payloads for backup/CSV/PDF export (3–4× DB size peak on
   restore). Streaming writers are the follow-up.
4. `SettingsViewModel` orchestrates backup/restore/export/update (723 lines).
   Extract use-cases behind the existing `BackupRestoreExecutor` pattern; VM keeps state.
5. Route-level PDF/file work in Counter/History/Calculator/Settings routes
   (SAF `Uri` handling stays in routes; rendering belongs behind `domain/export`-style
   contracts implemented in data/platform).
6. Destructive-migration fallback (§2) and missing migration tests (`exportSchema=false`).
7. Hand-written wildcard baseline profile; no Macrobenchmark module yet. Regenerate
   from measured journeys on a real device before claiming startup wins
   (`docs/performance-budgets.md` budgets are targets, not measurements).
8. ~~Log calls pass raw throwables~~ **Resolved (v3.1.1):** All 18 Logcat calls in `SafePlatformActions`, `SettingsRoute`, and `SettingsViewModel` now route through `SafePlatformActions.logSafeWarning` / `logSafeError` (`formatSanitizedLogMessage`), logging only the exception simple class name — mirroring `CaisseCrashShield` sanitization.
9. Dead/unused code: unused DAO queries (`search`, `observeByFlowType`), unused
   `foojay-resolver` settings plugin, dead google-services plugin configuration.

## 4. Deferred package moves (with triggers)

| Move | Deferred because | Trigger |
|---|---|---|
| `core/database → data/local/room`, `core/datastore → data/local/preferences` | 22 files + 5 tests reference them; pure rename churn, zero behavior gain on a dirty tree | Clean branch, one package per PR, `git mv`, full suite green |
| `core/model → domain/model` | 34+ imports across all layers | Same mechanical PR, after the two moves above |
| `core/{export,security,update} → core/platform/*`, `CaisseApp → app/` | Naming only | Batch with the move above, or when editing those files anyway |
| Split god files (`CalculatorScreen`, `SettingsSections`, `HistoryScreen`, …) | Split by responsibility/test boundary, never by line count (rules.md §5) | Per-file extraction PRs guarded by existing UI tests; `CaisseIcons.kt` (data-only) never split for size |

## 5. Verification

```bash
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
./gradlew :app:connectedDebugAndroidTest   # only with a device/emulator attached
```

Baseline at audit time: unit tests + lint pass; `assembleDebug` previously failed on
fresh clones because of a forced repo-root `debug.keystore` (removed — AGP default).
