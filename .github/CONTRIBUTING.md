# Contributing to Caisse

Thank you for contributing to **Caisse**. Every change must preserve our offline-first reliability, strict layer boundaries, and clean Material 3 Expressive UX standards.

## Architecture & Dependency Rules

Caisse follows a strict unidirectional architecture organized into four top-level packages under `app/src/main/java/com/cashcounter/ledger/`:

| Layer                | Package                                                                          | Allowed Dependencies                                                                                                       |
| :------------------- | :------------------------------------------------------------------------------- | :------------------------------------------------------------------------------------------------------------------------- |
| **Composition Root** | `com.cashcounter.ledger`, `di/`, `navigation/`                                   | `feature/*`, `data/*`, `domain/*`, `core/*`                                                                                |
| **Feature UI**       | `feature/{counter,calculator,history,settings,onboarding}/`                      | `domain/*`, `core/*` (never import another `feature/*` package)                                                            |
| **Data**             | `data/{counter,calculator,settings,update}/`                                     | `domain/*`, `core/*`                                                                                                       |
| **Domain**           | `domain/{counter,calculator,history,settings,update}/`                           | Pure Kotlin + `core/model` + `core/common` only (**zero** `android.*`, `androidx.compose.*`, or `androidx.room.*` imports) |
| **Core**             | `core/{model,common,designsystem,ui,database,datastore,security,export,update}/` | Shared infrastructure, models, design tokens, and exporters                                                                |

### Feature File Split

Every primary feature package follows the same pattern:

- `<Feature>Route.kt` — Stateful entry point collecting `StateFlow` via `collectAsStateWithLifecycle()` and hosting Android launchers (SAF, Clipboard, Share, Toast, APK Installer).
- `<Feature>Screen.kt` — Pure stateless Composable accepting `<Feature>UiState` and event callbacks.
- `<Feature>ViewModel.kt` — Unidirectional state holder exposing `StateFlow<*UiState>`.
- `<Feature>UiState.kt` — `@Immutable` UI state model and row snapshots.
- `components/` — Reusable feature-specific UI components (e.g., `CounterTotalCard.kt`, `DenominationRow.kt`, `RegisterEntryCard.kt`).

## Naming, Typography & Code Quality Standards

- Use **Google Sans Flex** exclusively (`app/src/main/java/com/cashcounter/ledger/core/designsystem/Type.kt`) — do not introduce additional font families.
- Name implementations by concrete behavior (`RoomCashCountRepository`, `DataStorePreferencesRepository`, `GitHubAppUpdateRepository`, `BiometricLockController`) — avoid vague `Utils`, `Helper`, `Manager`, or `Default*` names.
- Name test doubles by role (`FakePreferencesRepository` in `app/src/test/java/com/cashcounter/ledger/core/testing/`).
- Avoid `!!`, `GlobalScope`, `runBlocking` in production code, and hardcoded colors in Composables.
- Keep `AppDatabase` schema migrations explicit (`MIGRATION_X_Y`) and covered by automated preservation tests.

## Required Pre-PR Verification

Before opening a pull request, run the full local quality gate (see `DEVELOPMENT.md` for Android CLI & `mise` toolchain setup):

```bash
# Unit tests, Robolectric UI E2E tests, Android Lint (0 errors / 0 warnings), and Debug APK
mise run check
```
