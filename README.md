<div align="center">

<img src="https://capsule-render.vercel.app/api?type=waving&color=0:0B0C0E,45:111317,100:06281A&height=230&section=header&text=BuildBox&fontSize=64&fontColor=3DDC97&fontAlignY=36&desc=Compile,%20Sign%20%26%20Ship%20Android%20APKs%20and%20Websites%20from%20Your%20Pocket&descAlignY=62&descSize=16&descColor=94A3B8" width="100%" alt="BuildBox Header Banner" />

<br />

<h3>A Native Android Cloud-Build Studio Powered by GitHub Actions</h3>
<p>
  <sub>Upload project <code>.zip</code> archives or static/React web apps straight from your phone — compile signed APKs, publish GitHub Releases, or deploy isolated <code>gh-pages</code> sites with zero PC required.</sub>
</p>

<p>
  <a href="https://github.com/mohmaedeslam00116/Buildbox/releases/latest">
    <img src="https://img.shields.io/github/v/release/mohmaedeslam00116/Buildbox?style=for-the-badge&logo=android&logoColor=06281A&color=3DDC97&labelColor=111317&label=Latest%20APK" alt="Latest Release" />
  </a>
  <a href="https://github.com/mohmaedeslam00116/Buildbox/releases">
    <img src="https://img.shields.io/github/downloads/mohmaedeslam00116/Buildbox/total?style=for-the-badge&logo=github&color=60A5FA&labelColor=111317&label=Downloads" alt="Downloads" />
  </a>
  <a href="./LICENSE">
    <img src="https://img.shields.io/badge/License-GPL%20v3-60A5FA?style=for-the-badge&labelColor=111317" alt="License GPL v3" />
  </a>
  <a href="https://github.com/mohmaedeslam00116/Buildbox/stargazers">
    <img src="https://img.shields.io/github/stars/mohmaedeslam00116/Buildbox?style=for-the-badge&color=FBBF24&labelColor=111317" alt="Stars" />
  </a>
</p>

<p>
  <a href="https://mohmaedeslam00116.github.io/Buildbox/">
    <img src="https://img.shields.io/badge/🌐%20Live%20Website-mohmaedeslam00116.github.io-3DDC97?style=flat-square&labelColor=16181D" alt="Website" />
  </a>
  <img src="https://img.shields.io/badge/Kotlin-2.0%2B-7F52FF?style=flat-square&logo=kotlin&logoColor=white&labelColor=16181D" alt="Kotlin" />
  <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-3DDC97?style=flat-square&logo=jetpackcompose&logoColor=3DDC97&labelColor=16181D" alt="Jetpack Compose" />
  <img src="https://img.shields.io/badge/Languages-Arabic%20(RTL)%20%2B%20English-F1F5F9?style=flat-square&labelColor=16181D" alt="Bilingual" />
</p>

<p>
  <a href="https://mohmaedeslam00116.github.io/Buildbox/"><strong>Website</strong></a>
  &nbsp;&bull;&nbsp;
  <a href="https://github.com/mohmaedeslam00116/Buildbox/releases/latest"><strong>Download APK</strong></a>
  &nbsp;&bull;&nbsp;
  <a href="#-core-modules"><strong>Features</strong></a>
  &nbsp;&bull;&nbsp;
  <a href="#-cloud-pipeline"><strong>Pipeline</strong></a>
  &nbsp;&bull;&nbsp;
  <a href="#-github-secrets--setup"><strong>Setup</strong></a>
  &nbsp;&bull;&nbsp;
  <a href="./PRIVACY.md"><strong>Privacy</strong></a>
</p>

</div>

---

## 📱 Interactive Workspace Overview

```text
╭──────────────────────────────────────────────────────────────────────────────╮
│  ● BuildBox Studio                                        [v2.0.x]  [OAuth]  │
├──────────────────────────────────────────────────────────────────────────────┤
│                                                                              │
│   [1] Pick .zip / .html    ──▶  [2] Atomic Git Tree Push (No Clone Needed)   │
│   [3] Cloud Runner (Actions)──▶  [4] Signed APK / OTA Release / gh-pages     │
│                                                                              │
│   ┌────────────────────────┐  ┌────────────────────────┐  ┌───────────────┐  │
│   │ 🔨 Build APK           │  │ 🌐 GitHub Pages        │  │ 🔄 Code Only  │  │
│   │ Debug / Release + Sign │  │ Static HTML / React    │  │ [skip ci] Sync│  │
│   └────────────────────────┘  └────────────────────────┘  └───────────────┘  │
╰──────────────────────────────────────────────────────────────────────────────╯
```

---

## 🧩 Core Modules

<table>
  <tr>
    <td width="50%" valign="top">
      <h3>📦 ZIP-to-Cloud Build Engine</h3>
      <p>Pick any <code>.zip</code> project archive from Android storage, automatically strip nested wrapper folders, and push all files in a single atomic <strong>Git Data API</strong> commit.</p>
      <ul>
        <li>Switch between <strong>Debug APK</strong> &amp; <strong>Release APK</strong></li>
        <li>Optional <strong>Auto Version Bump</strong> (<code>+0.0.1</code>)</li>
        <li>Optional <strong>GitHub Releases</strong> publishing</li>
        <li><strong>Code-Only Sync</strong> (<code>[skip ci]</code>) for quick commits without triggering a build</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <h3>🌐 Isolated GitHub Pages Studio</h3>
      <p>Deploy static HTML sites or <strong>React / Vite / Node</strong> web apps straight from your phone without touching your Android build pipeline.</p>
      <ul>
        <li>Deploys to an isolated <code>gh-pages</code> branch</li>
        <li>Supports <strong>Auto</strong>, <strong>Static HTML</strong>, and <strong>React / Vite</strong> modes</li>
        <li>Live deployment polling &amp; 1-tap URL copy</li>
        <li>Zero interference with <code>main</code> APK workflows</li>
      </ul>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>🔑 Unified Account Signing Key</h3>
      <p>Eliminates <em>"App not installed — package conflicts with existing package"</em> errors across cloud builds.</p>
      <ul>
        <li>Generates an RSA-2048 PKCS12 keystore once</li>
        <li>Synced safely to private <code>&lt;user&gt;/buildbox-signing-key</code></li>
        <li>1-tap <strong>Base64 copy</strong> for public repo <code>SIGNING_KEY_BASE64</code></li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <h3>📝 Code Browser, Logs &amp; OTA</h3>
      <p>Full repository control and self-updating release detection built right into the app.</p>
      <ul>
        <li>Folder breadcrumb navigation &amp; file search</li>
        <li>Full-screen LTR code editor with Undo &amp; Paste</li>
        <li>Expandable raw runner logs &amp; run history</li>
        <li>Automatic <strong>GitHub Releases</strong> update alerts</li>
      </ul>
    </td>
  </tr>
</table>

---

## ⚙️ Cloud Pipeline

```mermaid
flowchart LR
    A["📱 Android Device<br/>ZIP / HTML Archive"] -->|"Git Data API<br/>Atomic Tree + Commit"| B{"🐙 GitHub Repo"}
    B -->|"main / master<br/>(APK Workflow)"| C["🔨 Gradle + Unified Keystore<br/>Debug / Release APK"]
    B -->|"gh-pages<br/>(Isolated Branch)"| D["🌐 GitHub Pages<br/>Live Website"]
    B -->|"Push Code Only<br/>[skip ci]"| E["✅ Repo Synced<br/>No Build Triggered"]
    C -->|"Artifacts & Releases"| F["📲 Direct APK Install<br/>+ OTA Update Alert"]
```

<details>
<summary><strong>🔍 Click to expand: How Unified Keystore Signing Works</strong></summary>

1. BuildBox generates a persistent **RSA-2048 PKCS12** keystore locally and stores it inside a **private** repository (`<username>/buildbox-signing-key`) on your GitHub account.
2. When building **private** repositories, BuildBox injects the unified keystore into the build workflow so every new APK update installs cleanly over the previous version.
3. For **public** repositories, open **Keystore Manager** in Settings and tap **Copy Base64** to save it as a repository secret named `SIGNING_KEY_BASE64` — keeping your private key completely out of public commits.

</details>

<details>
<summary><strong>🤖 Click to expand: AI Prompt for BuildBox-Ready ZIPs</strong></summary>

```text
Build a complete, self-contained Android Jetpack Compose (Kotlin) project packaged as a .zip archive ready for BuildBox cloud builds:
- Target compileSdk 35, minSdk 26, Java 21, Gradle 9.x
- Include gradle/wrapper/* and a valid .github/workflows/build.yml triggered on push to main/master
- Keep all dependencies stable and verify all imports and package names before zipping.
```

</details>

---

## 🛠 Tech Stack

<div align="center">

| Layer | Technologies |
| :--- | :--- |
| **UI & Language** | `Kotlin` · `Jetpack Compose` · `Material 3` · `Navigation Compose` · `RTL + LTR` |
| **Architecture** | `MVVM` · `AndroidViewModel` · `StateFlow` · `Kotlin Coroutines` |
| **Networking** | `Retrofit 2` · `OkHttp 4` · `Moshi` · `GitHub REST & Git Data API` |
| **Storage & System** | `Room Database` · `Jetpack DataStore` · `FileProvider` · `Android Keystore` |
| **Cloud CI/CD** | `GitHub Actions` · `Temurin Java 21` · `Android SDK` · `Gradle 9.3.1` |

</div>

---

## 🔐 GitHub Secrets & Setup

If you fork this repository to build your own signed APK via GitHub Actions, configure these secrets under **Settings → Secrets and variables → Actions**:

| Secret Name | Purpose | Required |
| :--- | :--- | :--- |
| `SIGNING_KEY_BASE64` | Base64-encoded PKCS12 keystore so every release shares the same signature | Recommended |
| `OAUTH_CLIENT_ID` | GitHub OAuth App Client ID for `buildbox://oauth/callback` | Optional (PAT supported) |
| `OAUTH_CLIENT_SECRET` | GitHub OAuth App Client Secret | Optional (PAT supported) |

<details>
<summary><strong>📲 Quick Start: Install on Android</strong></summary>

1. Download the latest `.apk` from [**GitHub Releases**](https://github.com/mohmaedeslam00116/Buildbox/releases/latest).
2. Allow **Install from unknown sources** when prompted by Android.
3. Sign in with GitHub (OAuth or Personal Access Token), pick any project `.zip`, and monitor your cloud build live.

</details>

---

## 📜 License & Privacy

- **License:** Distributed under the [**GNU General Public License v3.0 (GPL-3.0)**](./LICENSE). Any derivative or modified distribution must remain open-source under the same license.
- **Privacy Policy:** Zero backend servers, zero analytics, and zero ads. Your tokens, project archives, and signing keys stay on your device and your own GitHub account. Read the full [**Privacy Policy (PRIVACY.md)**](./PRIVACY.md).

<div align="center">
  <br />
  <a href="https://mohmaedeslam00116.github.io/Buildbox/">🌐 Official Website</a>
  &nbsp;&bull;&nbsp;
  <a href="https://github.com/mohmaedeslam00116/Buildbox/releases/latest">📥 Latest Release</a>
  &nbsp;&bull;&nbsp;
  <a href="https://github.com/mohmaedeslam00116/Buildbox/issues">🐛 Report an Issue</a>
  <br /><br />
  <img src="https://capsule-render.vercel.app/api?type=waving&color=0:06281A,55:111317,100:0B0C0E&height=100&section=footer" width="100%" alt="BuildBox Footer" />
</div>
