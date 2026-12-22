---
title: GitHub releases and in-app updater guide
description: Configure signing secrets, publish ARM-only Caisse releases via GitHub Actions, and update installed phones in place.
last_reviewed: 2026-12-21
owner: sir-siren
status: active
---

# GitHub releases and in-app updater guide

GitHub Actions (`.github/workflows/release.yml`) runs signed production builds and release publishing only. Tests, Android Lint, and optional Lean 4 proofs run locally before you push a version tag.

## Release pipeline flow

The diagram below traces a tagged release from GitHub Actions through Caisse's verified in-app update flow.

```mermaid
flowchart TD
  tag["Push SemVer tag (v3.3.0)"]
  wf[".github/workflows/release.yml"]
  sign["Unlock keystore from GitHub Secrets"]
  build["Build ARM-only R8 APK and AAB"]
  verify["Verify signature and write SHA256SUMS.txt"]
  pub["Publish GitHub Release"]
  app["Caisse: Settings > App Updates"]
  check["Verify HTTPS host allowlist and SHA-256"]
  install["Open Android installer via FileProvider"]

  tag --> wf
  wf --> sign
  sign --> build
  build --> verify
  verify --> pub
  pub --> app
  app --> check
  check --> install
```

## Step 1: create a permanent upload keystore

Android permits in-place upgrades (preserving saved slips and settings) only when the new APK uses the exact same signing key as the installed APK.

Run this command once on your computer (JDK 17 or 21 required):

```bash
keytool -genkeypair -v \
  -keystore caisse-upload.jks \
  -storetype PKCS12 \
  -alias upload \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000
```

Choose your own strong password when prompted:

- **`STORE_PASSWORD`:** The password you enter for `Enter keystore password:`.
- **`KEY_PASSWORD`:** The exact same password because PKCS12 stores one unified password for both the keystore and the `upload` key.
- **Key alias:** Keep `-alias upload` unchanged because `app/build.gradle.kts` and `.github/workflows/release.yml` both expect it.

> [!WARNING]
> Back up `caisse-upload.jks` and your password outside Git. Never commit `.jks` or `.p12` files.

## Step 2: encode the keystore as single-line Base64

Encode `caisse-upload.jks` for storage in GitHub Secrets:

Linux:

```bash
base64 -w 0 caisse-upload.jks
```

macOS:

```bash
base64 -i caisse-upload.jks | tr -d '\n' | pbcopy
```

Windows (PowerShell):

```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("caisse-upload.jks")) | Set-Clipboard
```

## Step 3: configure GitHub repository secrets and permissions

1. Open `https://github.com/sir-siren/Cassie`.
2. Go to **Settings > Secrets and variables > Actions > New repository secret**.
3. Add these three secrets with exact names:

| Secret name | Value |
| --- | --- |
| `KEYSTORE_BASE64` | Single-line Base64 string from Step 2 |
| `STORE_PASSWORD` | Keystore password chosen in Step 1 |
| `KEY_PASSWORD` | Same password for the `upload` key |

4. Go to **Settings > Actions > General > Workflow permissions**, choose **Read and write permissions**, and click **Save**.

## Step 4: publish a release

### Option A: push a semantic version tag

1. Run local checks first: `./gradlew :app:testDebugUnitTest :app:lintDebug --console=plain`.
2. Bump the version in `app/build.gradle.kts` (for example `3.3.0` to `3.3.1` and `30_300` to `30_301`), `.github/workflows/release.yml` example tags, `README.md`, and `docs/changelog.md`.
3. Commit, push, and tag:

```bash
git add app/build.gradle.kts .github/workflows/release.yml README.md docs/
git commit -m "chore(release): bump version to 3.2.2"
git push origin main

git tag v3.2.2
git push origin v3.2.2
```

### Option B: manual dispatch on GitHub

1. Open **Actions > Build & Publish Android Release**.
2. Click **Run workflow** and enter a SemVer tag (for example `v3.3.0` or `v3.3.1`).
3. Leave **Mark as pre-release** unchecked for a stable production update, or check it for beta tags like `v3.4.0-beta.1`.

### Published artifacts

Each run publishes four files under GitHub Releases:

- `caisse-v<VERSION>-release.apk`: Signed, R8-minified ARM-only APK for sideloading and in-app updates.
- `caisse-v<VERSION>-release.aab`: Signed Android App Bundle for Google Play Console.
- `caisse-v<VERSION>-mapping.txt`: R8 deobfuscation mapping file.
- `SHA256SUMS.txt`: SHA-256 digests verified by Caisse before installing any update.

`app/build.gradle.kts` derives `versionCode` automatically using `(MAJOR * 10000) + (MINOR * 100) + PATCH` (for example `3.3.0` maps to `30300`).

## Step 5: update installed phones in place

If a phone currently runs a local test APK signed with a different key, uninstall that test build once before installing the first GitHub Release APK. Every subsequent GitHub Release updates in place without losing history or settings.

1. Open **Caisse > Settings > App Updates**.
2. Tap **Check for Updates**.
3. Tap **Download & Update** when a newer tag is available (for example `v3.3.1` while running `3.3.0`).
4. Approve **Allow from this source** once if Android 8+ prompts, then tap **Install**.

Updater guardrails allow only official GitHub HTTPS hosts (`api.github.com`, `github.com`, `objects.githubusercontent.com`, `release-assets.githubusercontent.com`, `uploads.github.com`), revalidate every redirect hop, enforce a `120 MB` cap, delete files on any SHA-256 mismatch, write strictly to `cacheDir/updates/caisse-update.apk`, and never poll in the background.

## Troubleshooting

| Symptom | Cause | Fix |
| --- | --- | --- |
| `Missing required GitHub Actions secrets` | Empty or misspelled secret | Verify `KEYSTORE_BASE64`, `STORE_PASSWORD`, and `KEY_PASSWORD` under Actions secrets |
| `Could not unlock alias 'upload'` | Wrong password or key alias | Confirm password matches Step 1 and alias is `upload` |
| `App not installed as package conflicts with an existing package` | Existing APK uses a different signing key | Uninstall the old test build once, then install the GitHub Release APK |
| `No published GitHub release found yet` | No non-draft, non-prerelease release | Publish with **Pre-release** unchecked so GitHub marks it **Latest** |
| `You're up to date` after publishing | Tag version is not higher than installed `versionName` | Push a higher SemVer tag (for example `v3.3.1` above `3.3.0`) |
| `GitHub rate limit reached` | Shared IP hit 60 unauthenticated requests/hour | Wait a few minutes or switch off shared Wi-Fi/VPN |
