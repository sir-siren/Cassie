# GitHub Actions Continuous Release & In-App Update Guide

This guide walks through the exact, step-by-step setup to enable **automated signed production builds**, **GitHub Releases**, and **one-tap in-app internet updates** for **Caisse** (`sir-siren/Cassie`).

---

## How the Full Pipeline Works

```text
Push tag v3.0.3 (or click "Run workflow" in GitHub Actions)
  │
  ▼
.github/workflows/release.yml
  ├── Validates SemVer tag (vMAJOR.MINOR.PATCH) & calculates versionCode
  ├── Unlocks your permanent Android upload keystore from GitHub Secrets
  ├── Builds signed, R8-minified APK + AAB with GITHUB_REPO="sir-siren/Cassie"
  ├── Verifies APK signature via apksigner & generates SHA256SUMS.txt
  └── Publishes GitHub Release with APK, AAB, R8 mapping.txt, and SHA256SUMS.txt
  │
  ▼
Caisse Android App (Settings → App Updates → Check for Updates)
  ├── Calls https://api.github.com/repos/sir-siren/Cassie/releases/latest
  ├── Compares latest release tag against installed BuildConfig.VERSION_NAME
  ├── Streams the signed .apk over HTTPS (strictly allowlisted GitHub hosts only)
  ├── Verifies SHA-256 digest against SHA256SUMS.txt (discards file on mismatch)
  └── Opens Android's package installer via FileProvider for an in-place upgrade
```

---

## Step 1: Create Your Permanent Signing Keystore (One-Time Setup)

Android only allows an app to update **in place** (preserving all saved cash slips and settings) if the new APK is signed with the **exact same cryptographic key** as the installed APK.

Run this command **once** on your computer (macOS, Linux, or Windows with JDK 17/21 installed):

```bash
keytool -genkeypair -v \
  -keystore caisse-upload.jks \
  -storetype PKCS12 \
  -alias upload \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000
```

### What passwords should you enter?

There is **no pre-existing password** — **you invent your own strong password** when `keytool` asks:

1. **`Enter keystore password:`** — Pick a strong password (this will be your **`STORE_PASSWORD`**).
2. **`Re-enter new password:`** — Type the same password again.
3. **Certificate details** — Enter your name/org/city/country (for example: `Caisse`, `IN`) and type `yes` to confirm.
4. Because `-storetype PKCS12` uses one unified password for both the keystore file and the `upload` key, your **`KEY_PASSWORD`** is the **exact same password** as **`STORE_PASSWORD`**.
5. **Important:** Keep `-alias upload` unchanged — `app/build.gradle.kts` and `.github/workflows/release.yml` both expect the key alias `upload`.

> **Back up `caisse-upload.jks` and your password immediately** (e.g., in a password manager or encrypted drive). **Never commit `.jks` or `.p12` files to Git.**

---

## Step 2: Encode the Keystore as Single-Line Base64

GitHub Secrets store plain text, so encode `caisse-upload.jks` into a single-line Base64 string:

- **Linux:**
    ```bash
    base64 -w 0 caisse-upload.jks
    ```
- **macOS:**
    ```bash
    base64 -i caisse-upload.jks | tr -d '\n' | pbcopy
    ```
    _(Copies the Base64 string directly to your clipboard.)_
- **Windows (PowerShell):**
    ```powershell
    [Convert]::ToBase64String([IO.File]::ReadAllBytes("caisse-upload.jks")) | Set-Clipboard
    ```
    _(Copies the Base64 string directly to your clipboard.)_

---

## Step 3: Add the 3 Secrets in GitHub

1. Open your repository on GitHub: **`https://github.com/sir-siren/Cassie`**
2. Go to **Settings** → **Secrets and variables** → **Actions**
3. Click **New repository secret** and add all **3** secrets with these exact names:

| Secret Name       | Value to Paste                                     |
| :---------------- | :------------------------------------------------- |
| `KEYSTORE_BASE64` | The single-line Base64 string generated in Step 2  |
| `STORE_PASSWORD`  | The keystore password you chose in Step 1          |
| `KEY_PASSWORD`    | The same password for the `upload` key from Step 1 |

### Verify GitHub Actions Permissions

1. Go to **Settings** → **Actions** → **General**
2. Scroll to **Workflow permissions**
3. Select **Read and write permissions** and click **Save** _(the workflow also declares `permissions: contents: write` explicitly)_.

---

## Step 4: Publish a Release (Continuous Release)

You can trigger `.github/workflows/release.yml` in **two ways**:

### Option A — Push a Semantic Version Tag (Recommended)

1. Run `mise run check` locally, then update the default version in `app/build.gradle.kts` (`3.0.3` → `3.0.4`, `30_003` → `30_004`) and `mise.toml`, then commit and push to `main`:
    ```bash
    git add app/build.gradle.kts mise.toml CHANGELOG.md README.md
    git commit -m "chore(release): bump version to 3.0.4"
    git push origin main
    ```
2. Create and push the matching SemVer tag:
    ```bash
    git tag v3.0.4
    git push origin v3.0.4
    ```

### Option B — Manual Trigger from the GitHub Website

1. Open **Actions** → **Build & Publish Android Release**
2. Click **Run workflow**
3. Enter the tag name (for example `v3.0.3` or `v3.0.4`)
4. Leave **Mark as pre-release** unchecked for a production update (check it for beta builds like `v3.1.0-beta.1` that should **not** trigger stable in-app updates)
5. Click **Run workflow**

### What Gets Published Automatically

Within ~3–5 minutes, GitHub Actions validates the SemVer tag, builds and signs the R8-minified release artifacts, verifies the APK signature via `apksigner`, generates `SHA256SUMS.txt`, and publishes a new entry under **Releases** containing:

- `caisse-v<VERSION>-release.apk` — Signed, R8-minified APK downloaded by the in-app updater
- `caisse-v<VERSION>-release.aab` — Signed Android App Bundle ready for Google Play Console
- `caisse-v<VERSION>-mapping.txt` — R8 deobfuscation mapping file
- `SHA256SUMS.txt` — SHA-256 checksums verified by Caisse before installing any update

> **Automatic `versionCode` formula:** `app/build.gradle.kts` automatically converts `APP_VERSION_NAME` (`MAJOR.MINOR.PATCH`) into a strictly increasing Android `versionCode` using `(MAJOR * 10000) + (MINOR * 100) + PATCH` (for example, `3.0.3` → `30003`, `3.0.4` → `30004`).

---

## Step 5: Using the In-App Internet Updater on Android

### First-Time Switch to Your GitHub Release Key

- If you previously installed a local/AI Studio test APK on your phone, **uninstall that test build once** before installing your first APK downloaded from GitHub Releases (because your new permanent keystore has a different signing certificate).
- Every release published from GitHub Actions after that is signed with the same permanent keystore and updates **directly in place** without losing any saved history or settings.

### Updating Later Releases in One Tap

1. Open **Caisse** → **Settings** → **App Updates**
2. Tap **Check for Updates**
3. When a newer tag is published on GitHub Releases (for example `v3.0.4` while running `3.0.3`), tap **Download & Update**
4. Caisse downloads the APK over HTTPS, checks its SHA-256 hash against `SHA256SUMS.txt`, and automatically opens Android's installer
5. If prompted on Android 8+, toggle **Allow from this source** (_Install unknown apps_) for Caisse once, then tap **Install**

### Security Guardrails Built Into the Updater

- **Strict HTTPS Host Allowlist:** Every API call and redirect hop is checked against official GitHub hosts only (`api.github.com`, `github.com`, `objects.githubusercontent.com`, `release-assets.githubusercontent.com`, `uploads.github.com`).
- **SHA-256 Integrity Verification:** Downloads are hashed while streaming and compared against `SHA256SUMS.txt`. Any corrupted or tampered file is deleted immediately and blocked from installing.
- **Scoped FileProvider Cache:** Downloaded APKs are written only to `cacheDir/updates/caisse-update.apk` and shared strictly via `${applicationId}.fileprovider`.
- **Zero Background Polling:** Internet access (`INTERNET` permission) is used strictly when the user manually taps **Check for Updates**.

---

## Continuous Integration (`.github/workflows/ci.yml`)

Every push or pull request to `main` / `master` (or manual dispatch in **Actions → Android Build**) automatically runs:

1. Debug keystore restoration (`debug.keystore.base64` or fresh debug keystore fallback)
2. Debug APK assembly (`:app:assembleDebug`) — uploaded as a 7-day downloadable workflow artifact (`caisse-debug-apk`)

Run `mise run check` (`:app:testDebugUnitTest :app:lintDebug :app:assembleDebug`) locally before merging or tagging a release.

---

## Troubleshooting

| Issue                                                                              | Cause                                                                            | Fix                                                                                                           |
| :--------------------------------------------------------------------------------- | :------------------------------------------------------------------------------- | :------------------------------------------------------------------------------------------------------------ |
| `Missing required GitHub Actions secrets`                                          | One of the 3 secrets is empty or misspelled                                      | Check exact spelling in **Settings → Secrets → Actions**: `KEYSTORE_BASE64`, `STORE_PASSWORD`, `KEY_PASSWORD` |
| `Could not unlock alias 'upload'`                                                  | Wrong password or key was created with a different alias                         | Verify your password matches Step 1 and that the alias inside the keystore is `upload`                        |
| Android says **"App not installed as package conflicts with an existing package"** | Installed APK was signed with a different keystore (e.g., an earlier test build) | Uninstall the old build once, then install the GitHub Release APK; all future updates will install in place   |
| App says **"No published GitHub release found yet"**                               | No non-draft, non-prerelease GitHub Release exists yet                           | Run the release workflow with **Pre-release** unchecked so GitHub marks it as **Latest**                      |
| App says **"You're up to date"** right after publishing                            | Tag version is equal to or lower than the installed `versionName`                | Bump to a higher SemVer tag (e.g., `v3.0.4` > `3.0.3`) and publish again                                      |
| **"GitHub rate limit reached"**                                                    | Public unauthenticated GitHub API limit (60 requests/hour per IP) exceeded       | Wait a few minutes or switch off shared Wi-Fi/VPN and try again                                               |
