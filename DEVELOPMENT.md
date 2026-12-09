# Developing & Building Caisse

This guide provides exact, step-by-step instructions for setting up a local development environment, running and inspecting **Caisse** (`v2.10.0`) with the official **[Android CLI](https://developer.android.com/tools/agents/android-cli)**, executing all automated checks, and producing signed, R8-minified production APK and AAB releases.

---

## 1. Prerequisites

| Requirement              | Version / Details                                                                                   |
| :----------------------- | :-------------------------------------------------------------------------------------------------- |
| **OS**                   | macOS (Apple Silicon / Intel), Linux (`x86_64` / `arm64`), or Windows 10/11                         |
| **JDK**                  | Temurin JDK 21 (managed automatically by `mise.toml`)                                               |
| **Gradle**               | Gradle 9.3.1 (managed by `mise.toml` — use `gradle`, not `./gradlew`)                               |
| **Android SDK**          | Platform API 36.1 (`compileSdk = 36.1`, `targetSdk = 36`), Build Tools 36.x, Platform-Tools (`adb`) |
| **Android CLI**          | Official Google `android` CLI (`https://developer.android.com/tools/agents/android-cli`)            |
| **mise** _(recommended)_ | Polyglot tool/task runner (`https://mise.jdx.dev`)                                                  |

---

## 2. Install Tooling (Android CLI + mise + SDK)

### 2.1 Install the Official Android CLI

Follow the official installation guide at **[developer.android.com/tools/agents/android-cli](https://developer.android.com/tools/agents/android-cli)** for your platform (Linux, macOS, or Windows), then verify and initialize the CLI:

```bash
# Verify the Android CLI is on PATH
android --version

# Initialize Android CLI, SDK paths, and developer/agent tooling
android init

# Inspect detected Android SDK, build tools, and connected devices
android describe
```

> **Tip:** Ensure `ANDROID_SDK_ROOT` (or `ANDROID_HOME`) points to your Android SDK directory. **Do not** create a `local.properties` file containing secrets or machine-specific paths that might be accidentally committed.

### 2.2 Install Java 21 & Gradle via `mise`

```bash
# Trust and install the pinned toolchain from mise.toml
mise trust
mise install

# Verify toolchain versions
java -version
gradle -version
```

---

## 3. Local Development Workflow with Android CLI

### 3.1 Inspect Project Metadata

Use the Android CLI to inspect modules, build variants, and output locations as structured metadata:

```bash
android describe
```

### 3.2 Start an Emulator or Connect a Physical Device

```bash
# List available AVDs (emulators) and connected physical devices
android emulator list
android device list

# Launch an emulator (example: Pixel phone or foldable AVD)
android emulator start <avd-name>
```

### 3.3 Build, Install & Run Debug Builds

You can build and deploy either through **Android CLI** or **mise / Gradle**:

```bash
# Option A: Android CLI build + install + launch on connected device/emulator
android build
android install
android run

# Option B: Gradle / mise debug build
mise run build
# (equivalent to: gradle :app:assembleDebug --console=plain)
```

### 3.4 Headless Compose Previews & UI Inspection

Inspect Compose `@Preview` screens headlessly without opening Android Studio:

```bash
# Render Compose @Preview functions to PNG images
android preview

# Search official Android developer guidance directly from your terminal
android docs search "Baseline Profiles Jetpack Compose"
```

---

## 4. Quality Gates: Unit Tests, Robolectric UI Tests & Android Lint

Run these checks before every commit or release candidate. All tests run on the local JVM (via JUnit 4 + Robolectric SDK 36) without requiring a physical device:

```bash
# 1. Run all domain (Indian & American short-scale counting), 4-tier haptics policy, backup v3/v2/v1 compat, crash shield, Room atomic restore, migration (v2 -> v3), ViewModel, and Compose E2E tests
mise run test
# (equivalent to: gradle :app:testDebugUnitTest --console=plain)

# 2. Run Android Lint (must report 0 errors and 0 warnings)
mise run lint
# (equivalent to: gradle :app:lintDebug --console=plain)

# 3. Run the combined check pipeline (test + lint + debug APK build)
mise run check
```

Formatting conventions (UTF-8, LF line endings, 4-space Kotlin/XML indentation, trailing newline) are enforced via `.editorconfig`.

Inspect detailed reports after running:

- **Test report:** `app/build/reports/tests/testDebugUnitTest/index.html`
- **Lint report:** `app/build/reports/lint-results-debug.html` (and `.txt`)

---

## 5. Profiling & Binary Analysis (On Real Hardware / Emulator)

To validate real-world performance against `docs/performance-budgets.md`:

```bash
# Capture CPU / frame / memory traces on a connected device via Android CLI
android profiler

# Analyze APK / AAB download size, DEX methods, and resource footprint
android analyze release/caisse-v2.10.0-release.apk
android analyze release/caisse-v2.10.0-release.aab
```

> **Note:** Always profile **release** or **benchmark** builds (`isMinifyEnabled = true`, Baseline Profiles installed via `profileinstaller`) on a real device — never extrapolate release frame times from a debug build.

---

## 6. Full Production Build (Signed, R8-Minified APK & AAB)

Caisse's `release` build type enables:

- **R8 code shrinking, obfuscation & optimization** (`isMinifyEnabled = true`)
- **Resource shrinking** (`isShrinkResources = true`)
- **Baseline Profile compilation** (`app/src/main/baseline-prof.txt` + `androidx.profileinstaller`)
- **Environment-variable signing** (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`, key alias `upload`)

### Step 1: Generate a Production Upload Keystore (First Time Only)

Store your upload keystore **outside the repository** (never commit `.jks` / `.p12` files or passwords to Git):

```bash
keytool -genkeypair -v \
  -keystore "$HOME/secrets/caisse-upload-key.jks" \
  -storetype PKCS12 \
  -alias upload \
  -keyalg RSA \
  -keysize 4096 \
  -validity 10000 \
  -dname "CN=Caisse Release, OU=Mobile, O=Caisse, L=Kochi, ST=Kerala, C=IN"
```

### Step 2: Bump Version Code & Semantic Version

Before cutting a new release, update `versionCode` (strictly increasing integer) and `versionName` (SemVer `MAJOR.MINOR.PATCH`) in:

1. `app/build.gradle.kts` (`defaultConfig.versionCode` and `defaultConfig.versionName`)
2. `mise.toml` (`[env] CAISSE_VERSION = "..."`)

### Step 3: Export Signing Credentials via Environment Variables

```bash
export KEYSTORE_PATH="$HOME/secrets/caisse-upload-key.jks"
export STORE_PASSWORD="<your-keystore-password>"
export KEY_PASSWORD="<your-key-password>"
```

### Step 4: Build & Package Production Artifacts into `./release/`

Run the all-in-one packaging task (executes unit tests, Android Lint, signed release APK, signed release AAB, copies the R8 mapping file, and generates `SHA256SUMS.txt`):

```bash
mise run package
```

Or run the exact underlying commands manually:

```bash
# 1. Verify tests & lint pass with 0 errors and 0 warnings
gradle :app:testDebugUnitTest :app:lintDebug --console=plain

# 2. Build signed, R8-minified APK and Play Store AAB
gradle :app:assembleRelease :app:bundleRelease --console=plain

# 3. Package versioned release artifacts into ./release/
mkdir -p release
cp -f app/build/outputs/apk/release/app-release.apk release/caisse-v2.10.0-release.apk
cp -f app/build/outputs/bundle/release/app-release.aab release/caisse-v2.10.0-release.aab
cp -f app/build/outputs/mapping/release/mapping.txt release/caisse-v2.10.0-mapping.txt
(cd release && sha256sum caisse-v2.10.0-release.apk caisse-v2.10.0-release.aab caisse-v2.10.0-mapping.txt > SHA256SUMS.txt)
```

### Step 5: Verify Production Output & Signature

```bash
# Verify SHA-256 checksums
(cd release && sha256sum -c SHA256SUMS.txt)

# Verify APK signature (requires Android SDK build-tools on PATH)
apksigner verify --verbose --print-certs release/caisse-v2.10.0-release.apk

# Analyze binary sizes & DEX count with Android CLI
mise run android-analyze
```

### Output Artifacts in `./release/`

| Artifact                             | Purpose                                                                       |
| :----------------------------------- | :---------------------------------------------------------------------------- |
| `release/caisse-v2.10.0-release.apk` | Signed, R8-minified universal release APK for direct sideloading / QA         |
| `release/caisse-v2.10.0-release.aab` | Signed Android App Bundle for Google Play Console upload                      |
| `release/caisse-v2.10.0-mapping.txt` | R8 deobfuscation mapping file — upload to Play Console for crash stack traces |
| `release/SHA256SUMS.txt`             | SHA-256 integrity digests for release verification                            |

---

## 7. Automated GitHub Actions Releases & In-App Updates

Caisse includes two ready-to-use GitHub Actions workflows (`.github/workflows/ci.yml` and `.github/workflows/release.yml`) and a built-in **App Updates** card in Settings so users can upgrade in place without uninstalling or losing data. See **[docs/action_release.md](docs/action_release.md)** for the full step-by-step setup and troubleshooting guide.

### One-Time GitHub Repository Setup

1. **Generate one permanent upload keystore** (using Step 1 above) and encode it to base64:
    ```bash
    base64 -w 0 "$HOME/secrets/caisse-upload-key.jks"
    ```
    _(On macOS use `base64 -i "$HOME/secrets/caisse-upload-key.jks" | tr -d '\n'`.)_
2. In your GitHub repo, open **Settings → Secrets and variables → Actions → New repository secret** and add:
    - `KEYSTORE_BASE64`: the base64 output from step 1
    - `STORE_PASSWORD`: your keystore password
    - `KEY_PASSWORD`: your key password (alias `upload`)
3. **Publish a new version:** run `mise run check` locally, bump `versionCode` + `versionName` in `app/build.gradle.kts` and `mise.toml`, push to `main`, and push a matching SemVer tag:
    ```bash
    git tag v2.10.0
    git push origin v2.10.0
    ```
4. GitHub Actions validates the SemVer tag, unlocks your permanent upload keystore, builds the signed R8-minified APK and AAB with `BuildConfig.GITHUB_REPO` (`owner/repo`), verifies the APK signature via `apksigner`, generates `SHA256SUMS.txt`, and publishes the GitHub Release.
5. On any phone with a GitHub-Actions-signed Caisse APK installed, open **Settings → App Updates → Check for Updates** to download, SHA-256-verify, and install the newer version right over the existing app!

---

## 8. Troubleshooting

- **`No value has been specified for property 'signingConfig.storePassword'`**: Export `KEYSTORE_PATH`, `STORE_PASSWORD`, and `KEY_PASSWORD` before running `assembleRelease` / `bundleRelease`.
- **SQLCipher native library crashes on release build**: Ensure `app/proguard-rules.pro` keeps `net.zetetic.**` and `androidx.room.**` classes intact.
- **Database schema changes**: Never bump `AppDatabase` version without adding an explicit `Migration` object in `core/database/AppDatabase.kt` and a corresponding migration preservation test in `app/src/test/java/com/cashcounter/ledger/data/CaisseViewModelAndDbTest.kt`.
