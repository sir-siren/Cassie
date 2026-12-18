<div align="center">
    <h1 align="center">
        <img src="./.github/logo.svg" alt="Caisse Logo" width="28" height="28" />
        Caisse
    </h1>

**An offline-first multi-currency (`INR ₹`, `USD $`, `GBP £`, `EUR €`) cash counter, till reconciler, and business calculator built with Kotlin, Jetpack Compose, Material 3, Room, and SQLCipher.**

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

Caisse is a fast, private Android cash register and denomination counter supporting **Indian Rupee (₹)**, **US Dollar ($)**, **British Pound (£)**, and **Euro (€)** notes and coins. Count unlimited cash bundles without arbitrary caps, check your drawer against a minimizable expected POS target to catch excess or shortage immediately, run exact GST calculations, and keep your entire cash slip history stored privately on your device — with zero ads, zero accounts, and one-tap in-app updates via GitHub Releases.

## ✨ Features

- **Unlimited multi-currency cash counting with smooth rolling odometer.** Live Register hero card with inline pieces pill and digit-by-digit rolling odometer animation, dedicated Banknotes and Coins cards across `INR (₹)`, `USD ($)`, `GBP (£)`, and `EUR (€)`, arbitrary-precision `BigInteger` math, independent bundle step presets (`±1`, `+10`, `+50`, `+100`), press-and-hold repeat steppers, 20-step Undo/Redo, Keep Screen Awake, and themed Confirm-Before-Clear safety dialog.
- **Instant minimizable till reconciliation & smart shift tagging.** Enter an expected POS or shift target directly on the Live Register card for an immediate **Exact Match**, **Excess**, or **Shortage** banner — minimize the input panel down to a compact `Target` status pill and expand anytime — or push a calculated total from Calculator via **Set Target**. Frequent Party quick chips and optional Auto-Detect Shift pre-fill recurring counter entries.
- **Calibrated hardware-native haptics.** Responsive wave-shaped vibration tuned across Android API 24–36+ (API 36 envelopes, API 30 LRA primitives, amplitude waveforms, and calibrated ERM fallbacks) using a single streamlined Medium profile with instant silence when toggled off.
- **Amount in words in 5 formats & currencies.** Converts live totals into Indian English (`Rupees`, Lakhs & Crores with Indian comma grouping), **International English** (`Dollars`, `Pounds`, `Euros`, or short-scale Rupees with Thousand, Million, Billion, Trillion grouping across UI, PDFs, and slip images), Hindi (`हिन्दी`), Malayalam (`മലയാളം`), and Tamil (`தமிழ்`).
- **Decimal-exact business calculator.** Powered by `BigDecimal` with smart percentage arithmetic (`1000+18% = 1180`), configurable default GST (`5% / 12% / 18% / 28%`), evenly balanced `+X% GST` and `Round` quick chips with 50% standby dimming until numbers are typed (paired with keypad `AC`), persistent calculation tape with Confirm-Before-Clear support, and multi-page A4 PDF export.
- **Focused Ledger + all-range Analytics & passphrase-protected `.caisse` v3 backups.** The **Ledger** view keeps today's summary and saved slips front and center with collapsible search, filter pills, and side-by-side **Slip Compare**, while the **Analytics** tab houses **Today**, **7 Days**, **30 Days**, **Month**, and **All Time** windows with real cash-flow bar charts across every timeframe (4-hour blocks, daily, 5-day spans, weekly, monthly, and multi-year), channel mix, Top 5 Denominations share, and Period Audit PDFs. Export **Cash PDF**, **CSV**, and **Calc PDF** via staged zero-permission SAF writes, and create or restore optional passphrase-protected AES-256-GCM (PBKDF2-HMAC-SHA512) `.caisse` schema `v3` backups (`v2` compatible, preview confirmation, and transactional Room rollback).
- **Native-speed GPU UI — Material 3 Expressive, adaptive & failsafe by design.** Tri-state draft-hint cold-start bypass, staggered post-Frame-1 warm-up, GPU `Canvas` switches and draw-phase `graphicsLayer` motion tuned cleanly even on API 24–28 devices (with automatic `RenderEffect` blur bypass on API < 31 and Battery Saver), consistent `8dp` mobile / `10dp` header & dual-pane margins, Compact vs Comfortable Row Density, adaptive `NavigationRail` on tablets/foldables/desktop, non-crashing floating **Failsafe Info Chip Card**, sanitized diagnostic logging, StrongBox-preferred Android Keystore, optional Biometric / PIN App Lock, `FLAG_SECURE` Privacy Screen, locally bundled `Google Sans Flex` typography, 3/4-screen draggable **What's New** sheet, and one-tap **Check for Updates** via GitHub Releases with mandatory SHA-256 verification.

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

Push a semantic version tag (for example `v3.1.1`) after adding `KEYSTORE_BASE64`, `STORE_PASSWORD`, and `KEY_PASSWORD` to your repository's GitHub Actions secrets. See **[docs/action_release.md](docs/action_release.md)** for the full step-by-step GitHub Actions release & in-app update setup guide, and **[DEVELOPMENT.md](DEVELOPMENT.md)** for local Android CLI development.

## 📱 Navigation & Quick Controls

| Tab / Area        | Interaction                                                | Description                                                                   |
| :---------------- | :--------------------------------------------------------- | :---------------------------------------------------------------------------- |
| **Counter**       | Tap `+` / `−`, hold to accelerate, or pick `+10/+50/+100`  | Counts INR/USD/GBP/EUR notes & coins with rolling odometer & amount in words  |
| **Expected Cash** | Tap **Expected Cash** or minimize `−` to keep `Target` pill | Compares counted cash against a target and collapses cleanly when set         |
| **Calculator**    | Tap `+X% GST`, `Round`, **Set Target**, or keypad `AC`     | Exact decimal math, persistent tape, and push target to Counter               |
| **History**       | Browse **Ledger** slips or switch to **Analytics** windows | Compare slips, inspect all-range real charts & Period Audit PDFs              |
| **Settings**      | Configure currency, theme, density, GST, backups & updates | Multi-currency switcher, Cash/Calc PDF & CSV exports, and GitHub updates      |

## 📊 Technical Specs & Constants

| Category             | Constant / Setting                        | Default Value                      | Location                                                                            |
| :------------------- | :---------------------------------------- | :--------------------------------- | :---------------------------------------------------------------------------------- |
| **Version & SDK**    | `versionName` / `minSdk`–`targetSdk`      | `3.1.1` (`30101`) / API `24`–`36`  | `app/build.gradle.kts`                                                              |
| **Denominations**    | Notes (`₹500`–`₹10`) & Coins (`₹20`–`₹1`) | `6` notes, `5` coins               | `app/src/main/java/com/cashcounter/ledger/core/model/DomainModels.kt`               |
| **Precision Engine** | Counter / Calculator math types           | `BigInteger` / `BigDecimal`        | `app/src/main/java/com/cashcounter/ledger/domain/`                                  |
| **Haptics Engine**   | Hardware-native tactile waveforms         | API 24–36+ calibrated Medium       | `app/src/main/java/com/cashcounter/ledger/core/ui/CaisseHaptics.kt`                 |
| **Typography**       | Bundled variable font family              | `Google Sans Flex` only            | `app/src/main/java/com/cashcounter/ledger/core/designsystem/Type.kt`                |
| **History Paging**   | `PAGE_SIZE`                               | `50` slips per page                | `app/src/main/java/com/cashcounter/ledger/feature/history/HistoryViewModel.kt`      |
| **Formatter Cache**  | Bounded LRU cache                         | `128` formatted entries            | `app/src/main/java/com/cashcounter/ledger/core/common/CurrencyFormatter.kt`         |
| **Database Schema**  | Room + SQLCipher (`AppDatabase`)          | `version = 4` (`MIGRATION_2_3`, `3_4`) | `app/src/main/java/com/cashcounter/ledger/core/database/AppDatabase.kt`         |
| **Backup Format**    | `.caisse` v3 AES-256-GCM + SHA-256        | Schema `v3` (`v2` compatible)      | `app/src/main/java/com/cashcounter/ledger/domain/settings/backup/BackupCodec.kt`    |
| **Release Updater**  | Host allowlist + integrity check          | Official GitHub HTTPS + `SHA-256`  | `app/src/main/java/com/cashcounter/ledger/data/update/GitHubAppUpdateRepository.kt` |

## 🔧 Customization

If you want to tweak things yourself, here's where to look:

- **Light & OLED Dark Material 3 Expressive palette, lime/pink/violet accents, and `16dp`/`8dp` shapes:** `app/src/main/java/com/cashcounter/ledger/core/designsystem/`
- **Wave-like haptic waveform profiles & toggle policy:** `app/src/main/java/com/cashcounter/ledger/core/ui/CaisseHaptics.kt`
- **Typography scale & Google Sans Flex variation axes:** `app/src/main/java/com/cashcounter/ledger/core/designsystem/Type.kt`
- **Denominations, shift tags, and amount-in-words languages (Indian & American short-scale):** `app/src/main/java/com/cashcounter/ledger/core/model/DomainModels.kt` & `domain/counter/math/NumberToWordsConverter.kt`
- **Calculator engine & quick actions (dynamic GST, Reverse GST, Margin/Markup, rounding):** `app/src/main/java/com/cashcounter/ledger/domain/calculator/math/CalculatorEngine.kt`
- **Performance budgets, architecture notes, font licenses, local dev, and CI release guide:** `docs/performance-budgets.md`, `docs/architecture.md`, `docs/font-licenses.md`, `docs/action_release.md`, `CHANGELOG.md`, & `DEVELOPMENT.md`

## 📄 License

MIT licensed. See the [LICENSE](LICENSE) file for the details.

<div align="center">

**If you enjoy it, a star on GitHub goes a long way.** ⭐

</div>
