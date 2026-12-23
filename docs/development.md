---
title: Development guide
description: Set up Caisse v3.4.0 on Windows, macOS, or Linux, run dev builds on a phone, test, and build signed releases.
last_reviewed: 2026-12-21
owner: sir-siren
status: active
---

# Development guide

Set up Caisse `v3.4.0` (`versionCode = 30400`) on Windows, macOS, or Linux to run dev builds, execute tests, and package signed ARM-only (`arm64-v8a`, `armeabi-v7a`) releases. GitHub Actions publishes releases only, so run tests and lint locally before tagging.

## Required tools

| Requirement | Version or detail |
| --- | --- |
| JDK | Temurin JDK 21 |
| Gradle | Gradle 9.3.1 (or project wrapper `./gradlew`) |
| Android SDK | Platform API `36.1` (`compileSdk = 36.1`, `targetSdk = 36`, `minSdk = 24`), Build Tools `36.x`, Platform-Tools (`adb`) |
| Android CLI | Official Google `android` CLI (`https://developer.android.com/tools/agents/android-cli`) |
| Lean 4 (optional) | `elan` and `lake` targeting `leanprover/lean4:v4.15.0` |
| Release ABIs | Android ARM only: `arm64-v8a` and `armeabi-v7a` (`x86` and `x86_64` excluded from release) |

> [!WARNING]
> Set `ANDROID_SDK_ROOT` (or `ANDROID_HOME`) in your shell profile. Do not create or commit a `local.properties` file containing local paths or secrets.

## Install prerequisites by operating system

### Windows 10 or 11 (PowerShell)

Install Git, JDK 21, Gradle, and Android Studio, then verify the toolchain:

```powershell
winget install --id Git.Git -e
winget install --id EclipseAdoptium.Temurin.21.JDK -e
winget install --id Gradle.Gradle -e
winget install --id Google.AndroidStudio -e

# Optional: Lean 4 toolchain for verification/lean
Invoke-WebRequest -Uri "https://raw.githubusercontent.com/leanprover/elan/master/elan-init.ps1" -OutFile "elan-init.ps1"
.\elan-init.ps1

java -version
gradle -version
adb version

# Install Android CLI from https://developer.android.com/tools/agents/android-cli
android --version
android init
# Optional alternative: use mise.toml in the repo root for Java 21 and Gradle task shortcuts
```

### macOS (Apple Silicon or Intel)

Install Xcode Command Line Tools and Homebrew packages, configure SDK paths, and verify:

```bash
xcode-select --install
brew install git gradle
brew install --cask temurin@21 android-studio android-platform-tools

export ANDROID_SDK_ROOT="$HOME/Library/Android/sdk"
export ANDROID_HOME="$ANDROID_SDK_ROOT"
export PATH="$ANDROID_HOME/platform-tools:$ANDROID_HOME/cmdline-tools/latest/bin:$PATH"

# Optional: Lean 4 toolchain for verification/lean
curl https://raw.githubusercontent.com/leanprover/elan/master/elan-init.sh -sSf | sh

# Install Android CLI from https://developer.android.com/tools/agents/android-cli
java -version
gradle -version
adb version
android --version
android init
# Optional alternative: use mise.toml in the repo root for Java 21 and Gradle task shortcuts
```

### Linux (Ubuntu or Debian)

Install base packages, OpenJDK 21, Android SDK tools, and verify:

```bash
sudo apt update
sudo apt install -y git curl unzip zip ca-certificates openjdk-21-jdk

# Download Android Studio or cmdline-tools from https://developer.android.com/studio
export ANDROID_SDK_ROOT="$HOME/Android/Sdk"
export ANDROID_HOME="$ANDROID_SDK_ROOT"
export PATH="$ANDROID_HOME/platform-tools:$ANDROID_HOME/cmdline-tools/latest/bin:$PATH"

yes | sdkmanager --licenses
sdkmanager "platform-tools" "platforms;android-36" "build-tools;36.0.0"

# Optional: Lean 4 toolchain for verification/lean
curl https://raw.githubusercontent.com/leanprover/elan/master/elan-init.sh -sSf | sh

# Install Android CLI from https://developer.android.com/tools/agents/android-cli
java -version
./gradlew --version
adb version
android --version
android init
# Optional alternative: use mise.toml in the repo root for Java 21 and Gradle task shortcuts
```

### Linux (Fedora)

Install Java 21 and base tools, then configure the SDK and verify:

```bash
sudo dnf install -y git curl unzip zip java-21-openjdk-devel

# Configure ANDROID_SDK_ROOT and ANDROID_HOME, install Android Studio or cmdline-tools,
# then install platform-tools, platforms;android-36, and build-tools;36.0.0 via sdkmanager.

# Optional: Lean 4 toolchain for verification/lean
curl https://raw.githubusercontent.com/leanprover/elan/master/elan-init.sh -sSf | sh

java -version
./gradlew --version
adb version
android --version
android init
# Optional alternative: use mise.toml in the repo root for Java 21 and Gradle task shortcuts
```

## Clone and inspect the project

Clone the repository and inspect targets with Android CLI:

```bash
git clone https://github.com/sir-siren/Cassie.git
cd Cassie
android describe
```

## Build and run dev builds

### Build the debug APK

Debug builds use AGP's automatic debug keystore, so fresh clones build without a release keystore file. Debug builds retain emulator ABIs; release builds strictly ship ARM (`arm64-v8a` and `armeabi-v7a`).

```bash
./gradlew :app:assembleDebug --console=plain

# Or build via Android CLI
android build
# Optional alternative: run the dev task in mise.toml
```

### Run on an Android phone over USB

1. Open **Settings > About phone** and tap **Build number** 7 times to enable **Developer options**.
2. Open **Settings > System > Developer options** and enable **USB debugging**.
3. Connect the phone over USB and approve the RSA debugging prompt.
4. Confirm visibility, install, and launch Caisse:

```bash
adb devices
android device list

adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.cashcounter.ledger/.MainActivity

# Or install and launch via Android CLI
android install
android run
```

### Run on an Android phone over wireless debugging (Android 11+)

1. Connect your computer and phone to the same Wi-Fi network.
2. Open **Settings > System > Developer options > Wireless debugging**.
3. Tap **Pair device with pairing code** to note the IP, pairing port, and 6-digit code.
4. Pair, connect, and install:

```bash
adb pair <PHONE_IP>:<PAIRING_PORT>
adb connect <PHONE_IP>:<DEBUG_PORT>
adb devices
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.cashcounter.ledger/.MainActivity
```

### Run on an emulator (optional)

```bash
android emulator list
android emulator start <avd-name>
android build && android install && android run
```

## Run tests, lint, and optional Lean 4 proofs

Run all quality checks locally before committing or tagging a release.

### Unit, UI, stress, and safety tests

```bash
./gradlew :app:testDebugUnitTest --console=plain
# Optional alternative: run the test task in mise.toml
```

HTML report location: `app/build/reports/tests/testDebugUnitTest/index.html`.

### Android Lint

```bash
./gradlew :app:lintDebug --console=plain
# Optional alternative: run the lint task in mise.toml
```

HTML report location: `app/build/reports/lint-results-debug.html`.

### Lean 4 formal proofs (optional)

`verification/lean/` models core accounting invariants (minor-unit sums, variance laws, undo/redo bounds, backup schema-v1 rejection, and GST conservation) independently of the Android build.

```bash
cd verification/lean
lake build
cd ../..
# Optional alternative: run the lean task in mise.toml
```

## Build and verify a signed release

Release builds enable R8 minification, resource shrinking, Baseline Profiles, `META-INF` metadata excludes, and ARM-only native ABIs while keeping SQLCipher and `Google Sans Flex` intact.

1. Generate your permanent upload keystore outside the repository (first time only):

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

2. Export signing credentials in your shell:

```bash
export KEYSTORE_PATH="$HOME/secrets/caisse-upload-key.jks"
export STORE_PASSWORD="<your-keystore-password>"
export KEY_PASSWORD="<your-key-password>"
```

On Windows PowerShell:

```powershell
$env:KEYSTORE_PATH = "$HOME\secrets\caisse-upload-key.jks"
$env:STORE_PASSWORD = "<your-keystore-password>"
$env:KEY_PASSWORD = "<your-key-password>"
```

3. Build signed APK and AAB artifacts and generate SHA-256 checksums:

```bash
./gradlew :app:assembleRelease :app:bundleRelease --console=plain

VERSION="3.4.0"
mkdir -p release
cp -f app/build/outputs/apk/release/app-release.apk "release/caisse-v${VERSION}-release.apk"
cp -f app/build/outputs/bundle/release/app-release.aab "release/caisse-v${VERSION}-release.aab"
cp -f app/build/outputs/mapping/release/mapping.txt "release/caisse-v${VERSION}-mapping.txt"
(cd release && sha256sum \
  "caisse-v${VERSION}-release.apk" \
  "caisse-v${VERSION}-release.aab" \
  "caisse-v${VERSION}-mapping.txt" > SHA256SUMS.txt)
# Optional alternative: run the release task in mise.toml
```

4. Verify checksums, APK signature, binary sizes, and cold start on a phone:

```bash
(cd release && sha256sum -c SHA256SUMS.txt)
apksigner verify --verbose --print-certs release/caisse-v3.4.0-release.apk
android analyze release/caisse-v3.4.0-release.apk
android analyze release/caisse-v3.4.0-release.aab
adb shell am start-activity -W -n com.cashcounter.ledger/.MainActivity
```

## Bump version and publish a GitHub release

Update these three locations whenever bumping Caisse (for example, `3.4.0` to `3.4.1`):

1. `app/build.gradle.kts` (`defaultConfig` fallback `versionName` and `versionCode = MAJOR * 10000 + MINOR * 100 + PATCH`)
2. `.github/workflows/release.yml` (example tags in `workflow_dispatch` and validation error text)
3. `README.md`, `docs/changelog.md`, and affected files under `docs/`

<!-- Optional: if using mise.toml locally, also update [env] CAISSE_VERSION there -->

Push the version bump and tag to trigger `.github/workflows/release.yml`:

```bash
git add -A
git commit -m "chore(release): bump version to 3.2.2"
git push origin main

git tag v3.2.2
git push origin v3.2.2
```

See [GitHub releases guide](github-releases.md) for one-time GitHub Secrets setup and in-app updater details.

## Troubleshooting

| Symptom | Likely cause | Recovery |
| --- | --- | --- |
| `No value has been specified for property 'signingConfig.storePassword'` | Missing signing environment variables | Export `KEYSTORE_PATH`, `STORE_PASSWORD`, and `KEY_PASSWORD` before running release tasks |
| `unauthorized` in `adb devices` | Unapproved RSA debugging key | Unlock phone, revoke USB debugging authorizations, reconnect, and tap **Allow** |
| SQLCipher crash in release build | Missing R8 keep rule | Confirm `app/proguard-rules.pro` keeps `net.zetetic.**` and `androidx.room.**` |
| Room migration failure on upgrade | Schema bumped without migration | Add an explicit `Migration` in `core/database/AppDatabase.kt` and a preservation test |
| `lake: command not found` | Lean 4 not installed on PATH | Install `elan` from `https://lean-lang.org/install/` and reopen your terminal |
