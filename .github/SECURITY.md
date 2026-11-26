# Security Policy

## Supported Versions

Security fixes and signed release updates are provided for the latest minor release line of **Caisse**:

| Version | Supported |
| :------ | :-------- |
| `2.4.x` | ✅ Yes     |
| `< 2.4` | ❌ No      |

## Reporting a Vulnerability

**Please do not report security vulnerabilities through public GitHub issues.**

Instead, please report them privately using **GitHub Security Advisories** (**Security → Advisories → Report a vulnerability**) on this repository. Include:

- A clear description of the vulnerability and affected files or component
- Steps to reproduce or a minimal proof of concept
- Any suggested mitigation or patch, if available

We aim to acknowledge reports within 48 hours and publish a verified fix promptly once confirmed.

## Security Model Overview

- **Local-first private storage:** Cash slips, drafts, and calculation history remain exclusively on the device and are protected with local encryption and Android Keystore-backed keys.
- **Optional device lock & screen protection:** Users can enable Biometric / Device PIN App Lock and `FLAG_SECURE` Privacy Screen in Settings.
- **Verified in-app updates:** Release checks and APK downloads are restricted strictly to official GitHub HTTPS endpoints (including redirect hops), verified against `SHA256SUMS.txt` before opening the Android package installer, and served via a non-exported, path-scoped `FileProvider`.
- **Release signing hygiene:** Release keystores and passwords are never committed to Git and exist exclusively in GitHub Actions secrets during CI signing.
