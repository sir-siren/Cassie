# Caisse Performance Budgets

This document defines the target hardware tiers, measurable performance budgets, engineering guardrails, and verification workflow for **Caisse** (`v3.2.1`, `minSdk = 24`, `targetSdk = 36`).

---

## 1. Target Device Tiers

| Tier                                 | Representative Profile                                       | API Level | Refresh Rate | Frame Budget            |
| :----------------------------------- | :----------------------------------------------------------- | :-------- | :----------- | :---------------------- |
| **Tier 1 (Low-End)**                 | Entry-level Android Go / 2–3 GB RAM, 4-core Cortex-A53       | API 24–28 | 60 Hz        | **16.67 ms**            |
| **Tier 2 (Mid-Range)**               | Typical retail counter phone, 4–6 GB RAM                     | API 29–34 | 60 / 90 Hz   | **16.67 ms / 11.11 ms** |
| **Tier 3 (Flagship)**                | High-refresh modern handset, 8–12 GB RAM                     | API 34–36 | 120 Hz       | **8.33 ms**             |
| **Tier 4 (Large Screen / Foldable)** | Unfolded foldable or 10" tablet (`WindowSizeClass.Expanded`) | API 31–36 | 60 / 120 Hz  | **16.67 ms / 8.33 ms**  |

---

## 2. Startup Budgets (TTID & TTFD)

`MainActivity` reports Time to Full Display (TTFD) via `ReportDrawnWhen { loadedSettings != null }` once the DataStore preferences flow emits the first persisted snapshot and Compose renders the main shell (or onboarding).

| Metric                    | Tier 1 (Low-End)    | Tier 2 (Mid-Range) | Tier 3 (Flagship)  |
| :------------------------ | :------------------ | :----------------- | :----------------- |
| **Cold TTID (p50 / p95)** | <= 700 ms / 1100 ms | <= 450 ms / 750 ms | <= 300 ms / 500 ms |
| **Cold TTFD (p50 / p95)** | <= 900 ms / 1400 ms | <= 600 ms / 950 ms | <= 400 ms / 650 ms |
| **Warm Start (p95)**      | <= 400 ms           | <= 250 ms          | <= 180 ms          |

### Startup Guardrails in Code

- Bundled Baseline Profile (`app/src/main/baseline-prof.txt`) + Startup Profile (`app/src/main/startup-prof.txt`) covering `RollingAmountTextKt`, `ModalBackdropBlurKt`, `ExpressiveComponentsKt`, `TypeKt`, and `CounterTotalCardKt`, installed via `androidx.profileinstaller`.
- `CaisseApplication.appContainer` uses `LazyThreadSafetyMode.SYNCHRONIZED` so background pre-warm never races `MainActivity` inflation.
- Tri-state `StartupSnapshotCache.hasSavedDraftHint()` lets `CashCounterViewModel` skip initial DataStore draft disk reads on clean registers while always restoring non-empty or un-migrated registers safely.
- SQLCipher native library & Room DB warm-up runs off the main thread on `Dispatchers.IO` and is staggered (`180 ms` after `withFrameNanos { }; yield()`) so Frame 1 and initial touch input stay contention-free.
- `Type.kt` loads only used weights (`Normal`, `Medium`, `SemiBold`, `Bold`) for `Google Sans Flex`, avoiding unused variable-axis parsing at launch.

---

## 3. Rendering, Scrolling & Interaction Budgets

| Journey                                                           | Metric                                  | Target                                                                                                        |
| :---------------------------------------------------------------- | :-------------------------------------- | :------------------------------------------------------------------------------------------------------------ |
| Counter denomination list scroll (Notes + Coins + Register Entry) | Janky frames (exceeding refresh budget) | **< 1%** (p95 frame time within tier budget)                                                                  |
| Keystroke / `+` / `−` denomination update                         | Recomposition scope                     | Only changed `DenominationRowState` + Hero summary recompose                                                  |
| Tab switching (`Counter` ↔ `Calculator` ↔ `History` ↔ `Settings`) | State preservation & transition         | Warm tab UI state retained via `rememberSaveableStateHolder` without measuring hidden tabs                    |
| History list scroll (50+ saved slips)                             | Query & paging latency                  | Windowed SQL query (`LIMIT 50`, incremental `+50` pages) + indexed `timestamp` range queries (`observeSince`) |

### Rendering Guardrails in Code

- Per-row `DenominationRowState` referential reuse in `CashCounterViewModel` (verified by unit test `assertSame`).
- Bounded 128-entry synchronized LRU cache in `CurrencyFormatter` to avoid repeated `BigInteger` digit-grouping allocations while bounding heap usage.
- Zero-recomposition GPU draw-phase paths: `CaisseToggle` and Settings privacy indicators render via `Canvas`; `ExpressiveMorphButton` paints background fills in `drawBehind`; button/key/chip press scaling and rotation read `State<Float>` inside `graphicsLayer {}`; static `Shape` constants eliminate per-frame `RoundedCornerShape(...)` allocations.
- Root shell (`CaisseApp`) and `RollingAmountText` use `Box` + `LocalWindowInfo` / `Modifier.onSizeChanged` rather than `BoxWithConstraints` subcomposition.
- Modal backdrop `RenderEffect` blur (`animateFloatAsState` read strictly inside `Modifier.graphicsLayer { renderEffect = ... }`, with OS `FLAG_BLUR_BEHIND` disabled to avoid competing double-blur exit flicker) is bypassed cleanly on API < 31 (Tier 1/2 pre-S devices) and Battery Saver (`LocalPowerSaveMode`), falling back to fast scrims with zero frame overhead.
- Zero `shadowElevation` on scrolling `ExpressiveSegmentedListSurface` items to avoid shadow-pass GPU overdraw.
- All Room/SQLCipher I/O, CSV/PDF generation, and heavy formatting run off `Dispatchers.Main` via injected `CoroutineDispatcher`s.

---

## 4. Memory & Binary Size Budgets

| Metric                             | Budget   | Notes                                                                                             |
| :--------------------------------- | :------- | :------------------------------------------------------------------------------------------------ |
| **Release AAB Size**               | <= 15 MB | Includes SQLCipher native ARM ABIs (`arm64-v8a`, `armeabi-v7a`) + bundled `Google Sans Flex` font |
| **Per-ABI Play Delivery Size**     | <= 8 MB  | Play Store splits native libraries per device ABI                                                 |
| **Steady-State Java/Kotlin Heap**  | <= 64 MB | Bounded caches (`128` formatter entries, `50`-row History window)                                 |
| **Leaked Activities / ViewModels** | **0**    | Verified via lifecycle-scoped `collectAsStateWithLifecycle` & `ON_STOP` lock observer             |

---

## 5. Measurement & Verification Status

### Verified in Cloud Build Container (Automated)

- JVM unit tests, calibrated haptics policy tests, Coins/Notes independent bundle step & 400ms debounced draft tests, American short-scale counting & 3-digit grouping tests, `.caisse` schema v3 (AES-256-GCM + PBKDF2-HMAC-SHA512) / v2 codec tests, failsafe crash-shield sanitization tests, transactional Room atomic restore & staged SAF export tests, 500-slip backup/CSV/PDF/history aggregation performance sanity test, Room `MIGRATION_2_3` & `MIGRATION_3_4` schema preservation tests, `DenominationRowState` referential reuse test, bounded LRU cache & Battery Saver / `ON_STOP` cgroup v2 trim guardrails, and Robolectric Compose UI/E2E tests covering Counter, Calculator, History Ledger vs Analytics separation, and Settings (`gradle :app:testDebugUnitTest`).
- Android Lint static analysis (`gradle :app:lintDebug`, 0 errors / 0 warnings).
- R8 release minification, resource shrinking, and signed APK/AAB build (`gradle :app:assembleRelease :app:bundleRelease`).

### Requires Physical Device / Local Emulator (Not Available in Cloud Container)

The cloud build container has no physical Android device or ADB emulator attached. Before releasing a major performance milestone to production, capture real hardware traces locally using:

```bash
# Record CPU, frame timeline & memory profile on a connected release device
android profiler

# Inspect APK/AAB binary size and DEX metrics
android analyze release/caisse-v3.2.1-release.apk
android analyze release/caisse-v3.2.1-release.aab

# Inspect real-device cold startup timing via adb (on local workstation)
adb shell am start-activity -W -n com.cashcounter.ledger/.MainActivity
```
