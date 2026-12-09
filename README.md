<div align="center">
    <h1 align="center">
        <img src="./.github/logo.svg" alt="Caisse Logo" width="28" height="28" />
        Caisse
    </h1>

**An offline-first Indian Rupee (₹) cash counter, till reconciler, and business calculator built with Kotlin, Jetpack Compose, Material 3, Room, and SQLCipher.**

<p align="center">
    <a href="https://kotlinlang.org">
        <img alt="Kotlin" src="https://img.shields.io/badge/Kotlin-2.4-E2D1F9?style=flat&logo=kotlin&logoColor=1F1B24" />
    </a>
    <a href="https://developer.android.com/compose">
        <img alt="Jetpack Compose" src="https://img.shields.io/badge/Compose-2026.06-CDEAC0?style=flat&logo=jetpackcompose&logoColor=112214" />
    </a>
    <a href="https://m3.material.io">
        <img alt="Material 3" src="https://img.shields.io/badge/Material_3-Expressive-B5EAD7?style=flat&logo=materialdesign&logoColor=0F241A" />
    </a>
    <a href="https://developer.android.com/training/data-storage/room">
        <img alt="Room" src="https://img.shields.io/badge/Room-2.8.5-BEE1E6?style=flat&logo=sqlite&logoColor=102027" />
    </a>
    <a href="https://developer.android.com">
        <img alt="Android API 24-36" src="https://img.shields.io/badge/Android-API_24--36-FDE2E4?style=flat&logo=android&logoColor=2B1417" />
    </a>
    <a href="LICENSE">
        <img alt="License: MIT" src="https://img.shields.io/badge/License-MIT-FFF1BA?style=flat" />
    </a>
</p>

</div>

Caisse is a fast, private Android cash register and denomination counter built for Indian Rupee (₹) notes and coins. Count unlimited cash bundles without arbitrary caps, check your drawer against an expected POS target to catch excess or shortage immediately, run exact GST calculations, and keep your entire cash slip history stored privately on your device — with zero ads, zero accounts, and one-tap in-app updates via GitHub Releases.

## ✨ Features

- **Unlimited cash counting with separated notes & coins.** Compact live register total card with inline piece count pill, dedicated note & coin containers for INR notes (`₹500`–`₹10`) and metallic coins (`₹20`–`₹1`), arbitrary-precision `BigInteger` math, independent bundle step presets (`+1`, `+10`, `+50`, `+100`) for both Notes and Coins, press-and-hold repeat steppers, and single-line auto-sizing totals that never truncate.
- **4-tier hardware-native haptics & intensity calibrator.** Responsive wave-shaped vibration tuned across Android API 24–36+ (API 36 envelopes, API 30 LRA primitives, amplitude waveforms, and calibrated ERM fallbacks) with Light / Medium / Strong intensity calibration, live wave tester, and instant silence when turned off.
- **Instant till reconciliation.** Enter an expected POS or shift target directly on the live hero card to see an immediate **Exact Match**, **Excess**, or **Shortage** variance banner — or send a calculated total straight from the Calculator via **Set Target**.
- **Amount in words in 5 formats.** Converts live totals into Indian English (Lakhs & Crores with Indian comma grouping), **International English · US** (American short-scale Thousand, Million, Billion, Trillion & beyond with 3-digit comma grouping across UI, PDFs, and slip images), Hindi (`हिन्दी`), Malayalam (`മലയാളം`), and Tamil (`தமிழ்`).
- **Decimal-exact business calculator.** Powered by `BigDecimal` with smart percentage arithmetic (`1000+18% = 1180`), one-tap `+18% GST`, `Round ₹`, a persistent calculation tape, and multi-page A4 PDF export.
- **Fast local history, staged exports & passphrase-protected `.caisse` v3 backups.** Filter saved cash slips across **Today**, **7 Days**, and **30 Days** windows, search by party, remark, or shift tag, reload any slip into the counter, export **Cash PDF**, **Cash CSV**, and **Calc PDF** via staged zero-permission SAF writes, and create or restore optional passphrase-protected AES-256-GCM (PBKDF2-HMAC-SHA512) `.caisse` schema v3 backups (100% backward-compatible with v2/v1 files, preview confirmation, and transactional Room rollback).
- **AMOLED True Black Dark & Light Material 3 Expressive UI — battery-smart, adaptive & private by design.** Crisp `8dp` / `4dp` corner geometry with ergonomic high-contrast borders, true `#000000` AMOLED black dark surfaces with vivid emerald accents, an ergonomic `56dp` icon-only bottom navigation bar (switching to a side `NavigationRail` on tablets/foldables/desktop windows with PC keyboard shortcuts & hover states), Battery Saver motion/background governor, failsafe crash-recovery shield, StrongBox-preferred Android Keystore, optional Biometric / PIN App Lock, `FLAG_SECURE` Privacy Screen, 45-second clipboard auto-clear, locally bundled `Google Sans Flex` typography, and one-tap **Check for Updates** via GitHub Releases with SHA-256 verification.

## 🚀 Usage

### 1. Clone the repository

```bash
git clone https://github.com/sir-siren/Cassie.git
cd Cassie
```

### 2. Install toolchain (Java 21 & Gradle)

```bash
mise install
```

### 3. Run unit tests, UI tests, and Android Lint

```bash
mise run check
# or directly:
gradle :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

### 4. Build a signed production release (APK + AAB + SHA-256)

```bash
KEYSTORE_PATH=/path/to/caisse-upload.jks \
STORE_PASSWORD='***' \
KEY_PASSWORD='***' \
GITHUB_REPO='sir-siren/Cassie' \
mise run package
```

### 5. Automated GitHub Releases

Push a semantic version tag (for example `v2.10.0`) after adding `KEYSTORE_BASE64`, `STORE_PASSWORD`, and `KEY_PASSWORD` to your repository's GitHub Actions secrets. See **[docs/action_release.md](docs/action_release.md)** for the full step-by-step GitHub Actions release & in-app update setup guide, and **[DEVELOPMENT.md](DEVELOPMENT.md)** for local Android CLI development.

## 📱 Navigation & Quick Controls

| Tab / Area        | Interaction                                               | Description                                                      |
| :---------------- | :-------------------------------------------------------- | :--------------------------------------------------------------- |
| **Counter**       | Tap `+` / `−`, hold to accelerate, or pick `+10/+50/+100` | Counts INR notes & coins with live total and amount in words     |
| **Expected Cash** | Tap **Expected Cash** on the Counter hero card            | Compares counted cash against a target for Excess/Shortage       |
| **Calculator**    | Tap `+18% GST`, `Round ₹`, or **Set Target**              | Exact decimal math, persistent tape, and push target to Counter  |
| **History**       | Switch **Today / 7 Days / 30 Days** or tap any slip       | Inspect breakdowns, reload into Counter, or export single A4 PDF |
| **Settings**      | Use **Export History** group or **Check for Updates**     | One-tap Cash PDF / Cash CSV / Calc PDF exports & GitHub updates  |

## 📊 Technical Specs & Constants

| Category             | Constant / Setting                        | Default Value                      | Location                                                                            |
| :------------------- | :---------------------------------------- | :--------------------------------- | :---------------------------------------------------------------------------------- |
| **Version & SDK**    | `versionName` / `minSdk`–`targetSdk`      | `2.10.0` (`21000`) / API `24`–`36` | `app/build.gradle.kts`                                                              |
| **Denominations**    | Notes (`₹500`–`₹10`) & Coins (`₹20`–`₹1`) | `6` notes, `5` coins               | `app/src/main/java/com/cashcounter/ledger/core/model/DomainModels.kt`               |
| **Precision Engine** | Counter / Calculator math types           | `BigInteger` / `BigDecimal`        | `app/src/main/java/com/cashcounter/ledger/domain/`                                  |
| **Haptics Engine**   | 4-tier hardware-native tactile waveforms  | API 24–36+ & Light/Medium/Strong   | `app/src/main/java/com/cashcounter/ledger/core/ui/CaisseHaptics.kt`                 |
| **Typography**       | Bundled variable font family              | `Google Sans Flex` only            | `app/src/main/java/com/cashcounter/ledger/core/designsystem/Type.kt`                |
| **History Paging**   | `PAGE_SIZE`                               | `50` slips per page                | `app/src/main/java/com/cashcounter/ledger/feature/history/HistoryViewModel.kt`      |
| **Formatter Cache**  | Bounded LRU cache                         | `128` formatted entries            | `app/src/main/java/com/cashcounter/ledger/core/common/CurrencyFormatter.kt`         |
| **Database Schema**  | Room + SQLCipher (`AppDatabase`)          | `version = 3` (`MIGRATION_2_3`)    | `app/src/main/java/com/cashcounter/ledger/core/database/AppDatabase.kt`             |
| **Backup Format**    | `.caisse` v3 AES-256-GCM + SHA-256        | Schema `v3` (`v2`/`v1` compatible) | `app/src/main/java/com/cashcounter/ledger/domain/settings/backup/BackupCodec.kt`    |
| **Release Updater**  | Host allowlist + integrity check          | Official GitHub HTTPS + `SHA-256`  | `app/src/main/java/com/cashcounter/ledger/data/update/GitHubAppUpdateRepository.kt` |

## 🔧 Customization

If you want to tweak things yourself, here's where to look:

- **AMOLED True Black Dark & Light Green Material 3 Expressive palette, container swatches, and `8dp`/`4dp` shapes:** `app/src/main/java/com/cashcounter/ledger/core/designsystem/`
- **Wave-like haptic waveform profiles & toggle policy:** `app/src/main/java/com/cashcounter/ledger/core/ui/CaisseHaptics.kt`
- **Typography scale & Google Sans Flex variation axes:** `app/src/main/java/com/cashcounter/ledger/core/designsystem/Type.kt`
- **Denominations, shift tags, and amount-in-words languages (Indian & American short-scale):** `app/src/main/java/com/cashcounter/ledger/core/model/DomainModels.kt` & `domain/counter/math/NumberToWordsConverter.kt`
- **Calculator engine & quick actions (`+18% GST`, rounding):** `app/src/main/java/com/cashcounter/ledger/domain/calculator/math/CalculatorEngine.kt`
- **Performance budgets, font licenses, local dev, and CI release guide:** `docs/performance-budgets.md`, `docs/font-licenses.md`, `docs/action_release.md`, & `DEVELOPMENT.md`

## 📄 License

MIT licensed. See the [LICENSE](LICENSE) file for the details.

<div align="center">

**If you enjoy it, a star on GitHub goes a long way.** ⭐

</div>
