# Privacy Policy

**Effective Date:** December 8, 2026  
**Project:** [BuildBox](https://github.com/mohmaedeslam00116/Buildbox)  
**License:** [GNU General Public License v3.0 (GPL-3.0)](./LICENSE)

---

## Overview

**BuildBox** is an open-source Android application designed to run directly between your Android device and your personal **GitHub** account. **BuildBox does not operate any backend servers, analytics pipelines, or advertising SDKs.**

---

## 1. Data We Handle (On-Device & Your GitHub Account Only)

| Data Type | Where It Is Stored | How It Is Used |
| :--- | :--- | :--- |
| **GitHub Credentials (OAuth Token / PAT)** | Locally on your device (`DataStore`) | Authenticates API requests directly to `api.github.com` on your behalf. Never sent to the developer. |
| **Project Archives (`.zip` / `.html`)** | Locally until uploaded to your chosen repo | Pushed directly to your GitHub repositories via the GitHub Git Data API. |
| **Unified Signing Keystore (`buildbox-signing-key`)** | Locally & in a **private** repo under your GitHub account | Signs your private Android builds consistently so app updates install without signature conflicts. |
| **Projects, Build History & Preferences** | Locally on your device (`Room` & `DataStore`) | Displays your build runs, repository list, and UI preferences (theme & language). |

---

## 2. Third-Party Services

BuildBox communicates exclusively with **GitHub** (`github.com` and `api.github.com`) to perform actions you initiate (signing in, pushing code, running GitHub Actions, deploying GitHub Pages, or checking for public BuildBox releases). Your use of GitHub is governed by the [GitHub Privacy Statement](https://docs.github.com/en/site-policy/privacy-policies/github-general-privacy-statement).

---

## 3. Android Permissions

| Permission | Purpose |
| :--- | :--- |
| `INTERNET` / `ACCESS_NETWORK_STATE` | Communicate with GitHub APIs and download compiled APK artifacts or releases. |
| `REQUEST_INSTALL_PACKAGES` | Install compiled APKs or user-confirmed BuildBox app updates on your device. |
| `POST_NOTIFICATIONS` | Notify you when a cloud build completes, fails, or when a new BuildBox release is available. |

---

## 4. Data Control & Deletion

You retain complete control over all data at all times:
- **Sign Out:** Signing out in **Settings** clears your stored GitHub token from the device.
- **Revoke Access:** You can revoke the BuildBox OAuth authorization anytime in your [GitHub Authorized OAuth Apps](https://github.com/settings/applications) settings.
- **Delete Signing Key:** You can delete `<username>/buildbox-signing-key` from your GitHub account or uninstall BuildBox to remove all local database records.

---

## 5. Contact

For privacy questions or security disclosures, please open an issue on [GitHub Issues](https://github.com/mohmaedeslam00116/Buildbox/issues).
